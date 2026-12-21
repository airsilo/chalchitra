package space.airsilo.chalchitra.model

enum class AppThemeMode(val label: String) {
    AUTO("Auto (System)"),
    DARK("Dark"),
    LIGHT("Light"),
}

enum class AppTab(val label: String) {
    VIDEO("Video"),
    AUDIO("Audio"),
    BROWSE("Browse"),
    PLAYLISTS("Playlists"),
    MORE("More"),
}

enum class VideoSubTab(val label: String) {
    VIDEOS("VIDEOS"),
    FOLDERS("FOLDERS"),
}

enum class VideoSortBy(val label: String) {
    RECENT("Recent"),
    NAME("Name"),
    DURATION("Length"),
    SIZE("Size"),
}

enum class AudioSortBy(val label: String) {
    NAME("Name"),
    ARTIST("Artist"),
    RECENT("Recent"),
    DURATION("Length"),
}

enum class VideoFilter(val label: String) {
    ALL("All"),
    FAVORITES("Favorites"),
    HI_RES("HD+ / 4K"),
}

enum class AudioPreset(val label: String, val filter: String) {
    NORMAL("Flat", ""),
    VOCAL("Vocal Boost", "lavfi=[highpass=f=120,equalizer=f=1800:width_type=o:width=1.5:g=5]"),
    BASS("Bass Lift", "lavfi=[equalizer=f=85:width_type=o:width=1.3:g=6]"),
}

enum class PlayerEngineMode(val label: String, val hint: String) {
    AUTO_EXO(
        label = "Auto (Plug & Play)",
        hint = "ExoPlayer HW + FFmpeg Dolby/DTS audio · silently falls back to libmpv"
    ),
    LIBMPV(
        label = "libmpv (Pro)",
        hint = "Force libmpv for full ASS anime subs, Flip, Zoom, Audio Sync & Snapshot"
    ),
}

enum class PerformanceProfile(val label: String, val hint: String) {
    LOW_END_FAST(
        label = "Low-End Fast",
        hint = "Zero-copy HW · bilinear · 32 MB cache · best battery"
    ),
    BALANCED(
        label = "Balanced",
        hint = "Zero-copy HW · fast scale · 64 MB cache · smooth 4K60"
    ),
    HIGH_QUALITY(
        label = "High Quality",
        hint = "Zero-copy HW · spline36 · 96 MB cache"
    ),
}

enum class AspectPreset(val label: String, val mpvRatio: String, val keepAspect: Boolean) {
    AUTO("Auto", "no", true),
    R_16_9("16:9", "16:9", true),
    R_4_3("4:3", "4:3", true),
    R_21_9("21:9", "21:9", true),
    R_16_10("16:10", "16:10", true),
    R_1_1("1:1", "1:1", true),
    FILL("Fill", "no", false),
}

enum class OrientationMode(val label: String) {
    AUTO_RATIO("Auto Ratio"),
    FREE_SENSOR("Auto Rotate"),
    LANDSCAPE("Landscape"),
    PORTRAIT("Portrait"),
}

enum class RepeatMode(val label: String) {
    OFF("Off"),
    ALL("All"),
    ONE("One"),
}

data class MediaEntry(
    val uri: String,
    val title: String,
    val durationSec: Long = 0L,
    val lastPosSec: Long = 0L,
    val addedAtMs: Long = System.currentTimeMillis(),
    val width: Int = 0,
    val height: Int = 0,
    val sizeBytes: Long = 0L,
    val folderName: String = "",
    val artist: String = "",
    val isAudio: Boolean = false,
    val fileExt: String = "",
    val deletedAtMs: Long = 0L,
)

data class MusicUiState(
    val current: MediaEntry? = null,
    val queue: List<MediaEntry> = emptyList(),
    val queueIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isShuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val positionSec: Long = 0L,
    val durationSec: Long = 0L,
    val sleepRemainingSec: Int = 0,
    val eqAvailable: Boolean = false,
    val eqEnabled: Boolean = false,
    val eqPresetIdx: Int = 0,
    val eqBandFreqs: List<String> = listOf("60Hz", "230Hz", "910Hz", "3.6k", "14k"),
    val eqBandLevels: List<Int> = listOf(0, 0, 0, 0, 0),
    val eqMinLevel: Int = -1500,
    val eqMaxLevel: Int = 1500,
    val bassBoost: Int = 0,
)

data class StorageSummary(
    val freeBytes: Long = 0L,
    val totalBytes: Long = 0L,
)

enum class FsSortBy(val label: String) {
    NAME("Name"),
    DATE("Date"),
    SIZE("Size"),
}

enum class ClipboardAction { COPY, MOVE }

data class FsClipboard(
    val path: String,
    val name: String,
    val action: ClipboardAction,
)

data class StorageRoot(
    val label: String,
    val path: String,
    val isPrimary: Boolean,
    val folderCount: Int = 0,
)

data class FsItem(
    val path: String,
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long = 0L,
    val lastModifiedMs: Long = 0L,
    val childDirCount: Int = 0,
    val childMediaCount: Int = 0,
    val isVideo: Boolean = false,
    val isAudio: Boolean = false,
    val isSubtitle: Boolean = false,
)

data class VideoFolder(
    val name: String,
    val items: List<MediaEntry>,
)

data class Playlist(
    val id: String,
    val name: String,
    val items: List<MediaEntry> = emptyList(),
    val updatedAtMs: Long = System.currentTimeMillis(),
)

data class TrackInfo(
    val id: Int,
    val type: String, // "audio" or "sub"
    val label: String,
    val lang: String,
    val codec: String,
    val selected: Boolean,
)

data class ChapterInfo(
    val index: Int,
    val title: String,
    val timeSec: Double,
)

data class MediaStats(
    val container: String = "-",
    val videoCodec: String = "-",
    val resolution: String = "-",
    val fps: String = "-",
    val hwdec: String = "-",
    val renderer: String = "-",
    val audioCodec: String = "-",
    val audioChannels: String = "-",
    val sampleRate: String = "-",
    val fileSize: String = "-",
)

data class SubtitleStyle(
    val fontSizeSp: Int = 18,
    val colorHex: Long = 0xFFFFFFFFL,
    val bgBox: Boolean = true,
    val bottomMarginPct: Int = 10, // 4..30% from bottom
)

data class PlayerUiState(
    val title: String = "",
    val uri: String = "",
    val isPaused: Boolean = true,
    val isEnded: Boolean = false,
    val positionSec: Long = 0L,
    val durationSec: Long = 0L,
    val volumePct: Int = 100,
    val speed: Double = 1.0,
    val subtitleCues: List<String> = emptyList(),
    val subtitleStyle: SubtitleStyle = SubtitleStyle(),
    val audioDelaySec: Double = 0.0,
    val aspectPreset: AspectPreset = AspectPreset.AUTO,
    val flipH: Boolean = false,
    val flipV: Boolean = false,
    val rotationDeg: Int = 0,
    val zoom: Double = 0.0,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val isLocked: Boolean = false,
    val isBuffering: Boolean = false,
    val abLoopASec: Long? = null,
    val abLoopBSec: Long? = null,
    val audioPreset: AudioPreset = AudioPreset.NORMAL,
    val osdMessage: String = "",
    val osdTick: Long = 0L,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val videoFps: Double = 0.0,
    val directHwEnabled: Boolean = true,
    val directHwActive: Boolean = false,
    val audioTracks: List<TrackInfo> = emptyList(),
    val subTracks: List<TrackInfo> = emptyList(),
    val chapters: List<ChapterInfo> = emptyList(),
    val stats: MediaStats = MediaStats(),
)
