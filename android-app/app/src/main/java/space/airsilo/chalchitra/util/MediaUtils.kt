package space.airsilo.chalchitra.util

import android.Manifest
import android.app.ActivityManager
import android.app.WallpaperManager
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.LruCache
import android.util.Size
import androidx.core.content.ContextCompat
import space.airsilo.chalchitra.model.MediaEntry
import space.airsilo.chalchitra.model.StorageSummary
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Tiny bounded in-memory thumbnail cache tuned for 2-4 GB RAM Android 12+ devices. */
object ThumbnailCache {
    private const val MAX_KB = 6 * 1024 // 6 MB cap (~28 small 320x180 thumbnails)
    private val cache = object : LruCache<String, Bitmap>(MAX_KB) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            max(1, value.byteCount / 1024)
    }

    fun get(uri: String): Bitmap? = cache.get(uri)

    fun load(context: Context, uriString: String): Bitmap? {
        cache.get(uriString)?.let { return it }
        val parsed = Uri.parse(uriString)
        val bmp = runCatching {
            if (parsed.scheme == "content") {
                context.contentResolver.loadThumbnail(parsed, Size(320, 180), null)
            } else null
        }.getOrNull() ?: return null
        cache.put(uriString, bmp)
        return bmp
    }

    fun clear() = cache.evictAll()
}

/** Bounded LRU cache for embedded audio album art / song thumbnails. */
object AudioArtCache {
    private const val MAX_KB = 8 * 1024 // 8 MB cap
    private val cache = object : LruCache<String, Bitmap>(MAX_KB) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            max(1, value.byteCount / 1024)
    }
    private val missSet = java.util.Collections.synchronizedSet(HashSet<String>())

    fun get(uri: String): Bitmap? = cache.get(uri)

    fun load(context: Context, uriString: String): Bitmap? {
        cache.get(uriString)?.let { return it }
        if (uriString in missSet) return null
        val parsed = Uri.parse(uriString)
        var bmp: Bitmap? = null
        // 1. Try embedded ID3 / FLAC / M4A artwork
        runCatching {
            val mmr = MediaMetadataRetriever()
            try {
                mmr.setDataSource(context, parsed)
                val pic = mmr.embeddedPicture
                if (pic != null && pic.isNotEmpty()) {
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(pic, 0, pic.size, opts)
                    var sample = 1
                    val maxDim = max(opts.outWidth, opts.outHeight)
                    while (maxDim / sample > 512) sample *= 2
                    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                    bmp = BitmapFactory.decodeByteArray(pic, 0, pic.size, decodeOpts)
                }
            } finally {
                runCatching { mmr.release() }
            }
        }
        // 2. Fallback to Android ContentResolver album thumbnail
        if (bmp == null && parsed.scheme == "content") {
            bmp = runCatching {
                context.contentResolver.loadThumbnail(parsed, Size(512, 512), null)
            }.getOrNull()
        }
        if (bmp != null) {
            cache.put(uriString, bmp!!)
        } else {
            missSet.add(uriString)
        }
        return bmp
    }

    fun clear() {
        cache.evictAll()
        missSet.clear()
    }
}

object MediaUtils {

    fun requiredMediaPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO,
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }

    fun hasVideoPermission(context: Context): Boolean {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_VIDEO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
    }

    fun hasAudioPermission(context: Context): Boolean {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
    }

    fun getInternalStorageSummary(): StorageSummary =
        runCatching {
            val stat = StatFs(Environment.getDataDirectory().absolutePath)
            StorageSummary(
                freeBytes = stat.availableBytes,
                totalBytes = stat.totalBytes,
            )
        }.getOrDefault(StorageSummary())

    fun formatRelativeDate(timeMs: Long): String {
        if (timeMs <= 0L) return ""
        val diffMin = ((System.currentTimeMillis() - timeMs) / 60_000L).coerceAtLeast(0L)
        return when {
            diffMin < 1 -> "Just now"
            diffMin < 60 -> "${diffMin}m ago"
            diffMin < 1440 -> "${diffMin / 60}h ago"
            else -> "${diffMin / 1440}d ago"
        }
    }

    fun shareMedia(context: Context, entry: MediaEntry): Boolean {
        val uri = Uri.parse(entry.uri)
        if (uri.scheme != "content") return false
        return runCatching {
            val mime = if (entry.isAudio) "audio/*" else "video/*"
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TITLE, entry.title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "Share ${entry.title}").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun isLowEndDevice(context: Context): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return true
        if (am.isLowRamDevice) return true
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val fourGiB = 4L * 1024L * 1024L * 1024L
        return memInfo.totalMem in 1L..fourGiB
    }

    data class ResolutionTag(val label: String, val bgHex: Long, val fgHex: Long)

    fun resolutionTag(width: Int, height: Int): ResolutionTag? {
        if (width <= 0 || height <= 0) return null
        val shortEdge = min(width, height)
        val longEdge = max(width, height)
        return when {
            longEdge >= 3800 || shortEdge >= 2100 -> ResolutionTag("4K", 0xFF7565FF, 0xFFFFFFFF)   // AirSilo purple
            shortEdge >= 1400 -> ResolutionTag("QHD", 0xFF00D9E8, 0xFF06171A)                      // electric cyan
            shortEdge >= 1000 -> ResolutionTag("FHD", 0xFFA78BFA, 0xFF160E33)                      // crisp violet
            shortEdge >= 700 -> ResolutionTag("HD", 0xFF38BDF8, 0xFF06171A)                        // sky blue
            shortEdge >= 460 -> ResolutionTag("SD", 0xFFE2E8F0, 0xFF0F172A)                        // crisp slate tag
            else -> ResolutionTag("${shortEdge}P", 0xFFCBD5E1, 0xFF0F172A)
        }
    }

    fun resolutionBadge(width: Int, height: Int): String? = resolutionTag(width, height)?.label

    fun formatDuration(seconds: Long): String {
        val s = max(0L, seconds)
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, sec)
        else "%d:%02d".format(m, sec)
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "-"
        val units = arrayOf("B", "KB", "MB", "GB")
        var v = bytes.toDouble()
        var idx = 0
        while (v >= 1024.0 && idx < units.lastIndex) {
            v /= 1024.0
            idx++
        }
        return if (idx == 0) "$bytes B" else "%.1f %s".format(v, units[idx])
    }

    fun resolveDisplayName(context: Context, uri: Uri): String {
        if (uri.scheme == "content") {
            runCatching {
                context.contentResolver.query(
                    uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
                )?.use { c ->
                    if (c.moveToFirst()) {
                        val name = c.getString(0)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "Media" } ?: "Media"
    }

    fun scanDeviceVideos(context: Context, limit: Int = 200): List<MediaEntry> {
        val results = ArrayList<MediaEntry>()
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.DATE_MODIFIED,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
        )
        runCatching {
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_MODIFIED} DESC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val modCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)
                val wCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val hCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val szCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val buckCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                while (cursor.moveToNext() && results.size < limit) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                    results.add(
                        MediaEntry(
                            uri = uri.toString(),
                            title = cursor.getString(nameCol) ?: "Video",
                            durationSec = (cursor.getLong(durCol) / 1000L).coerceAtLeast(0L),
                            addedAtMs = cursor.getLong(modCol) * 1000L,
                            width = cursor.getInt(wCol).coerceAtLeast(0),
                            height = cursor.getInt(hCol).coerceAtLeast(0),
                            sizeBytes = cursor.getLong(szCol).coerceAtLeast(0L),
                            folderName = cursor.getString(buckCol) ?: "Videos",
                            isAudio = false,
                        )
                    )
                }
            }
        }
        return results
    }

    fun scanDeviceAudio(context: Context, limit: Int = 1000): List<MediaEntry> {
        val results = ArrayList<MediaEntry>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_MODIFIED,
            MediaStore.Audio.Media.SIZE,
        )
        runCatching {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                "${MediaStore.Audio.Media.DURATION} > 1000",
                null,
                "${MediaStore.Audio.Media.TITLE} ASC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val modCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
                val szCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                while (cursor.moveToNext() && results.size < limit) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    val rawTitle = cursor.getString(titleCol)
                    val rawName = cursor.getString(nameCol) ?: ""
                    val ext = rawName.substringAfterLast('.', "").uppercase().take(8)
                    val artist = cursor.getString(artistCol)?.takeIf { it != "<unknown>" } ?: "Unknown Artist"
                    results.add(
                        MediaEntry(
                            uri = uri.toString(),
                            title = rawTitle?.takeIf { it.isNotBlank() } ?: rawName.ifBlank { "Audio" },
                            durationSec = (cursor.getLong(durCol) / 1000L).coerceAtLeast(0L),
                            addedAtMs = cursor.getLong(modCol) * 1000L,
                            sizeBytes = cursor.getLong(szCol).coerceAtLeast(0L),
                            artist = artist,
                            isAudio = true,
                            fileExt = ext,
                        )
                    )
                }
            }
        }
        return results
    }

    /** Copies a captured frame file into Pictures/Chalchitra via MediaStore (scoped-storage safe). */
    fun saveSnapshotToGallery(context: Context, sourceFile: File): Uri? {
        if (!sourceFile.exists() || sourceFile.length() == 0L) return null
        val stamp = System.currentTimeMillis()
        val name = "Chalchitra_$stamp.jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Chalchitra")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val outUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        return runCatching {
            resolver.openOutputStream(outUri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(outUri, values, null, null)
            outUri
        }.getOrElse {
            resolver.delete(outUri, null, null)
            null
        }
    }

    /** Decodes a downsampled Bitmap so low-RAM devices never hit OOM when setting wallpaper. */
    fun setFrameAsWallpaper(context: Context, sourceFile: File, flag: Int = WallpaperManager.FLAG_SYSTEM): Boolean {
        if (!sourceFile.exists() || sourceFile.length() == 0L) return false
        val dm = context.resources.displayMetrics
        val targetW = max(720, dm.widthPixels)
        val targetH = max(1280, dm.heightPixels)

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(sourceFile.absolutePath, bounds)
        var sample = 1
        while (bounds.outWidth / sample > targetW * 2 || bounds.outHeight / sample > targetH * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val bmp = BitmapFactory.decodeFile(sourceFile.absolutePath, opts) ?: return false
        return try {
            val wm = WallpaperManager.getInstance(context)
            wm.setBitmap(bmp, null, true, flag)
            true
        } catch (_: Throwable) {
            false
        } finally {
            bmp.recycle()
        }
    }

    fun clampStep(value: Double, min: Double, max: Double): Double =
        value.coerceIn(min, max)

    fun roundTwoDecimals(value: Double): Double = (value * 100.0).roundToInt() / 100.0
}
