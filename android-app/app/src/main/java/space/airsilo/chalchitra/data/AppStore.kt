package space.airsilo.chalchitra.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import space.airsilo.chalchitra.model.AppThemeMode
import space.airsilo.chalchitra.model.MediaEntry
import space.airsilo.chalchitra.model.OrientationMode
import space.airsilo.chalchitra.model.PerformanceProfile
import space.airsilo.chalchitra.model.PlayerEngineMode
import space.airsilo.chalchitra.model.Playlist
import space.airsilo.chalchitra.model.SubtitleStyle
import space.airsilo.chalchitra.util.MediaUtils
import java.io.File
import java.util.UUID

/**
 * Lightweight zero-dependency persistence (SharedPreferences + atomic JSON file).
 * Avoids Room/SQLite/Hilt memory overhead on low-end Android 12 devices.
 */
class AppStore(context: Context) {
    private val appCtx = context.applicationContext
    private val prefs = appCtx.getSharedPreferences("chalchitra_prefs", Context.MODE_PRIVATE)
    private val dataFile = File(appCtx.filesDir, "library.json")

    fun getPerformanceProfile(): PerformanceProfile {
        val saved = prefs.getString(KEY_PROFILE, null)
        if (saved != null) {
            runCatching { return PerformanceProfile.valueOf(saved) }
        }
        val auto = if (MediaUtils.isLowEndDevice(appCtx)) {
            PerformanceProfile.LOW_END_FAST
        } else {
            PerformanceProfile.BALANCED
        }
        prefs.edit().putString(KEY_PROFILE, auto.name).apply()
        return auto
    }

    fun setPerformanceProfile(profile: PerformanceProfile) {
        prefs.edit().putString(KEY_PROFILE, profile.name).apply()
    }

    fun getOrientationMode(): OrientationMode {
        val saved = prefs.getString(KEY_ORIENTATION, null)
        if (saved != null) {
            runCatching { return OrientationMode.valueOf(saved) }
        }
        return OrientationMode.AUTO_RATIO
    }

    fun getThemeMode(): AppThemeMode {
        val saved = prefs.getString(KEY_THEME_MODE, null)
        if (saved != null) {
            runCatching { return AppThemeMode.valueOf(saved) }
        }
        return AppThemeMode.AUTO
    }

    fun setThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun setOrientationMode(mode: OrientationMode) {
        prefs.edit().putString(KEY_ORIENTATION, mode.name).apply()
    }

    fun getVideoViewIsList(): Boolean = prefs.getBoolean(KEY_VIDEO_LIST, false)

    fun setVideoViewIsList(isList: Boolean) {
        prefs.edit().putBoolean(KEY_VIDEO_LIST, isList).apply()
    }

    fun getDirectHwEnabled(): Boolean = prefs.getBoolean(KEY_GPU_NEXT, false)

    fun setDirectHwEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_GPU_NEXT, enabled).apply()
    }

    fun getEngineMode(): PlayerEngineMode {
        val saved = prefs.getString(KEY_ENGINE_MODE, null)
        if (saved != null) {
            runCatching { return PlayerEngineMode.valueOf(saved) }
        }
        return PlayerEngineMode.AUTO_EXO
    }

    fun setEngineMode(mode: PlayerEngineMode) {
        prefs.edit().putString(KEY_ENGINE_MODE, mode.name).apply()
    }

    fun getSubtitleStyle(): SubtitleStyle = SubtitleStyle(
        fontSizeSp = prefs.getInt("sub_size_sp", 18).coerceIn(12, 34),
        colorHex = prefs.getLong("sub_color_hex", 0xFFFFFFFFL),
        bgBox = prefs.getBoolean("sub_bg_box", true),
        bottomMarginPct = prefs.getInt("sub_margin_pct", 10).coerceIn(4, 30),
    )

    fun saveSubtitleStyle(style: SubtitleStyle) {
        prefs.edit()
            .putInt("sub_size_sp", style.fontSizeSp.coerceIn(12, 34))
            .putLong("sub_color_hex", style.colorHex)
            .putBoolean("sub_bg_box", style.bgBox)
            .putInt("sub_margin_pct", style.bottomMarginPct.coerceIn(4, 30))
            .apply()
    }

    fun saveSubChoice(uri: String, trackId: Int?) {
        val key = "sub_choice_${uri.hashCode()}"
        if (trackId == null) prefs.edit().putInt(key, -1).apply()
        else prefs.edit().putInt(key, trackId).apply()
    }

    /** Returns null if never chosen, -1 if explicitly disabled, else track id. */
    fun getSubChoice(uri: String): Int? {
        val key = "sub_choice_${uri.hashCode()}"
        return if (prefs.contains(key)) prefs.getInt(key, -1) else null
    }

    @Synchronized
    fun recordPlayCount(uri: String) {
        if (uri.isBlank()) return
        val root = readRoot()
        val obj = root.optJSONObject("playCounts") ?: JSONObject()
        obj.put(uri, obj.optInt(uri, 0) + 1)
        root.put("playCounts", obj)
        writeRoot(root)
    }

    @Synchronized
    fun loadPlayCounts(): Map<String, Int> {
        val root = readRoot()
        val obj = root.optJSONObject("playCounts") ?: return emptyMap()
        val map = LinkedHashMap<String, Int>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = obj.optInt(k, 0)
            if (v > 0) map[k] = v
        }
        return map
    }

    @Synchronized
    fun loadFavorites(): Set<String> {
        val root = readRoot()
        val arr = root.optJSONArray("favorites") ?: return emptySet()
        return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }.toSet()
    }

    @Synchronized
    fun toggleFavorite(uri: String): Set<String> {
        val root = readRoot()
        val favs = loadFavorites().toMutableSet()
        if (!favs.add(uri)) favs.remove(uri)
        val arr = JSONArray()
        favs.forEach { arr.put(it) }
        root.put("favorites", arr)
        writeRoot(root)
        return favs
    }

    @Synchronized
    fun loadStreamUrls(): List<String> {
        val root = readRoot()
        val arr = root.optJSONArray("streams") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
    }

    @Synchronized
    fun addStreamUrl(url: String) {
        val trimmed = url.trim()
        if (trimmed.isBlank()) return
        val root = readRoot()
        val list = loadStreamUrls().toMutableList()
        list.removeAll { it == trimmed }
        list.add(0, trimmed)
        val arr = JSONArray()
        list.take(10).forEach { arr.put(it) }
        root.put("streams", arr)
        writeRoot(root)
    }

    fun getResumePos(uri: String): Long = prefs.getLong("resume_${uri.hashCode()}", 0L)

    fun saveResumePos(uri: String, posSec: Long, durationSec: Long) {
        val key = "resume_${uri.hashCode()}"
        val valid = durationSec >= 60 && posSec >= 10 && posSec < (durationSec - 10)
        if (valid) {
            prefs.edit().putLong(key, posSec).apply()
        } else if (durationSec > 0 && posSec >= (durationSec - 10)) {
            prefs.edit().remove(key).apply()
        }
    }

    @Synchronized
    fun loadRecycleBin(): List<MediaEntry> {
        val root = readRoot()
        return parseEntries(root.optJSONArray("recycleBin"))
    }

    @Synchronized
    fun moveToRecycleBin(entry: MediaEntry) {
        val root = readRoot()
        val bin = parseEntries(root.optJSONArray("recycleBin")).toMutableList()
        bin.removeAll { it.uri == entry.uri }
        bin.add(0, entry.copy(deletedAtMs = System.currentTimeMillis()))
        root.put("recycleBin", encodeEntries(bin))

        // Remove from recent list so deleted media stays hidden
        val recent = parseEntries(root.optJSONArray("recent")).filterNot { it.uri == entry.uri }
        root.put("recent", encodeEntries(recent))
        writeRoot(root)
    }

    @Synchronized
    fun restoreFromRecycleBin(uri: String) {
        val root = readRoot()
        val bin = parseEntries(root.optJSONArray("recycleBin")).filterNot { it.uri == uri }
        root.put("recycleBin", encodeEntries(bin))
        writeRoot(root)
    }

    @Synchronized
    fun removeFromRecycleBin(uris: Set<String>) {
        val root = readRoot()
        val bin = parseEntries(root.optJSONArray("recycleBin")).filterNot { it.uri in uris }
        root.put("recycleBin", encodeEntries(bin))
        writeRoot(root)
    }

    @Synchronized
    fun loadRecent(): List<MediaEntry> {
        val root = readRoot()
        return parseEntries(root.optJSONArray("recent"))
    }

    @Synchronized
    fun recordRecent(entry: MediaEntry) {
        val root = readRoot()
        val current = parseEntries(root.optJSONArray("recent")).toMutableList()
        current.removeAll { it.uri == entry.uri }
        current.add(0, entry.copy(addedAtMs = System.currentTimeMillis()))
        val trimmed = current.take(MAX_RECENT)
        root.put("recent", encodeEntries(trimmed))
        writeRoot(root)
    }

    @Synchronized
    fun removeRecent(uri: String) {
        val root = readRoot()
        val filtered = parseEntries(root.optJSONArray("recent")).filterNot { it.uri == uri }
        root.put("recent", encodeEntries(filtered))
        writeRoot(root)
        prefs.edit().remove("resume_${uri.hashCode()}").apply()
    }

    @Synchronized
    fun loadPlaylists(): List<Playlist> {
        val root = readRoot()
        val arr = root.optJSONArray("playlists") ?: return emptyList()
        val out = ArrayList<Playlist>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id")
            if (id.isBlank()) continue
            out.add(
                Playlist(
                    id = id,
                    name = obj.optString("name", "Playlist"),
                    items = parseEntries(obj.optJSONArray("items")),
                    updatedAtMs = obj.optLong("updatedAtMs", 0L),
                )
            )
        }
        return out
    }

    @Synchronized
    fun createPlaylist(name: String): Playlist {
        val root = readRoot()
        val playlists = loadPlaylists().toMutableList()
        val created = Playlist(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifBlank { "Untitled Playlist" },
        )
        playlists.add(0, created)
        root.put("playlists", encodePlaylists(playlists))
        writeRoot(root)
        return created
    }

    @Synchronized
    fun deletePlaylist(playlistId: String) {
        val root = readRoot()
        val filtered = loadPlaylists().filterNot { it.id == playlistId }
        root.put("playlists", encodePlaylists(filtered))
        writeRoot(root)
    }

    @Synchronized
    fun addToPlaylist(playlistId: String, entry: MediaEntry) {
        val root = readRoot()
        val updated = loadPlaylists().map { pl ->
            if (pl.id == playlistId) {
                val items = pl.items.toMutableList()
                items.removeAll { it.uri == entry.uri }
                items.add(entry)
                pl.copy(items = items, updatedAtMs = System.currentTimeMillis())
            } else pl
        }
        root.put("playlists", encodePlaylists(updated))
        writeRoot(root)
    }

    @Synchronized
    fun removeFromPlaylist(playlistId: String, uri: String) {
        val root = readRoot()
        val updated = loadPlaylists().map { pl ->
            if (pl.id == playlistId) {
                pl.copy(
                    items = pl.items.filterNot { it.uri == uri },
                    updatedAtMs = System.currentTimeMillis(),
                )
            } else pl
        }
        root.put("playlists", encodePlaylists(updated))
        writeRoot(root)
    }

    private fun readRoot(): JSONObject {
        if (!dataFile.exists()) return JSONObject()
        return runCatching { JSONObject(dataFile.readText(Charsets.UTF_8)) }
            .getOrElse { JSONObject() }
    }

    private fun writeRoot(root: JSONObject) {
        runCatching {
            val tmp = File(dataFile.parentFile, "library.json.tmp")
            tmp.writeText(root.toString(), Charsets.UTF_8)
            tmp.renameTo(dataFile)
        }
    }

    private fun parseEntries(arr: JSONArray?): List<MediaEntry> {
        if (arr == null) return emptyList()
        val out = ArrayList<MediaEntry>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val uri = o.optString("uri")
            if (uri.isBlank()) continue
            out.add(
                MediaEntry(
                    uri = uri,
                    title = o.optString("title", "Media"),
                    durationSec = o.optLong("durationSec", 0L),
                    lastPosSec = o.optLong("lastPosSec", 0L),
                    addedAtMs = o.optLong("addedAtMs", 0L),
                    width = o.optInt("width", 0),
                    height = o.optInt("height", 0),
                    sizeBytes = o.optLong("sizeBytes", 0L),
                    folderName = o.optString("folderName", ""),
                    artist = o.optString("artist", ""),
                    isAudio = o.optBoolean("isAudio", false),
                    deletedAtMs = o.optLong("deletedAtMs", 0L),
                )
            )
        }
        return out
    }

    private fun encodeEntries(entries: List<MediaEntry>): JSONArray =
        JSONArray().apply {
            entries.forEach { e ->
                put(
                    JSONObject().apply {
                        put("uri", e.uri)
                        put("title", e.title)
                        put("durationSec", e.durationSec)
                        put("lastPosSec", e.lastPosSec)
                        put("addedAtMs", e.addedAtMs)
                        put("width", e.width)
                        put("height", e.height)
                        put("sizeBytes", e.sizeBytes)
                        put("folderName", e.folderName)
                        put("artist", e.artist)
                        put("isAudio", e.isAudio)
                        put("deletedAtMs", e.deletedAtMs)
                    }
                )
            }
        }

    private fun encodePlaylists(playlists: List<Playlist>): JSONArray =
        JSONArray().apply {
            playlists.forEach { pl ->
                put(
                    JSONObject().apply {
                        put("id", pl.id)
                        put("name", pl.name)
                        put("updatedAtMs", pl.updatedAtMs)
                        put("items", encodeEntries(pl.items))
                    }
                )
            }
        }

    private companion object {
        const val KEY_PROFILE = "perf_profile"
        const val KEY_ORIENTATION = "orientation_mode"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_VIDEO_LIST = "video_view_list"
        const val KEY_GPU_NEXT = "gpu_next_enabled"
        const val KEY_ENGINE_MODE = "player_engine_mode"
        const val MAX_RECENT = 20
    }
}
