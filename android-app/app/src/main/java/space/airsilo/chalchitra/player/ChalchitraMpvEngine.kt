package space.airsilo.chalchitra.player

import android.content.Context
import android.net.Uri
import android.view.Surface
import android.view.SurfaceHolder
import dev.jdtech.mpv.MPVLib
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import space.airsilo.chalchitra.model.AspectPreset
import space.airsilo.chalchitra.model.AudioPreset
import space.airsilo.chalchitra.model.ChapterInfo
import space.airsilo.chalchitra.model.MediaStats
import space.airsilo.chalchitra.model.PerformanceProfile
import space.airsilo.chalchitra.model.PlayerUiState
import space.airsilo.chalchitra.model.RepeatMode
import space.airsilo.chalchitra.model.SubtitleStyle
import space.airsilo.chalchitra.model.TrackInfo
import space.airsilo.chalchitra.util.MediaUtils
import java.io.File

/**
 * Low-end Android 12+ tuned libmpv engine wrapper around dev.jdtech.mpv.MPVLib (1.0.0 instance API).
 *
 * Key optimizations:
 * - Pure SurfaceView attachment (avoids TextureView GPU copy).
 * - OpenGL ES gpu-api (safer than Vulkan on budget Mali/Adreno SoCs).
 * - Keyframe-fast scrubbing (`hr-seek=no`) & tight demuxer RAM budgets.
 * - Integer-second `time-pos` observation to minimize Compose recompositions.
 */
class ChalchitraMpvEngine(
    context: Context,
    private val profile: PerformanceProfile,
    initialDirectHw: Boolean = true,
) : MPVLib.EventObserver, ChalchitraPlayerController {

    private val appCtx = context.applicationContext
    private val _state = MutableStateFlow(PlayerUiState(directHwEnabled = initialDirectHw))
    override val state: StateFlow<PlayerUiState> = _state.asStateFlow()
    override val isExoBackend: Boolean = false

    @Volatile
    private var mpv: MPVLib? = null
    @Volatile
    private var surfaceAttached = false
    @Volatile
    private var attachedSurface: Surface? = null
    @Volatile
    private var directHwEnabled: Boolean = initialDirectHw
    @Volatile
    private var sessionForcedGpu: Boolean = false
    private var pendingUri: Pair<String, Long>? = null
    private var currentTitle: String = ""
    private var currentUri: String = ""
    private var osdSeq: Long = 0L

    override var onFileEnded: (() -> Unit)? = null
    var onSubChoiceChanged: ((uri: String, trackId: Int?) -> Unit)? = null

    fun initEngine() {
        if (mpv != null) return
        val instance = MPVLib.create(appCtx) ?: run {
            postOsd("Failed to initialize libmpv")
            return
        }
        applyCoreOptions(instance, profile)
        instance.init()
        instance.addObserver(this)
        observeProperties(instance)
        mpv = instance
    }

    private fun applyCoreOptions(m: MPVLib, perf: PerformanceProfile) {
        val configDir = File(appCtx.filesDir, "mpv").apply { mkdirs() }.absolutePath
        val shaderCacheDir = File(appCtx.cacheDir, "mpv_shaders").apply { mkdirs() }.absolutePath
        m.setOptionString("config", "yes")
        m.setOptionString("config-dir", configDir)
        // Never set force-window=yes before attachSurface() — Surface doesn't exist yet on init().
        m.setOptionString("vo", if (directHwEnabled) "gpu-next" else "gpu")
        m.setOptionString("gpu-context", "android")
        m.setOptionString("gpu-api", "opengl")
        m.setOptionString("opengl-es", "yes")
        m.setOptionString("opengl-pbo", "no")
        m.setOptionString("swapchain-depth", "3")
        m.setOptionString("gpu-shader-cache-dir", shaderCacheDir)
        m.setOptionString("ao", "audiotrack,opensles")
        m.setOptionString("audio-buffer", "0.2")
        m.setOptionString("keep-open", "yes")
        m.setOptionString("idle", "yes")
        m.setOptionString("ytdl", "no")
        m.setOptionString("sub-auto", "fuzzy")
        m.setOptionString("audio-file-auto", "no")
        m.setOptionString("volume-max", "150")
        m.setOptionString("save-position-on-quit", "no")
        m.setOptionString("msg-level", "all=warn")
        m.setOptionString("vd-lavc-threads", "0")
        m.setOptionString("vd-lavc-dr", "yes")
        m.setOptionString("video-sync", "audio")
        m.setOptionString("framedrop", "vo")
        m.setOptionString("interpolation", "no")
        m.setOptionString("cache", "yes")
        m.setOptionString("demuxer-readahead-secs", "20")
        // Zero-copy Android MediaCodec with extra frames to avoid 4K60 pipeline stalls.
        m.setOptionString("hwdec", "mediacodec,mediacodec-copy,auto-safe")
        m.setOptionString("hwdec-codecs", "all")
        m.setOptionString("hwdec-extra-frames", "8")

        when (perf) {
            PerformanceProfile.LOW_END_FAST -> {
                m.setOptionString("gpu-dumb-mode", "yes")
                m.setOptionString("scale", "bilinear")
                m.setOptionString("cscale", "bilinear")
                m.setOptionString("dscale", "bilinear")
                m.setOptionString("correct-downscaling", "no")
                m.setOptionString("linear-downscaling", "no")
                m.setOptionString("sigmoid-upscaling", "no")
                m.setOptionString("deband", "no")
                m.setOptionString("dither", "no")
                m.setOptionString("vd-lavc-fast", "yes")
                m.setOptionString("hr-seek", "no")
                m.setOptionString("demuxer-max-bytes", "32MiB")
                m.setOptionString("demuxer-max-back-bytes", "12MiB")
                m.setOptionString("demuxer-donate-buffer", "yes")
                m.setOptionString("sub-ass-force-margins", "no")
            }
            PerformanceProfile.BALANCED -> {
                m.setOptionString("gpu-dumb-mode", "yes")
                m.setOptionString("scale", "bilinear")
                m.setOptionString("cscale", "bilinear")
                m.setOptionString("dscale", "bilinear")
                m.setOptionString("correct-downscaling", "no")
                m.setOptionString("linear-downscaling", "no")
                m.setOptionString("sigmoid-upscaling", "no")
                m.setOptionString("deband", "no")
                m.setOptionString("dither", "no")
                m.setOptionString("hr-seek", "default")
                m.setOptionString("demuxer-max-bytes", "64MiB")
                m.setOptionString("demuxer-max-back-bytes", "24MiB")
                m.setOptionString("demuxer-donate-buffer", "yes")
            }
            PerformanceProfile.HIGH_QUALITY -> {
                m.setOptionString("scale", "spline36")
                m.setOptionString("cscale", "bilinear")
                m.setOptionString("dscale", "mitchell")
                m.setOptionString("correct-downscaling", "no")
                m.setOptionString("deband", "no")
                m.setOptionString("hr-seek", "yes")
                m.setOptionString("demuxer-max-bytes", "96MiB")
                m.setOptionString("demuxer-max-back-bytes", "32MiB")
            }
        }
    }

    private fun observeProperties(m: MPVLib) {
        m.observeProperty("pause", MPVLib.MpvFormat.MPV_FORMAT_FLAG)
        m.observeProperty("eof-reached", MPVLib.MpvFormat.MPV_FORMAT_FLAG)
        m.observeProperty("paused-for-cache", MPVLib.MpvFormat.MPV_FORMAT_FLAG)
        m.observeProperty("time-pos", MPVLib.MpvFormat.MPV_FORMAT_INT64)
        m.observeProperty("duration", MPVLib.MpvFormat.MPV_FORMAT_INT64)
        m.observeProperty("volume", MPVLib.MpvFormat.MPV_FORMAT_INT64)
        m.observeProperty("speed", MPVLib.MpvFormat.MPV_FORMAT_DOUBLE)
        m.observeProperty("audio-delay", MPVLib.MpvFormat.MPV_FORMAT_DOUBLE)
        m.observeProperty("video-params/w", MPVLib.MpvFormat.MPV_FORMAT_INT64)
        m.observeProperty("video-params/h", MPVLib.MpvFormat.MPV_FORMAT_INT64)
        m.observeProperty("current-vo", MPVLib.MpvFormat.MPV_FORMAT_STRING)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        if (mpv == null) initEngine()
        val m = mpv ?: return
        attachedSurface = holder.surface
        m.attachSurface(holder.surface)
        m.setPropertyString("force-window", "yes")
        surfaceAttached = true
        val fps = _state.value.videoFps
        if (fps > 1.0) applySurfaceFrameRate(fps)
        pendingUri?.let { (uri, resumeSec) ->
            pendingUri = null
            loadUriInternal(uri, currentTitle, resumeSec)
        }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        val m = mpv ?: return
        attachedSurface = holder.surface
        if (width > 0 && height > 0) {
            m.setPropertyString("android-surface-size", "${width}x${height}")
        }
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        val m = mpv ?: return
        surfaceAttached = false
        attachedSurface = null
        m.setPropertyString("vo", "null")
        m.detachSurface()
    }

    private fun applySurfaceFrameRate(fps: Double) {
        val surf = attachedSurface ?: return
        if (fps > 1.0 && fps <= 240.0 && surf.isValid) {
            runCatching {
                surf.setFrameRate(
                    fps.toFloat(),
                    Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE,
                    Surface.CHANGE_FRAME_RATE_ONLY_IF_SEAMLESS
                )
            }
        }
    }

    private fun desiredVo(): String =
        if (directHwEnabled && !sessionForcedGpu) "gpu-next" else "gpu"

    fun setDirectHwEnabled(enabled: Boolean) {
        directHwEnabled = enabled
        sessionForcedGpu = false
        _state.update { it.copy(directHwEnabled = enabled) }
        val m = mpv ?: return
        if (surfaceAttached) {
            m.setPropertyString("vo", desiredVo())
        }
        postOsd(if (enabled) "Renderer: GPU Next" else "Renderer: Fast GPU")
    }

    private fun ensureGpuForFx(reason: String): Boolean {
        // Both gpu and gpu-next support Flip, Rotate, Zoom, Subtitles & Snapshots natively!
        return false
    }

    override fun playMedia(uri: String, title: String, resumeSec: Long) {
        currentUri = uri
        currentTitle = title
        sessionForcedGpu = false
        _state.update {
            it.copy(
                uri = uri,
                title = title,
                positionSec = resumeSec,
                isEnded = false,
                audioDelaySec = 0.0,
                zoom = 0.0,
                flipH = false,
                flipV = false,
                rotationDeg = 0,
                aspectPreset = AspectPreset.AUTO,
                abLoopASec = null,
                abLoopBSec = null,
                videoFps = 0.0,
                directHwEnabled = directHwEnabled,
            )
        }
        if (mpv == null) initEngine()
        if (!surfaceAttached) {
            pendingUri = uri to resumeSec
            return
        }
        loadUriInternal(uri, title, resumeSec)
    }

    private fun loadUriInternal(rawUri: String, title: String, resumeSec: Long) {
        val m = mpv ?: return
        m.setPropertyString("vo", desiredVo())
        val target = resolvePlayableTarget(rawUri) ?: run {
            postOsd("Cannot open file")
            return
        }
        m.setPropertyDouble("audio-delay", 0.0)
        m.setPropertyDouble("video-zoom", 0.0)
        m.setPropertyString("vf", "")
        m.setPropertyString("video-rotate", "0")
        m.setPropertyString("video-aspect-override", "no")
        m.setPropertyBoolean("keepaspect", true)
        m.setPropertyString("ab-loop-a", "no")
        m.setPropertyString("ab-loop-b", "no")
        m.setPropertyString("af", _state.value.audioPreset.filter)
        m.setPropertyString("start", if (resumeSec >= 10L) resumeSec.toString() else "none")
        m.command(arrayOf("loadfile", target, "replace"))
        m.setPropertyBoolean("pause", false)
        if (resumeSec >= 10L) {
            postOsd("Resumed at ${MediaUtils.formatDuration(resumeSec)}")
        } else {
            postOsd(title)
        }
    }

    /** Converts Android content:// URIs into fdclose:// descriptors so libmpv reads directly. */
    private fun resolvePlayableTarget(rawUri: String): String? {
        val parsed = Uri.parse(rawUri)
        if (parsed.scheme == "content") {
            return runCatching {
                val pfd = appCtx.contentResolver.openFileDescriptor(parsed, "r") ?: return null
                "fdclose://${pfd.detachFd()}"
            }.getOrNull()
        }
        return rawUri
    }

    override fun togglePause() {
        val m = mpv ?: return
        val paused = m.getPropertyBoolean("pause") ?: false
        m.setPropertyBoolean("pause", !paused)
        postOsd(if (!paused) "Paused" else "Playing")
    }

    override fun setPaused(paused: Boolean) {
        mpv?.setPropertyBoolean("pause", paused)
    }

    override fun seekRelative(deltaSec: Int) {
        val m = mpv ?: return
        m.command(arrayOf("seek", deltaSec.toString(), "relative", "keyframes"))
        val label = if (deltaSec >= 0) "+${deltaSec}s" else "${deltaSec}s"
        postOsd("Seek $label")
    }

    override fun seekAbsolute(targetSec: Long) {
        val m = mpv ?: return
        val safe = targetSec.coerceAtLeast(0L)
        m.command(arrayOf("seek", safe.toString(), "absolute", "keyframes"))
        _state.update { it.copy(positionSec = safe) }
    }

    override fun setVolume(percent: Int) {
        val clamped = percent.coerceIn(0, 150)
        mpv?.setPropertyInt("volume", clamped)
        _state.update { it.copy(volumePct = clamped) }
        postOsd("Volume $clamped%")
    }

    override fun setSpeed(speed: Double) {
        val clamped = MediaUtils.clampStep(speed, 0.25, 3.0)
        mpv?.setPropertyDouble("speed", clamped)
        _state.update { it.copy(speed = clamped) }
        postOsd("Speed %.2f×".format(clamped))
    }

    override fun adjustAudioDelay(deltaSec: Double) {
        val next = MediaUtils.roundTwoDecimals(
            MediaUtils.clampStep(_state.value.audioDelaySec + deltaSec, -5.0, 5.0)
        )
        setAudioDelay(next)
    }

    override fun setAudioDelay(delaySec: Double) {
        val clamped = MediaUtils.roundTwoDecimals(MediaUtils.clampStep(delaySec, -5.0, 5.0))
        mpv?.setPropertyDouble("audio-delay", clamped)
        _state.update { it.copy(audioDelaySec = clamped) }
        val sign = if (clamped >= 0) "+" else ""
        postOsd("Audio Sync ${sign}%.2fs".format(clamped))
    }

    override fun cycleAspectRatio(): AspectPreset {
        val presets = AspectPreset.entries
        val idx = presets.indexOf(_state.value.aspectPreset)
        val next = presets[(idx + 1) % presets.size]
        setAspectRatio(next)
        return next
    }

    override fun setAspectRatio(preset: AspectPreset) {
        mpv?.let { m ->
            m.setPropertyBoolean("keepaspect", preset.keepAspect)
            m.setPropertyString("video-aspect-override", preset.mpvRatio)
        }
        _state.update { it.copy(aspectPreset = preset) }
        postOsd("Aspect: ${preset.label}")
    }

    override fun toggleFlipH() {
        val next = !_state.value.flipH
        if (next) ensureGpuForFx("Flip")
        _state.update { it.copy(flipH = next) }
        applyFlipFilters()
        postOsd(if (next) "Flip H: On" else "Flip H: Off")
    }

    override fun toggleFlipV() {
        val next = !_state.value.flipV
        if (next) ensureGpuForFx("Flip")
        _state.update { it.copy(flipV = next) }
        applyFlipFilters()
        postOsd(if (next) "Flip V: On" else "Flip V: Off")
    }

    private fun applyFlipFilters() {
        val m = mpv ?: return
        val s = _state.value
        val chain = buildList {
            if (s.flipH) add("hflip")
            if (s.flipV) add("vflip")
        }.joinToString(",")
        m.setPropertyString("vf", chain)
    }

    override fun rotateNext90() {
        val next = (_state.value.rotationDeg + 90) % 360
        if (next != 0) ensureGpuForFx("Rotate")
        mpv?.setPropertyString("video-rotate", next.toString())
        _state.update { it.copy(rotationDeg = next) }
        postOsd("Rotate $next°")
    }

    override fun adjustZoom(delta: Double) {
        val next = MediaUtils.clampStep(_state.value.zoom + delta, -0.5, 2.0)
        if (next != 0.0) ensureGpuForFx("Zoom")
        mpv?.setPropertyDouble("video-zoom", next)
        _state.update { it.copy(zoom = next) }
        val pct = (Math.pow(2.0, next) * 100.0).toInt()
        postOsd("Zoom $pct%")
    }

    override fun resetZoom() {
        mpv?.setPropertyDouble("video-zoom", 0.0)
        _state.update { it.copy(zoom = 0.0) }
        postOsd("Zoom 100%")
    }

    override fun cycleRepeatMode() {
        val modes = RepeatMode.entries
        val next = modes[(modes.indexOf(_state.value.repeatMode) + 1) % modes.size]
        mpv?.setPropertyString("loop-file", if (next == RepeatMode.ONE) "inf" else "no")
        _state.update { it.copy(repeatMode = next) }
        postOsd("Repeat: ${next.label}")
    }

    override fun toggleLock() {
        val next = !_state.value.isLocked
        _state.update { it.copy(isLocked = next) }
        postOsd(if (next) "Touch Locked" else "Unlocked")
    }

    override fun setAbLoopA() {
        val pos = _state.value.positionSec
        mpv?.setPropertyString("ab-loop-a", pos.toString())
        _state.update { it.copy(abLoopASec = pos) }
        postOsd("Loop A: ${MediaUtils.formatDuration(pos)}")
    }

    override fun setAbLoopB() {
        val pos = _state.value.positionSec
        val a = _state.value.abLoopASec
        if (a != null && pos <= a) {
            postOsd("Point B must be after A")
            return
        }
        mpv?.setPropertyString("ab-loop-b", pos.toString())
        _state.update { it.copy(abLoopBSec = pos) }
        postOsd("Loop B: ${MediaUtils.formatDuration(pos)}")
    }

    override fun clearAbLoop() {
        mpv?.let { m ->
            m.setPropertyString("ab-loop-a", "no")
            m.setPropertyString("ab-loop-b", "no")
        }
        _state.update { it.copy(abLoopASec = null, abLoopBSec = null) }
        postOsd("A-B Loop Cleared")
    }

    override fun setAudioPreset(preset: AudioPreset) {
        mpv?.setPropertyString("af", preset.filter)
        _state.update { it.copy(audioPreset = preset) }
        postOsd("Audio EQ: ${preset.label}")
    }

    override fun selectAudioTrack(id: Int) {
        val m = mpv ?: return
        m.setPropertyInt("aid", id)
        refreshTracksAndChapters()
        postOsd("Audio track #$id")
    }

    override fun selectSubTrack(id: Int?) {
        val m = mpv ?: return
        if (id == null) {
            m.setPropertyString("sid", "no")
            postOsd("Subtitles Off")
        } else {
            ensureGpuForFx("Subtitles")
            m.setPropertyInt("sid", id)
            postOsd("Subtitle #$id")
        }
        if (currentUri.isNotBlank()) onSubChoiceChanged?.invoke(currentUri, id)
        refreshTracksAndChapters()
    }

    override fun setSubtitleStyle(style: SubtitleStyle) {
        _state.update { it.copy(subtitleStyle = style) }
        val m = mpv ?: return
        // Map sp-ish size to mpv's 720p-reference sub-font-size
        m.setPropertyInt("sub-font-size", (style.fontSizeSp * 2.6).toInt().coerceIn(28, 96))
        val hex = "%06X".format(style.colorHex and 0xFFFFFFL)
        m.setPropertyString("sub-color", "#FF$hex")
        if (style.bgBox) {
            m.setPropertyString("sub-border-style", "opaque-box")
            m.setPropertyString("sub-back-color", "#A6000000")
        } else {
            m.setPropertyString("sub-border-style", "outline-and-shadow")
            m.setPropertyString("sub-back-color", "#00000000")
        }
        m.setPropertyInt("sub-margin-y", (style.bottomMarginPct * 2.2).toInt().coerceIn(10, 140))
    }

    override fun addExternalSubtitle(rawUri: String) {
        val m = mpv ?: return
        val target = resolvePlayableTarget(rawUri) ?: return
        ensureGpuForFx("Subtitles")
        m.command(arrayOf("sub-add", target, "select"))
        refreshTracksAndChapters()
        postOsd("Subtitle loaded")
    }

    override fun seekToChapter(index: Int) {
        val m = mpv ?: return
        val ch = _state.value.chapters.firstOrNull { it.index == index } ?: return
        m.setPropertyInt("chapter", index)
        postOsd(ch.title.ifBlank { "Chapter ${index + 1}" })
    }

    fun captureFrameToTemp(outFile: File): Boolean {
        val m = mpv ?: return false
        return runCatching {
            if (ensureGpuForFx("Snapshot")) {
                Thread.sleep(220)
            }
            if (outFile.exists()) outFile.delete()
            m.command(arrayOf("screenshot-to-file", outFile.absolutePath, "video"))
            repeat(20) {
                if (outFile.exists() && outFile.length() > 0L) return true
                Thread.sleep(60)
            }
            outFile.exists() && outFile.length() > 0L
        }.getOrDefault(false)
    }

    override fun refreshTracksAndChapters() {
        val m = mpv ?: return
        val audio = ArrayList<TrackInfo>()
        val subs = ArrayList<TrackInfo>()
        val count = m.getPropertyInt("track-list/count") ?: 0
        for (i in 0 until count) {
            val type = m.getPropertyString("track-list/$i/type") ?: continue
            if (type != "audio" && type != "sub") continue
            val id = m.getPropertyInt("track-list/$i/id") ?: continue
            val title = m.getPropertyString("track-list/$i/title") ?: ""
            val lang = m.getPropertyString("track-list/$i/lang") ?: ""
            val codec = m.getPropertyString("track-list/$i/codec") ?: ""
            val selected = m.getPropertyBoolean("track-list/$i/selected") ?: false
            val label = buildString {
                if (title.isNotBlank()) append(title)
                else append("Track $id")
                if (lang.isNotBlank()) append(" ($lang)")
            }
            val item = TrackInfo(id, type, label, lang, codec, selected)
            if (type == "audio") audio.add(item) else subs.add(item)
        }

        val chapters = ArrayList<ChapterInfo>()
        val chCount = m.getPropertyInt("chapter-list/count") ?: 0
        for (i in 0 until chCount) {
            val title = m.getPropertyString("chapter-list/$i/title") ?: "Chapter ${i + 1}"
            val time = m.getPropertyDouble("chapter-list/$i/time") ?: 0.0
            chapters.add(ChapterInfo(i, title, time))
        }

        val rawW = m.getPropertyInt("video-params/dw") ?: (m.getPropertyInt("video-params/w") ?: 0)
        val rawH = m.getPropertyInt("video-params/dh") ?: (m.getPropertyInt("video-params/h") ?: 0)
        val vidRot = ((m.getPropertyInt("video-params/rotate") ?: 0) % 360 + 360) % 360
        val w = if (vidRot == 90 || vidRot == 270) rawH else rawW
        val h = if (vidRot == 90 || vidRot == 270) rawW else rawH
        val fps = m.getPropertyDouble("container-fps") ?: 0.0
        val currentVo = m.getPropertyString("current-vo") ?: ""
        if (fps > 1.0) applySurfaceFrameRate(fps)
        val sizeBytes = m.getPropertyInt("file-size")?.toLong() ?: 0L
        val stats = MediaStats(
            container = m.getPropertyString("file-format") ?: "-",
            videoCodec = m.getPropertyString("video-codec") ?: "-",
            resolution = if (w > 0 && h > 0) "${w}×${h}" else "-",
            fps = if (fps > 0) "%.2f fps".format(fps) else "-",
            hwdec = m.getPropertyString("hwdec-current") ?: "sw",
            renderer = currentVo.ifBlank { "-" },
            audioCodec = m.getPropertyString("audio-codec-name") ?: "-",
            audioChannels = m.getPropertyString("audio-params/hr-channels") ?: "-",
            sampleRate = m.getPropertyInt("audio-params/samplerate")?.let { "${it} Hz" } ?: "-",
            fileSize = MediaUtils.formatBytes(sizeBytes),
        )

        _state.update {
            it.copy(
                audioTracks = audio,
                subTracks = subs,
                chapters = chapters,
                stats = stats,
                videoWidth = w,
                videoHeight = h,
                videoFps = fps,
                directHwActive = false,
            )
        }
    }

    override fun postOsd(message: String) {
        osdSeq++
        _state.update { it.copy(osdMessage = message, osdTick = osdSeq) }
    }

    override fun destroy() {
        val m = mpv ?: return
        mpv = null
        runCatching {
            m.removeObserver(this)
            if (surfaceAttached) {
                m.detachSurface()
                surfaceAttached = false
                attachedSurface = null
            }
            m.destroy()
        }
    }

    // ---- MPVLib.EventObserver ----

    override fun eventProperty(property: String) = Unit

    override fun eventProperty(property: String, value: Long) {
        when (property) {
            "time-pos" -> _state.update { it.copy(positionSec = value.coerceAtLeast(0L)) }
            "duration" -> _state.update { it.copy(durationSec = value.coerceAtLeast(0L)) }
            "volume" -> _state.update { it.copy(volumePct = value.toInt().coerceIn(0, 150)) }
            "video-params/w" -> _state.update { it.copy(videoWidth = value.toInt()) }
            "video-params/h" -> _state.update { it.copy(videoHeight = value.toInt()) }
        }
    }

    override fun eventProperty(property: String, value: Boolean) {
        when (property) {
            "pause" -> _state.update { it.copy(isPaused = value) }
            "paused-for-cache" -> _state.update { it.copy(isBuffering = value) }
            "eof-reached" -> {
                _state.update { it.copy(isEnded = value) }
                if (value && _state.value.repeatMode != RepeatMode.ONE) {
                    onFileEnded?.invoke()
                }
            }
        }
    }

    override fun eventProperty(property: String, value: String) {
        if (property == "current-vo") {
            _state.update {
                it.copy(
                    directHwActive = false,
                    stats = it.stats.copy(renderer = value.ifBlank { "-" })
                )
            }
        }
    }

    override fun eventProperty(property: String, value: Double) {
        when (property) {
            "speed" -> _state.update { it.copy(speed = value) }
            "audio-delay" -> _state.update { it.copy(audioDelaySec = MediaUtils.roundTwoDecimals(value)) }
        }
    }

    override fun event(eventId: Int) {
        // MPV_EVENT_FILE_LOADED = 8
        if (eventId == 8) {
            refreshTracksAndChapters()
        }
    }
}
