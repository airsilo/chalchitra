package space.airsilo.chalchitra.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import space.airsilo.chalchitra.BuildConfig
import space.airsilo.chalchitra.theme.ChalchitraColors
import space.airsilo.chalchitra.theme.ChalchitraGradients
import space.airsilo.chalchitra.theme.LocalChalchitraPalette

/**
 * Minimal, crisp animated launch welcome screen matching the Lemon Grass theme.
 * Displays briefly on cold launch and smoothly transitions into HomeScreen.
 */
@Composable
fun WelcomeScreen(onFinished: () -> Unit) {
    val isDark = LocalChalchitraPalette.current.isDark
    var started by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        started = true
        delay(1050L)
        onFinished()
    }

    val logoScale by animateFloatAsState(
        targetValue = if (started) 1f else 0.62f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "welcomeLogoScale"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "welcomeAlpha"
    )
    val progress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 880, easing = FastOutSlowInEasing),
        label = "welcomeProgress"
    )
    val glowScale by animateFloatAsState(
        targetValue = if (started) 1.15f else 0.7f,
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "welcomeGlow"
    )

    val bgBrush = if (isDark) {
        Brush.linearGradient(
            listOf(
                Color(0xFF221B42),
                Color(0xFF101115),
                Color(0xFF0F212B),
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color(0xFFE7E1FF),
                Color(0xFFF4F5FA),
                Color(0xFFDDF5FA),
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush),
        contentAlignment = Alignment.Center
    ) {
        // Subtle radial ambient glow behind logo
        Box(
            modifier = Modifier
                .size(220.dp)
                .graphicsLayer {
                    scaleX = glowScale
                    scaleY = glowScale
                }
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            ChalchitraColors.Primary.copy(alpha = if (isDark) 0.16f else 0.18f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.alpha(contentAlpha)
        ) {
            ChalchitraLogo(
                size = 86.dp,
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = logoScale
                        scaleY = logoScale
                    }
                    .clip(RoundedCornerShape(22.dp))
            )
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Chal",
                    style = MaterialTheme.typography.displaySmall,
                    color = ChalchitraColors.Text,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "chitra",
                    style = MaterialTheme.typography.displaySmall,
                    color = ChalchitraColors.Secondary,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                color = ChalchitraColors.Primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            Spacer(Modifier.height(22.dp))
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(ChalchitraColors.Primary.copy(alpha = 0.18f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(ChalchitraGradients.PrismHorizontal)
                )
            }
        }
    }
}
