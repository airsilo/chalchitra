package space.airsilo.chalchitra.player

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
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
import space.airsilo.chalchitra.model.MediaEntry
import space.airsilo.chalchitra.model.MusicUiState
import space.airsilo.chalchitra.model.RepeatMode

/**
 * Dedicated native Media3 / ExoPlayer Music Mode controller with:
 * - Persistent background playback while browsing app tabs
 * - Full queue management (Play Next, Add to Queue, Remove, Shuffle, Repeat)
 * - Hardware 5-band Android Equalizer + BassBoost attached to ExoPlayer's audio session
 * - Sleep timer countdown
 */
@OptIn(UnstableApi::class)
class ChalchitraMusicPlayer(context: Context) {

    private val appCtx = context.applicationContext
    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(MusicUiState())
    val state: StateFlow<MusicUiState> = _state.asStateFlow()

    private var player: ExoPlayer? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var tickerJob: Job? = null
    private var sleepJob: Job? = null

    init {
        MusicServiceBridge.player = this
    }

    private fun syncService() {
        if (_state.value.current != null) {
            ChalchitraMusicService.sync(appCtx)
        } else {
            ChalchitraMusicService.stop(appCtx)
        }
    }

    val eqPresets: List<Pair<String, List<Int>>> = listOf(
        "Flat" to listOf(0, 0, 0, 0, 0),
        "Bass" to listOf(600, 400, 0, 100, 200),
        "Vocal" to listOf(-200, 100, 500, 400, 100),
        "Pop" to listOf(200, 400, 100, 300, 400),
        "Rock" to listOf(500, 200, -100, 300, 500),
        "Jazz" to listOf(400, 200, -100, 200, 400),
    )

    private fun ensurePlayer(): ExoPlayer {
        player?.let { return it }
        val attrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        val renderersFactory = DefaultRenderersFactory(appCtx)
            .setEnableDecoderFallback(true)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
        val exo = ExoPlayer.Builder(appCtx, renderersFactory)
            .setAudioAttributes(attrs, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        exo.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) startTicker() else stopTicker()
                syncService()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_BUFFERING -> _state.update { it.copy(isBuffering = true) }
                    Player.STATE_READY -> {
                        val dur = (exo.duration.takeIf { it != C.TIME_UNSET } ?: 0L) / 1000L
                        _state.update { it.copy(isBuffering = false, durationSec = dur.coerceAtLeast(0L)) }
                        attachAudioEffects(exo.audioSessionId)
                        syncService()
                    }
                    Player.STATE_ENDED -> handleTrackEnded()
                    Player.STATE_IDLE -> _state.update { it.copy(isBuffering = false) }
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                attachAudioEffects(audioSessionId)
            }
        })
        player = exo
        return exo
    }

    private fun attachAudioEffects(sessionId: Int) {
        if (sessionId == C.AUDIO_SESSION_ID_UNSET || sessionId <= 0) return
        if (equalizer != null) return
        runCatching {
            val eq = Equalizer(0, sessionId)
            val bands = eq.numberOfBands.toInt().coerceAtMost(5)
            val range = eq.bandLevelRange
            val minLv = range.getOrNull(0)?.toInt() ?: -1500
            val maxLv = range.getOrNull(1)?.toInt() ?: 1500
            val freqs = (0 until bands).map { b ->
                val hz = eq.getCenterFreq(b.toShort()) / 1000
                if (hz >= 1000) "${hz / 1000}k" else "${hz}Hz"
            }
            eq.enabled = _state.value.eqEnabled
            equalizer = eq
            val bb = runCatching {
                BassBoost(0, sessionId).apply {
                    enabled = _state.value.eqEnabled && _state.value.bassBoost > 0
                    setStrength(_state.value.bassBoost.toShort())
                }
            }.getOrNull()
            bassBoost = bb
            _state.update {
                it.copy(
                    eqAvailable = true,
                    eqBandFreqs = freqs.ifEmpty { it.eqBandFreqs },
                    eqBandLevels = List(bands.coerceAtLeast(5)) { i -> it.eqBandLevels.getOrElse(i) { 0 } },
                    eqMinLevel = minLv,
                    eqMaxLevel = maxLv,
                )
            }
        }
    }

    fun playTrack(entry: MediaEntry, newQueue: List<MediaEntry>) {
        val list = if (newQueue.isEmpty()) listOf(entry) else newQueue
        val idx = list.indexOfFirst { it.uri == entry.uri }.coerceAtLeast(0)
        _state.update {
            it.copy(
                current = list[idx],
                queue = list,
                queueIndex = idx,
                positionSec = 0L,
                durationSec = entry.durationSec,
            )
        }
        loadCurrent(list[idx])
    }

    fun shufflePlay(list: List<MediaEntry>) {
        if (list.isEmpty()) return
        val shuffled = list.shuffled()
        _state.update { it.copy(isShuffle = true) }
        playTrack(shuffled.first(), shuffled)
    }

    fun playNext(entry: MediaEntry) {
        val cur = _state.value
        if (cur.current == null) {
            playTrack(entry, listOf(entry))
            return
        }
        val q = cur.queue.toMutableList()
        val insertIdx = (cur.queueIndex + 1).coerceIn(0, q.size)
        q.add(insertIdx, entry)
        _state.update { it.copy(queue = q) }
    }

    fun addToQueue(entry: MediaEntry) {
        val cur = _state.value
        if (cur.current == null) {
            playTrack(entry, listOf(entry))
            return
        }
        val q = cur.queue.toMutableList()
        q.add(entry)
        _state.update { it.copy(queue = q) }
    }

    fun playQueueIndex(index: Int) {
        val q = _state.value.queue
        if (index !in q.indices) return
        val entry = q[index]
        _state.update {
            it.copy(
                current = entry,
                queueIndex = index,
                positionSec = 0L,
                durationSec = entry.durationSec,
            )
        }
        loadCurrent(entry)
    }

    fun removeFromQueue(index: Int) {
        val cur = _state.value
        if (index !in cur.queue.indices) return
        if (cur.queue.size <= 1) {
            stopAndDismiss()
            return
        }
        val q = cur.queue.toMutableList()
        q.removeAt(index)
        val newIdx = when {
            index < cur.queueIndex -> cur.queueIndex - 1
            index == cur.queueIndex -> cur.queueIndex.coerceAtMost(q.lastIndex)
            else -> cur.queueIndex
        }
        _state.update { it.copy(queue = q, queueIndex = newIdx, current = q[newIdx]) }
        if (index == cur.queueIndex) {
            loadCurrent(q[newIdx])
        }
    }

    fun skipNext() {
        val cur = _state.value
        if (cur.queue.isEmpty()) return
        val nextIdx = if (cur.isShuffle && cur.queue.size > 1) {
            val candidates = cur.queue.indices.filter { it != cur.queueIndex }
            candidates.random()
        } else {
            (cur.queueIndex + 1) % cur.queue.size
        }
        playQueueIndex(nextIdx)
    }

    fun skipPrev() {
        val cur = _state.value
        if (cur.queue.isEmpty()) return
        if (cur.positionSec >= 4L) {
            seekTo(0L)
            return
        }
        val prevIdx = (cur.queueIndex - 1 + cur.queue.size) % cur.queue.size
        playQueueIndex(prevIdx)
    }

    private fun handleTrackEnded() {
        val cur = _state.value
        when {
            cur.repeatMode == RepeatMode.ONE -> {
                player?.seekTo(0L)
                player?.play()
            }
            cur.queue.size > 1 && (cur.isShuffle || cur.queueIndex < cur.queue.lastIndex || cur.repeatMode == RepeatMode.ALL) -> {
                skipNext()
            }
            else -> {
                _state.update { it.copy(isPlaying = false, positionSec = it.durationSec) }
            }
        }
    }

    private fun loadCurrent(entry: MediaEntry) {
        val exo = ensurePlayer()
        exo.setMediaItem(MediaItem.fromUri(Uri.parse(entry.uri)))
        exo.prepare()
        exo.playWhenReady = true
        syncService()
    }

    fun togglePlayPause() {
        val exo = player ?: return
        if (exo.isPlaying) {
            exo.pause()
        } else {
            if (exo.playbackState == Player.STATE_ENDED) exo.seekTo(0L)
            exo.play()
        }
    }

    fun pause() {
        player?.pause()
    }

    fun seekTo(sec: Long) {
        val safe = sec.coerceAtLeast(0L)
        player?.seekTo(safe * 1000L)
        _state.update { it.copy(positionSec = safe) }
        syncService()
    }

    fun toggleShuffle() {
        _state.update { it.copy(isShuffle = !it.isShuffle) }
        syncService()
    }

    fun cycleRepeat() {
        val modes = RepeatMode.entries
        val next = modes[(modes.indexOf(_state.value.repeatMode) + 1) % modes.size]
        _state.update { it.copy(repeatMode = next) }
    }

    fun setEqEnabled(enabled: Boolean) {
        _state.update { it.copy(eqEnabled = enabled) }
        runCatching { equalizer?.enabled = enabled }
        runCatching { bassBoost?.enabled = enabled && _state.value.bassBoost > 0 }
    }

    fun applyEqPreset(idx: Int) {
        val preset = eqPresets.getOrNull(idx) ?: return
        val minLv = _state.value.eqMinLevel
        val maxLv = _state.value.eqMaxLevel
        val clamped = preset.second.map { it.coerceIn(minLv, maxLv) }
        _state.update { it.copy(eqEnabled = true, eqPresetIdx = idx, eqBandLevels = clamped) }
        runCatching {
            equalizer?.enabled = true
            clamped.forEachIndexed { band, level ->
                if (band < (equalizer?.numberOfBands ?: 0)) {
                    equalizer?.setBandLevel(band.toShort(), level.toShort())
                }
            }
        }
    }

    fun setEqBand(band: Int, level: Int) {
        val clamped = level.coerceIn(_state.value.eqMinLevel, _state.value.eqMaxLevel)
        val levels = _state.value.eqBandLevels.toMutableList()
        if (band in levels.indices) levels[band] = clamped
        _state.update { it.copy(eqEnabled = true, eqPresetIdx = -1, eqBandLevels = levels) }
        runCatching {
            equalizer?.enabled = true
            if (band < (equalizer?.numberOfBands ?: 0)) {
                equalizer?.setBandLevel(band.toShort(), clamped.toShort())
            }
        }
    }

    fun setBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        _state.update { it.copy(eqEnabled = true, bassBoost = clamped) }
        runCatching {
            bassBoost?.enabled = clamped > 0
            bassBoost?.setStrength(clamped.toShort())
        }
    }

    fun setSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            _state.update { it.copy(sleepRemainingSec = 0) }
            return
        }
        var rem = minutes * 60
        _state.update { it.copy(sleepRemainingSec = rem) }
        sleepJob = mainScope.launch {
            while (isActive && rem > 0) {
                delay(1000L)
                rem--
                _state.update { it.copy(sleepRemainingSec = rem) }
            }
            if (rem <= 0) {
                pause()
                _state.update { it.copy(sleepRemainingSec = 0) }
            }
        }
    }

    fun stopAndDismiss() {
        stopTicker()
        sleepJob?.cancel()
        player?.stop()
        player?.clearMediaItems()
        _state.update {
            it.copy(
                current = null,
                queue = emptyList(),
                queueIndex = -1,
                isPlaying = false,
                positionSec = 0L,
                durationSec = 0L,
                sleepRemainingSec = 0,
            )
        }
        ChalchitraMusicService.stop(appCtx)
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = mainScope.launch {
            while (isActive) {
                val exo = player ?: break
                val pos = (exo.currentPosition / 1000L).coerceAtLeast(0L)
                val dur = (exo.duration.takeIf { it != C.TIME_UNSET } ?: 0L) / 1000L
                _state.update {
                    it.copy(
                        positionSec = pos,
                        durationSec = dur.coerceAtLeast(it.durationSec)
                    )
                }
                delay(500L)
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    fun destroy() {
        stopTicker()
        sleepJob?.cancel()
        if (MusicServiceBridge.player === this) {
            MusicServiceBridge.player = null
        }
        ChalchitraMusicService.stop(appCtx)
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { player?.release() }
        equalizer = null
        bassBoost = null
        player = null
        mainScope.cancel()
    }
}
