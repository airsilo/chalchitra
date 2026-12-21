package space.airsilo.chalchitra.ui

import android.app.Activity
import android.view.SurfaceView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import space.airsilo.chalchitra.model.AspectPreset
import space.airsilo.chalchitra.model.AudioPreset
import space.airsilo.chalchitra.model.MediaEntry
import space.airsilo.chalchitra.model.OrientationMode
import space.airsilo.chalchitra.model.PlayerEngineMode
import space.airsilo.chalchitra.model.PlayerUiState
import space.airsilo.chalchitra.model.Playlist
import space.airsilo.chalchitra.model.SubtitleStyle
import space.airsilo.chalchitra.player.ChalchitraPlayerController
import space.airsilo.chalchitra.theme.ChalchitraColors
import space.airsilo.chalchitra.theme.ChalchitraGradients
import space.airsilo.chalchitra.theme.DarkChalchitraPalette
import space.airsilo.chalchitra.theme.LocalChalchitraPalette
import space.airsilo.chalchitra.util.MediaUtils
import kotlin.math.abs

private enum class SheetTab { AUDIO, SUBS, VIDEO, CHAPTERS, TOOLS, QUEUE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    engine: ChalchitraPlayerController,
    state: PlayerUiState,
    queue: List<MediaEntry>,
    playlists: List<Playlist>,
    orientationMode: OrientationMode,
    engineMode: PlayerEngineMode,
    isFavorite: Boolean,
    inPipMode: Boolean,
    onBack: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPlayQueueItem: (MediaEntry) -> Unit,
    onAddCurrentToPlaylist: (String) -> Unit,
    onCycleOrientationMode: () -> Unit,
    onSwitchEngineMode: (PlayerEngineMode) -> Unit,
    onToggleDirectHw: (Boolean) -> Unit,
    onEnterPip: () -> Unit,
    onPickSubtitle: () -> Unit,
    onSaveSubtitleStyle: (SubtitleStyle) -> Unit,
    onPlayInBackgroundAudio: () -> Unit,
    onShareCurrent: () -> Unit,
    onCaptureSnapshot: () -> Unit,
    onSetWallpaper: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    var controlsVisible by remember { mutableStateOf(true) }
    var osdVisible by remember { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf<SheetTab?>(null) }
    var draggingSlider by remember { mutableStateOf(false) }
    var sliderValue by remember { mutableFloatStateOf(0f) }
    var sleepRemainingSec by remember { mutableIntStateOf(0) }

    // Polish gesture state: Hold-to-2x, seek ripples, fine vertical slider bars, next-episode countdown
    var hold2xActive by remember { mutableStateOf(false) }
    var speedBeforeHold by remember { mutableFloatStateOf(1f) }
    var seekRippleLeft by remember { mutableIntStateOf(0) }
    var seekRippleRight by remember { mutableIntStateOf(0) }
    var brtHudVisible by remember { mutableStateOf(false) }
    var brtHudValue by remember { mutableFloatStateOf(0.5f) }
    var brtHudTick by remember { mutableIntStateOf(0) }
    var volHudVisible by remember { mutableStateOf(false) }
    var volHudValue by remember { mutableFloatStateOf(1f) }
    var volHudTick by remember { mutableIntStateOf(0) }
    var countdownSec by remember { mutableIntStateOf(0) }
    var countdownCancelledUri by remember { mutableStateOf("") }

    val nextQueueEntry = remember(queue, state.uri) {
        val idx = queue.indexOfFirst { it.uri == state.uri }
        if (queue.size > 1 && idx in 0 until queue.lastIndex) queue[idx + 1] else null
    }

    LaunchedEffect(seekRippleLeft) {
        if (seekRippleLeft > 0) { delay(560); seekRippleLeft = 0 }
    }
    LaunchedEffect(seekRippleRight) {
        if (seekRippleRight > 0) { delay(560); seekRippleRight = 0 }
    }
    LaunchedEffect(brtHudTick) {
        if (brtHudTick > 0) { delay(850); brtHudVisible = false }
    }
    LaunchedEffect(volHudTick) {
        if (volHudTick > 0) { delay(850); volHudVisible = false }
    }
    LaunchedEffect(state.isEnded, nextQueueEntry?.uri, countdownCancelledUri) {
        if (state.isEnded && nextQueueEntry != null && state.uri != countdownCancelledUri && !inPipMode) {
            countdownSec = 5
            while (countdownSec > 0 && state.isEnded) {
                delay(1000)
                countdownSec -= 1
            }
            if (countdownSec == 0 && state.isEnded) {
                onPlayQueueItem(nextQueueEntry)
            }
        } else {
            countdownSec = 0
        }
    }

    // Live sleep timer countdown — cleanly pauses playback when it expires
    LaunchedEffect(sleepRemainingSec > 0) {
        while (sleepRemainingSec > 0) {
            delay(1000)
            sleepRemainingSec -= 1
            if (sleepRemainingSec == 0) {
                engine.setPaused(true)
                engine.postOsd("Sleep timer ended — paused")
            }
        }
    }

    // True immersive fullscreen: hide status bar (notification icons, clock, battery) & nav pill
    // when controls auto-hide, restoring them cleanly on exit.
    LaunchedEffect(controlsVisible, inPipMode) {
        val window = (context as? Activity)?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (!inPipMode && controlsVisible) {
            controller.show(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            val window = (context as? Activity)?.window ?: return@onDispose
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Keep OSD pill briefly visible and shifted below the top navbar
    LaunchedEffect(state.osdTick) {
        if (state.osdMessage.isNotBlank() && state.osdTick > 0L) {
            osdVisible = true
            delay(1800)
            osdVisible = false
        }
    }

    // Auto-hide controls while playing (reduces Compose overdraw on low-end GPUs)
    LaunchedEffect(controlsVisible, state.isPaused, activeSheet, draggingSlider) {
        if (controlsVisible && !state.isPaused && activeSheet == null && !draggingSlider) {
            delay(4000)
            controlsVisible = false
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        val targetAspect = if (engine.isExoBackend && state.aspectPreset != AspectPreset.FILL) {
            when (state.aspectPreset) {
                AspectPreset.R_16_9 -> 16f / 9f
                AspectPreset.R_4_3 -> 4f / 3f
                AspectPreset.R_21_9 -> 21f / 9f
                AspectPreset.R_16_10 -> 16f / 10f
                AspectPreset.R_1_1 -> 1f
                AspectPreset.AUTO -> if (state.videoWidth > 0 && state.videoHeight > 0) {
                    state.videoWidth.toFloat() / state.videoHeight.toFloat()
                } else 0f
                AspectPreset.FILL -> 0f
            }
        } else 0f
        val containerAspect = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else 16f / 9f
        val surfaceModifier = if (targetAspect > 0f) {
            if (targetAspect > containerAspect) {
                Modifier.fillMaxWidth().aspectRatio(targetAspect)
            } else {
                Modifier.fillMaxHeight().aspectRatio(targetAspect)
            }
        } else {
            Modifier.fillMaxSize()
        }

        // Fresh SurfaceView per backend so ExoPlayer & libmpv never share SurfaceHolder callbacks
        key(engine.isExoBackend) {
            AndroidView(
                factory = { ctx ->
                    SurfaceView(ctx).apply {
                        keepScreenOn = true
                        holder.addCallback(engine)
                    }
                },
                modifier = surfaceModifier
            )
        }

        // Touch gesture layer (tap, double-tap seek ripples, hold-to-2x speed, vertical sliders, pinch zoom)
        if (!inPipMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(state.isLocked) {
                        detectTapGestures(
                            onTap = { controlsVisible = !controlsVisible },
                            onDoubleTap = { offset ->
                                if (state.isLocked) return@detectTapGestures
                                val w = size.width
                                when {
                                    offset.x < w * 0.35f -> {
                                        engine.seekRelative(-10)
                                        seekRippleLeft += 1
                                    }
                                    offset.x > w * 0.65f -> {
                                        engine.seekRelative(10)
                                        seekRippleRight += 1
                                    }
                                    else -> engine.togglePause()
                                }
                            },
                            onLongPress = {
                                if (state.isLocked || state.isPaused) return@detectTapGestures
                                speedBeforeHold = state.speed.toFloat()
                                hold2xActive = true
                                engine.setSpeed(2.0)
                            }
                        )
                    }
                    .pointerInput(state.isLocked) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (state.isLocked) return@awaitEachGesture
                            val isLeftHalf = down.position.x < size.width * 0.5f
                            var lastY = down.position.y
                            var accY = 0f
                            do {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.size >= 2) {
                                    val zoom = event.calculateZoom()
                                    if (abs(zoom - 1f) > 0.03f) {
                                        engine.adjustZoom(if (zoom > 1f) 0.06 else -0.06)
                                        event.changes.forEach { it.consume() }
                                    }
                                } else if (pressed.size == 1 && !hold2xActive) {
                                    val curY = pressed[0].position.y
                                    val dy = curY - lastY
                                    lastY = curY
                                    accY += dy
                                    if (abs(accY) > 22f) {
                                        val stepsUp = accY < 0f
                                        accY = 0f
                                        if (isLeftHalf) {
                                            val activity = context as? Activity
                                            if (activity != null) {
                                                val lp = activity.window.attributes
                                                val cur = if (lp.screenBrightness < 0f) 0.5f else lp.screenBrightness
                                                val next = (cur + if (stepsUp) 0.05f else -0.05f).coerceIn(0.05f, 1f)
                                                lp.screenBrightness = next
                                                activity.window.attributes = lp
                                                volHudVisible = false
                                                brtHudValue = next
                                                brtHudVisible = true
                                                brtHudTick += 1
                                            }
                                        } else {
                                            val nextVol = (engine.state.value.volumePct + if (stepsUp) 5 else -5).coerceIn(0, 150)
                                            engine.setVolume(nextVol)
                                            brtHudVisible = false
                                            volHudValue = nextVol / 100f
                                            volHudVisible = true
                                            volHudTick += 1
                                        }
                                        pressed[0].consume()
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                            if (hold2xActive) {
                                hold2xActive = false
                                engine.setSpeed(speedBeforeHold.toDouble())
                            }
                        }
                    }
            )
        }

        // Always use dark cinema palette for overlays sitting directly on top of black video canvas
        CompositionLocalProvider(LocalChalchitraPalette provides DarkChalchitraPalette) {
            // Live customized subtitle overlay (renders ExoPlayer cues with exact user style)
            if (engine.isExoBackend && state.subtitleCues.isNotEmpty() && !inPipMode) {
                val subStyle = state.subtitleStyle
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            start = 24.dp,
                            end = 24.dp,
                            bottom = (subStyle.bottomMarginPct * 4.2f + if (controlsVisible) 96f else 0f).dp
                        )
                ) {
                    Text(
                        text = state.subtitleCues.joinToString("\n"),
                        color = Color(subStyle.colorHex),
                        fontSize = subStyle.fontSizeSp.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = (subStyle.fontSizeSp + 6).sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (subStyle.bgBox) Color(0xA6000000) else Color.Transparent)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Animated Left/Right Double-Tap Seek Ripples
            AnimatedVisibility(
                visible = seekRippleLeft > 0 && !inPipMode,
                enter = fadeIn(tween(110)) + scaleIn(initialScale = 0.72f),
                exit = fadeOut(tween(240)) + scaleOut(targetScale = 1.15f),
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 34.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(CircleShape)
                        .background(Color(0x667565FF))
                        .border(1.5.dp, ChalchitraColors.Lemon, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("« 10s", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
            }
            AnimatedVisibility(
                visible = seekRippleRight > 0 && !inPipMode,
                enter = fadeIn(tween(110)) + scaleIn(initialScale = 0.72f),
                exit = fadeOut(tween(240)) + scaleOut(targetScale = 1.15f),
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 34.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(CircleShape)
                        .background(Color(0x667565FF))
                        .border(1.5.dp, ChalchitraColors.Lemon, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("10s »", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
            }

            // Hold-to-2x Speed Floating Pill
            AnimatedVisibility(
                visible = hold2xActive && !inPipMode,
                enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.85f),
                exit = fadeOut(tween(140)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 62.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xD91A1438))
                        .border(1.dp, ChalchitraColors.Lemon, RoundedCornerShape(999.dp))
                        .padding(horizontal = 16.dp, vertical = 7.dp)
                ) {
                    Text("2× SPEED  ▸▸", color = ChalchitraColors.Lemon, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                }
            }

            // Independent Left Brightness Vertical Slider Overlay (never overlaps Volume)
            AnimatedVisibility(
                visible = brtHudVisible && !inPipMode,
                enter = fadeIn(tween(110)),
                exit = fadeOut(tween(200)),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 24.dp)
            ) {
                val frac = brtHudValue.coerceIn(0f, 1f)
                val pct = (frac * 100).toInt()
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xCC0C0D12))
                        .border(1.dp, ChalchitraColors.BorderHi, RoundedCornerShape(18.dp))
                        .padding(horizontal = 11.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        ChalchitraIcons.Brightness,
                        contentDescription = "Brightness",
                        tint = ChalchitraColors.Lemon,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .width(8.dp)
                            .height(110.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0x44FFFFFF)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(frac)
                                .clip(RoundedCornerShape(4.dp))
                                .background(ChalchitraColors.Lemon)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("$pct%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Independent Right Volume Vertical Slider Overlay (amber tint above 100% boost)
            AnimatedVisibility(
                visible = volHudVisible && !inPipMode,
                enter = fadeIn(tween(110)),
                exit = fadeOut(tween(200)),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 24.dp)
            ) {
                val frac = (volHudValue / 1.5f).coerceIn(0f, 1f)
                val pct = (volHudValue * 100).toInt()
                val boosted = pct > 100
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xCC0C0D12))
                        .border(1.dp, if (boosted) ChalchitraColors.Yuzu else ChalchitraColors.BorderHi, RoundedCornerShape(18.dp))
                        .padding(horizontal = 11.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        ChalchitraIcons.VolumeUp,
                        contentDescription = "Volume",
                        tint = if (boosted) ChalchitraColors.Yuzu else ChalchitraColors.Lemon,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .width(8.dp)
                            .height(110.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0x44FFFFFF)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(frac)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (boosted) ChalchitraColors.Yuzu else ChalchitraColors.Lemon)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("$pct%", color = if (boosted) ChalchitraColors.Yuzu else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Next Episode / Auto-Play Countdown Corner Card
            AnimatedVisibility(
                visible = countdownSec > 0 && nextQueueEntry != null && !inPipMode,
                enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.9f),
                exit = fadeOut(tween(150)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 16.dp, bottom = if (controlsVisible) 118.dp else 28.dp)
            ) {
                val nxt = nextQueueEntry
                if (nxt != null) {
                    Column(
                        modifier = Modifier
                            .width(236.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xEB1B1633))
                            .border(1.dp, ChalchitraColors.Lemon.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Up Next in ${countdownSec}s", color = ChalchitraColors.Lemon, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        Text(nxt.title, color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(ChalchitraGradients.Prism)
                                    .bouncyClick {
                                        countdownSec = 0
                                        onPlayQueueItem(nxt)
                                    }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Play Now", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color(0x33FFFFFF))
                                    .bouncyClick {
                                        countdownCancelledUri = state.uri
                                        countdownSec = 0
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Cancel", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
            // Translucent corner OSD pill shifted cleanly BELOW the top navbar (no overlap)
            AnimatedVisibility(
                visible = osdVisible && !inPipMode,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(140)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(top = 66.dp, start = 16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(ChalchitraColors.NavBg.copy(alpha = 0.80f))
                        .border(1.dp, ChalchitraColors.BorderHi.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = state.osdMessage,
                        color = ChalchitraColors.Primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Top & VLC-style bottom controls (hidden completely when idle)
            if (!inPipMode && controlsVisible) {
                if (state.isLocked) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .statusBarsPadding()
                            .padding(16.dp)
                            .clip(CircleShape)
                            .background(ChalchitraColors.NavBg.copy(alpha = 0.82f))
                            .border(1.dp, ChalchitraColors.Primary, CircleShape)
                            .clickable { engine.toggleLock() }
                            .padding(12.dp)
                    ) {
                        Icon(
                            ChalchitraIcons.Lock,
                            contentDescription = "Unlock",
                            tint = ChalchitraColors.Primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    // Top dark navbar
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(ChalchitraColors.NavBg.copy(alpha = 0.94f), Color.Transparent)
                                )
                            )
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BouncyIconButton(onClick = onBack) {
                            Icon(ChalchitraIcons.Back, contentDescription = "Back", tint = ChalchitraColors.Text)
                        }
                        Text(
                            text = state.title.ifBlank { "Chalchitra" },
                            color = ChalchitraColors.Text,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        BouncyIconButton(onClick = onToggleFavorite) {
                            Icon(
                                if (isFavorite) ChalchitraIcons.HeartFilled else ChalchitraIcons.HeartOutline,
                                contentDescription = "Favorite",
                                tint = if (isFavorite) ChalchitraColors.Yuzu else ChalchitraColors.TextDim,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (sleepRemainingSec > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ChalchitraColors.Lemon.copy(alpha = 0.22f))
                                    .border(1.dp, ChalchitraColors.Lemon, RoundedCornerShape(8.dp))
                                    .bouncyClick {
                                        sleepRemainingSec = 0
                                        engine.postOsd("Sleep timer cancelled")
                                    }
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    MediaUtils.formatDuration(sleepRemainingSec.toLong()),
                                    color = ChalchitraColors.Text,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        BouncyIconButton(onClick = onCycleOrientationMode) {
                            Icon(
                                ChalchitraIcons.RotateScreen,
                                contentDescription = "Orientation: ${orientationMode.label}",
                                tint = if (orientationMode == OrientationMode.AUTO_RATIO) ChalchitraColors.Primary else ChalchitraColors.TextDim,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        BouncyIconButton(onClick = { engine.toggleLock() }) {
                            Icon(ChalchitraIcons.Lock, contentDescription = "Lock touch", tint = ChalchitraColors.TextDim, modifier = Modifier.size(20.dp))
                        }
                        BouncyIconButton(onClick = onEnterPip) {
                            Icon(ChalchitraIcons.Pip, contentDescription = "Picture in Picture", tint = ChalchitraColors.TextDim, modifier = Modifier.size(20.dp))
                        }
                        BouncyIconButton(onClick = {
                            engine.refreshTracksAndChapters()
                            activeSheet = SheetTab.TOOLS
                        }) {
                            Icon(ChalchitraIcons.Info, contentDescription = "Tools & Inspector", tint = ChalchitraColors.TextDim, modifier = Modifier.size(20.dp))
                        }
                    }

                    // Sleek, minimal, borderless edge-to-edge bottom control deck
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color(0xC20C0D12),
                                        Color(0xEE0C0D12)
                                    )
                                )
                            )
                            .navigationBarsPadding()
                            .padding(start = 14.dp, end = 14.dp, top = 22.dp, bottom = 10.dp)
                    ) {
                        val dur = state.durationSec.coerceAtLeast(1L).toFloat()
                        val cur = if (draggingSlider) sliderValue else state.positionSec.toFloat().coerceIn(0f, dur)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = MediaUtils.formatDuration(cur.toLong()),
                                style = MaterialTheme.typography.labelSmall,
                                color = ChalchitraColors.TextDim
                            )
                            Slider(
                                value = cur,
                                onValueChange = {
                                    draggingSlider = true
                                    sliderValue = it
                                },
                                onValueChangeFinished = {
                                    engine.seekAbsolute(sliderValue.toLong())
                                    draggingSlider = false
                                },
                                valueRange = 0f..dur,
                                colors = SliderDefaults.colors(
                                    thumbColor = ChalchitraColors.Secondary,
                                    activeTrackColor = ChalchitraColors.Primary,
                                    inactiveTrackColor = ChalchitraColors.BorderHi
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                            )
                            Text(
                                text = MediaUtils.formatDuration(state.durationSec),
                                style = MaterialTheme.typography.labelSmall,
                                color = ChalchitraColors.TextDim
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                BouncyIconButton(onClick = onPrev) {
                                    Icon(ChalchitraIcons.SkipPrev, contentDescription = "Previous", tint = ChalchitraColors.Text)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(ChalchitraGradients.Prism)
                                        .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                        .bouncyClick(pressedScale = 0.88f) { engine.togglePause() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (state.isPaused) ChalchitraIcons.Play else ChalchitraIcons.Pause,
                                        contentDescription = if (state.isPaused) "Play" else "Pause",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                BouncyIconButton(onClick = onNext) {
                                    Icon(ChalchitraIcons.SkipNext, contentDescription = "Next", tint = ChalchitraColors.Text)
                                }
                            }

                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                SmallActionChip("%.2g×".format(state.speed)) {
                                    activeSheet = SheetTab.VIDEO
                                }
                                SmallActionChip(state.aspectPreset.label) {
                                    engine.cycleAspectRatio()
                                }
                                BouncyIconButton(onClick = { engine.toggleFlipH() }) {
                                    Icon(
                                        ChalchitraIcons.Flip,
                                        contentDescription = "Flip Horizontal",
                                        tint = if (state.flipH) ChalchitraColors.Primary else ChalchitraColors.TextDim,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                BouncyIconButton(onClick = {
                                    engine.refreshTracksAndChapters()
                                    activeSheet = SheetTab.AUDIO
                                }) {
                                    Icon(ChalchitraIcons.Tune, contentDescription = "Audio & Sync", tint = ChalchitraColors.TextDim, modifier = Modifier.size(20.dp))
                                }
                                BouncyIconButton(onClick = {
                                    engine.refreshTracksAndChapters()
                                    activeSheet = SheetTab.QUEUE
                                }) {
                                    Icon(ChalchitraIcons.Playlist, contentDescription = "Queue", tint = ChalchitraColors.TextDim, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Bottom sheets for advanced desktop-parity controls
    activeSheet?.let { tab ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeSheet = null },
            sheetState = sheetState,
            containerColor = ChalchitraColors.Surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Sheet tab switcher
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        SheetTab.AUDIO to "Audio & Sync",
                        SheetTab.SUBS to "Subtitles",
                        SheetTab.VIDEO to "Video",
                        SheetTab.CHAPTERS to "Chapters",
                        SheetTab.TOOLS to "Tools",
                        SheetTab.QUEUE to "Queue",
                    ).forEach { (t, lbl) ->
                        val sel = tab == t
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) ChalchitraColors.Primary else ChalchitraColors.SurfaceHi)
                                .bouncyClick { activeSheet = t }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = lbl,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (sel) ChalchitraColors.OnPrimary else ChalchitraColors.TextDim
                            )
                        }
                    }
                }

                when (tab) {
                    SheetTab.AUDIO -> {
                        Text("Manual Audio Sync", style = MaterialTheme.typography.titleSmall, color = ChalchitraColors.Text)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SmallActionChip("-0.10s") { engine.adjustAudioDelay(-0.10) }
                            SmallActionChip("-0.05s") { engine.adjustAudioDelay(-0.05) }
                            Text(
                                text = "${if (state.audioDelaySec >= 0) "+" else ""}%.2fs".format(state.audioDelaySec),
                                style = MaterialTheme.typography.labelSmall,
                                color = ChalchitraColors.Primary,
                                modifier = Modifier.weight(1f)
                            )
                            SmallActionChip("+0.05s") { engine.adjustAudioDelay(0.05) }
                            SmallActionChip("+0.10s") { engine.adjustAudioDelay(0.10) }
                            SmallActionChip("Reset") { engine.setAudioDelay(0.0) }
                        }

                        Text("Audio EQ Preset", style = MaterialTheme.typography.titleSmall, color = ChalchitraColors.Text)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AudioPreset.entries.forEach { preset ->
                                SelectableChip(preset.label, state.audioPreset == preset) {
                                    engine.setAudioPreset(preset)
                                }
                            }
                        }

                        Text("Audio Tracks", style = MaterialTheme.typography.titleSmall, color = ChalchitraColors.Text)
                        if (state.audioTracks.isEmpty()) {
                            Text("No audio tracks detected.", color = ChalchitraColors.Outline, fontSize = 12.sp)
                        } else {
                            state.audioTracks.forEach { tr ->
                                SelectableRow("${tr.label} · ${tr.codec}", tr.selected) {
                                    engine.selectAudioTrack(tr.id)
                                }
                            }
                        }
                    }

                    SheetTab.SUBS -> {
                        OutlinedButton(onClick = onPickSubtitle, modifier = Modifier.fillMaxWidth()) {
                            Text("Load External Subtitle (.srt / .ass / .vtt)", color = ChalchitraColors.Primary)
                        }
                        SelectableRow("Off", state.subTracks.none { it.selected }) {
                            engine.selectSubTrack(null)
                        }
                        state.subTracks.forEach { tr ->
                            SelectableRow("${tr.label} · ${tr.codec}", tr.selected) {
                                engine.selectSubTrack(tr.id)
                            }
                        }

                        Text("Subtitle Style", style = MaterialTheme.typography.titleSmall, color = ChalchitraColors.Text)
                        val curStyle = state.subtitleStyle
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(14, 18, 22, 26, 30).forEach { sz ->
                                SelectableChip("${sz}sp", curStyle.fontSizeSp == sz) {
                                    val next = curStyle.copy(fontSizeSp = sz)
                                    engine.setSubtitleStyle(next)
                                    onSaveSubtitleStyle(next)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                0xFFFFFFFFL to "White",
                                0xFFFDE047L to "Yellow",
                                0xFFA78BFAL to "Purple",
                                0xFF67E8F9L to "Cyan",
                            ).forEach { (hex, lbl) ->
                                SelectableChip(lbl, curStyle.colorHex == hex) {
                                    val next = curStyle.copy(colorHex = hex)
                                    engine.setSubtitleStyle(next)
                                    onSaveSubtitleStyle(next)
                                }
                            }
                            SelectableChip("Box", curStyle.bgBox) {
                                val next = curStyle.copy(bgBox = !curStyle.bgBox)
                                engine.setSubtitleStyle(next)
                                onSaveSubtitleStyle(next)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Position", color = ChalchitraColors.Outline, fontSize = 11.sp, modifier = Modifier.width(56.dp))
                            Slider(
                                value = curStyle.bottomMarginPct.toFloat(),
                                onValueChange = {
                                    val next = curStyle.copy(bottomMarginPct = it.toInt())
                                    engine.setSubtitleStyle(next)
                                },
                                onValueChangeFinished = {
                                    onSaveSubtitleStyle(state.subtitleStyle)
                                },
                                valueRange = 4f..30f,
                                colors = SliderDefaults.colors(
                                    thumbColor = ChalchitraColors.Primary,
                                    activeTrackColor = ChalchitraColors.Primary,
                                    inactiveTrackColor = ChalchitraColors.BorderHi
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Text("${curStyle.bottomMarginPct}%", color = ChalchitraColors.TextDim, fontSize = 11.sp, modifier = Modifier.width(36.dp))
                        }
                    }

                    SheetTab.VIDEO -> {
                        Text("Playback Engine", style = MaterialTheme.typography.titleSmall, color = ChalchitraColors.Text)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SelectableChip("Auto (Plug & Play)", engine.isExoBackend) {
                                onSwitchEngineMode(PlayerEngineMode.AUTO_EXO)
                            }
                            SelectableChip("libmpv (Pro)", !engine.isExoBackend) {
                                onSwitchEngineMode(PlayerEngineMode.LIBMPV)
                            }
                        }

                        if (!engine.isExoBackend) {
                            Text("libmpv Renderer", style = MaterialTheme.typography.titleSmall, color = ChalchitraColors.Text)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SelectableChip("Fast GPU (Stable)", !state.directHwEnabled) {
                                    onToggleDirectHw(false)
                                }
                                SelectableChip("GPU Next (Modern)", state.directHwEnabled) {
                                    onToggleDirectHw(true)
                                }
                            }
                        }

                        Text("Playback Speed", style = MaterialTheme.typography.titleSmall, color = ChalchitraColors.Text)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(0.5, 0.75, 1.0, 1.25, 1.5, 1.75, 2.0).forEach { sp ->
                                SelectableChip("%.2g×".format(sp), abs(state.speed - sp) < 0.01) {
                                    engine.setSpeed(sp)
                                }
                            }
                        }

                        Text("Aspect Ratio", style = MaterialTheme.typography.titleSmall, color = ChalchitraColors.Text)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AspectPreset.entries.forEach { preset ->
                                SelectableChip(preset.label, state.aspectPreset == preset) {
                                    engine.setAspectRatio(preset)
                                }
                            }
                        }

                        Text("Transform & Repeat", style = MaterialTheme.typography.titleSmall, color = ChalchitraColors.Text)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SelectableChip("Flip H", state.flipH) { engine.toggleFlipH() }
                            SelectableChip("Flip V", state.flipV) { engine.toggleFlipV() }
                            SmallActionChip("Rotate ${state.rotationDeg}°") { engine.rotateNext90() }
                            SmallActionChip("Screen: ${orientationMode.label}") { onCycleOrientationMode() }
                            SmallActionChip("Reset Zoom") { engine.resetZoom() }
                            SmallActionChip("Repeat: ${state.repeatMode.label}") { engine.cycleRepeatMode() }
                        }

                        Text("A-B Loop Section", style = MaterialTheme.typography.titleSmall, color = ChalchitraColors.Text)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SelectableChip(
                                state.abLoopASec?.let { "A: ${MediaUtils.formatDuration(it)}" } ?: "Set A",
                                state.abLoopASec != null
                            ) { engine.setAbLoopA() }
                            SelectableChip(
                                state.abLoopBSec?.let { "B: ${MediaUtils.formatDuration(it)}" } ?: "Set B",
                                state.abLoopBSec != null
                            ) { engine.setAbLoopB() }
                            if (state.abLoopASec != null || state.abLoopBSec != null) {
                                SmallActionChip("Clear Loop") { engine.clearAbLoop() }
                            }
                        }
                    }

                    SheetTab.CHAPTERS -> {
                        if (state.chapters.isEmpty()) {
                            Text("No chapters found in this media.", color = ChalchitraColors.Outline, fontSize = 12.sp)
                        } else {
                            state.chapters.forEach { ch ->
                                SelectableRow(
                                    "${ch.title}  ·  ${MediaUtils.formatDuration(ch.timeSec.toLong())}",
                                    false
                                ) {
                                    engine.seekToChapter(ch.index)
                                    activeSheet = null
                                }
                            }
                        }
                    }

                    SheetTab.TOOLS -> {
                        Text("Sleep Timer", style = MaterialTheme.typography.titleSmall, color = ChalchitraColors.Text)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(0 to "Off", 10 to "10m", 15 to "15m", 30 to "30m", 45 to "45m", 60 to "60m").forEach { (mins, lbl) ->
                                val active = (mins == 0 && sleepRemainingSec == 0) || (mins > 0 && sleepRemainingSec in ((mins - 1) * 60 + 1)..(mins * 60))
                                SelectableChip(lbl, active) {
                                    sleepRemainingSec = mins * 60
                                    engine.postOsd(if (mins == 0) "Sleep timer off" else "Sleep timer: ${mins}m")
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    activeSheet = null
                                    onPlayInBackgroundAudio()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ChalchitraColors.Primary,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(ChalchitraIcons.AudioTab, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Audio BG", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    activeSheet = null
                                    onShareCurrent()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Share File", color = ChalchitraColors.Primary, fontWeight = FontWeight.Bold)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    onCaptureSnapshot()
                                    activeSheet = null
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ChalchitraColors.Primary,
                                    contentColor = ChalchitraColors.OnPrimary
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(ChalchitraIcons.Camera, contentDescription = null, tint = ChalchitraColors.OnPrimary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Snapshot", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    onSetWallpaper()
                                    activeSheet = null
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Set Wallpaper", color = ChalchitraColors.Text)
                            }
                        }

                        Text("Media Inspector", style = MaterialTheme.typography.titleSmall, color = ChalchitraColors.Text)
                        val st = state.stats
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ChalchitraColors.Bg)
                                .border(1.dp, ChalchitraColors.Border, RoundedCornerShape(12.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            InspectorLine("Container", st.container)
                            InspectorLine("Video Codec", st.videoCodec)
                            InspectorLine("Resolution", st.resolution)
                            InspectorLine("Frame Rate", st.fps)
                            InspectorLine("HW Decoder", st.hwdec)
                            InspectorLine("Renderer", st.renderer)
                            InspectorLine("Audio Codec", st.audioCodec)
                            InspectorLine("Channels", st.audioChannels)
                            InspectorLine("Sample Rate", st.sampleRate)
                            InspectorLine("File Size", st.fileSize)
                        }
                    }

                    SheetTab.QUEUE -> {
                        if (playlists.isNotEmpty() && state.uri.isNotBlank()) {
                            Text("Save Current to Playlist", style = MaterialTheme.typography.titleSmall, color = ChalchitraColors.Text)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                playlists.forEach { pl ->
                                    SmallActionChip("+ ${pl.name}") {
                                        onAddCurrentToPlaylist(pl.id)
                                    }
                                }
                            }
                        }
                        if (queue.isEmpty()) {
                            Text("Queue is empty.", color = ChalchitraColors.Outline, fontSize = 12.sp)
                        } else {
                            queue.forEach { entry ->
                                SelectableRow(entry.title, entry.uri == state.uri) {
                                    onPlayQueueItem(entry)
                                    activeSheet = null
                                }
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
private fun SmallActionChip(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ChalchitraColors.SurfaceHi.copy(alpha = 0.85f))
            .border(1.dp, ChalchitraColors.BorderHi, RoundedCornerShape(8.dp))
            .bouncyClick(pressedScale = 0.9f, onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(text, color = ChalchitraColors.Text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SelectableChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) ChalchitraColors.Primary else ChalchitraColors.SurfaceHi)
            .border(1.dp, if (selected) ChalchitraColors.Primary else ChalchitraColors.BorderHi, RoundedCornerShape(10.dp))
            .bouncyClick(pressedScale = 0.9f, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            color = if (selected) ChalchitraColors.OnPrimary else ChalchitraColors.TextDim,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SelectableRow(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) ChalchitraColors.SurfaceTop else ChalchitraColors.SurfaceHi)
            .border(1.dp, if (selected) ChalchitraColors.Primary else ChalchitraColors.Border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            color = if (selected) ChalchitraColors.Primary else ChalchitraColors.Text,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun InspectorLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = ChalchitraColors.Outline)
        Text(value, style = MaterialTheme.typography.labelSmall, color = ChalchitraColors.Text)
    }
}
