package space.airsilo.chalchitra.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Chalchitra v3.0.0 signature icon family — bespoke soft-rounded duotone/geometric
 * icons crafted to feel crisp and distinct from VLC/stock Android wireframe icons.
 * Zero external icon-pack bloat.
 */
object ChalchitraIcons {

    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()

    // Soft-rounded play wedge
    val Play: ImageVector by lazy {
        icon("Play") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(7.2f, 6.2f)
                curveTo(7.2f, 4.7f, 8.9f, 3.8f, 10.2f, 4.6f)
                lineTo(18.9f, 10.4f)
                curveTo(20.0f, 11.1f, 20.0f, 12.9f, 18.9f, 13.6f)
                lineTo(10.2f, 19.4f)
                curveTo(8.9f, 20.2f, 7.2f, 19.3f, 7.2f, 17.8f)
                close()
            }
        }
    }

    // Twin soft capsule pause bars
    val Pause: ImageVector by lazy {
        icon("Pause") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(7.5f, 4.5f)
                curveTo(6.4f, 4.5f, 5.5f, 5.4f, 5.5f, 6.5f)
                lineTo(5.5f, 17.5f)
                curveTo(5.5f, 18.6f, 6.4f, 19.5f, 7.5f, 19.5f)
                curveTo(8.6f, 19.5f, 9.5f, 18.6f, 9.5f, 17.5f)
                lineTo(9.5f, 6.5f)
                curveTo(9.5f, 5.4f, 8.6f, 4.5f, 7.5f, 4.5f)
                close()
                moveTo(16.5f, 4.5f)
                curveTo(15.4f, 4.5f, 14.5f, 5.4f, 14.5f, 6.5f)
                lineTo(14.5f, 17.5f)
                curveTo(14.5f, 18.6f, 15.4f, 19.5f, 16.5f, 19.5f)
                curveTo(17.6f, 19.5f, 18.5f, 18.6f, 18.5f, 17.5f)
                lineTo(18.5f, 6.5f)
                curveTo(18.5f, 5.4f, 17.6f, 4.5f, 16.5f, 4.5f)
                close()
            }
        }
    }

    // Rounded capsule + wedge skip controls
    val SkipPrev: ImageVector by lazy {
        icon("SkipPrev") {
            path(fill = SolidColor(Color.White)) {
                moveTo(6.2f, 5.5f)
                curveTo(5.4f, 5.5f, 4.8f, 6.1f, 4.8f, 6.9f)
                lineTo(4.8f, 17.1f)
                curveTo(4.8f, 17.9f, 5.4f, 18.5f, 6.2f, 18.5f)
                curveTo(7.0f, 18.5f, 7.6f, 17.9f, 7.6f, 17.1f)
                lineTo(7.6f, 6.9f)
                curveTo(7.6f, 6.1f, 7.0f, 5.5f, 6.2f, 5.5f)
                close()
                moveTo(19.0f, 7.1f)
                curveTo(19.0f, 5.8f, 17.5f, 5.0f, 16.4f, 5.7f)
                lineTo(9.8f, 10.6f)
                curveTo(8.9f, 11.3f, 8.9f, 12.7f, 9.8f, 13.4f)
                lineTo(16.4f, 18.3f)
                curveTo(17.5f, 19.0f, 19.0f, 18.2f, 19.0f, 16.9f)
                close()
            }
        }
    }

    val SkipNext: ImageVector by lazy {
        icon("SkipNext") {
            path(fill = SolidColor(Color.White)) {
                moveTo(17.8f, 5.5f)
                curveTo(18.6f, 5.5f, 19.2f, 6.1f, 19.2f, 6.9f)
                lineTo(19.2f, 17.1f)
                curveTo(19.2f, 17.9f, 18.6f, 18.5f, 17.8f, 18.5f)
                curveTo(17.0f, 18.5f, 16.4f, 17.9f, 16.4f, 17.1f)
                lineTo(16.4f, 6.9f)
                curveTo(16.4f, 6.1f, 17.0f, 5.5f, 17.8f, 5.5f)
                close()
                moveTo(5.0f, 7.1f)
                curveTo(5.0f, 5.8f, 6.5f, 5.0f, 7.6f, 5.7f)
                lineTo(14.2f, 10.6f)
                curveTo(15.1f, 11.3f, 15.1f, 12.7f, 14.2f, 13.4f)
                lineTo(7.6f, 18.3f)
                curveTo(6.5f, 19.0f, 5.0f, 18.2f, 5.0f, 16.9f)
                close()
            }
        }
    }

    // Modern arrow-left with stem
    val Back: ImageVector by lazy {
        icon("Back") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 12f); lineTo(5.5f, 12f)
                moveTo(11.2f, 6.2f); lineTo(5.2f, 12f); lineTo(11.2f, 17.8f)
            }
        }
    }

    // Soft layered folder (distinct from wireframe)
    val Folder: ImageVector by lazy {
        icon("Folder") {
            path(fill = SolidColor(Color.White.copy(alpha = 0.22f))) {
                moveTo(3f, 8.2f)
                curveTo(3f, 6.4f, 4.4f, 5f, 6.2f, 5f)
                lineTo(9.4f, 5f)
                curveTo(10.1f, 5f, 10.8f, 5.3f, 11.3f, 5.8f)
                lineTo(12.6f, 7.2f)
                lineTo(18.2f, 7.2f)
                curveTo(19.8f, 7.2f, 21f, 8.4f, 21f, 10f)
                lineTo(21f, 16.8f)
                curveTo(21f, 18.6f, 19.6f, 20f, 17.8f, 20f)
                lineTo(6.2f, 20f)
                curveTo(4.4f, 20f, 3f, 18.6f, 3f, 16.8f)
                close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 9f)
                curveTo(3f, 7.3f, 4.3f, 6f, 6f, 6f)
                lineTo(9.2f, 6f)
                lineTo(11.5f, 8.3f)
                lineTo(18f, 8.3f)
                curveTo(19.7f, 8.3f, 21f, 9.6f, 21f, 11.3f)
                lineTo(21f, 16.6f)
                curveTo(21f, 18.3f, 19.7f, 19.6f, 18f, 19.6f)
                lineTo(6f, 19.6f)
                curveTo(4.3f, 19.6f, 3f, 18.3f, 3f, 16.6f)
                close()
            }
        }
    }

    val Plus: ImageVector by lazy {
        icon("Plus") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.3f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 5f); lineTo(12f, 19f)
                moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }
    }

    // Stacked rounded cards + tiny play dot (not stock list lines)
    val Playlist: ImageVector by lazy {
        icon("Playlist") {
            path(fill = SolidColor(Color.White.copy(alpha = 0.24f))) {
                moveTo(6.5f, 4f); lineTo(17.5f, 4f)
                curveTo(18.6f, 4f, 19.5f, 4.9f, 19.5f, 6f)
                lineTo(19.5f, 7.5f); lineTo(4.5f, 7.5f)
                lineTo(4.5f, 6f); curveTo(4.5f, 4.9f, 5.4f, 4f, 6.5f, 4f); close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.5f, 10.2f)
                curveTo(3.5f, 8.9f, 4.5f, 7.9f, 5.8f, 7.9f)
                lineTo(18.2f, 7.9f)
                curveTo(19.5f, 7.9f, 20.5f, 8.9f, 20.5f, 10.2f)
                lineTo(20.5f, 17.5f)
                curveTo(20.5f, 18.8f, 19.5f, 19.8f, 18.2f, 19.8f)
                lineTo(5.8f, 19.8f)
                curveTo(4.5f, 19.8f, 3.5f, 18.8f, 3.5f, 17.5f)
                close()
                moveTo(6.5f, 4.8f); lineTo(17.5f, 4.8f)
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(10.3f, 11.4f); lineTo(14.9f, 13.9f); lineTo(10.3f, 16.4f); close()
            }
        }
    }

    // Duotone padlock
    val Lock: ImageVector by lazy {
        icon("Lock") {
            path(fill = SolidColor(Color.White.copy(alpha = 0.2f))) {
                moveTo(6f, 12.2f)
                curveTo(6f, 10.8f, 7.1f, 9.7f, 8.5f, 9.7f)
                lineTo(15.5f, 9.7f)
                curveTo(16.9f, 9.7f, 18f, 10.8f, 18f, 12.2f)
                lineTo(18f, 17.8f)
                curveTo(18f, 19.2f, 16.9f, 20.3f, 15.5f, 20.3f)
                lineTo(8.5f, 20.3f)
                curveTo(7.1f, 20.3f, 6f, 19.2f, 6f, 17.8f)
                close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 12.2f)
                curveTo(6f, 10.8f, 7.1f, 9.7f, 8.5f, 9.7f)
                lineTo(15.5f, 9.7f)
                curveTo(16.9f, 9.7f, 18f, 10.8f, 18f, 12.2f)
                lineTo(18f, 17.8f)
                curveTo(18f, 19.2f, 16.9f, 20.3f, 15.5f, 20.3f)
                lineTo(8.5f, 20.3f)
                curveTo(7.1f, 20.3f, 6f, 19.2f, 6f, 17.8f)
                close()
                moveTo(8.7f, 9.7f); lineTo(8.7f, 7.2f)
                curveTo(8.7f, 4.9f, 15.3f, 4.9f, 15.3f, 7.2f)
                lineTo(15.3f, 9.7f)
                moveTo(12f, 14f); lineTo(12f, 16.2f)
            }
        }
    }

    // Floating rounded mini-window PiP
    val Pip: ImageVector by lazy {
        icon("Pip") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.85f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 7.5f)
                curveTo(3f, 5.8f, 4.3f, 4.5f, 6f, 4.5f)
                lineTo(18f, 4.5f)
                curveTo(19.7f, 4.5f, 21f, 5.8f, 21f, 7.5f)
                lineTo(21f, 16.5f)
                curveTo(21f, 18.2f, 19.7f, 19.5f, 18f, 19.5f)
                lineTo(6f, 19.5f)
                curveTo(4.3f, 19.5f, 3f, 18.2f, 3f, 16.5f)
                close()
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 12.2f)
                curveTo(11.4f, 12.2f, 11f, 12.6f, 11f, 13.2f)
                lineTo(11f, 16.3f)
                curveTo(11f, 16.9f, 11.4f, 17.3f, 12f, 17.3f)
                lineTo(17.8f, 17.3f)
                curveTo(18.4f, 17.3f, 18.8f, 16.9f, 18.8f, 16.3f)
                lineTo(18.8f, 13.2f)
                curveTo(18.8f, 12.6f, 18.4f, 12.2f, 17.8f, 12.2f)
                close()
            }
        }
    }

    // Minimalist rounded equalizer mixer
    val Tune: ImageVector by lazy {
        icon("Tune") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(4f, 7f); lineTo(20f, 7f)
                moveTo(4f, 12f); lineTo(20f, 12f)
                moveTo(4f, 17f); lineTo(20f, 17f)
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(9f, 5f); curveTo(10.1f, 5f, 11f, 5.9f, 11f, 7f); curveTo(11f, 8.1f, 10.1f, 9f, 9f, 9f); curveTo(7.9f, 9f, 7f, 8.1f, 7f, 7f); curveTo(7f, 5.9f, 7.9f, 5f, 9f, 5f); close()
                moveTo(15.5f, 10f); curveTo(16.6f, 10f, 17.5f, 10.9f, 17.5f, 12f); curveTo(17.5f, 13.1f, 16.6f, 14f, 15.5f, 14f); curveTo(14.4f, 14f, 13.5f, 13.1f, 13.5f, 12f); curveTo(13.5f, 10.9f, 14.4f, 10f, 15.5f, 10f); close()
                moveTo(10f, 15f); curveTo(11.1f, 15f, 12f, 15.9f, 12f, 17f); curveTo(12f, 18.1f, 11.1f, 19f, 10f, 19f); curveTo(8.9f, 19f, 8f, 18.1f, 8f, 17f); curveTo(8f, 15.9f, 8.9f, 15f, 10f, 15f); close()
            }
        }
    }

    val Flip: ImageVector by lazy {
        icon("Flip") {
            path(fill = SolidColor(Color.White.copy(alpha = 0.28f))) {
                moveTo(9.2f, 7.5f); lineTo(3.6f, 12f); lineTo(9.2f, 16.5f); close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 4f); lineTo(12f, 7f)
                moveTo(12f, 10.5f); lineTo(12f, 13.5f)
                moveTo(12f, 17f); lineTo(12f, 20f)
                moveTo(9.2f, 7.5f); lineTo(3.6f, 12f); lineTo(9.2f, 16.5f); close()
                moveTo(14.8f, 7.5f); lineTo(20.4f, 12f); lineTo(14.8f, 16.5f); close()
            }
        }
    }

    // Sleek capsule trash bin
    val Trash: ImageVector by lazy {
        icon("Trash") {
            path(fill = SolidColor(Color.White.copy(alpha = 0.2f))) {
                moveTo(6.5f, 8f); lineTo(17.5f, 8f); lineTo(16.6f, 18.5f)
                curveTo(16.5f, 19.6f, 15.6f, 20.5f, 14.4f, 20.5f)
                lineTo(9.6f, 20.5f)
                curveTo(8.4f, 20.5f, 7.5f, 19.6f, 7.4f, 18.5f); close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.5f, 7.3f); lineTo(19.5f, 7.3f)
                moveTo(9.3f, 7.3f); lineTo(9.8f, 4.6f); lineTo(14.2f, 4.6f); lineTo(14.7f, 7.3f)
                moveTo(6.5f, 8f); lineTo(7.4f, 18.5f)
                curveTo(7.5f, 19.6f, 8.4f, 20.5f, 9.6f, 20.5f)
                lineTo(14.4f, 20.5f)
                curveTo(15.6f, 20.5f, 16.5f, 19.6f, 16.6f, 18.5f)
                lineTo(17.5f, 8f)
                moveTo(10.5f, 11.4f); lineTo(10.5f, 16.4f)
                moveTo(13.5f, 11.4f); lineTo(13.5f, 16.4f)
            }
        }
    }

    // Modern rounded camera aperture icon
    val Camera: ImageVector by lazy {
        icon("Camera") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.85f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.5f, 9.8f)
                curveTo(3.5f, 8.1f, 4.8f, 6.8f, 6.5f, 6.8f)
                lineTo(8.3f, 6.8f); lineTo(9.6f, 4.6f); lineTo(14.4f, 4.6f)
                lineTo(15.7f, 6.8f); lineTo(17.5f, 6.8f)
                curveTo(19.2f, 6.8f, 20.5f, 8.1f, 20.5f, 9.8f)
                lineTo(20.5f, 16.6f)
                curveTo(20.5f, 18.3f, 19.2f, 19.6f, 17.5f, 19.6f)
                lineTo(6.5f, 19.6f)
                curveTo(4.8f, 19.6f, 3.5f, 18.3f, 3.5f, 16.6f)
                close()
                moveTo(12f, 10f)
                curveTo(13.8f, 10f, 15.2f, 11.4f, 15.2f, 13.2f)
                curveTo(15.2f, 15f, 13.8f, 16.4f, 12f, 16.4f)
                curveTo(10.2f, 16.4f, 8.8f, 15f, 8.8f, 13.2f)
                curveTo(8.8f, 11.4f, 10.2f, 10f, 12f, 10f)
            }
        }
    }

    // Minimalist squircle Info
    val Info: ImageVector by lazy {
        icon("Info") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 3.2f)
                curveTo(16.9f, 3.2f, 20.8f, 7.1f, 20.8f, 12f)
                curveTo(20.8f, 16.9f, 16.9f, 20.8f, 12f, 20.8f)
                curveTo(7.1f, 20.8f, 3.2f, 16.9f, 3.2f, 12f)
                curveTo(3.2f, 7.1f, 7.1f, 3.2f, 12f, 3.2f)
                moveTo(12f, 11.1f); lineTo(12f, 16.4f)
                moveTo(12f, 7.6f); lineTo(12f, 7.9f)
            }
        }
    }

    // Modern search lens with subtle inner glint
    val Search: ImageVector by lazy {
        icon("Search") {
            path(fill = SolidColor(Color.White.copy(alpha = 0.16f))) {
                moveTo(10.6f, 4f)
                curveTo(14.3f, 4f, 17.2f, 6.9f, 17.2f, 10.6f)
                curveTo(17.2f, 14.3f, 14.3f, 17.2f, 10.6f, 17.2f)
                curveTo(6.9f, 17.2f, 4f, 14.3f, 4f, 10.6f)
                curveTo(4f, 6.9f, 6.9f, 4f, 10.6f, 4f)
                close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(10.6f, 4f)
                curveTo(14.3f, 4f, 17.2f, 6.9f, 17.2f, 10.6f)
                curveTo(17.2f, 14.3f, 14.3f, 17.2f, 10.6f, 17.2f)
                curveTo(6.9f, 17.2f, 4f, 14.3f, 4f, 10.6f)
                curveTo(4f, 6.9f, 6.9f, 4f, 10.6f, 4f)
                moveTo(15.7f, 15.7f); lineTo(20.1f, 20.1f)
            }
        }
    }

    // Sleek open-arc clock history
    val History: ImageVector by lazy {
        icon("History") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.95f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.5f, 11.2f)
                curveTo(4.9f, 7.1f, 8.2f, 4f, 12.2f, 4f)
                curveTo(16.5f, 4f, 20f, 7.6f, 20f, 12f)
                curveTo(20f, 16.4f, 16.5f, 20f, 12.2f, 20f)
                curveTo(9.4f, 20f, 7f, 18.6f, 5.6f, 16.4f)
                moveTo(2.9f, 8.8f); lineTo(4.5f, 11.4f); lineTo(7.1f, 9.8f)
                moveTo(12.2f, 7.8f); lineTo(12.2f, 12.2f); lineTo(15.4f, 14.0f)
            }
        }
    }

    // Pill-spaced vertical overflow
    val MoreVert: ImageVector by lazy {
        icon("MoreVert") {
            path(fill = SolidColor(Color.White), pathFillType = PathFillType.NonZero) {
                moveTo(12f, 4.3f); curveTo(13.2f, 4.3f, 13.8f, 4.9f, 13.8f, 6.0f)
                curveTo(13.8f, 7.1f, 13.2f, 7.7f, 12f, 7.7f); curveTo(10.8f, 7.7f, 10.2f, 7.1f, 10.2f, 6.0f); close()
                moveTo(12f, 10.3f); curveTo(13.2f, 10.3f, 13.8f, 10.9f, 13.8f, 12.0f)
                curveTo(13.8f, 13.1f, 13.2f, 13.7f, 12f, 13.7f); curveTo(10.8f, 13.7f, 10.2f, 13.1f, 10.2f, 12.0f); close()
                moveTo(12f, 16.3f); curveTo(13.2f, 16.3f, 13.8f, 16.9f, 13.8f, 18.0f)
                curveTo(13.8f, 19.1f, 13.2f, 19.7f, 12f, 19.7f); curveTo(10.8f, 19.7f, 10.2f, 19.1f, 10.2f, 18.0f); close()
            }
        }
    }

    // Sleek 2×2 rounded bento grid (replaces boring 3-dot More tab icon)
    val MoreHoriz: ImageVector by lazy {
        icon("MoreHoriz") {
            path(fill = SolidColor(Color.White.copy(alpha = 0.25f))) {
                moveTo(13.6f, 4.2f); lineTo(18.2f, 4.2f)
                curveTo(19.2f, 4.2f, 20f, 5f, 20f, 6f); lineTo(20f, 10.2f)
                curveTo(20f, 11.2f, 19.2f, 12f, 18.2f, 12f); lineTo(13.6f, 12f)
                curveTo(12.6f, 12f, 11.8f, 11.2f, 11.8f, 10.2f); lineTo(11.8f, 6f)
                curveTo(11.8f, 5f, 12.6f, 4.2f, 13.6f, 4.2f); close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.75f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // top-left
                moveTo(5.8f, 4.2f); lineTo(8.6f, 4.2f); curveTo(9.5f, 4.2f, 10.2f, 4.9f, 10.2f, 5.8f)
                lineTo(10.2f, 8.6f); curveTo(10.2f, 9.5f, 9.5f, 10.2f, 8.6f, 10.2f)
                lineTo(5.8f, 10.2f); curveTo(4.9f, 10.2f, 4.2f, 9.5f, 4.2f, 8.6f)
                lineTo(4.2f, 5.8f); curveTo(4.2f, 4.9f, 4.9f, 4.2f, 5.8f, 4.2f); close()
                // top-right
                moveTo(15.4f, 4.2f); lineTo(18.2f, 4.2f); curveTo(19.1f, 4.2f, 19.8f, 4.9f, 19.8f, 5.8f)
                lineTo(19.8f, 8.6f); curveTo(19.8f, 9.5f, 19.1f, 10.2f, 18.2f, 10.2f)
                lineTo(15.4f, 10.2f); curveTo(14.5f, 10.2f, 13.8f, 9.5f, 13.8f, 8.6f)
                lineTo(13.8f, 5.8f); curveTo(13.8f, 4.9f, 14.5f, 4.2f, 15.4f, 4.2f); close()
                // bottom-left
                moveTo(5.8f, 13.8f); lineTo(8.6f, 13.8f); curveTo(9.5f, 13.8f, 10.2f, 14.5f, 10.2f, 15.4f)
                lineTo(10.2f, 18.2f); curveTo(10.2f, 19.1f, 9.5f, 19.8f, 8.6f, 19.8f)
                lineTo(5.8f, 19.8f); curveTo(4.9f, 19.8f, 4.2f, 19.1f, 4.2f, 18.2f)
                lineTo(4.2f, 15.4f); curveTo(4.2f, 14.5f, 4.9f, 13.8f, 5.8f, 13.8f); close()
                // bottom-right
                moveTo(15.4f, 13.8f); lineTo(18.2f, 13.8f); curveTo(19.1f, 13.8f, 19.8f, 14.5f, 19.8f, 15.4f)
                lineTo(19.8f, 18.2f); curveTo(19.8f, 19.1f, 19.1f, 19.8f, 18.2f, 19.8f)
                lineTo(15.4f, 19.8f); curveTo(14.5f, 19.8f, 13.8f, 19.1f, 13.8f, 18.2f)
                lineTo(13.8f, 15.4f); curveTo(13.8f, 14.5f, 14.5f, 13.8f, 15.4f, 13.8f); close()
            }
        }
    }

    // Modern cinema screen with centered play glyph (distinct from VLC clapperboard!)
    val VideoTab: ImageVector by lazy {
        icon("VideoTab") {
            path(fill = SolidColor(Color.White.copy(alpha = 0.2f))) {
                moveTo(3f, 7.6f)
                curveTo(3f, 5.9f, 4.3f, 4.6f, 6f, 4.6f)
                lineTo(18f, 4.6f)
                curveTo(19.7f, 4.6f, 21f, 5.9f, 21f, 7.6f)
                lineTo(21f, 16.4f)
                curveTo(21f, 18.1f, 19.7f, 19.4f, 18f, 19.4f)
                lineTo(6f, 19.4f)
                curveTo(4.3f, 19.4f, 3f, 18.1f, 3f, 16.4f)
                close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.85f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 7.6f)
                curveTo(3f, 5.9f, 4.3f, 4.6f, 6f, 4.6f)
                lineTo(18f, 4.6f)
                curveTo(19.7f, 4.6f, 21f, 5.9f, 21f, 7.6f)
                lineTo(21f, 16.4f)
                curveTo(21f, 18.1f, 19.7f, 19.4f, 18f, 19.4f)
                lineTo(6f, 19.4f)
                curveTo(4.3f, 19.4f, 3f, 18.1f, 3f, 16.4f)
                close()
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(10.0f, 8.9f)
                curveTo(10.0f, 8.4f, 10.6f, 8.1f, 11.0f, 8.4f)
                lineTo(15.6f, 11.3f)
                curveTo(16.0f, 11.6f, 16.0f, 12.4f, 15.6f, 12.7f)
                lineTo(11.0f, 15.6f)
                curveTo(10.6f, 15.9f, 10.0f, 15.6f, 10.0f, 15.1f)
                close()
            }
        }
    }

    // Modern audio waveform equalizer (distinct from plain music note!)
    val AudioTab: ImageVector by lazy {
        icon("AudioTab") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.3f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(4.5f, 10.5f); lineTo(4.5f, 13.5f)
                moveTo(8.2f, 7.0f); lineTo(8.2f, 17.0f)
                moveTo(12.0f, 4.5f); lineTo(12.0f, 19.5f)
                moveTo(15.8f, 7.8f); lineTo(15.8f, 16.2f)
                moveTo(19.5f, 10.5f); lineTo(19.5f, 13.5f)
            }
        }
    }

    val Close: ImageVector by lazy {
        icon("Close") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(6.5f, 6.5f); lineTo(17.5f, 17.5f)
                moveTo(17.5f, 6.5f); lineTo(6.5f, 17.5f)
            }
        }
    }

    // Double-arc smooth refresh orbit
    val Refresh: ImageVector by lazy {
        icon("Refresh") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.95f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.8f, 10.4f)
                curveTo(5.8f, 6.3f, 9.7f, 3.8f, 13.8f, 4.5f)
                curveTo(16.1f, 4.9f, 18.0f, 6.3f, 19.1f, 8.3f)
                moveTo(16.2f, 8.4f); lineTo(19.4f, 8.5f); lineTo(19.5f, 5.2f)
                moveTo(19.2f, 13.6f)
                curveTo(18.2f, 17.7f, 14.3f, 20.2f, 10.2f, 19.5f)
                curveTo(7.9f, 19.1f, 6.0f, 17.7f, 4.9f, 15.7f)
                moveTo(7.8f, 15.6f); lineTo(4.6f, 15.5f); lineTo(4.5f, 18.8f)
            }
        }
    }

    val Globe: ImageVector by lazy {
        icon("Globe") {
            path(fill = SolidColor(Color.White.copy(alpha = 0.14f))) {
                moveTo(12f, 3.2f)
                curveTo(16.9f, 3.2f, 20.8f, 7.1f, 20.8f, 12f)
                curveTo(20.8f, 16.9f, 16.9f, 20.8f, 12f, 20.8f)
                curveTo(7.1f, 20.8f, 3.2f, 16.9f, 3.2f, 12f)
                curveTo(3.2f, 7.1f, 7.1f, 3.2f, 12f, 3.2f)
                close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.8f
            ) {
                moveTo(12f, 3.2f)
                curveTo(16.9f, 3.2f, 20.8f, 7.1f, 20.8f, 12f)
                curveTo(20.8f, 16.9f, 16.9f, 20.8f, 12f, 20.8f)
                curveTo(7.1f, 20.8f, 3.2f, 16.9f, 3.2f, 12f)
                curveTo(3.2f, 7.1f, 7.1f, 3.2f, 12f, 3.2f)
                moveTo(3.5f, 12f); lineTo(20.5f, 12f)
                moveTo(12f, 3.2f); curveTo(14.9f, 6.4f, 14.9f, 17.6f, 12f, 20.8f)
                moveTo(12f, 3.2f); curveTo(9.1f, 6.4f, 9.1f, 17.6f, 12f, 20.8f)
            }
        }
    }

    val Restore: ImageVector by lazy {
        icon("Restore") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.8f, 9.0f)
                curveTo(6.1f, 5.9f, 9.0f, 4.0f, 12.2f, 4.0f)
                curveTo(16.6f, 4.0f, 20.1f, 7.6f, 20.1f, 12.0f)
                curveTo(20.1f, 16.4f, 16.6f, 20.0f, 12.2f, 20.0f)
                curveTo(8.5f, 20.0f, 5.4f, 17.5f, 4.5f, 14.1f)
                moveTo(8.6f, 8.9f); lineTo(4.4f, 9.1f); lineTo(4.2f, 4.8f)
            }
        }
    }

    val Storage: ImageVector by lazy {
        icon("Storage") {
            path(fill = SolidColor(Color.White.copy(alpha = 0.2f))) {
                moveTo(4f, 12.8f); lineTo(20f, 12.8f); lineTo(20f, 16.8f)
                curveTo(20f, 18f, 19f, 19f, 17.8f, 19f); lineTo(6.2f, 19f)
                curveTo(5f, 19f, 4f, 18f, 4f, 16.8f); close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 7.2f)
                curveTo(4f, 6f, 5f, 5f, 6.2f, 5f)
                lineTo(17.8f, 5f)
                curveTo(19f, 5f, 20f, 6f, 20f, 7.2f)
                lineTo(20f, 16.8f)
                curveTo(20f, 18f, 19f, 19f, 17.8f, 19f)
                lineTo(6.2f, 19f)
                curveTo(5f, 19f, 4f, 18f, 4f, 16.8f)
                close()
                moveTo(4f, 12.4f); lineTo(20f, 12.4f)
                moveTo(7.8f, 15.7f); lineTo(10.8f, 15.7f)
                moveTo(15.8f, 15.7f); lineTo(16.2f, 15.7f)
            }
        }
    }

    val RotateScreen: ImageVector by lazy {
        icon("RotateScreen") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.5f, 5.5f); lineTo(15.5f, 5.5f)
                curveTo(16.6f, 5.5f, 17.5f, 6.4f, 17.5f, 7.5f)
                lineTo(17.5f, 16.5f)
                curveTo(17.5f, 17.6f, 16.6f, 18.5f, 15.5f, 18.5f)
                lineTo(8.5f, 18.5f)
                curveTo(7.4f, 18.5f, 6.5f, 17.6f, 6.5f, 16.5f)
                lineTo(6.5f, 7.5f)
                curveTo(6.5f, 6.4f, 7.4f, 5.5f, 8.5f, 5.5f); close()
                moveTo(19.3f, 4.3f); curveTo(21.1f, 6.1f, 21.8f, 8.2f, 21.6f, 10.6f)
                moveTo(4.7f, 19.7f); curveTo(2.9f, 17.9f, 2.2f, 15.8f, 2.4f, 13.4f)
            }
        }
    }

    val HeartOutline: ImageVector by lazy {
        icon("HeartOutline") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 19.8f)
                curveTo(12f, 19.8f, 4.2f, 14.9f, 4.2f, 9.2f)
                curveTo(4.2f, 6.5f, 6.2f, 4.6f, 8.6f, 4.6f)
                curveTo(10.1f, 4.6f, 11.4f, 5.4f, 12f, 6.6f)
                curveTo(12.6f, 5.4f, 13.9f, 4.6f, 15.4f, 4.6f)
                curveTo(17.8f, 4.6f, 19.8f, 6.5f, 19.8f, 9.2f)
                curveTo(19.8f, 14.9f, 12f, 19.8f, 12f, 19.8f)
                close()
            }
        }
    }

    val HeartFilled: ImageVector by lazy {
        icon("HeartFilled") {
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 19.8f)
                curveTo(12f, 19.8f, 4.2f, 14.9f, 4.2f, 9.2f)
                curveTo(4.2f, 6.5f, 6.2f, 4.6f, 8.6f, 4.6f)
                curveTo(10.1f, 4.6f, 11.4f, 5.4f, 12f, 6.6f)
                curveTo(12.6f, 5.4f, 13.9f, 4.6f, 15.4f, 4.6f)
                curveTo(17.8f, 4.6f, 19.8f, 6.5f, 19.8f, 9.2f)
                curveTo(19.8f, 14.9f, 12f, 19.8f, 12f, 19.8f)
                close()
            }
        }
    }

    val GridView: ImageVector by lazy {
        icon("GridView") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 4f); lineTo(10.2f, 4f); lineTo(10.2f, 10.2f); lineTo(4f, 10.2f); close()
                moveTo(13.8f, 4f); lineTo(20f, 4f); lineTo(20f, 10.2f); lineTo(13.8f, 10.2f); close()
                moveTo(4f, 13.8f); lineTo(10.2f, 13.8f); lineTo(10.2f, 20f); lineTo(4f, 20f); close()
                moveTo(13.8f, 13.8f); lineTo(20f, 13.8f); lineTo(20f, 20f); lineTo(13.8f, 20f); close()
            }
        }
    }

    val ListView: ImageVector by lazy {
        icon("ListView") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(4.5f, 7f); lineTo(6.5f, 7f)
                moveTo(10f, 7f); lineTo(19.5f, 7f)
                moveTo(4.5f, 12f); lineTo(6.5f, 12f)
                moveTo(10f, 12f); lineTo(19.5f, 12f)
                moveTo(4.5f, 17f); lineTo(6.5f, 17f)
                moveTo(10f, 17f); lineTo(19.5f, 17f)
            }
        }
    }

    val Timer: ImageVector by lazy {
        icon("Timer") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.5f, 3.5f); lineTo(14.5f, 3.5f)
                moveTo(12f, 3.5f); lineTo(12f, 5.8f)
                moveTo(12f, 5.8f)
                curveTo(16.1f, 5.8f, 19.3f, 9.0f, 19.3f, 13.1f)
                curveTo(19.3f, 17.2f, 16.1f, 20.4f, 12f, 20.4f)
                curveTo(7.9f, 20.4f, 4.7f, 17.2f, 4.7f, 13.1f)
                curveTo(4.7f, 9.0f, 7.9f, 5.8f, 12f, 5.8f)
                moveTo(12f, 9.5f); lineTo(12f, 13.2f); lineTo(14.8f, 14.9f)
            }
        }
    }

    val Shuffle: ImageVector by lazy {
        icon("Shuffle") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.5f, 4.5f); lineTo(20f, 7.5f); lineTo(16.5f, 10.5f)
                moveTo(4f, 17f); lineTo(8.2f, 17f); lineTo(14.8f, 7.5f); lineTo(20f, 7.5f)
                moveTo(16.5f, 13.5f); lineTo(20f, 16.5f); lineTo(16.5f, 19.5f)
                moveTo(4f, 7.5f); lineTo(8.2f, 7.5f); lineTo(10.3f, 10.4f)
                moveTo(13.6f, 14.6f); lineTo(14.8f, 16.5f); lineTo(20f, 16.5f)
            }
        }
    }

    val Repeat: ImageVector by lazy {
        icon("Repeat") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.5f, 4.5f); lineTo(19.5f, 7.5f); lineTo(16.5f, 10.5f)
                moveTo(4.5f, 11.5f); lineTo(4.5f, 10.2f)
                curveTo(4.5f, 8.7f, 5.7f, 7.5f, 7.2f, 7.5f); lineTo(19.5f, 7.5f)
                moveTo(7.5f, 19.5f); lineTo(4.5f, 16.5f); lineTo(7.5f, 13.5f)
                moveTo(19.5f, 12.5f); lineTo(19.5f, 13.8f)
                curveTo(19.5f, 15.3f, 18.3f, 16.5f, 16.8f, 16.5f); lineTo(4.5f, 16.5f)
            }
        }
    }

    val RepeatOne: ImageVector by lazy {
        icon("RepeatOne") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.5f, 4.5f); lineTo(19.5f, 7.5f); lineTo(16.5f, 10.5f)
                moveTo(4.5f, 11.5f); lineTo(4.5f, 10.2f)
                curveTo(4.5f, 8.7f, 5.7f, 7.5f, 7.2f, 7.5f); lineTo(19.5f, 7.5f)
                moveTo(7.5f, 19.5f); lineTo(4.5f, 16.5f); lineTo(7.5f, 13.5f)
                moveTo(19.5f, 12.5f); lineTo(19.5f, 13.8f)
                curveTo(19.5f, 15.3f, 18.3f, 16.5f, 16.8f, 16.5f); lineTo(4.5f, 16.5f)
                // Clean centered "1"
                moveTo(11f, 10.6f); lineTo(12.2f, 9.6f); lineTo(12.2f, 14.4f)
            }
        }
    }

    val VolumeUp: ImageVector by lazy {
        icon("VolumeUp") {
            path(
                fill = SolidColor(Color.White),
                stroke = SolidColor(Color.White),
                strokeLineWidth = 0.7f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.2f, 9.2f); lineTo(7.8f, 9.2f); lineTo(12f, 5.6f)
                lineTo(12f, 18.4f); lineTo(7.8f, 14.8f); lineTo(4.2f, 14.8f); close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(15.2f, 9.1f)
                curveTo(16.6f, 10.5f, 16.6f, 13.5f, 15.2f, 14.9f)
                moveTo(18.0f, 6.7f)
                curveTo(20.8f, 9.5f, 20.8f, 14.5f, 18.0f, 17.3f)
            }
        }
    }

    val Brightness: ImageVector by lazy {
        icon("Brightness") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 8.2f)
                curveTo(14.1f, 8.2f, 15.8f, 9.9f, 15.8f, 12f)
                curveTo(15.8f, 14.1f, 14.1f, 15.8f, 12f, 15.8f)
                curveTo(9.9f, 15.8f, 8.2f, 14.1f, 8.2f, 12f)
                curveTo(8.2f, 9.9f, 9.9f, 8.2f, 12f, 8.2f)
                moveTo(12f, 3.2f); lineTo(12f, 5.4f)
                moveTo(12f, 18.6f); lineTo(12f, 20.8f)
                moveTo(3.2f, 12f); lineTo(5.4f, 12f)
                moveTo(18.6f, 12f); lineTo(20.8f, 12f)
                moveTo(5.8f, 5.8f); lineTo(7.4f, 7.4f)
                moveTo(16.6f, 16.6f); lineTo(18.2f, 18.2f)
                moveTo(18.2f, 5.8f); lineTo(16.6f, 7.4f)
                moveTo(7.4f, 16.6f); lineTo(5.8f, 18.2f)
            }
        }
    }
}
