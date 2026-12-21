package space.airsilo.chalchitra.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import space.airsilo.chalchitra.MainActivity
import space.airsilo.chalchitra.R
import space.airsilo.chalchitra.model.MediaEntry
import space.airsilo.chalchitra.model.MusicUiState
import space.airsilo.chalchitra.util.AudioArtCache

/** Shared live reference between MainActivity's ChalchitraMusicPlayer and the foreground service. */
object MusicServiceBridge {
    @Volatile
    var player: ChalchitraMusicPlayer? = null
}

/**
 * Foreground MediaSession service powering Android 12–16 system media controls:
 * Notification Shade, Quick Settings card (with full-bleed album art & seekbar),
 * Lock Screen controls, and Bluetooth / headset buttons.
 */
class ChalchitraMusicService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var mediaSession: MediaSession? = null
    private var lastArtUri: String = ""
    private var lastArtBitmap: Bitmap? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        val session = MediaSession(this, "ChalchitraMusic").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    val p = MusicServiceBridge.player ?: return
                    if (!p.state.value.isPlaying) p.togglePlayPause()
                }

                override fun onPause() {
                    MusicServiceBridge.player?.pause()
                }

                override fun onSkipToNext() {
                    MusicServiceBridge.player?.skipNext()
                }

                override fun onSkipToPrevious() {
                    MusicServiceBridge.player?.skipPrev()
                }

                override fun onSeekTo(pos: Long) {
                    MusicServiceBridge.player?.seekTo((pos / 1000L).coerceAtLeast(0L))
                }

                override fun onStop() {
                    MusicServiceBridge.player?.stopAndDismiss()
                    stopForegroundAndSelf()
                }

                override fun onCustomAction(action: String, extras: android.os.Bundle?) {
                    if (action == ACTION_SHUFFLE) {
                        MusicServiceBridge.player?.toggleShuffle()
                    } else if (action == ACTION_CLOSE) {
                        MusicServiceBridge.player?.stopAndDismiss()
                        stopForegroundAndSelf()
                    }
                }
            })
            isActive = true
        }
        mediaSession = session
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val player = MusicServiceBridge.player
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> player?.togglePlayPause()
            ACTION_PREV -> player?.skipPrev()
            ACTION_NEXT -> player?.skipNext()
            ACTION_SHUFFLE -> player?.toggleShuffle()
            ACTION_STOP, ACTION_CLOSE -> {
                player?.stopAndDismiss()
                stopForegroundAndSelf()
                return START_NOT_STICKY
            }
        }
        val state = player?.state?.value
        val track = state?.current
        if (state == null || track == null) {
            stopForegroundAndSelf()
            return START_NOT_STICKY
        }

        // Show immediately with cached art (if any), then load full art async if missing.
        val cachedArt = if (lastArtUri == track.uri && lastArtBitmap != null) {
            lastArtBitmap
        } else {
            AudioArtCache.get(track.uri)?.let { normalizeCardArt(it) }?.also {
                lastArtUri = track.uri
                lastArtBitmap = it
            }
        }
        publish(state, track, cachedArt, promoteForeground = true)

        if (cachedArt == null && lastArtUri != track.uri) {
            val targetUri = track.uri
            scope.launch {
                val loaded = AudioArtCache.load(applicationContext, targetUri)?.let { normalizeCardArt(it) }
                lastArtUri = targetUri
                lastArtBitmap = loaded
                val latest = MusicServiceBridge.player?.state?.value
                val latestTrack = latest?.current
                if (latest != null && latestTrack != null && latestTrack.uri == targetUri) {
                    launch(Dispatchers.Main) {
                        publish(latest, latestTrack, loaded, promoteForeground = false)
                    }
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun publish(
        state: MusicUiState,
        track: MediaEntry,
        art: Bitmap?,
        promoteForeground: Boolean,
    ) {
        val session = mediaSession ?: return
        val metadataBuilder = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, track.title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, track.artist.ifBlank { "Chalchitra Music" })
            .putString(MediaMetadata.METADATA_KEY_ALBUM, track.fileExt.ifBlank { "Chalchitra" })
            .putLong(MediaMetadata.METADATA_KEY_DURATION, (state.durationSec * 1000L).coerceAtLeast(0L))
        if (art != null) {
            metadataBuilder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, art)
            metadataBuilder.putBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON, art)
        }
        session.setMetadata(metadataBuilder.build())

        val actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SEEK_TO or
            PlaybackState.ACTION_STOP
        val shuffleAction = PlaybackState.CustomAction.Builder(
            ACTION_SHUFFLE,
            if (state.isShuffle) "Shuffle On" else "Shuffle Off",
            R.drawable.ic_notif_shuffle
        ).build()
        val closeAction = PlaybackState.CustomAction.Builder(
            ACTION_CLOSE,
            "Close",
            R.drawable.ic_notif_close
        ).build()
        val playbackState = PlaybackState.Builder()
            .setActions(actions)
            .addCustomAction(shuffleAction)
            .addCustomAction(closeAction)
            .setState(
                if (state.isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                (state.positionSec * 1000L).coerceAtLeast(0L),
                if (state.isPlaying) 1.0f else 0.0f
            )
            .build()
        session.setPlaybackState(playbackState)

        val contentIntent = PendingIntent.getActivity(
            this,
            100,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_MUSIC_PLAYER, true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevAction = Notification.Action.Builder(
            android.graphics.drawable.Icon.createWithResource(this, R.drawable.ic_notif_prev),
            "Previous",
            servicePendingIntent(ACTION_PREV, 101)
        ).build()
        val playPauseAction = Notification.Action.Builder(
            android.graphics.drawable.Icon.createWithResource(
                this,
                if (state.isPlaying) R.drawable.ic_notif_pause else R.drawable.ic_notif_play
            ),
            if (state.isPlaying) "Pause" else "Play",
            servicePendingIntent(ACTION_PLAY_PAUSE, 102)
        ).build()
        val nextAction = Notification.Action.Builder(
            android.graphics.drawable.Icon.createWithResource(this, R.drawable.ic_notif_next),
            "Next",
            servicePendingIntent(ACTION_NEXT, 103)
        ).build()
        val shuffleNotifAction = Notification.Action.Builder(
            android.graphics.drawable.Icon.createWithResource(this, R.drawable.ic_notif_shuffle),
            "Shuffle",
            servicePendingIntent(ACTION_SHUFFLE, 104)
        ).build()
        val closeNotifAction = Notification.Action.Builder(
            android.graphics.drawable.Icon.createWithResource(this, R.drawable.ic_notif_close),
            "Close",
            servicePendingIntent(ACTION_STOP, 105)
        ).build()

        val notification = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_chalchitra)
            .setContentTitle(track.title)
            .setContentText(track.artist.ifBlank { "Chalchitra Music" })
            .setSubText(track.fileExt.takeIf { it.isNotBlank() } ?: "Offline Hi-Fi")
            .setLargeIcon(art)
            .setColorized(art != null)
            .setContentIntent(contentIntent)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setOngoing(state.isPlaying)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .addAction(prevAction)
            .addAction(playPauseAction)
            .addAction(nextAction)
            .addAction(shuffleNotifAction)
            .addAction(closeNotifAction)
            .setStyle(
                Notification.MediaStyle()
                    .setMediaSession(session.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
            )
            .build()

        if (promoteForeground) {
            runCatching {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            }.onFailure {
                val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.notify(NOTIFICATION_ID, notification)
            }
        } else {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIFICATION_ID, notification)
        }
    }

    private fun servicePendingIntent(action: String, reqCode: Int): PendingIntent =
        PendingIntent.getService(
            this,
            reqCode,
            Intent(this, ChalchitraMusicService::class.java).apply { this.action = action },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun ensureChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Music Playback",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "System media controls for Chalchitra Music"
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(channel)
    }

    /** Ensures lock-screen / Quick Settings card artwork is crisp, square-bounded, and RAM-safe. */
    private fun normalizeCardArt(src: Bitmap): Bitmap {
        val maxSide = 512
        val w = src.width
        val h = src.height
        if (w <= maxSide && h <= maxSide && w == h) return src
        val side = minOf(w, h)
        val x = (w - side) / 2
        val y = (h - side) / 2
        return runCatching {
            val square = Bitmap.createBitmap(src, x, y, side, side)
            if (side > maxSide) Bitmap.createScaledBitmap(square, maxSide, maxSide, true) else square
        }.getOrDefault(src)
    }

    private fun stopForegroundAndSelf() {
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        runCatching {
            mediaSession?.isActive = false
            mediaSession?.release()
        }
        mediaSession = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "chalchitra_music"
        const val NOTIFICATION_ID = 4201
        const val EXTRA_OPEN_MUSIC_PLAYER = "open_music_player"
        const val ACTION_SYNC = "space.airsilo.chalchitra.music.SYNC"
        const val ACTION_PLAY_PAUSE = "space.airsilo.chalchitra.music.PLAY_PAUSE"
        const val ACTION_PREV = "space.airsilo.chalchitra.music.PREV"
        const val ACTION_NEXT = "space.airsilo.chalchitra.music.NEXT"
        const val ACTION_SHUFFLE = "space.airsilo.chalchitra.music.SHUFFLE"
        const val ACTION_CLOSE = "space.airsilo.chalchitra.music.CLOSE"
        const val ACTION_STOP = "space.airsilo.chalchitra.music.STOP"

        fun sync(context: Context) {
            val intent = Intent(context, ChalchitraMusicService::class.java).apply {
                action = ACTION_SYNC
            }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, ChalchitraMusicService::class.java))
            }
        }
    }
}
