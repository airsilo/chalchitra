package space.airsilo.chalchitra.player

import android.view.SurfaceHolder
import kotlinx.coroutines.flow.StateFlow
import space.airsilo.chalchitra.model.AspectPreset
import space.airsilo.chalchitra.model.AudioPreset
import space.airsilo.chalchitra.model.PlayerUiState
import space.airsilo.chalchitra.model.SubtitleStyle

/**
 * Shared playback controller interface implemented by both
 * ChalchitraExoEngine (Media3 native HW overlay for silky 4K60) and
 * ChalchitraMpvEngine (libmpv pro backend for ASS/FX/exotic codecs).
 */
interface ChalchitraPlayerController : SurfaceHolder.Callback {
    val state: StateFlow<PlayerUiState>
    val isExoBackend: Boolean
    var onFileEnded: (() -> Unit)?

    fun playMedia(uri: String, title: String, resumeSec: Long = 0L)
    fun togglePause()
    fun setPaused(paused: Boolean)
    fun seekRelative(deltaSec: Int)
    fun seekAbsolute(targetSec: Long)
    fun setVolume(percent: Int)
    fun setSpeed(speed: Double)
    fun adjustAudioDelay(deltaSec: Double)
    fun setAudioDelay(delaySec: Double)
    fun cycleAspectRatio(): AspectPreset
    fun setAspectRatio(preset: AspectPreset)
    fun toggleFlipH()
    fun toggleFlipV()
    fun rotateNext90()
    fun adjustZoom(delta: Double)
    fun resetZoom()
    fun cycleRepeatMode()
    fun toggleLock()
    fun setAbLoopA()
    fun setAbLoopB()
    fun clearAbLoop()
    fun setAudioPreset(preset: AudioPreset)
    fun selectAudioTrack(id: Int)
    fun selectSubTrack(id: Int?)
    fun setSubtitleStyle(style: SubtitleStyle)
    fun addExternalSubtitle(rawUri: String)
    fun seekToChapter(index: Int)
    fun refreshTracksAndChapters()
    fun postOsd(message: String)
    fun destroy()
}
