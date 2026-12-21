package space.airsilo.chalchitra.util

import android.content.Context
import android.media.MediaScannerConnection
import android.os.Environment
import space.airsilo.chalchitra.model.FsItem
import space.airsilo.chalchitra.model.FsSortBy
import space.airsilo.chalchitra.model.MediaEntry
import space.airsilo.chalchitra.model.StorageRoot
import java.io.File
import java.util.Locale

object FileManagerUtils {

    private val VIDEO_EXTS = setOf(
        "mp4", "mkv", "avi", "mov", "webm", "flv", "wmv",
        "m4v", "ts", "mpg", "mpeg", "m2ts", "ogv", "3gp"
    )
    private val AUDIO_EXTS = setOf(
        "mp3", "flac", "wav", "aac", "ogg", "m4a", "opus", "wma"
    )
    private val SUB_EXTS = setOf("srt", "ass", "ssa", "vtt", "sub", "idx")

    fun hasAllFilesAccess(): Boolean = Environment.isExternalStorageManager()

    fun isVideoExt(name: String): Boolean = name.substringAfterLast('.', "").lowercase(Locale.US) in VIDEO_EXTS
    fun isAudioExt(name: String): Boolean = name.substringAfterLast('.', "").lowercase(Locale.US) in AUDIO_EXTS
    fun isSubExt(name: String): Boolean = name.substringAfterLast('.', "").lowercase(Locale.US) in SUB_EXTS
    fun isMediaFile(name: String): Boolean = isVideoExt(name) || isAudioExt(name)

    fun primaryRootPath(): String = Environment.getExternalStorageDirectory().absolutePath

    /** Detects Internal Storage + removable SD Card / OTG USB volumes cleanly. */
    fun detectStorageRoots(context: Context): List<StorageRoot> {
        val roots = LinkedHashMap<String, StorageRoot>()
        val primary = Environment.getExternalStorageDirectory()
        val pCount = runCatching {
            primary.listFiles()?.count { it.isDirectory && !it.name.startsWith('.') } ?: 0
        }.getOrDefault(0)
        roots[primary.absolutePath] = StorageRoot(
            label = "Internal Storage",
            path = primary.absolutePath,
            isPrimary = true,
            folderCount = pCount
        )

        // Discover secondary volumes from app-specific external dirs (e.g. /storage/XXXX-XXXX/Android/data/...)
        runCatching {
            context.getExternalFilesDirs(null).forEach { dir ->
                val abs = dir?.absolutePath ?: return@forEach
                val idx = abs.indexOf("/Android/data")
                if (idx <= 0) return@forEach
                val volRoot = File(abs.substring(0, idx))
                if (volRoot.exists() && volRoot.absolutePath !in roots) {
                    val fCount = runCatching {
                        volRoot.listFiles()?.count { it.isDirectory && !it.name.startsWith('.') } ?: 0
                    }.getOrDefault(0)
                    roots[volRoot.absolutePath] = StorageRoot(
                        label = "SD / USB (${volRoot.name})",
                        path = volRoot.absolutePath,
                        isPrimary = false,
                        folderCount = fCount
                    )
                }
            }
        }
        return roots.values.toList()
    }

    /** Lists subdirectories and media/subtitle files inside [dirPath], sorted cleanly. */
    fun listDirectory(
        dirPath: String,
        sortBy: FsSortBy = FsSortBy.NAME,
        ascending: Boolean = true,
        showHidden: Boolean = false,
        showNonMedia: Boolean = false,
    ): List<FsItem> {
        val dir = File(dirPath)
        val raw = runCatching { dir.listFiles() }.getOrNull() ?: return emptyList()

        val items = ArrayList<FsItem>(raw.size)
        for (f in raw) {
            if (!showHidden && f.name.startsWith('.')) continue
            if (f.isDirectory) {
                var subDirs = 0
                var mediaCount = 0
                runCatching {
                    f.listFiles()?.forEach { child ->
                        if (!showHidden && child.name.startsWith('.')) return@forEach
                        if (child.isDirectory) subDirs++
                        else if (isMediaFile(child.name)) mediaCount++
                    }
                }
                items.add(
                    FsItem(
                        path = f.absolutePath,
                        name = f.name,
                        isDirectory = true,
                        lastModifiedMs = f.lastModified(),
                        childDirCount = subDirs,
                        childMediaCount = mediaCount,
                    )
                )
            } else {
                val isV = isVideoExt(f.name)
                val isA = isAudioExt(f.name)
                val isS = isSubExt(f.name)
                if (!showNonMedia && !isV && !isA && !isS) continue
                items.add(
                    FsItem(
                        path = f.absolutePath,
                        name = f.name,
                        isDirectory = false,
                        sizeBytes = f.length(),
                        lastModifiedMs = f.lastModified(),
                        isVideo = isV,
                        isAudio = isA,
                        isSubtitle = isS,
                    )
                )
            }
        }

        val comparator: Comparator<FsItem> = when (sortBy) {
            FsSortBy.NAME -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            FsSortBy.DATE -> compareBy { it.lastModifiedMs }
            FsSortBy.SIZE -> compareBy { if (it.isDirectory) it.childMediaCount.toLong() else it.sizeBytes }
        }
        val directed = if (ascending) comparator else comparator.reversed()

        return items.sortedWith(
            compareByDescending<FsItem> { it.isDirectory }.then(directed)
        )
    }

    /** Returns playable video/audio MediaEntry objects inside [dirPath]. */
    fun playableEntriesInDir(dirPath: String): List<MediaEntry> {
        val dir = File(dirPath)
        val raw = runCatching { dir.listFiles() }.getOrNull() ?: return emptyList()
        return raw
            .filter { it.isFile && isMediaFile(it.name) }
            .sortedBy { it.name.lowercase(Locale.US) }
            .map { f ->
                MediaEntry(
                    uri = f.toURI().toString(),
                    title = f.name,
                    sizeBytes = f.length(),
                    folderName = dir.name,
                    isAudio = isAudioExt(f.name),
                )
            }
    }

    fun createFolder(parentPath: String, name: String): Result<File> = runCatching {
        val clean = name.trim().replace(Regex("[/\\\\:*?\"<>|]"), "_")
        require(clean.isNotEmpty()) { "Folder name cannot be empty" }
        val target = File(parentPath, clean)
        if (target.exists()) error("Already exists")
        if (!target.mkdirs()) error("Could not create folder (grant All Files Access if blocked)")
        target
    }

    fun renameItem(context: Context, path: String, newName: String): Result<File> = runCatching {
        val src = File(path)
        require(src.exists()) { "Item not found" }
        val clean = newName.trim().replace(Regex("[/\\\\:*?\"<>|]"), "_")
        require(clean.isNotEmpty()) { "Name cannot be empty" }
        val dest = File(src.parentFile, clean)
        if (dest.exists()) error("Name already in use")
        if (!src.renameTo(dest)) error("Rename failed (grant All Files Access)")
        scanPaths(context, arrayOf(src.absolutePath, dest.absolutePath))
        dest
    }

    fun copyOrMoveItem(context: Context, srcPath: String, destDirPath: String, isMove: Boolean): Result<File> =
        runCatching {
            val src = File(srcPath)
            val destDir = File(destDirPath)
            require(src.exists()) { "Source missing" }
            require(destDir.isDirectory) { "Destination folder invalid" }
            if (src.isDirectory && destDir.canonicalPath.startsWith(src.canonicalPath)) {
                error("Cannot copy/move a folder inside itself")
            }
            val dest = uniqueDestination(destDir, src.name)
            if (isMove) {
                val moved = src.renameTo(dest)
                if (!moved) {
                    copyRecursively(src, dest)
                    src.deleteRecursively()
                }
                scanPaths(context, arrayOf(src.absolutePath, dest.absolutePath))
            } else {
                copyRecursively(src, dest)
                scanPaths(context, arrayOf(dest.absolutePath))
            }
            dest
        }

    fun deleteItemRecursively(context: Context, path: String): Boolean {
        val f = File(path)
        if (!f.exists()) return true
        val ok = if (f.isDirectory) f.deleteRecursively() else f.delete()
        if (ok) scanPaths(context, arrayOf(path))
        return ok
    }

    private fun copyRecursively(src: File, dest: File) {
        if (src.isDirectory) {
            if (!dest.exists() && !dest.mkdirs()) error("Could not create ${dest.name}")
            src.listFiles()?.forEach { child ->
                copyRecursively(child, File(dest, child.name))
            }
        } else {
            src.inputStream().use { input ->
                dest.outputStream().use { output -> input.copyTo(output, bufferSize = 64 * 1024) }
            }
        }
    }

    private fun uniqueDestination(dir: File, name: String): File {
        var candidate = File(dir, name)
        if (!candidate.exists()) return candidate
        val dot = name.lastIndexOf('.')
        val stem = if (dot > 0) name.substring(0, dot) else name
        val ext = if (dot > 0) name.substring(dot) else ""
        var i = 1
        while (candidate.exists()) {
            candidate = File(dir, "$stem ($i)$ext")
            i++
        }
        return candidate
    }

    fun scanPaths(context: Context, paths: Array<String>) {
        runCatching { MediaScannerConnection.scanFile(context, paths, null, null) }
    }
}
