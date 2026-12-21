package space.airsilo.chalchitra.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import space.airsilo.chalchitra.R

@Immutable
data class ChalchitraPalette(
    val isDark: Boolean,
    val navBg: Color,
    val bg: Color,
    val surface: Color,
    val surfaceHi: Color,
    val surfaceTop: Color,
    val primary: Color,
    val primaryHover: Color,
    val onPrimary: Color,
    val secondary: Color,
    val tertiary: Color,
    val pink: Color,
    val lime: Color,
    val gold: Color,
    val error: Color,
    val onError: Color,
    val text: Color,
    val textDim: Color,
    val outline: Color,
    val border: Color,
    val borderHi: Color,
    val ambient0: Color,
    val ambient1: Color,
    val ambient2: Color,
    val ambient3: Color,
    val hero0: Color,
    val hero1: Color,
    val hero2: Color,
)

/** AirSilo Purple + Cyan dark palette — Base #101115 / Surface #1A1C22 + Primary Purple (#7565FF) & Accent Cyan (#00D9E8). */
val DarkChalchitraPalette = ChalchitraPalette(
    isDark = true,
    navBg = Color(0xFF0C0D12),
    bg = Color(0xFF101115),
    surface = Color(0xFF1A1C22),
    surfaceHi = Color(0xFF22252E),
    surfaceTop = Color(0xFF2B2E3A),
    primary = Color(0xFF7565FF),      // AirSilo Purple primary
    primaryHover = Color(0xFF9387FF),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF00D9E8),    // AirSilo Electric Cyan accent
    tertiary = Color(0xFFA78BFA),     // Soft Violet
    pink = Color(0xFF38BDF8),         // Sky Blue accent
    lime = Color(0xFF8B7DFF),
    gold = Color(0xFF00D9E8),
    error = Color(0xFFFB7185),
    onError = Color(0xFF3F0612),
    text = Color(0xFFF2F2F7),
    textDim = Color(0xFFA8AAC2),
    outline = Color(0xFF7B7E96),
    border = Color(0xFF262738),
    borderHi = Color(0xFF393B52),
    ambient0 = Color(0xFF1B1833),
    ambient1 = Color(0xFF12131B),
    ambient2 = Color(0xFF101115),
    ambient3 = Color(0xFF0F1922),
    hero0 = Color(0xFF241D48),
    hero1 = Color(0xFF18192C),
    hero2 = Color(0xFF10212B),
)

/** Crisp AirSilo light palette — clean cool studio surface + Royal Purple & Teal-Cyan combination. */
val LightChalchitraPalette = ChalchitraPalette(
    isDark = false,
    navBg = Color(0xFFFFFFFF),
    bg = Color(0xFFF4F5FA),
    surface = Color(0xFFFFFFFF),
    surfaceHi = Color(0xFFECEAF8),
    surfaceTop = Color(0xFFE0DDF5),
    primary = Color(0xFF6452F0),      // Deep AirSilo Purple (WCAG AA+)
    primaryHover = Color(0xFF5340DF),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF008A96),    // Deep Studio Cyan-Teal
    tertiary = Color(0xFF0284C7),     // Sky Blue
    pink = Color(0xFF7C3AED),         // Vivid Violet
    lime = Color(0xFF7565FF),
    gold = Color(0xFF008A96),
    error = Color(0xFFBE123C),
    onError = Color(0xFFFFFFFF),
    text = Color(0xFF11121A),
    textDim = Color(0xFF474A60),
    outline = Color(0xFF6E718A),
    border = Color(0xFFDCDDF0),
    borderHi = Color(0xFFC2C4E3),
    ambient0 = Color(0xFFEAE6FF),
    ambient1 = Color(0xFFF2F1FA),
    ambient2 = Color(0xFFF4F5FA),
    ambient3 = Color(0xFFE4F4F7),
    hero0 = Color(0xFFE7E1FF),
    hero1 = Color(0xFFEEEDFC),
    hero2 = Color(0xFFDDF5FA),
)

val LocalChalchitraPalette = staticCompositionLocalOf { DarkChalchitraPalette }

object ChalchitraColors {
    val NavBg: Color @Composable @ReadOnlyComposable get() = LocalChalchitraPalette.current.navBg
    val Bg: Color @Composable @ReadOnlyComposable get() = LocalChalchitraPalette.current.bg
    val Surface: Color @Composable @ReadOnlyComposable get() = LocalChalchitraPalette.current.surface
    val SurfaceHi: Color @Composable @ReadOnlyComposable get() = LocalChalchitraPalette.current.surfaceHi
    val SurfaceTop: Color @Composable @ReadOnlyComposable get() = LocalChalchitraPalette.current.surfaceTop
    val Primary: Color @Composable @ReadOnlyComposable get() = LocalChalchitraPalette.current.primary
    val PrimaryHover: Color @Composable @ReadOnlyComposable get() = LocalChalchitraPalette.current.primaryHover
    val OnPrimary: Color @Composable @ReadOnlyComposable get() = LocalChalchitraPalette.current.onPrimary
    val Secondary: Color @Composable @ReadOnlyComposable get() = LocalChalchitraPalette.current.secondary
    val Tertiary: Color @Composable @ReadOnlyComposable get() = LocalChalchitraPalette.current.tertiary
    val Pink: Color @Composable @ReadOnlyComposable get() = LocalChalchitraPalette.current.pink
    val Lime: Color @Composable @ReadOnlyComposable get() = LocalChalchitraPalette.current.lime
    val Gold: Color @Composable @ReadOnlyComposable get() = LocalChalchitraPalette.current.gold
    val Error: Color @Composable @ReadOnlyComposable get() = LocalChalchitraPalette.current.error
    val OnError: Color @Composable @ReadOnlyComposable get() = LocalChalchitraPalette.current.onError
    val Text: Color @Composable @ReadOnlyComposable get() = LocalChalchitraPalette.current.text
    val TextDim: Color @Composable @ReadOnlyComposable get() = LocalChalchitraPalette.current.textDim
    val Outline: Color @Composable @ReadOnlyComposable get() = LocalChalchitraPalette.current.outline
    val Border: Color @Composable @ReadOnlyComposable get() = LocalChalchitraPalette.current.border
    val BorderHi: Color @Composable @ReadOnlyComposable get() = LocalChalchitraPalette.current.borderHi
    val AmbientBrush: Brush
        @Composable @ReadOnlyComposable get() {
            val p = LocalChalchitraPalette.current
            return Brush.linearGradient(listOf(p.ambient0, p.ambient1, p.ambient2, p.ambient3))
        }
    val HeroBrush: Brush
        @Composable @ReadOnlyComposable get() {
            val p = LocalChalchitraPalette.current
            return Brush.linearGradient(listOf(p.hero0, p.hero1, p.hero2))
        }

    // Direct AirSilo Purple + Cyan brand stops (balanced across Dark & Light modes)
    val Lemon = Color(0xFF8B7DFF)     // AirSilo Purple
    val Herb = Color(0xFF38BDF8)      // Sky Blue
    val Bamboo = Color(0xFF00D9E8)    // Electric Cyan
    val Yuzu = Color(0xFF4CEBFF)      // Bright Cyan
    val Citrus = Color(0xFFF59E0B)
    val Coral = Color(0xFFFB7185)
}

object ChalchitraGradients {
    /** AirSilo Purple gradient for CTAs paired with crisp white ink. */
    val Prism = Brush.linearGradient(
        listOf(Color(0xFF8B7DFF), Color(0xFF7565FF), Color(0xFF5D4CE6))
    )

    /** Signature AirSilo Purple -> Electric Cyan horizontal accent gradient. */
    val PrismHorizontal = Brush.horizontalGradient(
        listOf(Color(0xFF7565FF), Color(0xFF00D9E8))
    )

    val HeroDark = Brush.linearGradient(
        listOf(Color(0xFF241D48), Color(0xFF18192C), Color(0xFF10212B))
    )

    val HeroLight = Brush.linearGradient(
        listOf(Color(0xFFE7E1FF), Color(0xFFEEEDFC), Color(0xFFDDF5FA))
    )

    val LemongrassTile = Brush.linearGradient(
        listOf(Color(0xFF7565FF), Color(0xFF5B21B6))
    )

    val BambooTile = Brush.linearGradient(
        listOf(Color(0xFF6366F1), Color(0xFF0891B2))
    )

    val YuzuTile = Brush.linearGradient(
        listOf(Color(0xFF4CEBFF), Color(0xFF00D9E8))
    )

    val BerryBinTile = Brush.linearGradient(
        listOf(Color(0xFFE11D48), Color(0xFF7565FF))
    )
}

val PlusJakartaSans = FontFamily(
    Font(R.font.dm_sans_regular, FontWeight.Normal),
    Font(R.font.dm_sans_medium, FontWeight.Medium),
    Font(R.font.dm_sans_semibold, FontWeight.SemiBold),
    Font(R.font.dm_sans_bold, FontWeight.Bold),
)

val SyneDisplay = FontFamily(
    Font(R.font.bricolage_grotesque_semibold, FontWeight.SemiBold),
    Font(R.font.bricolage_grotesque_bold, FontWeight.Bold),
    Font(R.font.bricolage_grotesque_extrabold, FontWeight.ExtraBold),
)

val JetBrainsMono = FontFamily(
    Font(R.font.ibm_plex_mono_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_mono_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_mono_semibold, FontWeight.SemiBold),
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkChalchitraPalette.primary,
    onPrimary = DarkChalchitraPalette.onPrimary,
    secondary = DarkChalchitraPalette.secondary,
    onSecondary = DarkChalchitraPalette.onPrimary,
    tertiary = DarkChalchitraPalette.tertiary,
    background = DarkChalchitraPalette.bg,
    onBackground = DarkChalchitraPalette.text,
    surface = DarkChalchitraPalette.surface,
    onSurface = DarkChalchitraPalette.text,
    surfaceVariant = DarkChalchitraPalette.surfaceHi,
    onSurfaceVariant = DarkChalchitraPalette.textDim,
    outline = DarkChalchitraPalette.outline,
    outlineVariant = DarkChalchitraPalette.border,
    error = DarkChalchitraPalette.error,
    onError = DarkChalchitraPalette.onError,
)

private val LightColorScheme = lightColorScheme(
    primary = LightChalchitraPalette.primary,
    onPrimary = LightChalchitraPalette.onPrimary,
    secondary = LightChalchitraPalette.secondary,
    onSecondary = LightChalchitraPalette.onPrimary,
    tertiary = LightChalchitraPalette.tertiary,
    background = LightChalchitraPalette.bg,
    onBackground = LightChalchitraPalette.text,
    surface = LightChalchitraPalette.surface,
    onSurface = LightChalchitraPalette.text,
    surfaceVariant = LightChalchitraPalette.surfaceHi,
    onSurfaceVariant = LightChalchitraPalette.textDim,
    outline = LightChalchitraPalette.outline,
    outlineVariant = LightChalchitraPalette.border,
    error = LightChalchitraPalette.error,
    onError = LightChalchitraPalette.onError,
)

private val ChalchitraTypography = Typography(
    displaySmall = TextStyle(fontFamily = SyneDisplay, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, letterSpacing = (-0.5).sp),
    headlineSmall = TextStyle(fontFamily = SyneDisplay, fontWeight = FontWeight.Bold, fontSize = 20.sp, letterSpacing = (-0.3).sp),
    titleMedium = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.Bold, fontSize = 16.sp),
    titleSmall = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    bodyMedium = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelMedium = TextStyle(fontFamily = PlusJakartaSans, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
    labelSmall = TextStyle(fontFamily = JetBrainsMono, fontWeight = FontWeight.Medium, fontSize = 11.sp),
)

@Composable
private fun animThemeColor(target: Color, label: String): Color =
    animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = label
    ).value

@Composable
fun ChalchitraTheme(
    darkTheme: Boolean = true,
    forceDarkSystemBars: Boolean = false,
    content: @Composable () -> Unit,
) {
    val target = if (darkTheme) DarkChalchitraPalette else LightChalchitraPalette
    val palette = ChalchitraPalette(
        isDark = darkTheme,
        navBg = animThemeColor(target.navBg, "t_navBg"),
        bg = animThemeColor(target.bg, "t_bg"),
        surface = animThemeColor(target.surface, "t_surface"),
        surfaceHi = animThemeColor(target.surfaceHi, "t_surfaceHi"),
        surfaceTop = animThemeColor(target.surfaceTop, "t_surfaceTop"),
        primary = animThemeColor(target.primary, "t_primary"),
        primaryHover = animThemeColor(target.primaryHover, "t_primaryHover"),
        onPrimary = animThemeColor(target.onPrimary, "t_onPrimary"),
        secondary = animThemeColor(target.secondary, "t_secondary"),
        tertiary = animThemeColor(target.tertiary, "t_tertiary"),
        pink = animThemeColor(target.pink, "t_pink"),
        lime = animThemeColor(target.lime, "t_lime"),
        gold = animThemeColor(target.gold, "t_gold"),
        error = animThemeColor(target.error, "t_error"),
        onError = animThemeColor(target.onError, "t_onError"),
        text = animThemeColor(target.text, "t_text"),
        textDim = animThemeColor(target.textDim, "t_textDim"),
        outline = animThemeColor(target.outline, "t_outline"),
        border = animThemeColor(target.border, "t_border"),
        borderHi = animThemeColor(target.borderHi, "t_borderHi"),
        ambient0 = animThemeColor(target.ambient0, "t_amb0"),
        ambient1 = animThemeColor(target.ambient1, "t_amb1"),
        ambient2 = animThemeColor(target.ambient2, "t_amb2"),
        ambient3 = animThemeColor(target.ambient3, "t_amb3"),
        hero0 = animThemeColor(target.hero0, "t_hero0"),
        hero1 = animThemeColor(target.hero1, "t_hero1"),
        hero2 = animThemeColor(target.hero2, "t_hero2"),
    )
    val baseScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val colorScheme = baseScheme.copy(
        primary = palette.primary,
        onPrimary = palette.onPrimary,
        secondary = palette.secondary,
        onSecondary = palette.onPrimary,
        tertiary = palette.tertiary,
        background = palette.bg,
        onBackground = palette.text,
        surface = palette.surface,
        onSurface = palette.text,
        surfaceVariant = palette.surfaceHi,
        onSurfaceVariant = palette.textDim,
        outline = palette.outline,
        outlineVariant = palette.border,
        error = palette.error,
        onError = palette.onError,
    )
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            val useLightIcons = darkTheme || forceDarkSystemBars
            controller.isAppearanceLightStatusBars = !useLightIcons
            controller.isAppearanceLightNavigationBars = !useLightIcons
        }
    }

    CompositionLocalProvider(LocalChalchitraPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ChalchitraTypography,
            content = content,
        )
    }
}
