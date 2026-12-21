package space.airsilo.chalchitra

import android.Manifest
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.util.Rational
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import space.airsilo.chalchitra.data.AppStore
import space.airsilo.chalchitra.model.AppTab
import space.airsilo.chalchitra.model.AppThemeMode
import space.airsilo.chalchitra.model.ClipboardAction
import space.airsilo.chalchitra.model.FsClipboard
import space.airsilo.chalchitra.model.FsItem
import space.airsilo.chalchitra.model.FsSortBy
import space.airsilo.chalchitra.model.MediaEntry
import space.airsilo.chalchitra.model.OrientationMode
import space.airsilo.chalchitra.model.PerformanceProfile
import space.airsilo.chalchitra.model.PlayerEngineMode
import space.airsilo.chalchitra.model.Playlist
import space.airsilo.chalchitra.model.RepeatMode
import space.airsilo.chalchitra.model.StorageRoot
import space.airsilo.chalchitra.model.StorageSummary
import space.airsilo.chalchitra.player.ChalchitraExoEngine
import space.airsilo.chalchitra.player.ChalchitraMpvEngine
import space.airsilo.chalchitra.player.ChalchitraMusicPlayer
import space.airsilo.chalchitra.player.ChalchitraMusicService
import space.airsilo.chalchitra.player.ChalchitraPlayerController
import space.airsilo.chalchitra.theme.ChalchitraTheme
import space.airsilo.chalchitra.ui.HomeScreen
import space.airsilo.chalchitra.ui.MusicPlayerScreen
import space.airsilo.chalchitra.ui.PlayerScreen
import space.airsilo.chalchitra.ui.WelcomeScreen
import space.airsilo.chalchitra.util.AudioArtCache
import space.airsilo.chalchitra.util.FileManagerUtils
import space.airsilo.chalchitra.util.MediaUtils
import space.airsilo.chalchitra.util.ThumbnailCache
import java.io.File

class MainActivity : ComponentActivity() {

    private lateinit var store: AppStore
    private lateinit var mpvEngine: ChalchitraMpvEngine
    private lateinit var exoEngine: ChalchitraExoEngine
    private lateinit var musicPlayer: ChalchitraMusicPlayer

    private var activeTab by mutableStateOf(AppTab.VIDEO)
    private var inPlayer by mutableStateOf(false)
    private var inMusicPlayer by mutableStateOf(false)
    private var askedNotifPerm by mutableStateOf(false)

    private val notifPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    private fun ensureNotificationPermissionIfNeeded() {
        if (askedNotifPerm) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                askedNotifPerm = true
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
    private var engineMode by mutableStateOf(PlayerEngineMode.AUTO_EXO)
    private var activeEngineIsExo by mutableStateOf(true)

    private fun activeEngine(): ChalchitraPlayerController =
        if (activeEngineIsExo) exoEngine else mpvEngine
    private var inPipMode by mutableStateOf(false)
    private var hasVideoPerm by mutableStateOf(false)
    private var hasAudioPerm by mutableStateOf(false)
    private var hasAllFilesAccess by mutableStateOf(false)
    private var rawVideos by mutableStateOf<List<MediaEntry>>(emptyList())
    private var rawAudio by mutableStateOf<List<MediaEntry>>(emptyList())
    private var recentList by mutableStateOf<List<MediaEntry>>(emptyList())
    private var favorites by mutableStateOf<Set<String>>(emptySet())
    private var playCounts by mutableStateOf<Map<String, Int>>(emptyMap())
    private var recycleBin by mutableStateOf<List<MediaEntry>>(emptyList())
    private var videoIsList by mutableStateOf(false)
    private var playlists by mutableStateOf<List<Playlist>>(emptyList())
    private var savedStreams by mutableStateOf<List<String>>(emptyList())
    private var storageSummary by mutableStateOf(StorageSummary())
    private var storageRoots by mutableStateOf<List<StorageRoot>>(emptyList())
    private var fsRoot by mutableStateOf<StorageRoot?>(null)
    private var fsCurrentPath by mutableStateOf("")
    private var fsItems by mutableStateOf<List<FsItem>>(emptyList())
    private var fsSortBy by mutableStateOf(FsSortBy.NAME)
    private var fsSortAsc by mutableStateOf(true)
    private var fsShowHidden by mutableStateOf(false)
    private var fsShowNonMedia by mutableStateOf(false)
    private var fsClipboard by mutableStateOf<FsClipboard?>(null)
    private var queue by mutableStateOf<List<MediaEntry>>(emptyList())
    private var profile by mutableStateOf(PerformanceProfile.LOW_END_FAST)
    private var orientationMode by mutableStateOf(OrientationMode.AUTO_RATIO)
    private var themeMode by mutableStateOf(AppThemeMode.AUTO)
    private var pendingPermanentDeleteUris: Set<String> = emptySet()

    private val openMediaLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            openUriInPlayer(uri)
        }
    }

    private val openSubLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            activeEngine().addExternalSubtitle(uri.toString())
        }
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        updatePermissionFlags()
        if (hasVideoPerm || hasAudioPerm) {
            scanLibraryAsync()
        } else {
            Toast.makeText(
                this,
                "Storage permission denied — you can still pick files via Browse",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private val deleteRequestLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK && pendingPermanentDeleteUris.isNotEmpty()) {
            store.removeFromRecycleBin(pendingPermanentDeleteUris)
            pendingPermanentDeleteUris = emptySet()
            refreshLibrary()
            scanLibraryAsync()
            Toast.makeText(this, "Deleted permanently from device", Toast.LENGTH_SHORT).show()
        } else {
            pendingPermanentDeleteUris = emptySet()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        preferHighestRefreshRate()

        store = AppStore(this)
        engineMode = store.getEngineMode()
        activeEngineIsExo = engineMode == PlayerEngineMode.AUTO_EXO
        profile = store.getPerformanceProfile()
        orientationMode = store.getOrientationMode()
        themeMode = store.getThemeMode()
        videoIsList = store.getVideoViewIsList()
        mpvEngine = ChalchitraMpvEngine(
            context = this,
            profile = profile,
            initialDirectHw = store.getDirectHwEnabled(),
        ).apply {
            onFileEnded = { runOnUiThread { if (inPipMode) handleTrackEnded() } }
            onSubChoiceChanged = { uri, id -> store.saveSubChoice(uri, id) }
            setSubtitleStyle(store.getSubtitleStyle())
        }
        exoEngine = ChalchitraExoEngine(this).apply {
            onFileEnded = { runOnUiThread { if (inPipMode) handleTrackEnded() } }
            onSubChoiceChanged = { uri, id -> store.saveSubChoice(uri, id) }
            savedSubChoiceProvider = { uri -> store.getSubChoice(uri) }
            setSubtitleStyle(store.getSubtitleStyle())
            onFallbackToMpv = { uri, title, resumeSec, reason ->
                runOnUiThread {
                    switchSessionEngine(useExo = false, uri = uri, title = title, resumeSec = resumeSec, notice = "libmpv: $reason")
                }
            }
        }
        musicPlayer = ChalchitraMusicPlayer(this)

        updatePermissionFlags()
        refreshLibrary()
        storageSummary = MediaUtils.getInternalStorageSummary()
        storageRoots = FileManagerUtils.detectStorageRoots(this)
        if (hasVideoPerm || hasAudioPerm) {
            scanLibraryAsync()
        }
        handleIncomingIntent(intent)

        setContent {
            val sysDark = isSystemInDarkTheme()
            val useDark = when (themeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
                AppThemeMode.AUTO -> sysDark
            }
            ChalchitraTheme(darkTheme = useDark, forceDarkSystemBars = inPlayer) {
                val activeCtrl = activeEngine()
                val playerState by activeCtrl.state.collectAsStateWithLifecycle()
                val musicState by musicPlayer.state.collectAsStateWithLifecycle()

                // Smart auto-orientation based on video aspect ratio + sensor rotation
                LaunchedEffect(
                    inPlayer,
                    orientationMode,
                    playerState.videoWidth,
                    playerState.videoHeight,
                    playerState.rotationDeg
                ) {
                    applyOrientationForState(
                        playing = inPlayer,
                        mode = orientationMode,
                        width = playerState.videoWidth,
                        height = playerState.videoHeight,
                        rotationDeg = playerState.rotationDeg,
                    )
                }

                BackHandler(enabled = inPlayer || inMusicPlayer || (activeTab == AppTab.BROWSE && fsRoot != null)) {
                    when {
                        inPlayer -> closePlayer()
                        inMusicPlayer -> inMusicPlayer = false
                        else -> {
                            val root = fsRoot
                            if (root != null && fsCurrentPath != root.path) {
                                val parent = File(fsCurrentPath).parentFile?.absolutePath ?: root.path
                                navigateFs(if (parent.startsWith(root.path)) parent else root.path)
                            } else {
                                fsRoot = null
                                fsItems = emptyList()
                            }
                        }
                    }
                }

                val trashedUris = recycleBin.mapTo(HashSet()) { it.uri }
                val visibleVideos = rawVideos.filterNot { it.uri in trashedUris }
                val visibleAudio = rawAudio.filterNot { it.uri in trashedUris }
                var showWelcome by remember { mutableStateOf(!inPlayer) }

                Box(modifier = Modifier.fillMaxSize().background(if (inPlayer) Color.Black else Color.Transparent)) {
                    AnimatedContent(
                        targetState = inPlayer,
                        transitionSpec = {
                            if (targetState) {
                                // Smooth open transition into video player
                                (fadeIn(tween(240)) + scaleIn(
                                    initialScale = 0.92f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )) togetherWith (fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180)))
                            } else {
                                // Smooth return transition back to library
                                (fadeIn(tween(220)) + scaleIn(
                                    initialScale = 0.96f,
                                    animationSpec = tween(220)
                                )) togetherWith (fadeOut(tween(200)) + scaleOut(targetScale = 0.92f, animationSpec = tween(200)))
                            }
                        },
                        label = "playerOpenCloseTransition"
                    ) { playing ->
                        if (playing) {
                            PlayerScreen(
                                engine = activeCtrl,
                                state = playerState,
                                queue = queue,
                                playlists = playlists,
                                orientationMode = orientationMode,
                                engineMode = engineMode,
                                isFavorite = playerState.uri in favorites,
                                inPipMode = inPipMode,
                                onBack = { closePlayer() },
                                onPrev = { stepQueue(-1) },
                                onNext = { stepQueue(1) },
                                onToggleFavorite = {
                                    if (playerState.uri.isNotBlank()) {
                                        favorites = store.toggleFavorite(playerState.uri)
                                        activeCtrl.postOsd(if (playerState.uri in favorites) "Added to Favorites" else "Removed from Favorites")
                                    }
                                },
                                onPlayQueueItem = { entry -> playEntry(entry, queue) },
                                onAddCurrentToPlaylist = { playlistId ->
                                    val s = activeCtrl.state.value
                                    if (s.uri.isNotBlank()) {
                                        store.addToPlaylist(
                                            playlistId,
                                            MediaEntry(
                                                uri = s.uri,
                                                title = s.title.ifBlank { "Media" },
                                                durationSec = s.durationSec,
                                            )
                                        )
                                        refreshLibrary()
                                        activeCtrl.postOsd("Added to playlist")
                                    }
                                },
                                onCycleOrientationMode = { cycleOrientationMode() },
                                onSwitchEngineMode = { next ->
                                    val s = activeCtrl.state.value
                                    engineMode = next
                                    store.setEngineMode(next)
                                    val wantExo = next == PlayerEngineMode.AUTO_EXO
                                    if (wantExo != activeEngineIsExo && s.uri.isNotBlank()) {
                                        switchSessionEngine(
                                            useExo = wantExo,
                                            uri = s.uri,
                                            title = s.title,
                                            resumeSec = s.positionSec,
                                            notice = next.label
                                        )
                                    }
                                },
                                onToggleDirectHw = { enabled ->
                                    store.setDirectHwEnabled(enabled)
                                    mpvEngine.setDirectHwEnabled(enabled)
                                },
                                onEnterPip = { enterPipIfSupported(playerState.videoWidth, playerState.videoHeight) },
                                onPickSubtitle = { openSubLauncher.launch(arrayOf("*/*")) },
                                onSaveSubtitleStyle = { style ->
                                    store.saveSubtitleStyle(style)
                                    exoEngine.setSubtitleStyle(style)
                                    mpvEngine.setSubtitleStyle(style)
                                },
                                onPlayInBackgroundAudio = {
                                    val s = activeCtrl.state.value
                                    if (s.uri.isNotBlank()) {
                                        ensureNotificationPermissionIfNeeded()
                                        val entry = MediaEntry(
                                            uri = s.uri,
                                            title = s.title.ifBlank { "Background Audio" },
                                            durationSec = s.durationSec,
                                            isAudio = true,
                                        )
                                        val posSec = s.positionSec
                                        closePlayer()
                                        musicPlayer.playTrack(entry, listOf(entry))
                                        if (posSec >= 2L) musicPlayer.seekTo(posSec)
                                        Toast.makeText(this@MainActivity, "Playing in background audio", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onShareCurrent = {
                                    val s = activeCtrl.state.value
                                    if (s.uri.isNotBlank()) {
                                        val entry = MediaEntry(uri = s.uri, title = s.title.ifBlank { "Video" }, isAudio = false)
                                        if (!MediaUtils.shareMedia(this@MainActivity, entry)) {
                                            Toast.makeText(this@MainActivity, "Share supported for library media files", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                onCaptureSnapshot = { captureSnapshotAsync() },
                                onSetWallpaper = { setWallpaperAsync() },
                            )
                        } else {
                            HomeScreen(
                        activeTab = activeTab,
                        onSelectTab = { tab -> activeTab = tab },
                        hasVideoPermission = hasVideoPerm,
                        hasAudioPermission = hasAudioPerm,
                        deviceVideos = visibleVideos,
                        deviceAudio = visibleAudio,
                        recent = recentList,
                        favorites = favorites,
                        playCounts = playCounts,
                        recycleBin = recycleBin,
                        playlists = playlists,
                        savedStreams = savedStreams,
                        storageSummary = storageSummary,
                        storageRoots = storageRoots,
                        fsRoot = fsRoot,
                        fsCurrentPath = fsCurrentPath,
                        fsItems = fsItems,
                        fsSortBy = fsSortBy,
                        fsSortAsc = fsSortAsc,
                        fsShowHidden = fsShowHidden,
                        fsShowNonMedia = fsShowNonMedia,
                        fsClipboard = fsClipboard,
                        hasAllFilesAccess = hasAllFilesAccess,
                        videoIsList = videoIsList,
                        engineMode = engineMode,
                        profile = profile,
                        orientationMode = orientationMode,
                        themeMode = themeMode,
                        onRequestPermissions = {
                            permissionLauncher.launch(MediaUtils.requiredMediaPermissions())
                        },
                        onRequestAllFilesAccess = { requestAllFilesAccess() },
                        onOpenAppSettings = { openAppSettings() },
                        onOpenStorageRoot = { root, initialPath ->
                            fsRoot = root
                            val target = initialPath?.takeIf { File(it).isDirectory } ?: root.path
                            navigateFs(target)
                        },
                        onNavigateFs = { path -> navigateFs(path) },
                        onExitFs = {
                            fsRoot = null
                            fsItems = emptyList()
                        },
                        onChangeFsSort = { s ->
                            if (fsSortBy == s) fsSortAsc = !fsSortAsc
                            else {
                                fsSortBy = s
                                fsSortAsc = true
                            }
                            reloadFsDirectory()
                        },
                        onToggleFsHidden = {
                            fsShowHidden = !fsShowHidden
                            reloadFsDirectory()
                        },
                        onToggleFsNonMedia = {
                            fsShowNonMedia = !fsShowNonMedia
                            reloadFsDirectory()
                        },
                        onCreateFsFolder = { name ->
                            lifecycleScope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    FileManagerUtils.createFolder(fsCurrentPath, name)
                                }
                                res.onSuccess {
                                    reloadFsDirectory()
                                    Toast.makeText(this@MainActivity, "Folder created", Toast.LENGTH_SHORT).show()
                                }.onFailure { err ->
                                    Toast.makeText(this@MainActivity, err.message ?: "Failed", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onRenameFsItem = { item, newName ->
                            lifecycleScope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    FileManagerUtils.renameItem(this@MainActivity, item.path, newName)
                                }
                                res.onSuccess {
                                    reloadFsDirectory()
                                    scanLibraryAsync()
                                    Toast.makeText(this@MainActivity, "Renamed", Toast.LENGTH_SHORT).show()
                                }.onFailure { err ->
                                    Toast.makeText(this@MainActivity, err.message ?: "Rename failed", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onSetFsClipboard = { clip -> fsClipboard = clip },
                        onPasteFsClipboard = { pasteClipboardHere() },
                        onPlayFsFile = { item ->
                            val playable = FileManagerUtils.playableEntriesInDir(File(item.path).parentFile?.absolutePath ?: fsCurrentPath)
                            val targetUri = File(item.path).toURI().toString()
                            val chosen = playable.firstOrNull { it.uri == targetUri } ?: MediaEntry(
                                uri = targetUri,
                                title = item.name,
                                sizeBytes = item.sizeBytes,
                                isAudio = item.isAudio
                            )
                            playEntry(chosen, playable.ifEmpty { listOf(chosen) })
                        },
                        onPlayFsFolder = { dirPath ->
                            val playable = FileManagerUtils.playableEntriesInDir(dirPath)
                            if (playable.isNotEmpty()) playEntry(playable.first(), playable)
                            else Toast.makeText(this@MainActivity, "No playable media in folder", Toast.LENGTH_SHORT).show()
                        },
                        onMoveFsFileToBin = { item ->
                            val entry = MediaEntry(
                                uri = File(item.path).toURI().toString(),
                                title = item.name,
                                sizeBytes = item.sizeBytes,
                                folderName = File(item.path).parentFile?.name ?: "",
                                isAudio = item.isAudio,
                            )
                            store.moveToRecycleBin(entry)
                            refreshLibrary()
                            reloadFsDirectory()
                            Toast.makeText(this@MainActivity, "Moved to Recycle Bin", Toast.LENGTH_SHORT).show()
                        },
                        onDeleteFsItemForever = { item ->
                            lifecycleScope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    FileManagerUtils.deleteItemRecursively(this@MainActivity, item.path)
                                }
                                reloadFsDirectory()
                                scanLibraryAsync()
                                Toast.makeText(
                                    this@MainActivity,
                                    if (ok) "Deleted permanently" else "Delete failed (grant All Files Access)",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        onRescanMedia = {
                            storageSummary = MediaUtils.getInternalStorageSummary()
                            storageRoots = FileManagerUtils.detectStorageRoots(this@MainActivity)
                            if (hasVideoPerm || hasAudioPerm) scanLibraryAsync()
                            else permissionLauncher.launch(MediaUtils.requiredMediaPermissions())
                            if (fsRoot != null) reloadFsDirectory()
                        },
                        onClearThumbCache = {
                            ThumbnailCache.clear()
                            AudioArtCache.clear()
                            Toast.makeText(this@MainActivity, "Thumbnail & album art cache cleared", Toast.LENGTH_SHORT).show()
                        },
                        onOpenPicker = { openMediaLauncher.launch(arrayOf("video/*", "audio/*")) },
                        onOpenStreamUrl = { url ->
                            store.addStreamUrl(url)
                            refreshLibrary()
                            openUriInPlayer(Uri.parse(url))
                        },
                        onToggleFavorite = { uri ->
                            favorites = store.toggleFavorite(uri)
                        },
                        onToggleVideoViewMode = {
                            videoIsList = !videoIsList
                            store.setVideoViewIsList(videoIsList)
                        },
                        onChangeEngineMode = { next ->
                            engineMode = next
                            store.setEngineMode(next)
                            Toast.makeText(
                                this@MainActivity,
                                "Engine: ${next.label}",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onChangeProfile = { next ->
                            profile = next
                            store.setPerformanceProfile(next)
                            Toast.makeText(
                                this@MainActivity,
                                "Saved ${next.label} (applies to next player session)",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onChangeOrientationMode = { next ->
                            orientationMode = next
                            store.setOrientationMode(next)
                        },
                        onChangeThemeMode = { next ->
                            themeMode = next
                            store.setThemeMode(next)
                        },
                        onPlayEntry = { entry, list ->
                            if (entry.isAudio) {
                                ensureNotificationPermissionIfNeeded()
                                activeEngine().setPaused(true)
                                musicPlayer.playTrack(entry, list.filter { it.isAudio }.ifEmpty { listOf(entry) })
                                inMusicPlayer = true
                            } else {
                                playEntry(entry, list)
                            }
                        },
                        musicState = musicState,
                        onPlayMusic = { entry, list ->
                            ensureNotificationPermissionIfNeeded()
                            store.recordPlayCount(entry.uri)
                            activeEngine().setPaused(true)
                            musicPlayer.playTrack(entry, list)
                            refreshLibrary()
                            inMusicPlayer = true
                        },
                        onShuffleMusic = { list ->
                            ensureNotificationPermissionIfNeeded()
                            activeEngine().setPaused(true)
                            musicPlayer.shufflePlay(list)
                            inMusicPlayer = true
                        },
                        onMusicPlayNext = { entry ->
                            activeEngine().setPaused(true)
                            musicPlayer.playNext(entry)
                            Toast.makeText(this@MainActivity, "Playing next: ${entry.title}", Toast.LENGTH_SHORT).show()
                        },
                        onMusicAddToQueue = { entry ->
                            activeEngine().setPaused(true)
                            musicPlayer.addToQueue(entry)
                            Toast.makeText(this@MainActivity, "Added to queue", Toast.LENGTH_SHORT).show()
                        },
                        onExpandMusicPlayer = { inMusicPlayer = true },
                        onToggleMusicPlay = {
                            activeEngine().setPaused(true)
                            musicPlayer.togglePlayPause()
                        },
                        onMusicNext = { musicPlayer.skipNext() },
                        onDismissMusic = {
                            musicPlayer.stopAndDismiss()
                            inMusicPlayer = false
                        },
                        onRemoveContinueWatching = { uri ->
                            store.removeRecent(uri)
                            refreshLibrary()
                            rawVideos = rawVideos.map { if (it.uri == uri) it.copy(lastPosSec = 0L) else it }
                            Toast.makeText(this@MainActivity, "Removed from Continue Watching", Toast.LENGTH_SHORT).show()
                        },
                        onShareEntry = { entry ->
                            if (!MediaUtils.shareMedia(this@MainActivity, entry)) {
                                Toast.makeText(this@MainActivity, "Share supported for library media files", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onMoveToRecycleBin = { entry ->
                            store.moveToRecycleBin(entry)
                            refreshLibrary()
                            Toast.makeText(this@MainActivity, "Moved to Recycle Bin", Toast.LENGTH_SHORT).show()
                        },
                        onRestoreFromBin = { entry ->
                            store.restoreFromRecycleBin(entry.uri)
                            refreshLibrary()
                            Toast.makeText(this@MainActivity, "Restored \"${entry.title}\"", Toast.LENGTH_SHORT).show()
                        },
                        onDeleteForever = { entry -> requestPermanentDelete(listOf(entry)) },
                        onEmptyRecycleBin = { requestPermanentDelete(recycleBin) },
                        onCreatePlaylist = { name ->
                            store.createPlaylist(name)
                            refreshLibrary()
                        },
                        onDeletePlaylist = { id ->
                            store.deletePlaylist(id)
                            refreshLibrary()
                        },
                        onAddToPlaylist = { playlistId, entry ->
                            store.addToPlaylist(playlistId, entry)
                            refreshLibrary()
                            Toast.makeText(this@MainActivity, "Added to playlist", Toast.LENGTH_SHORT).show()
                        },
                        onRemoveFromPlaylist = { playlistId, uri ->
                            store.removeFromPlaylist(playlistId, uri)
                            refreshLibrary()
                        },
                        onPlayPlaylist = { pl ->
                            if (pl.items.isNotEmpty()) playEntry(pl.items.first(), pl.items)
                            else Toast.makeText(this@MainActivity, "Playlist is empty", Toast.LENGTH_SHORT).show()
                        },
                    )
                        }
                    }

                    // Full-screen Spotify-style Music Player slide-up overlay
                    AnimatedVisibility(
                        visible = inMusicPlayer && !inPlayer && musicState.current != null,
                        enter = fadeIn(tween(200)) + slideInVertically(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ) { it },
                        exit = fadeOut(tween(180)) + slideOutVertically(tween(220)) { it }
                    ) {
                        MusicPlayerScreen(
                            musicPlayer = musicPlayer,
                            state = musicState,
                            favorites = favorites,
                            playlists = playlists,
                            onToggleFavorite = { uri -> favorites = store.toggleFavorite(uri) },
                            onAddToPlaylist = { playlistId, entry ->
                                store.addToPlaylist(playlistId, entry)
                                refreshLibrary()
                                Toast.makeText(this@MainActivity, "Added to playlist", Toast.LENGTH_SHORT).show()
                            },
                            onShareTrack = { entry ->
                                if (!MediaUtils.shareMedia(this@MainActivity, entry)) {
                                    Toast.makeText(this@MainActivity, "Share supported for library audio files", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onCollapse = { inMusicPlayer = false },
                        )
                    }

                    // Minimal welcome splash on cold launch (auto-skips if opened from external video)
                    AnimatedVisibility(
                        visible = showWelcome && !inPlayer,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(380)) + scaleOut(targetScale = 1.06f, animationSpec = tween(380))
                    ) {
                        WelcomeScreen(onFinished = { showWelcome = false })
                    }
                }
            }
        }
    }

    /** Selects the highest supported refresh rate at native resolution (90Hz / 120Hz / 144Hz). */
    private fun preferHighestRefreshRate() {
        runCatching {
            val activeDisplay = display ?: return
            val currentMode = activeDisplay.mode
            val bestMode = activeDisplay.supportedModes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
            if (bestMode != null && bestMode.refreshRate > currentMode.refreshRate) {
                val lp = window.attributes
                lp.preferredDisplayModeId = bestMode.modeId
                window.attributes = lp
            }
        }
    }

    private fun applyOrientationForState(
        playing: Boolean,
        mode: OrientationMode,
        width: Int,
        height: Int,
        rotationDeg: Int,
    ) {
        val target = if (!playing) {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        } else {
            when (mode) {
                OrientationMode.FREE_SENSOR -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                OrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                OrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                OrientationMode.AUTO_RATIO -> {
                    if (width > 0 && height > 0) {
                        val swapped = (rotationDeg == 90 || rotationDeg == 270)
                        val effW = if (swapped) height else width
                        val effH = if (swapped) width else height
                        if (effW >= effH) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        else ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                    } else {
                        ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                    }
                }
            }
        }
        if (requestedOrientation != target) {
            requestedOrientation = target
        }
    }

    private fun cycleOrientationMode() {
        val modes = OrientationMode.entries
        val next = modes[(modes.indexOf(orientationMode) + 1) % modes.size]
        orientationMode = next
        store.setOrientationMode(next)
        activeEngine().postOsd("Screen: ${next.label}")
    }

    private fun requestPermanentDelete(entries: List<MediaEntry>) {
        if (entries.isEmpty()) return
        val fileEntries = entries.filter { Uri.parse(it.uri).scheme == "file" }
        val mediaStoreUris = entries.mapNotNull { e ->
            val u = Uri.parse(e.uri)
            if (u.scheme == "content" && u.authority == MediaStore.AUTHORITY) u else null
        }
        val otherKeys = entries
            .filterNot { e ->
                val u = Uri.parse(e.uri)
                u.scheme == "file" || (u.scheme == "content" && u.authority == MediaStore.AUTHORITY)
            }
            .mapTo(HashSet()) { it.uri }

        if (fileEntries.isNotEmpty()) {
            lifecycleScope.launch {
                val removed = withContext(Dispatchers.IO) {
                    val keys = HashSet<String>()
                    fileEntries.forEach { e ->
                        val p = Uri.parse(e.uri).path
                        if (p != null && FileManagerUtils.deleteItemRecursively(this@MainActivity, p)) {
                            keys.add(e.uri)
                        }
                    }
                    keys
                }
                if (removed.isNotEmpty()) {
                    store.removeFromRecycleBin(removed)
                    refreshLibrary()
                    reloadFsDirectory()
                    scanLibraryAsync()
                }
                Toast.makeText(
                    this@MainActivity,
                    if (removed.size == fileEntries.size) "Deleted permanently" else "Some files could not be deleted",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        if (otherKeys.isNotEmpty()) {
            store.removeFromRecycleBin(otherKeys)
            refreshLibrary()
        }

        if (mediaStoreUris.isNotEmpty()) {
            runCatching {
                pendingPermanentDeleteUris = mediaStoreUris.mapTo(HashSet()) { it.toString() }
                val pi = MediaStore.createDeleteRequest(contentResolver, mediaStoreUris)
                deleteRequestLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
            }.onFailure {
                store.removeFromRecycleBin(mediaStoreUris.mapTo(HashSet()) { it.toString() })
                pendingPermanentDeleteUris = emptySet()
                refreshLibrary()
                Toast.makeText(this, "Removed from Recycle Bin", Toast.LENGTH_SHORT).show()
            }
        } else if (otherKeys.isNotEmpty() && fileEntries.isEmpty()) {
            Toast.makeText(this, "Removed from Recycle Bin", Toast.LENGTH_SHORT).show()
        }
    }

    private fun navigateFs(path: String) {
        fsCurrentPath = path
        reloadFsDirectory()
    }

    private fun reloadFsDirectory() {
        val path = fsCurrentPath
        if (path.isBlank()) return
        val trashedPaths = recycleBin.mapNotNull { Uri.parse(it.uri).takeIf { u -> u.scheme == "file" }?.path }.toHashSet()
        lifecycleScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                FileManagerUtils.listDirectory(
                    dirPath = path,
                    sortBy = fsSortBy,
                    ascending = fsSortAsc,
                    showHidden = fsShowHidden,
                    showNonMedia = fsShowNonMedia,
                ).filterNot { it.path in trashedPaths }
            }
            fsItems = loaded
        }
    }

    private fun pasteClipboardHere() {
        val clip = fsClipboard ?: return
        val destDir = fsCurrentPath
        if (destDir.isBlank()) return
        lifecycleScope.launch {
            val res = withContext(Dispatchers.IO) {
                FileManagerUtils.copyOrMoveItem(
                    context = this@MainActivity,
                    srcPath = clip.path,
                    destDirPath = destDir,
                    isMove = clip.action == ClipboardAction.MOVE
                )
            }
            res.onSuccess {
                fsClipboard = null
                reloadFsDirectory()
                scanLibraryAsync()
                Toast.makeText(
                    this@MainActivity,
                    if (clip.action == ClipboardAction.MOVE) "Moved successfully" else "Copied successfully",
                    Toast.LENGTH_SHORT
                ).show()
            }.onFailure { err ->
                Toast.makeText(this@MainActivity, err.message ?: "Operation failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun requestAllFilesAccess() {
        runCatching {
            val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                data = Uri.fromParts("package", packageName, null)
            }
            startActivity(intent)
        }.onFailure {
            runCatching {
                startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val prevV = hasVideoPerm
        val prevA = hasAudioPerm
        val prevAll = hasAllFilesAccess
        updatePermissionFlags()
        storageRoots = FileManagerUtils.detectStorageRoots(this)
        if ((hasVideoPerm && !prevV) || (hasAudioPerm && !prevA) || (hasAllFilesAccess && !prevAll)) {
            scanLibraryAsync()
            if (fsRoot != null) reloadFsDirectory()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onStop() {
        super.onStop()
        val ctrl = activeEngine()
        val s = ctrl.state.value
        if (s.uri.isNotBlank()) {
            store.saveResumePos(s.uri, s.positionSec, s.durationSec)
        }
        if (inPlayer && !isInPictureInPictureMode) {
            ctrl.setPaused(true)
        }
    }

    override fun onDestroy() {
        musicPlayer.destroy()
        exoEngine.destroy()
        mpvEngine.destroy()
        super.onDestroy()
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inPipMode = isInPictureInPictureMode
    }

    private fun updatePermissionFlags() {
        hasVideoPerm = MediaUtils.hasVideoPermission(this)
        hasAudioPerm = MediaUtils.hasAudioPermission(this)
        hasAllFilesAccess = FileManagerUtils.hasAllFilesAccess()
    }

    private fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        startActivity(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(ChalchitraMusicService.EXTRA_OPEN_MUSIC_PLAYER, false) == true) {
            if (musicPlayer.state.value.current != null) {
                inPlayer = false
                inMusicPlayer = true
            }
            return
        }
        val uri = intent?.data ?: return
        if (intent.action == Intent.ACTION_VIEW) {
            openUriInPlayer(uri)
        }
    }

    private fun openUriInPlayer(uri: Uri) {
        val name = MediaUtils.resolveDisplayName(this, uri)
        val entry = MediaEntry(
            uri = uri.toString(),
            title = name,
            lastPosSec = store.getResumePos(uri.toString()),
        )
        playEntry(entry, listOf(entry))
    }

    private fun switchSessionEngine(useExo: Boolean, uri: String, title: String, resumeSec: Long, notice: String) {
        activeEngine().setPaused(true)
        activeEngineIsExo = useExo
        val target = activeEngine()
        target.playMedia(uri, title, resumeSec)
        target.postOsd(notice)
    }

    private fun playEntry(entry: MediaEntry, list: List<MediaEntry>) {
        musicPlayer.pause()
        inMusicPlayer = false
        queue = list.ifEmpty { listOf(entry) }
        val resume = store.getResumePos(entry.uri)
        store.recordRecent(entry.copy(lastPosSec = resume))
        store.recordPlayCount(entry.uri)
        refreshLibrary()
        // Smart plug-and-play pre-routing: rare containers route straight to libmpv; normal media uses ExoPlayer + FFmpeg.
        val lower = entry.title.lowercase()
        val exoticContainer = lower.endsWith(".avi") || lower.endsWith(".wmv") || lower.endsWith(".flv") ||
            lower.endsWith(".rmvb") || lower.endsWith(".vob") || lower.endsWith(".divx")
        val wantExo = engineMode == PlayerEngineMode.AUTO_EXO && !exoticContainer
        activeEngineIsExo = wantExo
        inPlayer = true
        activeEngine().playMedia(entry.uri, entry.title, resume)
    }

    private fun closePlayer() {
        val ctrl = activeEngine()
        val s = ctrl.state.value
        if (s.uri.isNotBlank()) {
            store.saveResumePos(s.uri, s.positionSec, s.durationSec)
        }
        ctrl.setPaused(true)
        inPlayer = false
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        refreshLibrary()
        rawVideos = rawVideos.map { it.copy(lastPosSec = store.getResumePos(it.uri)) }
    }

    private fun stepQueue(delta: Int) {
        if (queue.isEmpty()) return
        val cur = activeEngine().state.value.uri
        val idx = queue.indexOfFirst { it.uri == cur }.coerceAtLeast(0)
        val next = (idx + delta + queue.size) % queue.size
        playEntry(queue[next], queue)
    }

    private fun handleTrackEnded() {
        if (queue.size <= 1) return
        val repeat = activeEngine().state.value.repeatMode
        val cur = activeEngine().state.value.uri
        val idx = queue.indexOfFirst { it.uri == cur }
        when {
            idx in 0 until queue.lastIndex -> playEntry(queue[idx + 1], queue)
            repeat == RepeatMode.ALL -> playEntry(queue.first(), queue)
        }
    }

    private fun enterPipIfSupported(videoW: Int, videoH: Int) {
        if (!packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return
        val ratio = if (videoW > 0 && videoH > 0) {
            Rational(videoW, videoH).takeIf { it.toFloat() in 0.42f..2.39f } ?: Rational(16, 9)
        } else {
            Rational(16, 9)
        }
        val params = PictureInPictureParams.Builder()
            .setAspectRatio(ratio)
            .setAutoEnterEnabled(true)
            .build()
        enterPictureInPictureMode(params)
    }

    private fun scanLibraryAsync() {
        lifecycleScope.launch {
            val (vids, auds) = withContext(Dispatchers.IO) {
                val v = if (hasVideoPerm) {
                    MediaUtils.scanDeviceVideos(this@MainActivity).map {
                        it.copy(lastPosSec = store.getResumePos(it.uri))
                    }
                } else emptyList()
                val a = if (hasAudioPerm) {
                    MediaUtils.scanDeviceAudio(this@MainActivity)
                } else emptyList()
                v to a
            }
            rawVideos = vids
            rawAudio = auds
        }
    }

    private fun captureSnapshotAsync() {
        if (activeEngineIsExo) {
            val s = exoEngine.state.value
            if (s.uri.isNotBlank()) {
                switchSessionEngine(useExo = false, uri = s.uri, title = s.title, resumeSec = s.positionSec, notice = "Switched to libmpv — tap Snapshot again")
            }
            return
        }
        lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) {
                val tmp = File(cacheDir, "snapshot_tmp.jpg")
                mpvEngine.captureFrameToTemp(tmp) && MediaUtils.saveSnapshotToGallery(this@MainActivity, tmp) != null
            }
            mpvEngine.postOsd(if (ok) "Snapshot saved to Pictures/Chalchitra" else "Snapshot failed")
        }
    }

    private fun setWallpaperAsync() {
        if (activeEngineIsExo) {
            val s = exoEngine.state.value
            if (s.uri.isNotBlank()) {
                switchSessionEngine(useExo = false, uri = s.uri, title = s.title, resumeSec = s.positionSec, notice = "Switched to libmpv — tap Set Wallpaper again")
            }
            return
        }
        lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) {
                val tmp = File(cacheDir, "wallpaper_tmp.jpg")
                mpvEngine.captureFrameToTemp(tmp) && MediaUtils.setFrameAsWallpaper(this@MainActivity, tmp)
            }
            mpvEngine.postOsd(if (ok) "Wallpaper updated" else "Wallpaper failed")
        }
    }

    private fun refreshLibrary() {
        recentList = store.loadRecent().map { it.copy(lastPosSec = store.getResumePos(it.uri)) }
        favorites = store.loadFavorites()
        playCounts = store.loadPlayCounts()
        recycleBin = store.loadRecycleBin()
        playlists = store.loadPlaylists()
        savedStreams = store.loadStreamUrls()
    }
}
