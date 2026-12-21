package space.airsilo.chalchitra.ui

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import space.airsilo.chalchitra.model.MediaEntry
import space.airsilo.chalchitra.model.MusicUiState
import space.airsilo.chalchitra.model.Playlist
import space.airsilo.chalchitra.model.RepeatMode
import space.airsilo.chalchitra.player.ChalchitraMusicPlayer
import space.airsilo.chalchitra.theme.ChalchitraColors
import space.airsilo.chalchitra.theme.ChalchitraGradients
import space.airsilo.chalchitra.theme.LocalChalchitraPalette
import space.airsilo.chalchitra.util.AudioArtCache
import space.airsilo.chalchitra.util.LrcParser
import space.airsilo.chalchitra.util.LyricLine
import space.airsilo.chalchitra.util.MediaUtils

private enum class MusicSheet { NONE, QUEUE, EQ, SLEEP, PLAYLIST }

/**
 * Floating Spotify-style Mini Music Player bar docked above the bottom nav bar.
 */
@Composable
fun MiniMusicPlayerBar(
    state: MusicUiState,
    isFavorite: Boolean,
    onExpand: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = state.current ?: return
    val context = LocalContext.current
    var art by remember(track.uri) { mutableStateOf<Bitmap?>(AudioArtCache.get(track.uri)) }
    LaunchedEffect(track.uri) {
        if (art == null) art = withContext(Dispatchers.IO) { AudioArtCache.load(context, track.uri) }
    }
    val progress = if (state.durationSec > 0) {
        (state.positionSec.toFloat() / state.durationSec.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(ChalchitraColors.SurfaceTop)
            .border(1.dp, ChalchitraColors.Primary.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
            .bouncyClick(pressedScale = 0.98f, onClick = onExpand)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 4.dp, top = 7.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ChalchitraGradients.BambooTile),
                contentAlignment = Alignment.Center
            ) {
                if (art != null) {
                    Image(
                        bitmap = art!!.asImageBitmap(),
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(ChalchitraIcons.AudioTab, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    track.title,
                    color = ChalchitraColors.Text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    buildString {
                        append(track.artist.ifBlank { "Music" })
                        if (track.fileExt.isNotBlank()) append(" · ${track.fileExt}")
                    },
                    color = ChalchitraColors.Outline,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BouncyIconButton(onClick = onToggleFavorite, modifier = Modifier.size(34.dp)) {
                Icon(
                    if (isFavorite) ChalchitraIcons.HeartFilled else ChalchitraIcons.HeartOutline,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) ChalchitraColors.Primary else ChalchitraColors.TextDim,
                    modifier = Modifier.size(18.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ChalchitraGradients.Prism)
                    .bouncyClick(pressedScale = 0.85f, onClick = onTogglePlay),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (state.isPlaying) ChalchitraIcons.Pause else ChalchitraIcons.Play,
                    contentDescription = if (state.isPlaying) "Pause" else "Play",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            BouncyIconButton(onClick = onNext, modifier = Modifier.size(32.dp)) {
                Icon(ChalchitraIcons.SkipNext, contentDescription = "Next", tint = ChalchitraColors.Text, modifier = Modifier.size(19.dp))
            }
            BouncyIconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                Icon(ChalchitraIcons.Close, contentDescription = "Close", tint = ChalchitraColors.Outline, modifier = Modifier.size(15.dp))
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .background(ChalchitraColors.Border)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(2.5.dp)
                    .background(ChalchitraGradients.PrismHorizontal)
            )
        }
    }
}

/**
 * Full-screen dedicated native Music Player (Spotify-inspired + Lemongrass aesthetic).
 */
private fun extractDominantColor(bmp: Bitmap?, fallback: Color, isDark: Boolean): Color {
    if (bmp == null) return fallback
    return runCatching {
        val tiny = Bitmap.createScaledBitmap(bmp, 12, 12, true)
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var weightSum = 0L
        for (y in 0 until tiny.height) {
            for (x in 0 until tiny.width) {
                val px = tiny.getPixel(x, y)
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                val maxC = maxOf(r, g, b)
                val minC = minOf(r, g, b)
                val sat = maxC - minC
                val w = 1L + (sat / 16)
                rSum += r * w
                gSum += g * w
                bSum += b * w
                weightSum += w
            }
        }
        if (weightSum <= 0L) return fallback
        val r = (rSum / weightSum).toFloat() / 255f
        val g = (gSum / weightSum).toFloat() / 255f
        val b = (bSum / weightSum).toFloat() / 255f
        if (isDark) {
            Color(r * 0.42f, g * 0.42f, b * 0.42f, 1f)
        } else {
            Color(0.68f + r * 0.30f, 0.68f + g * 0.30f, 0.68f + b * 0.30f, 1f)
        }
    }.getOrDefault(fallback)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicPlayerScreen(
    musicPlayer: ChalchitraMusicPlayer,
    state: MusicUiState,
    favorites: Set<String>,
    playlists: List<Playlist>,
    onToggleFavorite: (String) -> Unit,
    onAddToPlaylist: (String, MediaEntry) -> Unit,
    onShareTrack: (MediaEntry) -> Unit,
    onCollapse: () -> Unit,
) {
    val track = state.current ?: return
    val isDark = LocalChalchitraPalette.current.isDark
    val context = LocalContext.current
    var art by remember(track.uri) { mutableStateOf<Bitmap?>(AudioArtCache.get(track.uri)) }
    var lyrics by remember(track.uri) { mutableStateOf<List<LyricLine>>(emptyList()) }
    var showLyrics by remember(track.uri) { mutableStateOf(false) }
    LaunchedEffect(track.uri) {
        if (art == null) art = withContext(Dispatchers.IO) { AudioArtCache.load(context, track.uri) }
        lyrics = withContext(Dispatchers.IO) { LrcParser.loadForAudio(context, track.uri) }
    }

    var dragging by remember { mutableStateOf(false) }
    var dragPos by remember { mutableFloatStateOf(0f) }
    var activeSheet by remember { mutableStateOf(MusicSheet.NONE) }
    var showDetails by remember { mutableStateOf(false) }

    val artScale by animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0.9f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "musicArtScale"
    )
    val isFav = track.uri in favorites
    val defaultTint = if (isDark) Color(0xFF281C4D) else Color(0xFFE6DFFF)
    val targetTint = remember(art, isDark) { extractDominantColor(art, defaultTint, isDark) }
    val backdropTop by animateColorAsState(
        targetValue = targetTint,
        animationSpec = tween(650),
        label = "musicDynamicBackdrop"
    )
    val bgBrush = if (isDark) {
        Brush.verticalGradient(listOf(backdropTop, Color(0xFF141122), Color(0xFF0D0C14)))
    } else {
        Brush.verticalGradient(listOf(backdropTop, Color(0xFFF5F3FF), Color(0xFFFFFFFF)))
    }
    val artGradient = remember(track.title) {
        listOf(
            ChalchitraGradients.LemongrassTile,
            ChalchitraGradients.BambooTile,
            ChalchitraGradients.YuzuTile,
        )[track.title.hashCode().and(Int.MAX_VALUE) % 3]
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BouncyIconButton(onClick = onCollapse) {
                Icon(
                    ChalchitraIcons.Back,
                    contentDescription = "Collapse",
                    tint = ChalchitraColors.Text,
                    modifier = Modifier.rotate(-90f)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "NOW PLAYING",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.4.sp,
                    color = ChalchitraColors.Outline
                )
                if (track.fileExt.isNotBlank()) {
                    Text(
                        text = track.fileExt,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = ChalchitraColors.Primary
                    )
                }
            }
            BouncyIconButton(onClick = { showDetails = true }) {
                Icon(ChalchitraIcons.Info, contentDescription = "Track Info", tint = ChalchitraColors.TextDim, modifier = Modifier.size(20.dp))
            }
        }

        Spacer(Modifier.weight(0.6f))

        // Hero Album Art Preview Card <-> Synced .lrc Lyrics View (tap to switch)
        AnimatedContent(
            targetState = showLyrics,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
            label = "artLyricsToggle"
        ) { showingLyrics ->
            if (showingLyrics) {
                val lyricsListState = rememberLazyListState()
                val activeLineIdx = remember(lyrics, state.positionSec) {
                    LrcParser.currentIndex(lyrics, state.positionSec)
                }
                LaunchedEffect(activeLineIdx) {
                    if (activeLineIdx >= 0) {
                        lyricsListState.animateScrollToItem((activeLineIdx - 2).coerceAtLeast(0))
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.94f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(if (isDark) Color(0x660C0D12) else Color(0x88FFFFFF))
                        .border(1.dp, ChalchitraColors.Primary.copy(alpha = 0.25f), RoundedCornerShape(24.dp))
                        .bouncyClick(pressedScale = 0.99f) { showLyrics = false }
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (lyrics.isEmpty()) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(ChalchitraIcons.AudioTab, contentDescription = null, tint = ChalchitraColors.Outline, modifier = Modifier.size(34.dp))
                            Spacer(Modifier.height(10.dp))
                            Text("No synced .lrc lyrics found", color = ChalchitraColors.Text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Place a matching .lrc file beside this song.",
                                color = ChalchitraColors.Outline,
                                fontSize = 11.5.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            state = lyricsListState,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(lyrics) { idx, line ->
                                val active = idx == activeLineIdx
                                Text(
                                    text = line.text,
                                    color = if (active) ChalchitraColors.Primary else ChalchitraColors.TextDim.copy(alpha = 0.55f),
                                    fontSize = if (active) 18.sp else 14.sp,
                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .bouncyClick(pressedScale = 0.97f) {
                                            musicPlayer.seekTo(line.timeSec.toLong())
                                        }
                                        .padding(vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .aspectRatio(1f)
                        .graphicsLayer {
                            scaleX = artScale
                            scaleY = artScale
                        }
                        .shadow(22.dp, RoundedCornerShape(26.dp), ambientColor = ChalchitraColors.Lemon.copy(alpha = 0.25f))
                        .clip(RoundedCornerShape(26.dp))
                        .background(artGradient)
                        .bouncyClick(pressedScale = 0.96f) { showLyrics = true },
                    contentAlignment = Alignment.Center
                ) {
                    if (art != null) {
                        Image(
                            bitmap = art!!.asImageBitmap(),
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            ChalchitraIcons.AudioTab,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(86.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.weight(0.8f))

        // Title + Artist + Favorite
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = ChalchitraColors.Text,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = track.artist.ifBlank { "Unknown Artist" },
                    color = ChalchitraColors.Outline,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BouncyIconButton(onClick = { onToggleFavorite(track.uri) }) {
                Icon(
                    if (isFav) ChalchitraIcons.HeartFilled else ChalchitraIcons.HeartOutline,
                    contentDescription = "Favorite",
                    tint = if (isFav) ChalchitraColors.Primary else ChalchitraColors.TextDim,
                    modifier = Modifier.size(25.dp)
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Seek Slider
        val dur = state.durationSec.coerceAtLeast(1L).toFloat()
        val cur = if (dragging) dragPos else state.positionSec.toFloat().coerceIn(0f, dur)
        Slider(
            value = cur,
            onValueChange = {
                dragging = true
                dragPos = it
            },
            onValueChangeFinished = {
                musicPlayer.seekTo(dragPos.toLong())
                dragging = false
            },
            valueRange = 0f..dur,
            colors = SliderDefaults.colors(
                thumbColor = ChalchitraColors.Primary,
                activeTrackColor = ChalchitraColors.Primary,
                inactiveTrackColor = ChalchitraColors.BorderHi
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(MediaUtils.formatDuration(cur.toLong()), style = MaterialTheme.typography.labelSmall, color = ChalchitraColors.Outline)
            Text(MediaUtils.formatDuration(state.durationSec), style = MaterialTheme.typography.labelSmall, color = ChalchitraColors.Outline)
        }

        Spacer(Modifier.height(16.dp))

        // Transport Deck (Shuffle · Prev · Play/Pause · Next · Repeat)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (state.isShuffle) ChalchitraColors.Primary.copy(alpha = 0.16f) else Color.Transparent)
                    .bouncyClick(pressedScale = 0.85f) { musicPlayer.toggleShuffle() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    ChalchitraIcons.Shuffle,
                    contentDescription = if (state.isShuffle) "Shuffle On" else "Shuffle Off",
                    tint = if (state.isShuffle) ChalchitraColors.Primary else ChalchitraColors.Outline,
                    modifier = Modifier.size(21.dp)
                )
            }
            BouncyIconButton(onClick = { musicPlayer.skipPrev() }, modifier = Modifier.size(50.dp)) {
                Icon(ChalchitraIcons.SkipPrev, contentDescription = "Previous", tint = ChalchitraColors.Text, modifier = Modifier.size(30.dp))
            }
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .shadow(16.dp, RoundedCornerShape(22.dp), ambientColor = ChalchitraColors.Lemon.copy(alpha = 0.4f))
                    .clip(RoundedCornerShape(22.dp))
                    .background(ChalchitraGradients.Prism)
                    .bouncyClick(pressedScale = 0.88f) { musicPlayer.togglePlayPause() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (state.isPlaying) ChalchitraIcons.Pause else ChalchitraIcons.Play,
                    contentDescription = if (state.isPlaying) "Pause" else "Play",
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
            BouncyIconButton(onClick = { musicPlayer.skipNext() }, modifier = Modifier.size(50.dp)) {
                Icon(ChalchitraIcons.SkipNext, contentDescription = "Next", tint = ChalchitraColors.Text, modifier = Modifier.size(30.dp))
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (state.repeatMode != RepeatMode.OFF) ChalchitraColors.Primary.copy(alpha = 0.16f) else Color.Transparent)
                    .bouncyClick(pressedScale = 0.85f) { musicPlayer.cycleRepeat() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (state.repeatMode == RepeatMode.ONE) ChalchitraIcons.RepeatOne else ChalchitraIcons.Repeat,
                    contentDescription = "Repeat: ${state.repeatMode.label}",
                    tint = if (state.repeatMode != RepeatMode.OFF) ChalchitraColors.Primary else ChalchitraColors.Outline,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        Spacer(Modifier.height(22.dp))

        // Bottom Utility Bar: Equalizer · Queue · Sleep Timer · Playlist
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            MusicToolChip(
                icon = ChalchitraIcons.AudioTab,
                label = if (showLyrics) "Art" else "Lyrics",
                active = showLyrics || lyrics.isNotEmpty(),
                onClick = { showLyrics = !showLyrics }
            )
            MusicToolChip(
                icon = ChalchitraIcons.Tune,
                label = if (state.eqEnabled) "EQ On" else "EQ",
                active = state.eqEnabled,
                onClick = { activeSheet = MusicSheet.EQ }
            )
            MusicToolChip(
                icon = ChalchitraIcons.Playlist,
                label = "Queue (${state.queue.size})",
                active = false,
                onClick = { activeSheet = MusicSheet.QUEUE }
            )
            MusicToolChip(
                icon = ChalchitraIcons.Timer,
                label = if (state.sleepRemainingSec > 0) MediaUtils.formatDuration(state.sleepRemainingSec.toLong()) else "Sleep",
                active = state.sleepRemainingSec > 0,
                onClick = { activeSheet = MusicSheet.SLEEP }
            )
            MusicToolChip(
                icon = ChalchitraIcons.Plus,
                label = "Playlist",
                active = false,
                onClick = { activeSheet = MusicSheet.PLAYLIST }
            )
        }
    }

    // ---- Sheets ----
    if (activeSheet != MusicSheet.NONE) {
        ModalBottomSheet(
            onDismissRequest = { activeSheet = MusicSheet.NONE },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = ChalchitraColors.Surface
        ) {
            when (activeSheet) {
                MusicSheet.EQ -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                            .navigationBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("5-Band Equalizer", style = MaterialTheme.typography.titleMedium, color = ChalchitraColors.Text)
                            Switch(
                                checked = state.eqEnabled,
                                onCheckedChange = { musicPlayer.setEqEnabled(it) },
                                colors = SwitchDefaults.colors(checkedTrackColor = ChalchitraColors.Primary)
                            )
                        }
                        if (!state.eqAvailable) {
                            Text(
                                "Hardware EQ attaches once audio starts playing (or isn't exposed by this device).",
                                color = ChalchitraColors.Outline,
                                fontSize = 12.sp
                            )
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            musicPlayer.eqPresets.forEachIndexed { idx, (name, _) ->
                                val sel = state.eqPresetIdx == idx && state.eqEnabled
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (sel) ChalchitraColors.Primary else ChalchitraColors.SurfaceHi)
                                        .border(1.dp, if (sel) ChalchitraColors.Primary else ChalchitraColors.Border, RoundedCornerShape(10.dp))
                                        .bouncyClick { musicPlayer.applyEqPreset(idx) }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) ChalchitraColors.OnPrimary else ChalchitraColors.TextDim)
                                }
                            }
                        }
                        state.eqBandFreqs.forEachIndexed { idx, label ->
                            val lv = state.eqBandLevels.getOrElse(idx) { 0 }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, color = ChalchitraColors.Outline, fontSize = 11.sp, modifier = Modifier.width(46.dp))
                                Slider(
                                    value = lv.toFloat(),
                                    onValueChange = { musicPlayer.setEqBand(idx, it.toInt()) },
                                    valueRange = state.eqMinLevel.toFloat()..state.eqMaxLevel.toFloat(),
                                    colors = SliderDefaults.colors(
                                        thumbColor = ChalchitraColors.Primary,
                                        activeTrackColor = ChalchitraColors.Primary,
                                        inactiveTrackColor = ChalchitraColors.BorderHi
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                Text("${lv / 100}dB", color = ChalchitraColors.TextDim, fontSize = 11.sp, modifier = Modifier.width(42.dp))
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Bass", color = ChalchitraColors.Primary, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(46.dp))
                            Slider(
                                value = state.bassBoost.toFloat(),
                                onValueChange = { musicPlayer.setBassBoost(it.toInt()) },
                                valueRange = 0f..1000f,
                                colors = SliderDefaults.colors(
                                    thumbColor = ChalchitraColors.Secondary,
                                    activeTrackColor = ChalchitraColors.Secondary,
                                    inactiveTrackColor = ChalchitraColors.BorderHi
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Text("${state.bassBoost / 10}%", color = ChalchitraColors.TextDim, fontSize = 11.sp, modifier = Modifier.width(42.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }

                MusicSheet.QUEUE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .navigationBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Up Next (${state.queue.size})", style = MaterialTheme.typography.titleMedium, color = ChalchitraColors.Text)
                            TextButton(onClick = {
                                activeSheet = MusicSheet.NONE
                                musicPlayer.stopAndDismiss()
                                onCollapse()
                            }) { Text("Clear", color = ChalchitraColors.Error) }
                        }
                        HorizontalDivider(color = ChalchitraColors.Border, modifier = Modifier.padding(vertical = 6.dp))
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(340.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            itemsIndexed(state.queue, key = { idx, item -> "mq_${idx}_${item.uri}" }) { idx, item ->
                                val isCur = idx == state.queueIndex
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isCur) ChalchitraColors.Primary.copy(alpha = 0.14f) else ChalchitraColors.SurfaceHi)
                                        .bouncyClick { musicPlayer.playQueueIndex(idx) }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${idx + 1}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCur) ChalchitraColors.Primary else ChalchitraColors.Outline,
                                        modifier = Modifier.width(24.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            item.title,
                                            color = if (isCur) ChalchitraColors.Primary else ChalchitraColors.Text,
                                            fontSize = 13.sp,
                                            fontWeight = if (isCur) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            buildString {
                                                append(item.artist.ifBlank { "Music" })
                                                if (item.fileExt.isNotBlank()) append(" · ${item.fileExt}")
                                            },
                                            color = ChalchitraColors.Outline,
                                            fontSize = 11.sp,
                                            maxLines = 1
                                        )
                                    }
                                    BouncyIconButton(onClick = { musicPlayer.removeFromQueue(idx) }, modifier = Modifier.size(30.dp)) {
                                        Icon(ChalchitraIcons.Close, contentDescription = "Remove", tint = ChalchitraColors.Outline, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                MusicSheet.SLEEP -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .navigationBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Sleep Timer", style = MaterialTheme.typography.titleMedium, color = ChalchitraColors.Text)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(0 to "Off", 5 to "5m", 15 to "15m", 30 to "30m", 45 to "45m", 60 to "60m").forEach { (mins, lbl) ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ChalchitraColors.SurfaceHi)
                                        .border(1.dp, ChalchitraColors.Border, RoundedCornerShape(10.dp))
                                        .bouncyClick {
                                            musicPlayer.setSleepTimer(mins)
                                            activeSheet = MusicSheet.NONE
                                        }
                                        .padding(horizontal = 14.dp, vertical = 9.dp)
                                ) {
                                    Text(lbl, color = ChalchitraColors.Text, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }

                MusicSheet.PLAYLIST -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .navigationBarsPadding(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Add to Playlist", style = MaterialTheme.typography.titleMedium, color = ChalchitraColors.Text)
                        if (playlists.isEmpty()) {
                            Text("Create a playlist in the Playlists tab first.", color = ChalchitraColors.Outline, fontSize = 12.sp)
                        } else {
                            playlists.forEach { pl ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ChalchitraColors.SurfaceHi)
                                        .bouncyClick {
                                            onAddToPlaylist(pl.id, track)
                                            activeSheet = MusicSheet.NONE
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(ChalchitraIcons.Playlist, contentDescription = null, tint = ChalchitraColors.Primary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Text(pl.name, color = ChalchitraColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }

                MusicSheet.NONE -> Unit
            }
        }
    }

    if (showDetails) {
        AlertDialog(
            onDismissRequest = { showDetails = false },
            containerColor = ChalchitraColors.Surface,
            title = { Text("Track Details", color = ChalchitraColors.Text) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(track.title, color = ChalchitraColors.Text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Artist: ${track.artist.ifBlank { "Unknown" }}", color = ChalchitraColors.TextDim, fontSize = 12.sp)
                    if (track.fileExt.isNotBlank()) Text("Format: ${track.fileExt}", color = ChalchitraColors.Primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    if (track.durationSec > 0) Text("Duration: ${MediaUtils.formatDuration(track.durationSec)}", color = ChalchitraColors.TextDim, fontSize = 12.sp)
                    if (track.sizeBytes > 0) Text("Size: ${MediaUtils.formatBytes(track.sizeBytes)}", color = ChalchitraColors.TextDim, fontSize = 12.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showDetails = false
                    onShareTrack(track)
                }) { Text("Share", color = ChalchitraColors.Secondary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDetails = false }) { Text("Close", color = ChalchitraColors.Primary) }
            }
        )
    }
}

@Composable
private fun MusicToolChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) ChalchitraColors.Primary.copy(alpha = 0.16f) else Color.Transparent)
            .bouncyClick(pressedScale = 0.88f, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (active) ChalchitraColors.Primary else ChalchitraColors.TextDim,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) ChalchitraColors.Primary else ChalchitraColors.Outline
        )
    }
}
