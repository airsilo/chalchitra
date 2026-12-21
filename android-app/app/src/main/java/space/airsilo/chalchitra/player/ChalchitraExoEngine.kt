package space.airsilo.chalchitra.player

import android.content.Context
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.view.Surface
import android.view.SurfaceHolder
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import space.airsilo.chalchitra.model.AspectPreset
import space.airsilo.chalchitra.model.AudioPreset
import space.airsilo.chalchitra.model.MediaStats
import space.airsilo.chalchitra.model.PlayerUiState
import space.airsilo.chalchitra.model.RepeatMode
import space.airsilo.chalchitra.model.SubtitleStyle
import space.airsilo.chalchitra.model.TrackInfo
import space.airsilo.chalchitra.util.MediaUtils
import java.io.File

/**
 * Native Android Media3 / ExoPlayer hardware-overlay backend.
 * Delivers decoded 4K60 frames directly to SurfaceView via MediaCodec -> SurfaceFlinger HWC
 * with zero OpenGL ES shader overhead and automatic fallback to libmpv for unsupported codecs.
 */
@OptIn(UnstableApi::class)
class ChalchitraExoEngine(context: Context) : ChalchitraPlayerController {

    private val appCtx = context.applicationContext
    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(PlayerUiState())
    override val state: StateFlow<PlayerUiState> = _state.asStateFlow()
    override val isExoBackend: Boolean = true

    override var onFileEnded: (() -> Unit)? = null
    var onFallbackToMpv: ((uri: String, title: String, resumeSec: Long, reason: String) -> Unit)? = null
    var onSubChoiceChanged: ((uri: String, trackId: Int?) -> Unit)? = null
    var savedSubChoiceProvider: ((uri: String) -> Int?)? = null

    private var player: ExoPlayer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var appliedSavedSubForUri: String = ""
    private var trackSelector: DefaultTrackSelector? = null
    private var attachedSurfaceHolder: SurfaceHolder? = null
    private var tickerJob: Job? = null
    private var currentUri: String = ""
    private var currentTitle: String = ""
    private var externalSubs: MutableList<MediaItem.SubtitleConfiguration> = mutableListOf()
    private var osdSeq: Long = 0L

    // Track ID -> (TrackGroup, trackIndex) maps populated from onTracksChanged
    private val audioTrackRefs = LinkedHashMap<Int, Pair<Tracks.Group, Int>>()
    private val subTrackRefs = LinkedHashMap<Int, Pair<Tracks.Group, Int>>()

    private fun ensurePlayer(): ExoPlayer {
        player?.let { return it }
        val selector = DefaultTrackSelector(appCtx)
        trackSelector = selector
        val renderersFactory = DefaultRenderersFactory(appCtx)
            .setEnableDecoderFallback(true)
            .forceEnableMediaCodecAsynchronousQueueing()
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 90_000, 1_200, 2_500)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        val exo = ExoPlayer.Builder(appCtx, renderersFactory)
            .setTrackSelector(selector)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttrs, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
        exo.addListener(playerListener)
        attachedSurfaceHolder?.let { exo.setVideoSurfaceHolder(it) }
        player = exo
        return exo
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPaused = !isPlaying) }
            if (isPlaying) startTicker() else stopTicker()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val exo = player ?: return
            when (playbackState) {
                Player.STATE_BUFFERING -> _state.update { it.copy(isBuffering = true) }
                Player.STATE_READY -> {
                    val durSec = (exo.duration.takeIf { it != C.TIME_UNSET } ?: 0L) / 1000L
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            durationSec = durSec.coerceAtLeast(0L),
                            isEnded = false,
                        )
                    }
                    refreshTracksAndChapters()
                    applyFrameRateToSurface(exo.videoFormat?.frameRate ?: 0f)
                }
                Player.STATE_ENDED -> {
                    _state.update { it.copy(isBuffering = false, isEnded = true, isPaused = true) }
                    if (_state.value.repeatMode != RepeatMode.ONE) {
                        onFileEnded?.invoke()
                    }
                }
                Player.STATE_IDLE -> _state.update { it.copy(isBuffering = false) }
            }
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            if (videoSize.width > 0 && videoSize.height > 0) {
                val (dispW, dispH) = resolveDisplaySize(videoSize)
                if (dispW > 0 && dispH > 0) {
                    _state.update {
                        it.copy(videoWidth = dispW, videoHeight = dispH)
                    }
                }
                refreshTracksAndChapters()
            }
        }

        override fun onTracksChanged(tracks: Tracks) {
            parseTracks(tracks)
            refreshTracksAndChapters()
            if (currentUri.isNotBlank() && appliedSavedSubForUri != currentUri) {
                appliedSavedSubForUri = currentUri
                val saved = savedSubChoiceProvider?.invoke(currentUri)
                if (saved != null) {
                    applySubSelectionInternal(if (saved < 0) null else saved, notify = false)
                }
            }
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            attachLoudnessEnhancer(audioSessionId)
            applyVolumeLevel(_state.value.volumePct)
        }

        override fun onCues(cueGroup: CueGroup) {
            val texts = cueGroup.cues.mapNotNull { it.text?.toString()?.trim()?.takeIf { s -> s.isNotEmpty() } }
            _state.update { it.copy(subtitleCues = texts) }
        }

        override fun onPlayerError(error: PlaybackException) {
            val posSec = ((player?.currentPosition ?: 0L) / 1000L).coerceAtLeast(0L)
            val uri = currentUri
            val title = currentTitle
            if (uri.isNotBlank()) {
                postOsd("Switching to libmpv…")
                onFallbackToMpv?.invoke(
                    uri,
                    title,
                    posSec,
                    "ExoPlayer unsupported codec (${error.errorCodeName})"
                )
            }
        }
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        attachedSurfaceHolder = holder
        val exo = ensurePlayer()
        exo.setVideoSurfaceHolder(holder)
        val fps = exo.videoFormat?.frameRate ?: 0f
        if (fps > 1f) applyFrameRateToSurface(fps)
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        attachedSurfaceHolder = holder
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        attachedSurfaceHolder = null
        player?.clearVideoSurfaceHolder(holder)
    }

    private fun applyFrameRateToSurface(fps: Float) {
        val surf = attachedSurfaceHolder?.surface ?: return
        if (fps > 1f && fps <= 240f && surf.isValid) {
            runCatching {
                surf.setFrameRate(
                    fps,
                    Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE,
                    Surface.CHANGE_FRAME_RATE_ONLY_IF_SEAMLESS
                )
            }
        }
    }

    private fun attachLoudnessEnhancer(sessionId: Int) {
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId <= 0) return
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = runCatching { LoudnessEnhancer(sessionId) }.getOrNull()
    }

    private fun applyVolumeLevel(percent: Int) {
        val exo = player ?: return
        if (percent <= 100) {
            exo.volume = (percent / 100f).coerceIn(0f, 1f)
            runCatching {
                loudnessEnhancer?.enabled = false
                loudnessEnhancer?.setTargetGain(0)
            }
        } else {
            exo.volume = 1f
            if (loudnessEnhancer == null) attachLoudnessEnhancer(exo.audioSessionId)
            val gainMb = (((percent - 100) / 50f) * 650f).toInt().coerceIn(0, 900)
            runCatching {
                loudnessEnhancer?.setTargetGain(gainMb)
                loudnessEnhancer?.enabled = true
            }
        }
    }

    override fun playMedia(uri: String, title: String, resumeSec: Long) {
        currentUri = uri
        currentTitle = title
        appliedSavedSubForUri = ""
        externalSubs.clear()
        val exo = ensurePlayer()
        _state.update {
            it.copy(
                uri = uri,
                title = title,
                positionSec = resumeSec,
                isEnded = false,
                isBuffering = true,
                audioDelaySec = 0.0,
                zoom = 0.0,
                flipH = false,
                flipV = false,
                rotationDeg = 0,
                aspectPreset = AspectPreset.AUTO,
                abLoopASec = null,
                abLoopBSec = null,
                videoFps = 0.0,
                directHwEnabled = true,
                directHwActive = true,
            )
        }
        val mediaItem = MediaItem.Builder()
            .setUri(Uri.parse(uri))
            .build()
        exo.setMediaItem(mediaItem, if (resumeSec >= 10L) resumeSec * 1000L else 0L)
        exo.videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT
        exo.repeatMode = when (_state.value.repeatMode) {
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
        }
        exo.prepare()
        exo.playWhenReady = true
        if (resumeSec >= 10L) {
            postOsd("Resumed at ${MediaUtils.formatDuration(resumeSec)}")
        } else {
            postOsd(title)
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = mainScope.launch {
            while (isActive) {
                val exo = player ?: break
                val posSec = (exo.currentPosition / 1000L).coerceAtLeast(0L)
                val durSec = (exo.duration.takeIf { it != C.TIME_UNSET } ?: 0L) / 1000L
                _state.update {
                    it.copy(
                        positionSec = posSec,
                        durationSec = durSec.coerceAtLeast(it.durationSec)
                    )
                }
                val a = _state.value.abLoopASec
                val b = _state.value.abLoopBSec
                if (a != null && b != null && posSec >= b) {
                    exo.seekTo(a * 1000L)
                }
                delay(500L)
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    override fun togglePause() {
        val exo = player ?: return
        if (exo.isPlaying) {
            exo.pause()
            postOsd("Paused")
        } else {
            if (exo.playbackState == Player.STATE_ENDED) exo.seekTo(0L)
            exo.play()
            postOsd("Playing")
        }
    }

    override fun setPaused(paused: Boolean) {
        val exo = player ?: return
        if (paused) exo.pause() else exo.play()
    }

    override fun seekRelative(deltaSec: Int) {
        val exo = player ?: return
        val dur = exo.duration.takeIf { it != C.TIME_UNSET } ?: Long.MAX_VALUE
        val targetMs = (exo.currentPosition + deltaSec * 1000L).coerceIn(0L, dur)
        exo.seekTo(targetMs)
        _state.update { it.copy(positionSec = targetMs / 1000L) }
        postOsd(if (deltaSec >= 0) "Seek +${deltaSec}s" else "Seek ${deltaSec}s")
    }

    override fun seekAbsolute(targetSec: Long) {
        val exo = player ?: return
        val safe = targetSec.coerceAtLeast(0L)
        exo.seekTo(safe * 1000L)
        _state.update { it.copy(positionSec = safe) }
    }

    override fun setVolume(percent: Int) {
        val clamped = percent.coerceIn(0, 150)
        applyVolumeLevel(clamped)
        _state.update { it.copy(volumePct = clamped) }
        postOsd(if (clamped > 100) "Volume $clamped% (Boost)" else "Volume $clamped%")
    }

    override fun setSpeed(speed: Double) {
        val clamped = MediaUtils.clampStep(speed, 0.25, 3.0)
        player?.setPlaybackSpeed(clamped.toFloat())
        _state.update { it.copy(speed = clamped) }
        postOsd("Speed %.2f×".format(clamped))
    }

    override fun adjustAudioDelay(deltaSec: Double) {
        handoffToMpv("Audio Sync")
    }

    override fun setAudioDelay(delaySec: Double) {
        handoffToMpv("Audio Sync")
    }

    override fun cycleAspectRatio(): AspectPreset {
        val presets = AspectPreset.entries
        val next = presets[(presets.indexOf(_state.value.aspectPreset) + 1) % presets.size]
        setAspectRatio(next)
        return next
    }

    override fun setAspectRatio(preset: AspectPreset) {
        player?.videoScalingMode = if (preset == AspectPreset.FILL) {
            C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
        } else {
            C.VIDEO_SCALING_MODE_SCALE_TO_FIT
        }
        _state.update { it.copy(aspectPreset = preset) }
        postOsd("Aspect: ${preset.label}")
    }

    override fun toggleFlipH() = handoffToMpv("Flip H")
    override fun toggleFlipV() = handoffToMpv("Flip V")
    override fun rotateNext90() = handoffToMpv("Rotate")
    override fun adjustZoom(delta: Double) = handoffToMpv("Zoom")

    override fun resetZoom() {
        _state.update { it.copy(zoom = 0.0) }
        postOsd("Zoom 100%")
    }

    override fun cycleRepeatMode() {
        val modes = RepeatMode.entries
        val next = modes[(modes.indexOf(_state.value.repeatMode) + 1) % modes.size]
        player?.repeatMode = when (next) {
            RepeatMode.ONE -> Player.REPEAT_MODE_ONE
            RepeatMode.ALL -> Player.REPEAT_MODE_ALL
            RepeatMode.OFF -> Player.REPEAT_MODE_OFF
        }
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
        _state.update { it.copy(abLoopBSec = pos) }
        postOsd("Loop B: ${MediaUtils.formatDuration(pos)}")
    }

    override fun clearAbLoop() {
        _state.update { it.copy(abLoopASec = null, abLoopBSec = null) }
        postOsd("A-B Loop Cleared")
    }

    override fun setAudioPreset(preset: AudioPreset) {
        if (preset == AudioPreset.NORMAL) {
            _state.update { it.copy(audioPreset = preset) }
            postOsd("Audio EQ: Flat")
        } else {
            handoffToMpv("Audio EQ")
        }
    }

    override fun selectAudioTrack(id: Int) {
        val ref = audioTrackRefs[id] ?: return
        val selector = trackSelector ?: return
        selector.parameters = selector.parameters.buildUpon()
            .setOverrideForType(TrackSelectionOverride(ref.first.mediaTrackGroup, listOf(ref.second)))
            .build()
        postOsd("Audio track #$id")
    }

    override fun selectSubTrack(id: Int?) {
        applySubSelectionInternal(id, notify = true)
        if (currentUri.isNotBlank()) onSubChoiceChanged?.invoke(currentUri, id)
    }

    private fun applySubSelectionInternal(id: Int?, notify: Boolean) {
        val selector = trackSelector ?: return
        val builder = selector.parameters.buildUpon()
        if (id == null) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            _state.update { it.copy(subtitleCues = emptyList()) }
            if (notify) postOsd("Subtitles Off")
        } else {
            val ref = subTrackRefs[id] ?: return
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            builder.setOverrideForType(TrackSelectionOverride(ref.first.mediaTrackGroup, listOf(ref.second)))
            if (notify) postOsd("Subtitle #$id")
        }
        selector.parameters = builder.build()
    }

    override fun setSubtitleStyle(style: SubtitleStyle) {
        _state.update { it.copy(subtitleStyle = style) }
    }

    override fun addExternalSubtitle(rawUri: String) {
        val exo = player ?: return
        val uri = Uri.parse(rawUri)
        val mime = when {
            rawUri.endsWith(".ass", true) || rawUri.endsWith(".ssa", true) -> {
                handoffToMpv("ASS Subtitles")
                return
            }
            rawUri.endsWith(".vtt", true) -> MimeTypes.TEXT_VTT
            else -> MimeTypes.APPLICATION_SUBRIP
        }
        val sub = MediaItem.SubtitleConfiguration.Builder(uri)
            .setMimeType(mime)
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .build()
        externalSubs.add(sub)
        val posMs = exo.currentPosition
        val item = MediaItem.Builder()
            .setUri(Uri.parse(currentUri))
            .setSubtitleConfigurations(externalSubs.toList())
            .build()
        exo.setMediaItem(item, posMs)
        exo.prepare()
        exo.playWhenReady = true
        postOsd("Subtitle loaded")
    }

    override fun seekToChapter(index: Int) = Unit

    private fun handoffToMpv(feature: String) {
        val posSec = ((player?.currentPosition ?: 0L) / 1000L).coerceAtLeast(0L)
        if (currentUri.isNotBlank()) {
            onFallbackToMpv?.invoke(currentUri, currentTitle, posSec, feature)
        }
    }

    private fun parseTracks(tracks: Tracks) {
        audioTrackRefs.clear()
        subTrackRefs.clear()
        val audioList = ArrayList<TrackInfo>()
        val subList = ArrayList<TrackInfo>()
        var aId = 1
        var sId = 1
        tracks.groups.forEach { group ->
            when (group.type) {
                C.TRACK_TYPE_AUDIO -> {
                    for (i in 0 until group.length) {
                        val fmt = group.getTrackFormat(i)
                        val id = aId++
                        audioTrackRefs[id] = group to i
                        val label = buildString {
                            append(fmt.label ?: "Audio $id")
                            if (!fmt.language.isNullOrBlank()) append(" (${fmt.language})")
                        }
                        audioList.add(
                            TrackInfo(
                                id = id,
                                type = "audio",
                                label = label,
                                lang = fmt.language ?: "",
                                codec = fmt.sampleMimeType?.substringAfter("/") ?: "-",
                                selected = group.isTrackSelected(i)
                            )
                        )
                    }
                }
                C.TRACK_TYPE_TEXT -> {
                    for (i in 0 until group.length) {
                        val fmt = group.getTrackFormat(i)
                        val id = sId++
                        subTrackRefs[id] = group to i
                        val label = buildString {
                            append(fmt.label ?: "Subtitle $id")
                            if (!fmt.language.isNullOrBlank()) append(" (${fmt.language})")
                        }
                        subList.add(
                            TrackInfo(
                                id = id,
                                type = "sub",
                                label = label,
                                lang = fmt.language ?: "",
                                codec = fmt.sampleMimeType?.substringAfter("/") ?: "-",
                                selected = group.isTrackSelected(i)
                            )
                        )
                    }
                }
            }
        }
        _state.update { it.copy(audioTracks = audioList, subTracks = subList) }
    }

    private fun resolveDisplaySize(videoSize: VideoSize? = null): Pair<Int, Int> {
        val exo = player ?: return _state.value.videoWidth to _state.value.videoHeight
        val vf = exo.videoFormat
        val vs = videoSize ?: exo.videoSize
        val baseW = vs.width.takeIf { it > 0 } ?: (vf?.width?.takeIf { it > 0 } ?: 0)
        val baseH = vs.height.takeIf { it > 0 } ?: (vf?.height?.takeIf { it > 0 } ?: 0)
        if (baseW <= 0 || baseH <= 0) return 0 to 0
        val par = vs.pixelWidthHeightRatio.takeIf { it > 0f }
            ?: (vf?.pixelWidthHeightRatio?.takeIf { it > 0f } ?: 1f)
        val fmtRot = ((vf?.rotationDegrees ?: 0) % 360 + 360) % 360
        val vsRot = (vs.unappliedRotationDegrees % 360 + 360) % 360
        val needSwap = when {
            vsRot == 90 || vsRot == 270 -> true
            (fmtRot == 90 || fmtRot == 270) && vf != null && baseW == vf.width && baseH == vf.height -> true
            else -> false
        }
        val parW = (baseW * par).toInt().coerceAtLeast(1)
        return if (needSwap) baseH to parW else parW to baseH
    }

    override fun refreshTracksAndChapters() {
        val exo = player ?: return
        val vf = exo.videoFormat
        val af = exo.audioFormat
        val (w, h) = resolveDisplaySize()
        val fps = vf?.frameRate?.takeIf { it > 0f }?.toDouble() ?: _state.value.videoFps
        val sizeBytes = runCatching {
            val u = Uri.parse(currentUri)
            if (u.scheme == "file") File(u.path ?: "").length() else 0L
        }.getOrDefault(0L)
        val stats = MediaStats(
            container = vf?.containerMimeType?.substringAfter("/") ?: "-",
            videoCodec = vf?.sampleMimeType?.substringAfter("/") ?: "-",
            resolution = if (w > 0 && h > 0) "${w}×${h}" else "-",
            fps = if (fps > 0) "%.2f fps".format(fps) else "-",
            hwdec = "MediaCodec (Async HWC)",
            renderer = "ExoPlayer + FFmpeg",
            audioCodec = af?.sampleMimeType?.substringAfter("/") ?: "-",
            audioChannels = af?.channelCount?.takeIf { it > 0 }?.let { "${it}ch" } ?: "-",
            sampleRate = af?.sampleRate?.takeIf { it > 0 }?.let { "${it} Hz" } ?: "-",
            fileSize = if (sizeBytes > 0L) MediaUtils.formatBytes(sizeBytes) else "-",
        )
        _state.update {
            it.copy(
                stats = stats,
                videoWidth = w,
                videoHeight = h,
                videoFps = fps,
            )
        }
    }

    override fun postOsd(message: String) {
        osdSeq++
        _state.update { it.copy(osdMessage = message, osdTick = osdSeq) }
    }

    override fun destroy() {
        stopTicker()
        val exo = player
        player = null
        attachedSurfaceHolder = null
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
        runCatching {
            exo?.removeListener(playerListener)
            exo?.release()
        }
        mainScope.cancel()
    }
}
