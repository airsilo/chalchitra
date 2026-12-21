package space.airsilo.chalchitra.ui

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import space.airsilo.chalchitra.BuildConfig
import space.airsilo.chalchitra.model.AppTab
import space.airsilo.chalchitra.model.AppThemeMode
import space.airsilo.chalchitra.model.AudioSortBy
import space.airsilo.chalchitra.model.FsClipboard
import space.airsilo.chalchitra.model.FsItem
import space.airsilo.chalchitra.model.FsSortBy
import space.airsilo.chalchitra.model.MediaEntry
import space.airsilo.chalchitra.model.MusicUiState
import space.airsilo.chalchitra.model.OrientationMode
import space.airsilo.chalchitra.model.PerformanceProfile
import space.airsilo.chalchitra.model.PlayerEngineMode
import space.airsilo.chalchitra.model.Playlist
import space.airsilo.chalchitra.model.StorageRoot
import space.airsilo.chalchitra.model.StorageSummary
import space.airsilo.chalchitra.model.VideoFilter
import space.airsilo.chalchitra.model.VideoFolder
import space.airsilo.chalchitra.model.VideoSortBy
import space.airsilo.chalchitra.model.VideoSubTab
import space.airsilo.chalchitra.theme.ChalchitraColors
import space.airsilo.chalchitra.theme.ChalchitraGradients
import space.airsilo.chalchitra.theme.LocalChalchitraPalette
import space.airsilo.chalchitra.util.AudioArtCache
import space.airsilo.chalchitra.util.MediaUtils
import space.airsilo.chalchitra.util.ThumbnailCache

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    hasVideoPermission: Boolean,
    hasAudioPermission: Boolean,
    deviceVideos: List<MediaEntry>,
    deviceAudio: List<MediaEntry>,
    recent: List<MediaEntry>,
    favorites: Set<String>,
    playCounts: Map<String, Int>,
    recycleBin: List<MediaEntry>,
    playlists: List<Playlist>,
    savedStreams: List<String>,
    storageSummary: StorageSummary,
    storageRoots: List<StorageRoot>,
    fsRoot: StorageRoot?,
    fsCurrentPath: String,
    fsItems: List<FsItem>,
    fsSortBy: FsSortBy,
    fsSortAsc: Boolean,
    fsShowHidden: Boolean,
    fsShowNonMedia: Boolean,
    fsClipboard: FsClipboard?,
    hasAllFilesAccess: Boolean,
    videoIsList: Boolean,
    engineMode: PlayerEngineMode,
    profile: PerformanceProfile,
    orientationMode: OrientationMode,
    themeMode: AppThemeMode,
    onRequestPermissions: () -> Unit,
    onRequestAllFilesAccess: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenStorageRoot: (StorageRoot, String?) -> Unit,
    onNavigateFs: (String) -> Unit,
    onExitFs: () -> Unit,
    onChangeFsSort: (FsSortBy) -> Unit,
    onToggleFsHidden: () -> Unit,
    onToggleFsNonMedia: () -> Unit,
    onCreateFsFolder: (String) -> Unit,
    onRenameFsItem: (FsItem, String) -> Unit,
    onSetFsClipboard: (FsClipboard?) -> Unit,
    onPasteFsClipboard: () -> Unit,
    onPlayFsFile: (FsItem) -> Unit,
    onPlayFsFolder: (String) -> Unit,
    onMoveFsFileToBin: (FsItem) -> Unit,
    onDeleteFsItemForever: (FsItem) -> Unit,
    onRescanMedia: () -> Unit,
    onClearThumbCache: () -> Unit,
    onOpenPicker: () -> Unit,
    onOpenStreamUrl: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleVideoViewMode: () -> Unit,
    onChangeEngineMode: (PlayerEngineMode) -> Unit,
    onChangeProfile: (PerformanceProfile) -> Unit,
    onChangeOrientationMode: (OrientationMode) -> Unit,
    onChangeThemeMode: (AppThemeMode) -> Unit,
    onPlayEntry: (MediaEntry, List<MediaEntry>) -> Unit,
    musicState: MusicUiState,
    onPlayMusic: (MediaEntry, List<MediaEntry>) -> Unit,
    onShuffleMusic: (List<MediaEntry>) -> Unit,
    onMusicPlayNext: (MediaEntry) -> Unit,
    onMusicAddToQueue: (MediaEntry) -> Unit,
    onExpandMusicPlayer: () -> Unit,
    onToggleMusicPlay: () -> Unit,
    onMusicNext: () -> Unit,
    onDismissMusic: () -> Unit,
    onRemoveContinueWatching: (String) -> Unit,
    onShareEntry: (MediaEntry) -> Unit,
    onMoveToRecycleBin: (MediaEntry) -> Unit,
    onRestoreFromBin: (MediaEntry) -> Unit,
    onDeleteForever: (MediaEntry) -> Unit,
    onEmptyRecycleBin: () -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onAddToPlaylist: (String, MediaEntry) -> Unit,
    onRemoveFromPlaylist: (String, String) -> Unit,
    onPlayPlaylist: (Playlist) -> Unit,
) {
    val isDark = LocalChalchitraPalette.current.isDark
    val scope = rememberCoroutineScope()
    val tabList = remember { AppTab.entries }
    val pagerState = rememberPagerState(
        initialPage = tabList.indexOf(activeTab).coerceAtLeast(0),
        pageCount = { tabList.size }
    )
    LaunchedEffect(pagerState.settledPage) {
        val settledTab = tabList.getOrNull(pagerState.settledPage)
        if (settledTab != null && settledTab != activeTab) {
            onSelectTab(settledTab)
        }
    }
    LaunchedEffect(activeTab) {
        val targetIdx = tabList.indexOf(activeTab)
        if (targetIdx >= 0 && pagerState.currentPage != targetIdx && !pagerState.isScrollInProgress) {
            pagerState.animateScrollToPage(
                page = targetIdx,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var videoSubTab by remember { mutableStateOf(VideoSubTab.VIDEOS) }
    var videoFilter by remember { mutableStateOf(VideoFilter.ALL) }
    var videoSort by remember { mutableStateOf(VideoSortBy.RECENT) }
    var audioOnlyFavs by remember { mutableStateOf(false) }
    var audioExtFilter by remember { mutableStateOf<String?>(null) }
    var audioSort by remember { mutableStateOf(AudioSortBy.NAME) }
    var audioIsList by remember { mutableStateOf(true) }
    var selectedFolder by remember { mutableStateOf<String?>(null) }
    var openedPlaylistId by remember { mutableStateOf<String?>(null) }
    var viewingRecycleBin by remember { mutableStateOf(false) }

    var showCreatePlaylist by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var showStreamDialog by remember { mutableStateOf(false) }
    var streamUrlText by remember { mutableStateOf("") }
    var showHistorySheet by remember { mutableStateOf(false) }
    var addToPlaylistTarget by remember { mutableStateOf<MediaEntry?>(null) }
    var detailsTarget by remember { mutableStateOf<MediaEntry?>(null) }
    var permDeleteTarget by remember { mutableStateOf<MediaEntry?>(null) }
    var showEmptyBinConfirm by remember { mutableStateOf(false) }
    var showAdvancedSettings by remember { mutableStateOf(false) }

    val q = searchQuery.trim().lowercase()
    val filteredVideos = remember(deviceVideos, q, selectedFolder, videoFilter, videoSort, favorites) {
        val base = deviceVideos.filter { entry ->
            (selectedFolder == null || entry.folderName == selectedFolder) &&
                (q.isEmpty() || entry.title.lowercase().contains(q) || entry.folderName.lowercase().contains(q)) &&
                when (videoFilter) {
                    VideoFilter.ALL -> true
                    VideoFilter.FAVORITES -> entry.uri in favorites
                    VideoFilter.HI_RES -> maxOf(entry.width, entry.height) >= 1200 || minOf(entry.width, entry.height) >= 700
                }
        }
        when (videoSort) {
            VideoSortBy.RECENT -> base.sortedByDescending { it.addedAtMs }
            VideoSortBy.NAME -> base.sortedBy { it.title.lowercase() }
            VideoSortBy.DURATION -> base.sortedByDescending { it.durationSec }
            VideoSortBy.SIZE -> base.sortedByDescending { it.sizeBytes }
        }
    }

    val continueWatching = remember(recent, deviceVideos) {
        val devMap = deviceVideos.associateBy { it.uri }
        recent.filter { !it.isAudio && it.lastPosSec >= 10L }.map { r ->
            devMap[r.uri]?.copy(lastPosSec = r.lastPosSec) ?: r
        }.take(8)
    }

    val folders = remember(deviceVideos, q) {
        deviceVideos
            .groupBy { it.folderName.ifBlank { "Videos" } }
            .map { (name, items) -> VideoFolder(name, items) }
            .filter { q.isEmpty() || it.name.lowercase().contains(q) }
            .sortedBy { it.name.lowercase() }
    }

    val audioExtensions = remember(deviceAudio) {
        deviceAudio.mapNotNull { it.fileExt.takeIf { ext -> ext.isNotBlank() } }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key to it.value }
    }

    val filteredAudio = remember(deviceAudio, q, audioOnlyFavs, audioExtFilter, audioSort, favorites) {
        val base = deviceAudio.filter {
            (!audioOnlyFavs || it.uri in favorites) &&
                (audioExtFilter == null || it.fileExt.equals(audioExtFilter, ignoreCase = true)) &&
                (q.isEmpty() || it.title.lowercase().contains(q) || it.artist.lowercase().contains(q) || it.fileExt.lowercase().contains(q))
        }
        when (audioSort) {
            AudioSortBy.NAME -> base.sortedBy { it.title.lowercase() }
            AudioSortBy.ARTIST -> base.sortedBy { it.artist.lowercase() }
            AudioSortBy.RECENT -> base.sortedByDescending { it.addedAtMs }
            AudioSortBy.DURATION -> base.sortedByDescending { it.durationSec }
        }
    }

    val filteredPlaylists = remember(playlists, q) {
        if (q.isEmpty()) playlists else playlists.filter { it.name.lowercase().contains(q) }
    }
    val openedPlaylist = remember(playlists, openedPlaylistId, playCounts, deviceVideos, deviceAudio, recent) {
        when (openedPlaylistId) {
            "__smart_most_played__" -> {
                val allMap = (deviceVideos + deviceAudio).associateBy { it.uri }
                val items = playCounts.entries
                    .sortedByDescending { it.value }
                    .mapNotNull { allMap[it.key] }
                    .take(30)
                Playlist(id = "__smart_most_played__", name = "Most Played", items = items)
            }
            "__smart_recent__" -> Playlist(id = "__smart_recent__", name = "Recently Played", items = recent.take(30))
            else -> playlists.firstOrNull { it.id == openedPlaylistId }
        }
    }
    val mostPlayedCount = remember(playCounts, deviceVideos, deviceAudio) {
        val validUris = (deviceVideos + deviceAudio).mapTo(HashSet()) { it.uri }
        playCounts.count { it.key in validUris }
    }

    val totalVideoSec = remember(deviceVideos) { deviceVideos.sumOf { it.durationSec } }
    val favCount = remember(favorites, deviceVideos, deviceAudio) {
        (deviceVideos + deviceAudio).count { it.uri in favorites }
    }
    val downloadsCount = remember(deviceVideos) {
        deviceVideos.count { it.folderName.contains("download", ignoreCase = true) }
    }
    val moviesCount = remember(deviceVideos) {
        deviceVideos.count {
            it.folderName.contains("movie", ignoreCase = true) ||
                it.folderName.contains("camera", ignoreCase = true) ||
                it.folderName.contains("dcim", ignoreCase = true)
        }
    }

    val ambientBrush = ChalchitraColors.AmbientBrush

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ambientBrush)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Fresh Lemon Grass Top Deck (edge-to-edge under status bar)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (viewingRecycleBin) {
                    HeaderSquareTileBtn(
                        icon = ChalchitraIcons.Back,
                        desc = "Back",
                        onClick = { viewingRecycleBin = false }
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Recycle Bin (${recycleBin.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChalchitraColors.Text,
                        modifier = Modifier.weight(1f)
                    )
                    if (recycleBin.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(ChalchitraColors.Error.copy(alpha = 0.16f))
                                .border(1.dp, ChalchitraColors.Error.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                .bouncyClick { showEmptyBinConfirm = true }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text("Empty", color = ChalchitraColors.Error, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                } else {
                    ChalchitraLogo(size = 34.dp, modifier = Modifier.clip(RoundedCornerShape(9.dp)))
                    Spacer(Modifier.width(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Chal",
                            style = MaterialTheme.typography.headlineSmall,
                            color = ChalchitraColors.Text,
                            fontSize = 20.sp
                        )
                        Text(
                            text = "chitra",
                            style = MaterialTheme.typography.headlineSmall,
                            color = ChalchitraColors.Secondary,
                            fontSize = 20.sp
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            color = ChalchitraColors.Primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.2.sp
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    HeaderSquareTileBtn(
                        icon = if (searchOpen) ChalchitraIcons.Close else ChalchitraIcons.Search,
                        desc = "Search",
                        active = searchOpen,
                        onClick = {
                            searchOpen = !searchOpen
                            if (!searchOpen) searchQuery = ""
                        }
                    )
                    Spacer(Modifier.width(6.dp))
                    HeaderSquareTileBtn(
                        icon = ChalchitraIcons.History,
                        desc = "Recent History",
                        onClick = { showHistorySheet = true }
                    )
                    Spacer(Modifier.width(6.dp))
                    HeaderSquareTileBtn(
                        icon = ChalchitraIcons.Refresh,
                        desc = "Refresh Library",
                        onClick = onRescanMedia
                    )
                }
            }

            // Expandable sharp-rounded search tile
            AnimatedVisibility(
                visible = searchOpen && !viewingRecycleBin,
                enter = fadeIn(tween(150)) + expandVertically(tween(200)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(160))
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search videos, tracks, folders…", color = ChalchitraColors.Outline, fontSize = 13.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChalchitraColors.Primary,
                        unfocusedBorderColor = ChalchitraColors.BorderHi,
                        focusedTextColor = ChalchitraColors.Text,
                        unfocusedTextColor = ChalchitraColors.Text,
                        focusedContainerColor = ChalchitraColors.Surface,
                        unfocusedContainerColor = ChalchitraColors.Surface,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            // Main swipeable tab pager + Recycle Bin overlay + floating play button above bottom bar
            Box(modifier = Modifier.weight(1f)) {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    userScrollEnabled = !viewingRecycleBin,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                when (tabList[page]) {
                    AppTab.VIDEO -> {
                        if (!hasVideoPermission) {
                            PermissionPromptCard(
                                title = "Unlock Your Video Library",
                                body = "Chalchitra scans videos offline directly on your phone — zero uploads, zero tracking.",
                                onGrant = onRequestPermissions,
                                onOpenPicker = onOpenPicker,
                                onOpenSettings = onOpenAppSettings,
                            )
                        } else {
                            AnimatedContent(
                                targetState = Triple(
                                    videoSubTab == VideoSubTab.FOLDERS && selectedFolder == null,
                                    selectedFolder,
                                    videoIsList
                                ),
                                transitionSpec = {
                                    val toFolders = targetState.first && !initialState.first
                                    val toFolderDetail = targetState.second != null && initialState.second == null
                                    val forward = toFolders || toFolderDetail
                                    val enterX: (Int) -> Int = { w -> if (forward) w / 14 else -w / 14 }
                                    val exitX: (Int) -> Int = { w -> if (forward) -w / 18 else w / 18 }
                                    (fadeIn(tween(220)) +
                                        slideInHorizontally(tween(240), initialOffsetX = enterX) +
                                        scaleIn(initialScale = 0.98f, animationSpec = tween(220))) togetherWith
                                        (fadeOut(tween(150)) +
                                            slideOutHorizontally(tween(170), targetOffsetX = exitX))
                                },
                                label = "videoSubViewTransition"
                            ) { (showingFolders, folderName, listMode) ->
                            if (showingFolders) {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 156.dp),
                                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 92.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    SegmentedTileToggle(
                                        selected = videoSubTab,
                                        selectedFolder = folderName,
                                        onSelect = {
                                            videoSubTab = it
                                            if (it == VideoSubTab.VIDEOS) selectedFolder = null
                                        },
                                        onClearFolder = { selectedFolder = null }
                                    )
                                }
                                if (folders.isEmpty()) {
                                    item(span = { GridItemSpan(maxLineSpan) }) {
                                        EmptyStateCard("No video folders found", "Tap Refresh or open via Browse.")
                                    }
                                } else {
                                    items(folders, key = { it.name }) { folder ->
                                        val tileGrad = listOf(
                                            ChalchitraGradients.LemongrassTile,
                                            ChalchitraGradients.BambooTile,
                                            ChalchitraGradients.YuzuTile,
                                        )[folder.name.hashCode().and(Int.MAX_VALUE) % 3]
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .animateItem()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(ChalchitraColors.Surface)
                                                .border(1.dp, ChalchitraColors.Border, RoundedCornerShape(16.dp))
                                                .bouncyClick {
                                                    selectedFolder = folder.name
                                                    videoSubTab = VideoSubTab.VIDEOS
                                                }
                                                .padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(RoundedCornerShape(11.dp))
                                                        .background(tileGrad),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(ChalchitraIcons.Folder, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(ChalchitraColors.SurfaceHi)
                                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                                ) {
                                                    Text("${folder.items.size}", color = ChalchitraColors.Primary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                                }
                                            }
                                            Column {
                                                Text(folder.name, style = MaterialTheme.typography.titleSmall, color = ChalchitraColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(
                                                    MediaUtils.formatDuration(folder.items.sumOf { it.durationSec }),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = ChalchitraColors.Outline
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = if (listMode) GridCells.Fixed(1) else GridCells.Adaptive(minSize = 158.dp),
                                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 92.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                // Asymmetric Bento Dashboard Mosaic
                                if (q.isEmpty() && folderName == null) {
                                    item(key = "bento_dashboard", span = { GridItemSpan(maxLineSpan) }) {
                                        BentoVideoDashboard(
                                            totalVideos = deviceVideos.size,
                                            totalDuration = MediaUtils.formatDuration(totalVideoSec),
                                            favCount = favCount,
                                            folderCount = folders.size,
                                            lastEntry = recent.firstOrNull { !it.isAudio },
                                            onResume = {
                                                val last = recent.firstOrNull { !it.isAudio }
                                                if (last != null) onPlayEntry(last, recent)
                                                else onOpenPicker()
                                            },
                                            onOpenFavorites = { videoFilter = VideoFilter.FAVORITES },
                                            onOpenFolders = { videoSubTab = VideoSubTab.FOLDERS }
                                        )
                                    }
                                }

                                // Segmented Square-Tile Toggle
                                item(key = "video_seg_toggle", span = { GridItemSpan(maxLineSpan) }) {
                                    SegmentedTileToggle(
                                        selected = videoSubTab,
                                        selectedFolder = folderName,
                                        onSelect = {
                                            videoSubTab = it
                                            if (it == VideoSubTab.VIDEOS) selectedFolder = null
                                        },
                                        onClearFolder = { selectedFolder = null }
                                    )
                                }

                                // Continue Watching filmstrip tiles (direct LazyVerticalGrid item so LazyRow never collapses)
                                if (continueWatching.isNotEmpty() && q.isEmpty() && folderName == null && videoFilter == VideoFilter.ALL) {
                                    item(key = "continue_watching", span = { GridItemSpan(maxLineSpan) }) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .animateItem(
                                                    fadeInSpec = tween(220),
                                                    fadeOutSpec = tween(200),
                                                    placementSpec = spring(
                                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                                        stiffness = Spring.StiffnessMediumLow
                                                    )
                                                ),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                "Continue Watching",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = ChalchitraColors.Text,
                                                fontWeight = FontWeight.Bold
                                            )
                                            LazyRow(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                items(continueWatching, key = { "cw_${it.uri}" }) { item ->
                                                    ContinueTileCard(
                                                        entry = item,
                                                        modifier = Modifier.animateItem(
                                                            fadeInSpec = tween(220),
                                                            fadeOutSpec = tween(180),
                                                            placementSpec = spring(
                                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                                stiffness = Spring.StiffnessMediumLow
                                                            )
                                                        ),
                                                        onClick = { onPlayEntry(item, continueWatching) },
                                                        onRemove = { onRemoveContinueWatching(item.uri) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Tile Filter / Sort / Layout Strip
                                item(key = "video_filter_strip", span = { GridItemSpan(maxLineSpan) }) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            VideoFilter.entries.forEach { f ->
                                                val sel = f == videoFilter
                                                TileFilterChip(
                                                    label = if (f == VideoFilter.FAVORITES && favCount > 0) "♥ $favCount" else f.label,
                                                    selected = sel,
                                                    onClick = { videoFilter = f }
                                                )
                                            }
                                            TileFilterChip(
                                                label = "Sort: ${videoSort.label}",
                                                selected = false,
                                                accentBorder = true,
                                                onClick = {
                                                    val vals = VideoSortBy.entries
                                                    videoSort = vals[(vals.indexOf(videoSort) + 1) % vals.size]
                                                }
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        val toggleBg by animateColorAsState(
                                            targetValue = if (listMode) ChalchitraColors.Primary.copy(alpha = 0.16f) else ChalchitraColors.Surface,
                                            animationSpec = tween(200),
                                            label = "viewToggleBg"
                                        )
                                        val toggleBorder by animateColorAsState(
                                            targetValue = if (listMode) ChalchitraColors.Primary.copy(alpha = 0.65f) else ChalchitraColors.Border,
                                            animationSpec = tween(200),
                                            label = "viewToggleBorder"
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(toggleBg)
                                                .border(1.dp, toggleBorder, RoundedCornerShape(10.dp))
                                                .bouncyClick(pressedScale = 0.82f, onClick = onToggleVideoViewMode),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            AnimatedContent(
                                                targetState = listMode,
                                                transitionSpec = {
                                                    (fadeIn(tween(180)) + scaleIn(
                                                        initialScale = 0.55f,
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                                            stiffness = Spring.StiffnessMedium
                                                        )
                                                    )) togetherWith (fadeOut(tween(120)) + scaleOut(targetScale = 0.55f))
                                                },
                                                label = "listGridIconMorph"
                                            ) { isList ->
                                                Icon(
                                                    if (isList) ChalchitraIcons.GridView else ChalchitraIcons.ListView,
                                                    contentDescription = "Toggle Tiles/Strips",
                                                    tint = ChalchitraColors.Primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                if (filteredVideos.isEmpty()) {
                                    item(span = { GridItemSpan(maxLineSpan) }) {
                                        EmptyStateCard(
                                            when {
                                                videoFilter == VideoFilter.FAVORITES -> "No favorites yet"
                                                q.isNotEmpty() -> "No matching videos"
                                                else -> "No videos found"
                                            },
                                            if (videoFilter == VideoFilter.FAVORITES) "Tap the heart button on any video tile."
                                            else "Tap Refresh or browse storage."
                                        )
                                    }
                                } else {
                                    items(filteredVideos, key = { it.uri }) { entry ->
                                        Box(modifier = Modifier.animateItem()) {
                                            if (listMode) {
                                                VideoStripCard(
                                                    entry = entry,
                                                    isFavorite = entry.uri in favorites,
                                                    onPlay = { onPlayEntry(entry, filteredVideos) },
                                                    onToggleFavorite = { onToggleFavorite(entry.uri) },
                                                    onAddToPlaylist = { addToPlaylistTarget = entry },
                                                    onDetails = { detailsTarget = entry },
                                                    onShare = { onShareEntry(entry) },
                                                    onMoveToBin = { onMoveToRecycleBin(entry) },
                                                )
                                            } else {
                                                VideoTileCard(
                                                    entry = entry,
                                                    isFavorite = entry.uri in favorites,
                                                    onPlay = { onPlayEntry(entry, filteredVideos) },
                                                    onToggleFavorite = { onToggleFavorite(entry.uri) },
                                                    onAddToPlaylist = { addToPlaylistTarget = entry },
                                                    onDetails = { detailsTarget = entry },
                                                    onShare = { onShareEntry(entry) },
                                                    onMoveToBin = { onMoveToRecycleBin(entry) },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            }
                            }
                        }
                    }

                    AppTab.AUDIO -> {
                        if (!hasAudioPermission) {
                            PermissionPromptCard(
                                title = "Unlock Your Music Library",
                                body = "Grant audio permission to show local music, FLAC, MP3, M4A, WAV & podcasts offline.",
                                onGrant = onRequestPermissions,
                                onOpenPicker = onOpenPicker,
                                onOpenSettings = onOpenAppSettings,
                            )
                        } else {
                            val bottomPad = if (musicState.current != null) 142.dp else 92.dp
                            LazyVerticalGrid(
                                columns = if (audioIsList) GridCells.Fixed(1) else GridCells.Adaptive(minSize = 156.dp),
                                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = bottomPad),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                // Spotify-style Music Hero Bar (Play All + Shuffle)
                                item(key = "audio_hero", span = { GridItemSpan(maxLineSpan) }) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(ChalchitraColors.HeroBrush)
                                            .border(1.dp, ChalchitraColors.Primary.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Music Studio", style = MaterialTheme.typography.titleMedium, color = ChalchitraColors.Text, fontWeight = FontWeight.ExtraBold)
                                            Text(
                                                "${filteredAudio.size} track(s) · ${audioExtensions.size} format(s)",
                                                color = ChalchitraColors.TextDim,
                                                fontSize = 11.5.sp
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(11.dp))
                                                .background(ChalchitraColors.SurfaceHi)
                                                .border(1.dp, ChalchitraColors.BorderHi, RoundedCornerShape(11.dp))
                                                .bouncyClick(pressedScale = 0.88f) {
                                                    if (filteredAudio.isNotEmpty()) onShuffleMusic(filteredAudio)
                                                }
                                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text("Shuffle", color = ChalchitraColors.Primary, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(ChalchitraGradients.Prism)
                                                .bouncyClick(pressedScale = 0.86f) {
                                                    val first = filteredAudio.firstOrNull()
                                                    if (first != null) onPlayMusic(first, filteredAudio)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(ChalchitraIcons.Play, contentDescription = "Play All", tint = Color.White, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }

                                // Extension filter chips + Sort + Grid/List toggle
                                item(key = "audio_filters", span = { GridItemSpan(maxLineSpan) }) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            TileFilterChip("All (${deviceAudio.size})", !audioOnlyFavs && audioExtFilter == null) {
                                                audioOnlyFavs = false
                                                audioExtFilter = null
                                            }
                                            TileFilterChip("♥ Favorites", audioOnlyFavs) {
                                                audioOnlyFavs = !audioOnlyFavs
                                            }
                                            audioExtensions.forEach { (ext, count) ->
                                                TileFilterChip("$ext ($count)", audioExtFilter == ext, accentBorder = true) {
                                                    audioExtFilter = if (audioExtFilter == ext) null else ext
                                                }
                                            }
                                            TileFilterChip("Sort: ${audioSort.label}", false, accentBorder = true) {
                                                val vals = AudioSortBy.entries
                                                audioSort = vals[(vals.indexOf(audioSort) + 1) % vals.size]
                                            }
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(ChalchitraColors.Surface)
                                                .border(1.dp, ChalchitraColors.Border, RoundedCornerShape(10.dp))
                                                .bouncyClick(pressedScale = 0.84f) { audioIsList = !audioIsList },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                if (audioIsList) ChalchitraIcons.GridView else ChalchitraIcons.ListView,
                                                contentDescription = "Toggle View",
                                                tint = ChalchitraColors.Primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                if (filteredAudio.isEmpty()) {
                                    item(span = { GridItemSpan(maxLineSpan) }) {
                                        EmptyStateCard("No audio tracks found", "Try clearing filters or tap Refresh.")
                                    }
                                } else {
                                    items(filteredAudio, key = { it.uri }) { entry ->
                                        val isPlayingNow = musicState.current?.uri == entry.uri
                                        Box(modifier = Modifier.animateItem()) {
                                            if (audioIsList) {
                                                AudioListRow(
                                                    entry = entry,
                                                    isPlayingNow = isPlayingNow,
                                                    isFavorite = entry.uri in favorites,
                                                    onPlay = { onPlayMusic(entry, filteredAudio) },
                                                    onPlayNext = { onMusicPlayNext(entry) },
                                                    onAddToQueue = { onMusicAddToQueue(entry) },
                                                    onToggleFavorite = { onToggleFavorite(entry.uri) },
                                                    onAddToPlaylist = { addToPlaylistTarget = entry },
                                                    onDetails = { detailsTarget = entry },
                                                    onShare = { onShareEntry(entry) },
                                                    onMoveToBin = { onMoveToRecycleBin(entry) },
                                                )
                                            } else {
                                                AudioTileCard(
                                                    entry = entry,
                                                    isPlayingNow = isPlayingNow,
                                                    isFavorite = entry.uri in favorites,
                                                    onPlay = { onPlayMusic(entry, filteredAudio) },
                                                    onPlayNext = { onMusicPlayNext(entry) },
                                                    onAddToQueue = { onMusicAddToQueue(entry) },
                                                    onToggleFavorite = { onToggleFavorite(entry.uri) },
                                                    onAddToPlaylist = { addToPlaylistTarget = entry },
                                                    onShare = { onShareEntry(entry) },
                                                    onMoveToBin = { onMoveToRecycleBin(entry) },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AppTab.BROWSE -> {
                        AnimatedContent(
                            targetState = fsRoot,
                            transitionSpec = {
                                val opening = targetState != null && initialState == null
                                val enterX: (Int) -> Int = { w -> if (opening) w / 12 else -w / 12 }
                                val exitX: (Int) -> Int = { w -> if (opening) -w / 16 else w / 16 }
                                (fadeIn(tween(220)) + slideInHorizontally(tween(240), initialOffsetX = enterX)) togetherWith
                                    (fadeOut(tween(150)) + slideOutHorizontally(tween(170), targetOffsetX = exitX))
                            },
                            label = "browseFolderTransition"
                        ) { rootState ->
                        if (rootState != null) {
                            FileManagerView(
                                rootPath = rootState.path,
                                rootLabel = rootState.label,
                                currentPath = fsCurrentPath,
                                items = fsItems,
                                sortBy = fsSortBy,
                                sortAscending = fsSortAsc,
                                showHidden = fsShowHidden,
                                showNonMedia = fsShowNonMedia,
                                hasAllFilesAccess = hasAllFilesAccess,
                                clipboard = fsClipboard,
                                onNavigate = onNavigateFs,
                                onExitBrowser = onExitFs,
                                onChangeSort = onChangeFsSort,
                                onToggleHidden = onToggleFsHidden,
                                onToggleNonMedia = onToggleFsNonMedia,
                                onRequestAllFilesAccess = onRequestAllFilesAccess,
                                onCreateFolder = onCreateFsFolder,
                                onRenameItem = onRenameFsItem,
                                onSetClipboard = onSetFsClipboard,
                                onPasteClipboard = onPasteFsClipboard,
                                onPlayFile = onPlayFsFile,
                                onPlayFolder = onPlayFsFolder,
                                onAddToPlaylist = { entry -> addToPlaylistTarget = entry },
                                onMoveFileToBin = onMoveFsFileToBin,
                                onDeleteItemForever = onDeleteFsItemForever,
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // 2x2 Bento Quick Access Tiles
                                item {
                                    Text("Quick Tiles", style = MaterialTheme.typography.titleMedium, color = ChalchitraColors.Text)
                                    Spacer(Modifier.height(10.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            BentoSpaceTile(
                                                title = "Downloads",
                                                meta = "$downloadsCount videos",
                                                gradient = ChalchitraGradients.LemongrassTile,
                                                icon = ChalchitraIcons.Folder,
                                                modifier = Modifier.weight(1f),
                                                onClick = {
                                                    val primary = storageRoots.firstOrNull { it.isPrimary }
                                                    if (primary != null) onOpenStorageRoot(primary, "${primary.path}/Download")
                                                }
                                            )
                                            BentoSpaceTile(
                                                title = "Movies",
                                                meta = "$moviesCount videos",
                                                gradient = ChalchitraGradients.BambooTile,
                                                icon = ChalchitraIcons.VideoTab,
                                                modifier = Modifier.weight(1f),
                                                onClick = {
                                                    val primary = storageRoots.firstOrNull { it.isPrimary }
                                                    if (primary != null) onOpenStorageRoot(primary, "${primary.path}/Movies")
                                                }
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            BentoSpaceTile(
                                                title = "Favorites",
                                                meta = "$favCount saved",
                                                gradient = ChalchitraGradients.YuzuTile,
                                                icon = ChalchitraIcons.HeartFilled,
                                                darkInk = true,
                                                modifier = Modifier.weight(1f),
                                                onClick = {
                                                    videoFilter = VideoFilter.FAVORITES
                                                    videoSubTab = VideoSubTab.VIDEOS
                                                    onSelectTab(AppTab.VIDEO)
                                                }
                                            )
                                            BentoSpaceTile(
                                                title = "Recycle Bin",
                                                meta = "${recycleBin.size} deleted",
                                                gradient = ChalchitraGradients.BerryBinTile,
                                                icon = ChalchitraIcons.Trash,
                                                modifier = Modifier.weight(1f),
                                                onClick = { viewingRecycleBin = true }
                                            )
                                        }
                                    }
                                }

                                item {
                                    Text("Storages & File Manager", style = MaterialTheme.typography.titleMedium, color = ChalchitraColors.Text)
                                    Spacer(Modifier.height(10.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        storageRoots.forEach { root ->
                                            val usedPct = if (root.isPrimary && storageSummary.totalBytes > 0L) {
                                                ((storageSummary.totalBytes - storageSummary.freeBytes).toFloat() /
                                                    storageSummary.totalBytes.toFloat()).coerceIn(0f, 1f)
                                            } else 0f
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(ChalchitraColors.Surface)
                                                    .border(1.dp, ChalchitraColors.BorderHi, RoundedCornerShape(16.dp))
                                                    .bouncyClick { onOpenStorageRoot(root, root.path) }
                                                    .padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(11.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(44.dp)
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .background(ChalchitraGradients.BambooTile),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(ChalchitraIcons.Storage, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                                                    }
                                                    Spacer(Modifier.width(12.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(root.label, style = MaterialTheme.typography.titleSmall, color = ChalchitraColors.Text)
                                                        Text(
                                                            if (root.isPrimary) "${root.folderCount} folders · ${deviceVideos.size} videos · ${deviceAudio.size} audio"
                                                            else "${root.folderCount} folders · Removable Volume",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = ChalchitraColors.Outline
                                                        )
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(ChalchitraColors.Primary.copy(alpha = 0.16f))
                                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                                    ) {
                                                        Text("Browse", color = ChalchitraColors.Primary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                                if (root.isPrimary && storageSummary.totalBytes > 0L) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(8.dp)
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .background(ChalchitraColors.SurfaceHi)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth(usedPct)
                                                                .height(8.dp)
                                                                .clip(RoundedCornerShape(4.dp))
                                                                .background(ChalchitraGradients.PrismHorizontal)
                                                        )
                                                    }
                                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                        Text("${MediaUtils.formatBytes(storageSummary.freeBytes)} free", style = MaterialTheme.typography.labelSmall, color = ChalchitraColors.Primary)
                                                        Text("${MediaUtils.formatBytes(storageSummary.totalBytes)} total", style = MaterialTheme.typography.labelSmall, color = ChalchitraColors.Outline)
                                                    }
                                                }
                                            }
                                        }
                                        if (!hasAllFilesAccess) {
                                            ActionTile(
                                                icon = ChalchitraIcons.Lock,
                                                tint = ChalchitraColors.Tertiary,
                                                title = "Enable Full File Manager Access",
                                                subtitle = "Required on Android 12+ for Rename, Move, Copy & SD Card folders",
                                                onClick = onRequestAllFilesAccess,
                                            )
                                        }
                                        ActionTile(
                                            icon = ChalchitraIcons.Folder,
                                            tint = ChalchitraColors.Primary,
                                            title = "System File Picker (SAF)",
                                            subtitle = "Pick any file without extra permissions",
                                            onClick = onOpenPicker,
                                        )
                                    }
                                }

                                item {
                                    Text("Network Streams", style = MaterialTheme.typography.titleMedium, color = ChalchitraColors.Text)
                                    Spacer(Modifier.height(10.dp))
                                    ActionTile(
                                        icon = ChalchitraIcons.Globe,
                                        tint = ChalchitraColors.Secondary,
                                        title = "Open Stream URL",
                                        subtitle = "Direct HTTP, HTTPS, M3U8 / HLS playback via libmpv",
                                        onClick = { showStreamDialog = true },
                                    )
                                }

                                if (savedStreams.isNotEmpty()) {
                                    items(savedStreams.take(5), key = { "st_$it" }) { url ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(ChalchitraColors.Surface)
                                                .border(1.dp, ChalchitraColors.Border, RoundedCornerShape(12.dp))
                                                .bouncyClick { onOpenStreamUrl(url) }
                                                .padding(horizontal = 12.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(ChalchitraIcons.Play, contentDescription = null, tint = ChalchitraColors.Secondary, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(10.dp))
                                            Text(url, color = ChalchitraColors.TextDim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                        }
                    }

                    AppTab.PLAYLISTS -> {
                        AnimatedContent(
                            targetState = openedPlaylist,
                            transitionSpec = {
                                val opening = targetState != null && initialState == null
                                val enterX: (Int) -> Int = { w -> if (opening) w / 12 else -w / 12 }
                                val exitX: (Int) -> Int = { w -> if (opening) -w / 16 else w / 16 }
                                (fadeIn(tween(220)) + slideInHorizontally(tween(240), initialOffsetX = enterX)) togetherWith
                                    (fadeOut(tween(150)) + slideOutHorizontally(tween(170), targetOffsetX = exitX))
                            },
                            label = "playlistTransition"
                        ) { plState ->
                        if (plState != null) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    HeaderSquareTileBtn(
                                        icon = ChalchitraIcons.Back,
                                        desc = "Back",
                                        onClick = { openedPlaylistId = null }
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(plState.name, style = MaterialTheme.typography.titleMedium, color = ChalchitraColors.Text)
                                        Text("${plState.items.size} item(s)", style = MaterialTheme.typography.bodySmall, color = ChalchitraColors.Outline)
                                    }
                                    if (plState.items.isNotEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(ChalchitraGradients.Prism)
                                                .bouncyClick { onPlayPlaylist(plState) }
                                                .padding(horizontal = 14.dp, vertical = 9.dp)
                                        ) {
                                            Text("Play All", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                        }
                                    }
                                }
                                if (plState.items.isEmpty()) {
                                    EmptyStateCard("Playlist is empty", "Use the ⋮ menu on any video or audio tile to add items.")
                                } else {
                                    LazyColumn(
                                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 24.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(plState.items, key = { "pli_${it.uri}" }) { entry ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .animateItem()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(ChalchitraColors.Surface)
                                                    .border(1.dp, ChalchitraColors.Border, RoundedCornerShape(14.dp))
                                                    .bouncyClick { onPlayEntry(entry, plState.items) }
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(ChalchitraIcons.Play, contentDescription = null, tint = ChalchitraColors.Primary, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(entry.title, color = ChalchitraColors.Text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    if (entry.durationSec > 0) Text(MediaUtils.formatDuration(entry.durationSec), color = ChalchitraColors.Outline, fontSize = 11.sp)
                                                }
                                                BouncyIconButton(onClick = { onRemoveFromPlaylist(plState.id, entry.uri) }) {
                                                    Icon(ChalchitraIcons.Trash, contentDescription = "Remove", tint = ChalchitraColors.Error, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 156.dp),
                                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        BentoSpaceTile(
                                            title = "Most Played",
                                            meta = "$mostPlayedCount tracked",
                                            gradient = ChalchitraGradients.LemongrassTile,
                                            icon = ChalchitraIcons.Play,
                                            modifier = Modifier.weight(1f),
                                            onClick = { openedPlaylistId = "__smart_most_played__" }
                                        )
                                        BentoSpaceTile(
                                            title = "Recently Played",
                                            meta = "${recent.size} item(s)",
                                            gradient = ChalchitraGradients.BambooTile,
                                            icon = ChalchitraIcons.History,
                                            modifier = Modifier.weight(1f),
                                            onClick = { openedPlaylistId = "__smart_recent__" }
                                        )
                                    }
                                }
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text("Playlist Tiles", style = MaterialTheme.typography.titleMedium, color = ChalchitraColors.Text, modifier = Modifier.weight(1f))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(11.dp))
                                                .background(ChalchitraGradients.Prism)
                                                .bouncyClick { showCreatePlaylist = true }
                                                .padding(horizontal = 14.dp, vertical = 9.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(ChalchitraIcons.Plus, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(5.dp))
                                                Text("New", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                                if (filteredPlaylists.isEmpty()) {
                                    item(span = { GridItemSpan(maxLineSpan) }) {
                                        EmptyStateCard("No playlists yet", "Create colorful playlist tiles to organize videos & songs.")
                                    }
                                } else {
                                    items(filteredPlaylists, key = { "pl_${it.id}" }) { pl ->
                                        val plGrad = listOf(
                                            ChalchitraGradients.LemongrassTile,
                                            ChalchitraGradients.BambooTile,
                                            ChalchitraGradients.YuzuTile,
                                        )[pl.name.hashCode().and(Int.MAX_VALUE) % 3]
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(ChalchitraColors.Surface)
                                                .border(1.dp, ChalchitraColors.Border, RoundedCornerShape(16.dp))
                                                .bouncyClick { openedPlaylistId = pl.id }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(92.dp)
                                                    .background(plGrad)
                                                    .padding(10.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopStart)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(Color(0x990C0D12))
                                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                                ) {
                                                    Text("${pl.items.size} ITEMS", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                                                }
                                                BouncyIconButton(
                                                    onClick = { onDeletePlaylist(pl.id) },
                                                    modifier = Modifier.align(Alignment.TopEnd).size(28.dp)
                                                ) {
                                                    Icon(ChalchitraIcons.Trash, contentDescription = "Delete", tint = Color.White, modifier = Modifier.size(16.dp))
                                                }
                                                Icon(
                                                    ChalchitraIcons.Playlist,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.align(Alignment.BottomStart).size(26.dp)
                                                )
                                            }
                                            Text(
                                                pl.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = ChalchitraColors.Text,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        }
                    }

                    AppTab.MORE -> {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // 3-column Appearance Tiles
                            item {
                                Text("Appearance", style = MaterialTheme.typography.titleSmall, color = ChalchitraColors.Text)
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AppThemeMode.entries.forEach { tm ->
                                        val sel = tm == themeMode
                                        val short = when (tm) {
                                            AppThemeMode.AUTO -> "Auto"
                                            AppThemeMode.DARK -> "Dark"
                                            AppThemeMode.LIGHT -> "Light"
                                        }
                                        val tileScale by animateFloatAsState(
                                            targetValue = if (sel) 1.03f else 1f,
                                            animationSpec = bouncySpring(),
                                            label = "themeTileScale"
                                        )
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .graphicsLayer {
                                                    scaleX = tileScale
                                                    scaleY = tileScale
                                                }
                                                .clip(RoundedCornerShape(14.dp))
                                                .then(
                                                    if (sel) Modifier.background(ChalchitraGradients.Prism)
                                                    else Modifier.background(ChalchitraColors.Surface)
                                                )
                                                .border(1.dp, if (sel) Color.Transparent else ChalchitraColors.Border, RoundedCornerShape(14.dp))
                                                .bouncyClick(pressedScale = 0.9f) { onChangeThemeMode(tm) }
                                                .padding(vertical = 14.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                short,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (sel) Color.White else ChalchitraColors.Text
                                            )
                                            Text(
                                                if (tm == AppThemeMode.AUTO) "System" else "Mode",
                                                fontSize = 10.sp,
                                                color = if (sel) Color.White.copy(alpha = 0.85f) else ChalchitraColors.Outline
                                            )
                                        }
                                    }
                                }
                            }

                            // 2x2 Orientation Tiles
                            item {
                                Text("Screen Orientation", style = MaterialTheme.typography.titleSmall, color = ChalchitraColors.Text)
                                Spacer(Modifier.height(8.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OrientationMode.entries.chunked(2).forEach { pair ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            pair.forEach { m ->
                                                val sel = m == orientationMode
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(if (sel) ChalchitraColors.Primary else ChalchitraColors.Surface)
                                                        .border(1.dp, if (sel) ChalchitraColors.Primary else ChalchitraColors.Border, RoundedCornerShape(12.dp))
                                                        .bouncyClick { onChangeOrientationMode(m) }
                                                        .padding(vertical = 12.dp, horizontal = 12.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        m.label,
                                                        fontSize = 12.sp,
                                                        fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                        color = if (sel) ChalchitraColors.OnPrimary else ChalchitraColors.TextDim
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Clean Plug & Play Playback summary + collapsible Advanced section for Power Users
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(ChalchitraColors.Surface)
                                        .border(1.dp, ChalchitraColors.Border, RoundedCornerShape(16.dp))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .bouncyClick(pressedScale = 0.97f) { showAdvancedSettings = !showAdvancedSettings }
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(ChalchitraColors.Primary.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(ChalchitraIcons.Tune, contentDescription = null, tint = ChalchitraColors.Primary, modifier = Modifier.size(18.dp))
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Advanced (Power Users)", style = MaterialTheme.typography.titleSmall, color = ChalchitraColors.Text, fontWeight = FontWeight.Bold)
                                            Text(
                                                if (engineMode == PlayerEngineMode.AUTO_EXO) "Auto-Hybrid active · Plug & Play"
                                                else "Forced libmpv · ${profile.label}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ChalchitraColors.Outline
                                            )
                                        }
                                        Text(
                                            if (showAdvancedSettings) "Hide" else "Show",
                                            color = ChalchitraColors.Primary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = showAdvancedSettings,
                                        enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                                        exit = fadeOut(tween(140)) + shrinkVertically(tween(200))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            HorizontalDivider(color = ChalchitraColors.Border)
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text("Playback Engine", style = MaterialTheme.typography.labelMedium, color = ChalchitraColors.Text)
                                                Text(engineMode.hint, style = MaterialTheme.typography.bodySmall, color = ChalchitraColors.Outline)
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    PlayerEngineMode.entries.forEach { em ->
                                                        val sel = em == engineMode
                                                        Box(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .clip(RoundedCornerShape(11.dp))
                                                                .background(if (sel) ChalchitraColors.Primary else ChalchitraColors.SurfaceHi)
                                                                .border(1.dp, if (sel) ChalchitraColors.Primary else ChalchitraColors.Border, RoundedCornerShape(11.dp))
                                                                .bouncyClick { onChangeEngineMode(em) }
                                                                .padding(vertical = 10.dp, horizontal = 8.dp),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(
                                                                em.label,
                                                                fontSize = 11.5.sp,
                                                                fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                                color = if (sel) ChalchitraColors.OnPrimary else ChalchitraColors.TextDim
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text("libmpv Fallback Profile", style = MaterialTheme.typography.labelMedium, color = ChalchitraColors.Text)
                                                Text(profile.hint, style = MaterialTheme.typography.bodySmall, color = ChalchitraColors.Outline)
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    PerformanceProfile.entries.forEach { p ->
                                                        val sel = p == profile
                                                        val shortLbl = when (p) {
                                                            PerformanceProfile.LOW_END_FAST -> "Fast"
                                                            PerformanceProfile.BALANCED -> "Balanced"
                                                            PerformanceProfile.HIGH_QUALITY -> "Quality"
                                                        }
                                                        Box(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .clip(RoundedCornerShape(11.dp))
                                                                .background(if (sel) ChalchitraColors.Primary else ChalchitraColors.SurfaceHi)
                                                                .border(1.dp, if (sel) ChalchitraColors.Primary else ChalchitraColors.Border, RoundedCornerShape(11.dp))
                                                                .bouncyClick { onChangeProfile(p) }
                                                                .padding(vertical = 10.dp),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(
                                                                shortLbl,
                                                                fontSize = 11.5.sp,
                                                                fontWeight = if (sel) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                                color = if (sel) ChalchitraColors.OnPrimary else ChalchitraColors.TextDim
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                ActionTile(
                                    icon = ChalchitraIcons.Trash,
                                    tint = ChalchitraColors.Error,
                                    title = "Recycle Bin",
                                    subtitle = if (recycleBin.isEmpty()) "Empty · Deleted items appear here"
                                    else "${recycleBin.size} item(s) — restore or delete forever",
                                    onClick = { viewingRecycleBin = true },
                                )
                            }
                            item {
                                ActionTile(
                                    icon = ChalchitraIcons.Lock,
                                    tint = ChalchitraColors.Primary,
                                    title = "Media Permissions",
                                    subtitle = "Video: ${if (hasVideoPermission) "On" else "Off"} · Audio: ${if (hasAudioPermission) "On" else "Off"} · All Files: ${if (hasAllFilesAccess) "On" else "Off"}",
                                    onClick = onOpenAppSettings,
                                )
                            }
                            item {
                                ActionTile(
                                    icon = ChalchitraIcons.Refresh,
                                    tint = ChalchitraColors.Secondary,
                                    title = "Clear Thumbnail Cache",
                                    subtitle = "Free RAM thumbnails on low-memory devices",
                                    onClick = onClearThumbCache,
                                )
                            }
                            item {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(ChalchitraColors.HeroBrush)
                                        .border(1.dp, ChalchitraColors.Primary.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                                        .padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    ChalchitraLogo(size = 46.dp)
                                    Spacer(Modifier.height(8.dp))
                                    Text("Chalchitra v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium, color = ChalchitraColors.Text, fontWeight = FontWeight.ExtraBold)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Made by AirSilo · 100% Offline · No Ads · No Tracking\nYour files never leave your device.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ChalchitraColors.TextDim,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        "Built with AndroidX Media3 (ExoPlayer), Jellyfin FFmpeg Decoder, libmpv & Jetpack Compose · Android 14+",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChalchitraColors.Primary,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
                }

                // Recycle Bin overlay with smooth slide + fade transition
                androidx.compose.animation.AnimatedVisibility(
                    visible = viewingRecycleBin,
                    enter = fadeIn(tween(220)) + slideInHorizontally(tween(240)) { it / 10 },
                    exit = fadeOut(tween(170)) + slideOutHorizontally(tween(180)) { it / 10 }
                ) {
                    Box(modifier = Modifier.fillMaxSize().background(ambientBrush)) {
                        RecycleBinView(
                            items = recycleBin,
                            onRestore = onRestoreFromBin,
                            onDeleteForever = { permDeleteTarget = it },
                        )
                    }
                }

                // Floating Spotify-style Mini Music Player bar across all tabs
                androidx.compose.animation.AnimatedVisibility(
                    visible = !viewingRecycleBin && musicState.current != null,
                    enter = fadeIn(tween(200)) + expandVertically(tween(240)),
                    exit = fadeOut(tween(160)) + shrinkVertically(tween(200)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    val curTrack = musicState.current
                    if (curTrack != null) {
                        MiniMusicPlayerBar(
                            state = musicState,
                            isFavorite = curTrack.uri in favorites,
                            onExpand = onExpandMusicPlayer,
                            onTogglePlay = onToggleMusicPlay,
                            onNext = onMusicNext,
                            onToggleFavorite = { onToggleFavorite(curTrack.uri) },
                            onDismiss = onDismissMusic,
                        )
                    }
                }

                // Bouncy squircle Resume Play button cleanly lifted INSIDE the content area above bottom bar & mini-player
                androidx.compose.animation.AnimatedVisibility(
                    visible = !viewingRecycleBin && activeTab == AppTab.VIDEO,
                    enter = fadeIn(tween(180)) + scaleIn(
                        initialScale = 0.72f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    ),
                    exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.72f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = if (musicState.current != null) 82.dp else 20.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .shadow(
                                elevation = 14.dp,
                                shape = RoundedCornerShape(16.dp),
                                ambientColor = ChalchitraColors.Lemon.copy(alpha = 0.45f),
                                spotColor = ChalchitraColors.Bamboo.copy(alpha = 0.45f)
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .background(ChalchitraGradients.Prism)
                            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                            .bouncyClick(pressedScale = 0.86f) {
                                val last = recent.firstOrNull()
                                if (last != null) onPlayEntry(last, recent)
                                else onOpenPicker()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(ChalchitraIcons.Play, contentDescription = "Resume Last Played", tint = Color.White, modifier = Modifier.size(25.dp))
                    }
                }
            }

            // Docked Clean Bottom Navigation Bar (NO pill shape, NO solid green tile fill)
            HorizontalDivider(thickness = 1.dp, color = ChalchitraColors.Border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ChalchitraColors.NavBg)
                    .navigationBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val navItems = listOf(
                    AppTab.VIDEO to ChalchitraIcons.VideoTab,
                    AppTab.AUDIO to ChalchitraIcons.AudioTab,
                    AppTab.BROWSE to ChalchitraIcons.Folder,
                    AppTab.PLAYLISTS to ChalchitraIcons.Playlist,
                    AppTab.MORE to ChalchitraIcons.MoreHoriz,
                )
                navItems.forEach { (tab, icon) ->
                    val selected = !viewingRecycleBin && activeTab == tab
                    val tint by animateColorAsState(
                        targetValue = if (selected) ChalchitraColors.Primary else ChalchitraColors.Outline,
                        animationSpec = tween(200),
                        label = "dockTint"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.16f else 1.0f,
                        animationSpec = bouncySpring(),
                        label = "dockScale"
                    )
                    val indicatorWidth by animateDpAsState(
                        targetValue = if (selected) 20.dp else 0.dp,
                        animationSpec = tween(220),
                        label = "dockIndicator"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .bouncyClick(pressedScale = 0.88f) {
                                viewingRecycleBin = false
                                onSelectTab(tab)
                                scope.launch {
                                    pagerState.animateScrollToPage(
                                        page = tabList.indexOf(tab),
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                }
                            }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            icon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier
                                .size(21.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                            color = tint,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .height(2.5.dp)
                                .width(indicatorWidth)
                                .clip(RoundedCornerShape(2.dp))
                                .background(ChalchitraColors.Primary)
                        )
                    }
                }
            }
        }
    }

    // ---- Dialogs & Sheets ----

    if (showCreatePlaylist) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylist = false },
            containerColor = ChalchitraColors.Surface,
            title = { Text("New Playlist", color = ChalchitraColors.Text) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    placeholder = { Text("e.g. Weekend Movies", color = ChalchitraColors.Outline) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChalchitraColors.Primary,
                        unfocusedBorderColor = ChalchitraColors.BorderHi,
                        focusedTextColor = ChalchitraColors.Text,
                        unfocusedTextColor = ChalchitraColors.Text
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreatePlaylist(newPlaylistName)
                        newPlaylistName = ""
                        showCreatePlaylist = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ChalchitraColors.Primary, contentColor = ChalchitraColors.OnPrimary)
                ) { Text("Create", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylist = false }) { Text("Cancel", color = ChalchitraColors.TextDim) }
            }
        )
    }

    if (showStreamDialog) {
        AlertDialog(
            onDismissRequest = { showStreamDialog = false },
            containerColor = ChalchitraColors.Surface,
            title = { Text("Open Network Stream", color = ChalchitraColors.Text) },
            text = {
                OutlinedTextField(
                    value = streamUrlText,
                    onValueChange = { streamUrlText = it },
                    placeholder = { Text("https://example.com/video.mp4", color = ChalchitraColors.Outline) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ChalchitraColors.Primary,
                        unfocusedBorderColor = ChalchitraColors.BorderHi,
                        focusedTextColor = ChalchitraColors.Text,
                        unfocusedTextColor = ChalchitraColors.Text
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = streamUrlText.trim()
                        if (trimmed.isNotEmpty()) {
                            onOpenStreamUrl(trimmed)
                            streamUrlText = ""
                        }
                        showStreamDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ChalchitraColors.Primary, contentColor = ChalchitraColors.OnPrimary)
                ) { Text("Play", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showStreamDialog = false }) { Text("Cancel", color = ChalchitraColors.TextDim) }
            }
        )
    }

    permDeleteTarget?.let { entry ->
        AlertDialog(
            onDismissRequest = { permDeleteTarget = null },
            containerColor = ChalchitraColors.Surface,
            title = { Text("Delete Permanently?", color = ChalchitraColors.Error) },
            text = {
                Text(
                    "\"${entry.title}\" will be permanently deleted from your device (Android will ask to confirm for storage files).",
                    color = ChalchitraColors.TextDim,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteForever(entry)
                        permDeleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ChalchitraColors.Error, contentColor = ChalchitraColors.OnError)
                ) { Text("Delete Forever", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { permDeleteTarget = null }) { Text("Cancel", color = ChalchitraColors.TextDim) }
            }
        )
    }

    if (showEmptyBinConfirm) {
        AlertDialog(
            onDismissRequest = { showEmptyBinConfirm = false },
            containerColor = ChalchitraColors.Surface,
            title = { Text("Empty Recycle Bin?", color = ChalchitraColors.Error) },
            text = {
                Text(
                    "Permanently delete all ${recycleBin.size} item(s) from your device?",
                    color = ChalchitraColors.TextDim,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEmptyRecycleBin()
                        showEmptyBinConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ChalchitraColors.Error, contentColor = ChalchitraColors.OnError)
                ) { Text("Empty Bin", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyBinConfirm = false }) { Text("Cancel", color = ChalchitraColors.TextDim) }
            }
        )
    }

    addToPlaylistTarget?.let { entry ->
        AlertDialog(
            onDismissRequest = { addToPlaylistTarget = null },
            containerColor = ChalchitraColors.Surface,
            title = { Text("Add to Playlist", color = ChalchitraColors.Text) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (playlists.isEmpty()) {
                        Text("No playlists yet. Create one first!", color = ChalchitraColors.Outline, fontSize = 13.sp)
                    } else {
                        playlists.forEach { pl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ChalchitraColors.SurfaceHi)
                                    .bouncyClick {
                                        onAddToPlaylist(pl.id, entry)
                                        addToPlaylistTarget = null
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(ChalchitraIcons.Playlist, contentDescription = null, tint = ChalchitraColors.Secondary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(pl.name, color = ChalchitraColors.Text, fontSize = 13.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    addToPlaylistTarget = null
                    showCreatePlaylist = true
                }) { Text("+ New Playlist", color = ChalchitraColors.Primary) }
            },
            dismissButton = {
                TextButton(onClick = { addToPlaylistTarget = null }) { Text("Close", color = ChalchitraColors.TextDim) }
            }
        )
    }

    detailsTarget?.let { entry ->
        AlertDialog(
            onDismissRequest = { detailsTarget = null },
            containerColor = ChalchitraColors.Surface,
            title = { Text("Media Details", color = ChalchitraColors.Text) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(entry.title, color = ChalchitraColors.Text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    if (entry.folderName.isNotBlank()) Text("Folder: ${entry.folderName}", color = ChalchitraColors.TextDim, fontSize = 12.sp)
                    if (entry.width > 0 && entry.height > 0) Text("Resolution: ${entry.width}×${entry.height}", color = ChalchitraColors.TextDim, fontSize = 12.sp)
                    if (entry.durationSec > 0) Text("Duration: ${MediaUtils.formatDuration(entry.durationSec)}", color = ChalchitraColors.TextDim, fontSize = 12.sp)
                    if (entry.sizeBytes > 0) Text("Size: ${MediaUtils.formatBytes(entry.sizeBytes)}", color = ChalchitraColors.TextDim, fontSize = 12.sp)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        detailsTarget = null
                        onPlayEntry(entry, listOf(entry))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ChalchitraColors.Primary, contentColor = ChalchitraColors.OnPrimary)
                ) { Text("Play", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { detailsTarget = null }) { Text("Close", color = ChalchitraColors.TextDim) }
            }
        )
    }

    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            containerColor = ChalchitraColors.Surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Recent Playback", style = MaterialTheme.typography.titleMedium, color = ChalchitraColors.Text)
                if (recent.isEmpty()) {
                    Text("Nothing played yet.", color = ChalchitraColors.Outline, fontSize = 13.sp, modifier = Modifier.padding(vertical = 16.dp))
                } else {
                    recent.take(12).forEach { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ChalchitraColors.SurfaceHi)
                                .bouncyClick {
                                    showHistorySheet = false
                                    onPlayEntry(entry, recent)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(ChalchitraIcons.Play, contentDescription = null, tint = ChalchitraColors.Primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.title, color = ChalchitraColors.Text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (entry.durationSec > 0) Text(MediaUtils.formatDuration(entry.durationSec), color = ChalchitraColors.Outline, fontSize = 11.sp)
                            }
                            BouncyIconButton(onClick = {
                                showHistorySheet = false
                                onMoveToRecycleBin(entry)
                            }) {
                                Icon(ChalchitraIcons.Trash, contentDescription = "Trash", tint = ChalchitraColors.Error, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun HeaderSquareTileBtn(
    icon: ImageVector,
    desc: String,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) ChalchitraColors.Primary else ChalchitraColors.Surface)
            .border(1.dp, if (active) ChalchitraColors.Primary else ChalchitraColors.Border, RoundedCornerShape(10.dp))
            .bouncyClick(pressedScale = 0.88f, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = desc,
            tint = if (active) ChalchitraColors.OnPrimary else ChalchitraColors.TextDim,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun BentoVideoDashboard(
    totalVideos: Int,
    totalDuration: String,
    favCount: Int,
    folderCount: Int,
    lastEntry: MediaEntry?,
    onResume: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenFolders: () -> Unit,
) {
    val isDark = LocalChalchitraPalette.current.isDark
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(136.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Left tall main resume feature tile
        Column(
            modifier = Modifier
                .weight(1.45f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(18.dp))
                .background(ChalchitraColors.HeroBrush)
                .border(1.dp, ChalchitraColors.Primary.copy(alpha = 0.38f), RoundedCornerShape(18.dp))
                .bouncyClick(pressedScale = 0.96f, onClick = onResume)
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .background(ChalchitraColors.Primary)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        if (lastEntry != null) "RESUME" else "LIBRARY",
                        color = ChalchitraColors.OnPrimary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ChalchitraGradients.Prism),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(ChalchitraIcons.Play, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
            Column {
                Text(
                    lastEntry?.title ?: "$totalVideos Videos",
                    style = MaterialTheme.typography.titleMedium,
                    color = ChalchitraColors.Text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 14.5.sp
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    if (lastEntry != null) "Tap to keep watching" else "$totalDuration total",
                    color = ChalchitraColors.Outline,
                    fontSize = 10.5.sp
                )
            }
        }

        // Right stacked compact stat tiles
        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(15.dp))
                    .background(ChalchitraGradients.YuzuTile)
                    .bouncyClick(pressedScale = 0.94f, onClick = onOpenFavorites)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("$favCount", color = Color(0xFF06171A), fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Favorites", color = Color(0xFF0C2D33), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Icon(ChalchitraIcons.HeartFilled, contentDescription = null, tint = Color(0xFF06171A), modifier = Modifier.size(20.dp))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(15.dp))
                    .background(ChalchitraGradients.BambooTile)
                    .bouncyClick(pressedScale = 0.94f, onClick = onOpenFolders)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("$folderCount", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Folders", color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Icon(ChalchitraIcons.Folder, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun SegmentedTileToggle(
    selected: VideoSubTab,
    selectedFolder: String?,
    onSelect: (VideoSubTab) -> Unit,
    onClearFolder: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(ChalchitraColors.Surface)
                .border(1.dp, ChalchitraColors.Border, RoundedCornerShape(12.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            VideoSubTab.entries.forEach { st ->
                val active = selected == st
                val bgColor by animateColorAsState(
                    targetValue = if (active) ChalchitraColors.Primary else Color.Transparent,
                    animationSpec = tween(220),
                    label = "segBg"
                )
                val txtColor by animateColorAsState(
                    targetValue = if (active) ChalchitraColors.OnPrimary else ChalchitraColors.Outline,
                    animationSpec = tween(200),
                    label = "segTxt"
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(bgColor)
                        .bouncyClick(pressedScale = 0.90f) { onSelect(st) }
                        .padding(horizontal = 16.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = st.label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp,
                        color = txtColor
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = selectedFolder != null,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.82f),
            exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.82f)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(ChalchitraColors.Primary.copy(alpha = 0.16f))
                    .border(1.dp, ChalchitraColors.Primary, RoundedCornerShape(9.dp))
                    .bouncyClick(onClick = onClearFolder)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "${selectedFolder.orEmpty()} ×",
                    color = ChalchitraColors.Primary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TileFilterChip(
    label: String,
    selected: Boolean,
    accentBorder: Boolean = false,
    onClick: () -> Unit,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) ChalchitraColors.Primary else ChalchitraColors.Surface,
        animationSpec = tween(200),
        label = "chipBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            selected -> ChalchitraColors.Primary
            accentBorder -> ChalchitraColors.Secondary.copy(alpha = 0.55f)
            else -> ChalchitraColors.Border
        },
        animationSpec = tween(200),
        label = "chipBorder"
    )
    val txtColor by animateColorAsState(
        targetValue = if (selected) ChalchitraColors.OnPrimary else ChalchitraColors.TextDim,
        animationSpec = tween(180),
        label = "chipTxt"
    )
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .bouncyClick(pressedScale = 0.88f, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = txtColor
        )
    }
}

@Composable
private fun ContinueTileCard(
    entry: MediaEntry,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val context = LocalContext.current
    var thumb by remember(entry.uri) { mutableStateOf<Bitmap?>(ThumbnailCache.get(entry.uri)) }
    var removing by remember(entry.uri) { mutableStateOf(false) }
    val exitScale by animateFloatAsState(
        targetValue = if (removing) 0.78f else 1f,
        animationSpec = tween(190),
        label = "cwExitScale"
    )
    val exitAlpha by animateFloatAsState(
        targetValue = if (removing) 0f else 1f,
        animationSpec = tween(180),
        label = "cwExitAlpha"
    )
    LaunchedEffect(removing) {
        if (removing) {
            delay(185L)
            onRemove()
        }
    }
    LaunchedEffect(entry.uri) {
        if (thumb == null) thumb = withContext(Dispatchers.IO) { ThumbnailCache.load(context, entry.uri) }
    }
    val progress = if (entry.durationSec > 0) (entry.lastPosSec.toFloat() / entry.durationSec.toFloat()).coerceIn(0f, 1f) else 0f

    Column(
        modifier = modifier
            .width(166.dp)
            .graphicsLayer {
                scaleX = exitScale
                scaleY = exitScale
                alpha = exitAlpha
            }
            .clip(RoundedCornerShape(14.dp))
            .background(ChalchitraColors.Surface)
            .border(1.dp, ChalchitraColors.BorderHi, RoundedCornerShape(14.dp))
            .bouncyClick(enabled = !removing, pressedScale = 0.95f, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .background(ChalchitraColors.SurfaceHi)
        ) {
            if (thumb != null) {
                Image(bitmap = thumb!!.asImageBitmap(), contentDescription = entry.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Icon(
                    ChalchitraIcons.VideoTab,
                    contentDescription = null,
                    tint = ChalchitraColors.Outline.copy(alpha = 0.35f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(44.dp)
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xC8101115))
                    .border(1.dp, ChalchitraColors.Lemon.copy(alpha = 0.75f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(ChalchitraIcons.Play, contentDescription = null, tint = ChalchitraColors.Lemon, modifier = Modifier.size(16.dp))
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(24.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(0xB8101115))
                    .bouncyClick(enabled = !removing, pressedScale = 0.78f) { removing = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    ChalchitraIcons.Close,
                    contentDescription = "Remove from Continue Watching",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(Color(0x88000000))
            ) {
                Box(modifier = Modifier.fillMaxWidth(progress).height(4.dp).background(ChalchitraGradients.PrismHorizontal))
            }
        }
        Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)) {
            Text(entry.title, color = ChalchitraColors.Text, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("At ${MediaUtils.formatDuration(entry.lastPosSec)}", color = ChalchitraColors.Primary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun BentoSpaceTile(
    title: String,
    meta: String,
    gradient: Brush,
    icon: ImageVector,
    darkInk: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val fg = if (darkInk) Color(0xFF06171A) else Color.White
    val fgSub = if (darkInk) Color(0xFF0C2D33) else Color.White.copy(alpha = 0.85f)
    val iconBg = if (darkInk) Color(0x2206171A) else Color.White.copy(alpha = 0.22f)

    Column(
        modifier = modifier
            .height(114.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(gradient)
            .bouncyClick(pressedScale = 0.94f, onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
        }
        Column {
            Text(title, color = fg, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            Text(meta, color = fgSub, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}

@Composable
private fun StudioResBadge(tag: MediaUtils.ResolutionTag, modifier: Modifier = Modifier) {
    // Crisp solid geometric corner broadcast stamp — completely different from VLC & dot-pills!
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(bottomEnd = 8.dp))
            .background(Color(tag.bgHex))
            .padding(horizontal = 7.dp, vertical = 2.5.dp)
    ) {
        Text(
            text = tag.label,
            color = Color(tag.fgHex),
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.7.sp
        )
    }
}

@Composable
private fun VideoTileCard(
    entry: MediaEntry,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onDetails: () -> Unit,
    onShare: () -> Unit,
    onMoveToBin: () -> Unit,
) {
    val context = LocalContext.current
    var thumb by remember(entry.uri) { mutableStateOf<Bitmap?>(ThumbnailCache.get(entry.uri)) }
    var menuOpen by remember { mutableStateOf(false) }

    LaunchedEffect(entry.uri) {
        if (thumb == null) thumb = withContext(Dispatchers.IO) { ThumbnailCache.load(context, entry.uri) }
    }

    val resTag = remember(entry.width, entry.height) { MediaUtils.resolutionTag(entry.width, entry.height) }
    val progress = remember(entry.lastPosSec, entry.durationSec) {
        if (entry.durationSec > 0 && entry.lastPosSec >= 10) (entry.lastPosSec.toFloat() / entry.durationSec.toFloat()).coerceIn(0f, 1f) else 0f
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ChalchitraColors.Surface)
            .border(1.dp, ChalchitraColors.Border, RoundedCornerShape(14.dp))
            .bouncyClick(pressedScale = 0.95f, onClick = onPlay)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10.5f)
                .background(ChalchitraColors.SurfaceHi)
        ) {
            if (thumb != null) {
                Image(bitmap = thumb!!.asImageBitmap(), contentDescription = entry.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(ChalchitraIcons.VideoTab, contentDescription = null, tint = ChalchitraColors.Outline, modifier = Modifier.size(28.dp))
                }
            }

            // Sharp corner studio stamp flush to top-left corner
            if (resTag != null) {
                StudioResBadge(tag = resTag, modifier = Modifier.align(Alignment.TopStart))
            }

            // Bottom-left duration tag
            if (entry.durationSec > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xC80C0D12))
                        .padding(horizontal = 5.dp, vertical = 1.5.dp)
                ) {
                    Text(
                        MediaUtils.formatDuration(entry.durationSec),
                        color = Color.White,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Bottom-right favorite square tile button
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(26.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(0xC20C0D12))
                    .bouncyClick(pressedScale = 0.8f, onClick = onToggleFavorite),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (isFavorite) ChalchitraIcons.HeartFilled else ChalchitraIcons.HeartOutline,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) ChalchitraColors.Yuzu else Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }

            Box(modifier = Modifier.align(Alignment.TopEnd)) {
                BouncyIconButton(onClick = { menuOpen = true }, modifier = Modifier.size(30.dp)) {
                    Icon(ChalchitraIcons.MoreVert, contentDescription = "Options", tint = Color.White, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, containerColor = ChalchitraColors.SurfaceTop) {
                    DropdownMenuItem(text = { Text("Play", color = ChalchitraColors.Text) }, onClick = { menuOpen = false; onPlay() })
                    DropdownMenuItem(text = { Text(if (isFavorite) "Remove Favorite" else "Add to Favorites", color = ChalchitraColors.Primary) }, onClick = { menuOpen = false; onToggleFavorite() })
                    DropdownMenuItem(text = { Text("Add to Playlist", color = ChalchitraColors.Text) }, onClick = { menuOpen = false; onAddToPlaylist() })
                    DropdownMenuItem(text = { Text("Share", color = ChalchitraColors.Secondary) }, onClick = { menuOpen = false; onShare() })
                    DropdownMenuItem(text = { Text("Details", color = ChalchitraColors.Text) }, onClick = { menuOpen = false; onDetails() })
                    DropdownMenuItem(text = { Text("Move to Recycle Bin", color = ChalchitraColors.Error) }, onClick = { menuOpen = false; onMoveToBin() })
                }
            }

            if (progress > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .background(Color(0x70000000))
                ) {
                    Box(modifier = Modifier.fillMaxWidth(progress).height(3.5.dp).background(ChalchitraGradients.PrismHorizontal))
                }
            }
        }

        Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp)) {
            Text(entry.title, color = ChalchitraColors.Text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(entry.folderName, color = ChalchitraColors.Outline, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun VideoStripCard(
    entry: MediaEntry,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onDetails: () -> Unit,
    onShare: () -> Unit,
    onMoveToBin: () -> Unit,
) {
    val context = LocalContext.current
    var thumb by remember(entry.uri) { mutableStateOf<Bitmap?>(ThumbnailCache.get(entry.uri)) }
    var menuOpen by remember { mutableStateOf(false) }
    LaunchedEffect(entry.uri) {
        if (thumb == null) thumb = withContext(Dispatchers.IO) { ThumbnailCache.load(context, entry.uri) }
    }
    val resTag = remember(entry.width, entry.height) { MediaUtils.resolutionTag(entry.width, entry.height) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ChalchitraColors.Surface)
            .border(1.dp, ChalchitraColors.Border, RoundedCornerShape(14.dp))
            .bouncyClick(pressedScale = 0.97f, onClick = onPlay)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(106.dp)
                .height(66.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ChalchitraColors.SurfaceHi)
        ) {
            if (thumb != null) {
                Image(bitmap = thumb!!.asImageBitmap(), contentDescription = entry.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Icon(ChalchitraIcons.VideoTab, contentDescription = null, tint = ChalchitraColors.Outline, modifier = Modifier.align(Alignment.Center).size(22.dp))
            }
            if (resTag != null) {
                StudioResBadge(tag = resTag, modifier = Modifier.align(Alignment.TopStart))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(entry.title, color = ChalchitraColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(3.dp))
            Text(
                buildString {
                    if (entry.durationSec > 0) append(MediaUtils.formatDuration(entry.durationSec))
                    if (entry.folderName.isNotBlank()) { if (isNotEmpty()) append(" · "); append(entry.folderName) }
                },
                color = ChalchitraColors.Outline,
                fontSize = 11.sp,
                maxLines = 1
            )
        }
        BouncyIconButton(onClick = onToggleFavorite, modifier = Modifier.size(34.dp)) {
            Icon(
                if (isFavorite) ChalchitraIcons.HeartFilled else ChalchitraIcons.HeartOutline,
                contentDescription = "Favorite",
                tint = if (isFavorite) ChalchitraColors.Primary else ChalchitraColors.Outline,
                modifier = Modifier.size(18.dp)
            )
        }
        Box {
            BouncyIconButton(onClick = { menuOpen = true }, modifier = Modifier.size(34.dp)) {
                Icon(ChalchitraIcons.MoreVert, contentDescription = "Options", tint = ChalchitraColors.TextDim, modifier = Modifier.size(18.dp))
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, containerColor = ChalchitraColors.SurfaceTop) {
                DropdownMenuItem(text = { Text("Add to Playlist", color = ChalchitraColors.Text) }, onClick = { menuOpen = false; onAddToPlaylist() })
                DropdownMenuItem(text = { Text("Share", color = ChalchitraColors.Secondary) }, onClick = { menuOpen = false; onShare() })
                DropdownMenuItem(text = { Text("Details", color = ChalchitraColors.Text) }, onClick = { menuOpen = false; onDetails() })
                DropdownMenuItem(text = { Text("Move to Recycle Bin", color = ChalchitraColors.Error) }, onClick = { menuOpen = false; onMoveToBin() })
            }
        }
    }
}

@Composable
private fun AudioListRow(
    entry: MediaEntry,
    isPlayingNow: Boolean,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onDetails: () -> Unit,
    onShare: () -> Unit,
    onMoveToBin: () -> Unit,
) {
    val context = LocalContext.current
    var art by remember(entry.uri) { mutableStateOf<Bitmap?>(AudioArtCache.get(entry.uri)) }
    var menuOpen by remember { mutableStateOf(false) }
    LaunchedEffect(entry.uri) {
        if (art == null) art = withContext(Dispatchers.IO) { AudioArtCache.load(context, entry.uri) }
    }
    val grad = listOf(
        ChalchitraGradients.LemongrassTile,
        ChalchitraGradients.BambooTile,
        ChalchitraGradients.YuzuTile,
    )[entry.title.hashCode().and(Int.MAX_VALUE) % 3]

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isPlayingNow) ChalchitraColors.Primary.copy(alpha = 0.12f) else ChalchitraColors.Surface)
            .border(1.dp, if (isPlayingNow) ChalchitraColors.Primary.copy(alpha = 0.55f) else ChalchitraColors.Border, RoundedCornerShape(14.dp))
            .bouncyClick(pressedScale = 0.97f, onClick = onPlay)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(grad),
            contentAlignment = Alignment.Center
        ) {
            if (art != null) {
                Image(bitmap = art!!.asImageBitmap(), contentDescription = entry.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Icon(ChalchitraIcons.AudioTab, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                entry.title,
                color = if (isPlayingNow) ChalchitraColors.Primary else ChalchitraColors.Text,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (entry.fileExt.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(ChalchitraColors.Primary.copy(alpha = 0.14f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(entry.fileExt, color = ChalchitraColors.Primary, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Text(
                    buildString {
                        append(entry.artist.ifBlank { "Music" })
                        if (entry.durationSec > 0) append(" · ${MediaUtils.formatDuration(entry.durationSec)}")
                    },
                    color = ChalchitraColors.Outline,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        BouncyIconButton(onClick = onToggleFavorite, modifier = Modifier.size(34.dp)) {
            Icon(
                if (isFavorite) ChalchitraIcons.HeartFilled else ChalchitraIcons.HeartOutline,
                contentDescription = "Favorite",
                tint = if (isFavorite) ChalchitraColors.Primary else ChalchitraColors.Outline,
                modifier = Modifier.size(18.dp)
            )
        }
        Box {
            BouncyIconButton(onClick = { menuOpen = true }, modifier = Modifier.size(34.dp)) {
                Icon(ChalchitraIcons.MoreVert, contentDescription = "Options", tint = ChalchitraColors.TextDim, modifier = Modifier.size(18.dp))
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, containerColor = ChalchitraColors.SurfaceTop) {
                DropdownMenuItem(text = { Text("Play Now", color = ChalchitraColors.Text) }, onClick = { menuOpen = false; onPlay() })
                DropdownMenuItem(text = { Text("Play Next", color = ChalchitraColors.Primary) }, onClick = { menuOpen = false; onPlayNext() })
                DropdownMenuItem(text = { Text("Add to Queue", color = ChalchitraColors.Text) }, onClick = { menuOpen = false; onAddToQueue() })
                DropdownMenuItem(text = { Text("Add to Playlist", color = ChalchitraColors.Text) }, onClick = { menuOpen = false; onAddToPlaylist() })
                DropdownMenuItem(text = { Text("Share", color = ChalchitraColors.Secondary) }, onClick = { menuOpen = false; onShare() })
                DropdownMenuItem(text = { Text("Details", color = ChalchitraColors.Text) }, onClick = { menuOpen = false; onDetails() })
                DropdownMenuItem(text = { Text("Move to Recycle Bin", color = ChalchitraColors.Error) }, onClick = { menuOpen = false; onMoveToBin() })
            }
        }
    }
}

@Composable
private fun AudioTileCard(
    entry: MediaEntry,
    isPlayingNow: Boolean,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShare: () -> Unit,
    onMoveToBin: () -> Unit,
) {
    val context = LocalContext.current
    var art by remember(entry.uri) { mutableStateOf<Bitmap?>(AudioArtCache.get(entry.uri)) }
    var menuOpen by remember { mutableStateOf(false) }
    LaunchedEffect(entry.uri) {
        if (art == null) art = withContext(Dispatchers.IO) { AudioArtCache.load(context, entry.uri) }
    }
    val grad = listOf(
        ChalchitraGradients.LemongrassTile,
        ChalchitraGradients.BambooTile,
        ChalchitraGradients.YuzuTile,
    )[entry.title.hashCode().and(Int.MAX_VALUE) % 3]
    val darkOnArt = art == null && grad == ChalchitraGradients.YuzuTile

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ChalchitraColors.Surface)
            .border(1.dp, if (isPlayingNow) ChalchitraColors.Primary else ChalchitraColors.Border, RoundedCornerShape(14.dp))
            .bouncyClick(pressedScale = 0.94f, onClick = onPlay)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .background(grad)
        ) {
            if (art != null) {
                Image(bitmap = art!!.asImageBitmap(), contentDescription = entry.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Icon(
                    ChalchitraIcons.AudioTab,
                    contentDescription = null,
                    tint = if (darkOnArt) Color(0xFF06171A) else Color.White,
                    modifier = Modifier.align(Alignment.Center).size(38.dp)
                )
            }
            if (entry.fileExt.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xB80C0D12))
                        .padding(horizontal = 5.dp, vertical = 1.5.dp)
                ) {
                    Text(entry.fileExt, color = ChalchitraColors.Lemon, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            if (entry.durationSec > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0x9E0C0D12))
                        .padding(horizontal = 5.dp, vertical = 1.5.dp)
                ) {
                    Text(MediaUtils.formatDuration(entry.durationSec), color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(26.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(0x9E0C0D12))
                    .bouncyClick(pressedScale = 0.8f, onClick = onToggleFavorite),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (isFavorite) ChalchitraIcons.HeartFilled else ChalchitraIcons.HeartOutline,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) ChalchitraColors.Yuzu else Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
            Box(modifier = Modifier.align(Alignment.TopEnd).padding(2.dp)) {
                BouncyIconButton(onClick = { menuOpen = true }, modifier = Modifier.size(26.dp)) {
                    Icon(ChalchitraIcons.MoreVert, contentDescription = "More", tint = if (darkOnArt) Color(0xFF06171A) else Color.White, modifier = Modifier.size(16.dp))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, containerColor = ChalchitraColors.SurfaceTop) {
                    DropdownMenuItem(text = { Text("Play Now", color = ChalchitraColors.Text) }, onClick = { menuOpen = false; onPlay() })
                    DropdownMenuItem(text = { Text("Play Next", color = ChalchitraColors.Primary) }, onClick = { menuOpen = false; onPlayNext() })
                    DropdownMenuItem(text = { Text("Add to Queue", color = ChalchitraColors.Text) }, onClick = { menuOpen = false; onAddToQueue() })
                    DropdownMenuItem(text = { Text("Add to Playlist", color = ChalchitraColors.Text) }, onClick = { menuOpen = false; onAddToPlaylist() })
                    DropdownMenuItem(text = { Text("Share", color = ChalchitraColors.Secondary) }, onClick = { menuOpen = false; onShare() })
                    DropdownMenuItem(text = { Text("Move to Recycle Bin", color = ChalchitraColors.Error) }, onClick = { menuOpen = false; onMoveToBin() })
                }
            }
        }
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                entry.title,
                color = if (isPlayingNow) ChalchitraColors.Primary else ChalchitraColors.Text,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(entry.artist.ifBlank { "Audio" }, color = ChalchitraColors.Outline, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun RecycleBinView(
    items: List<MediaEntry>,
    onRestore: (MediaEntry) -> Unit,
    onDeleteForever: (MediaEntry) -> Unit,
) {
    if (items.isEmpty()) {
        EmptyStateCard("Recycle Bin is empty", "Media moved to trash from Video or Audio appears here.")
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(items, key = { "bin_${it.uri}" }) { entry ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ChalchitraColors.Surface)
                    .border(1.dp, ChalchitraColors.Border, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ChalchitraColors.Error.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (entry.isAudio) ChalchitraIcons.AudioTab else ChalchitraIcons.VideoTab,
                        contentDescription = null,
                        tint = ChalchitraColors.Error,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(entry.title, color = ChalchitraColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val meta = buildString {
                        if (entry.sizeBytes > 0) append(MediaUtils.formatBytes(entry.sizeBytes))
                        if (entry.deletedAtMs > 0) {
                            if (isNotEmpty()) append(" · ")
                            append(MediaUtils.formatRelativeDate(entry.deletedAtMs))
                        }
                    }
                    if (meta.isNotEmpty()) Text(meta, color = ChalchitraColors.Outline, fontSize = 11.sp)
                }
                BouncyIconButton(onClick = { onRestore(entry) }) {
                    Icon(ChalchitraIcons.Restore, contentDescription = "Restore", tint = ChalchitraColors.Primary, modifier = Modifier.size(20.dp))
                }
                BouncyIconButton(onClick = { onDeleteForever(entry) }) {
                    Icon(ChalchitraIcons.Trash, contentDescription = "Delete Forever", tint = ChalchitraColors.Error, modifier = Modifier.size(19.dp))
                }
            }
        }
    }
}

@Composable
private fun ActionTile(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(ChalchitraColors.Surface)
            .border(1.dp, ChalchitraColors.Border, RoundedCornerShape(15.dp))
            .bouncyClick(pressedScale = 0.97f, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = ChalchitraColors.Text)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ChalchitraColors.Outline)
        }
    }
}

@Composable
private fun PermissionPromptCard(
    title: String,
    body: String,
    onGrant: () -> Unit,
    onOpenPicker: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val isDark = LocalChalchitraPalette.current.isDark
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(ChalchitraColors.HeroBrush)
                .border(1.dp, ChalchitraColors.Primary.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            ChalchitraLogo(size = 54.dp)
            Text(title, style = MaterialTheme.typography.titleMedium, color = ChalchitraColors.Text)
            Text(body, style = MaterialTheme.typography.bodySmall, color = ChalchitraColors.TextDim)
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ChalchitraGradients.Prism)
                    .bouncyClick(onClick = onGrant)
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Grant Media Access", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            }
            OutlinedButton(onClick = onOpenPicker, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Text("Use File Picker Instead", color = ChalchitraColors.Text)
            }
            TextButton(onClick = onOpenSettings) {
                Text("Open App Settings", color = ChalchitraColors.Outline, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun EmptyStateCard(title: String, subtitle: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp, horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = ChalchitraColors.TextDim)
            Spacer(Modifier.height(6.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ChalchitraColors.Outline)
        }
    }
}
