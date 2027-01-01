package top.uxjl.echo.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Phosphor-inspired Duotone icon system (Style A):
 * Unified 24dp optical grid, 1.85dp rounded stroke + 14% tinted duotone inner fill.
 * Because Compose ColorFilter.tint(color, BlendMode.SrcIn) multiplies alpha per-path,
 * both the crisp stroke (100%) and soft inner fill (14%) animate harmoniously with one tint!
 */
object EchoIcons {
    private const val DUOTONE_ALPHA = 0.14f
    private const val STROKE_W = 1.85f

    val Search: ImageVector by lazy {
        ImageVector.Builder("Search", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Black),
                fillAlpha = 0.10f
            ) {
                moveTo(11f, 18.5f)
                arcToRelative(7.5f, 7.5f, 0f, true, true, 0f, -15f)
                arcToRelative(7.5f, 7.5f, 0f, true, true, 0f, 15f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_W,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 18.5f)
                arcToRelative(7.5f, 7.5f, 0f, true, true, 0f, -15f)
                arcToRelative(7.5f, 7.5f, 0f, true, true, 0f, 15f)
                moveTo(20.5f, 20.5f)
                lineTo(16.4f, 16.4f)
            }
        }.build()
    }

    val Copy: ImageVector by lazy {
        ImageVector.Builder("Copy", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_W,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 9f)
                horizontalLineTo(19f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
                verticalLineTo(19f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                horizontalLineTo(10f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                verticalLineTo(11f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                close()
                moveTo(5f, 15f)
                horizontalLineTo(4f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                verticalLineTo(5f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                horizontalLineTo(12f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
                verticalLineTo(6f)
            }
        }.build()
    }

    val StarOutline: ImageVector by lazy {
        ImageVector.Builder("StarOutline", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_W,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(14.75f, 8.6f)
                lineTo(20.9f, 9.5f)
                lineTo(16.45f, 13.85f)
                lineTo(17.5f, 20f)
                lineTo(12f, 17.1f)
                lineTo(6.5f, 20f)
                lineTo(7.55f, 13.85f)
                lineTo(3.1f, 9.5f)
                lineTo(9.25f, 8.6f)
                close()
            }
        }.build()
    }

    val StarFilled: ImageVector by lazy {
        ImageVector.Builder("StarFilled", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 3f)
                lineTo(14.75f, 8.6f)
                lineTo(20.9f, 9.5f)
                lineTo(16.45f, 13.85f)
                lineTo(17.5f, 20f)
                lineTo(12f, 17.1f)
                lineTo(6.5f, 20f)
                lineTo(7.55f, 13.85f)
                lineTo(3.1f, 9.5f)
                lineTo(9.25f, 8.6f)
                close()
            }
        }.build()
    }

    /** Unified Phosphor Duotone Star for sidebar navigation */
    val Trash: ImageVector by lazy {
        ImageVector.Builder("Trash", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_W,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6f)
                horizontalLineTo(20f)
                moveTo(18f, 6f)
                lineTo(17f, 19.5f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 1.5f)
                horizontalLineTo(9f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -1.5f)
                lineTo(6f, 6f)
                moveTo(9.5f, 6f)
                verticalLineTo(4f)
                horizontalLineTo(14.5f)
                verticalLineTo(6f)
            }
        }.build()
    }

    val Check: ImageVector by lazy {
        ImageVector.Builder("Check", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 12.5f)
                lineTo(9.5f, 17f)
                lineTo(19f, 7.5f)
            }
        }.build()
    }

    val ExternalLink: ImageVector by lazy {
        ImageVector.Builder("ExternalLink", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_W,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14f, 4f)
                horizontalLineTo(20f)
                verticalLineTo(10f)
                moveTo(10f, 14f)
                lineTo(20f, 4f)
                moveTo(18f, 13f)
                verticalLineTo(18f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                horizontalLineTo(6f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                verticalLineTo(8f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                horizontalLineTo(11f)
            }
        }.build()
    }

    val Close: ImageVector by lazy {
        ImageVector.Builder("Close", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.5f, 6.5f)
                lineTo(17.5f, 17.5f)
                moveTo(17.5f, 6.5f)
                lineTo(6.5f, 17.5f)
            }
        }.build()
    }

    val BellOff: ImageVector by lazy {
        ImageVector.Builder("BellOff", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_W,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 15f)
                verticalLineTo(10f)
                arcToRelative(6f, 6f, 0f, false, false, -9.5f, -4.8f)
                moveTo(6f, 10f)
                verticalLineTo(15f)
                lineTo(4f, 17f)
                horizontalLineTo(17f)
                moveTo(10f, 20f)
                arcToRelative(2f, 2f, 0f, false, false, 4f, 0f)
                moveTo(3f, 3f)
                lineTo(21f, 21f)
            }
        }.build()
    }
    val ChevronRight: ImageVector by lazy {
        ImageVector.Builder("ChevronRight", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.5f, 6.5f)
                lineTo(15f, 12f)
                lineTo(9.5f, 17.5f)
            }
        }.build()
    }

    val ArrowLeft: ImageVector by lazy {
        ImageVector.Builder("ArrowLeft", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.95f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 12f)
                horizontalLineTo(5.5f)
                moveTo(11.5f, 6f)
                lineTo(5.5f, 12f)
                lineTo(11.5f, 18f)
            }
        }.build()
    }

    val Sidebar: ImageVector by lazy {
        ImageVector.Builder("Sidebar", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Black),
                fillAlpha = DUOTONE_ALPHA
            ) {
                moveTo(4.5f, 5f)
                horizontalLineTo(9.5f)
                verticalLineTo(19f)
                horizontalLineTo(4.5f)
                arcToRelative(1.5f, 1.5f, 0f, false, true, -1.5f, -1.5f)
                verticalLineTo(6.5f)
                arcToRelative(1.5f, 1.5f, 0f, false, true, 1.5f, -1.5f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_W,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 4.5f)
                horizontalLineTo(19f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
                verticalLineTo(17.5f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                horizontalLineTo(5f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                verticalLineTo(6.5f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                close()
                moveTo(9.5f, 4.5f)
                verticalLineTo(19.5f)
            }
        }.build()
    }

    val FileText: ImageVector by lazy {
        ImageVector.Builder("FileText", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Black),
                fillAlpha = DUOTONE_ALPHA
            ) {
                moveTo(6.5f, 3.5f)
                horizontalLineTo(17.5f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
                verticalLineTo(18.5f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                horizontalLineTo(6.5f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                verticalLineTo(5.5f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_W,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.5f, 3.5f)
                horizontalLineTo(17.5f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
                verticalLineTo(18.5f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                horizontalLineTo(6.5f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                verticalLineTo(5.5f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                close()
                moveTo(8.5f, 8.5f)
                horizontalLineTo(15.5f)
                moveTo(8.5f, 12f)
                horizontalLineTo(15.5f)
                moveTo(8.5f, 15.5f)
                horizontalLineTo(12.5f)
            }
        }.build()
    }

    val InfoCircle: ImageVector by lazy {
        ImageVector.Builder("InfoCircle", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Black),
                fillAlpha = DUOTONE_ALPHA
            ) {
                moveTo(12f, 21f)
                arcToRelative(9f, 9f, 0f, true, true, 0f, -18f)
                arcToRelative(9f, 9f, 0f, true, true, 0f, 18f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_W,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 21f)
                arcToRelative(9f, 9f, 0f, true, true, 0f, -18f)
                arcToRelative(9f, 9f, 0f, true, true, 0f, 18f)
                close()
                moveTo(12f, 11.2f)
                verticalLineTo(16.2f)
                moveTo(12f, 8.2f)
                horizontalLineTo(12.01f)
            }
        }.build()
    }
}
