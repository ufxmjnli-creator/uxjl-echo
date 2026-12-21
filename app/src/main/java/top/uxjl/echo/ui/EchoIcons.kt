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
    val StarDuotone: ImageVector by lazy {
        ImageVector.Builder("StarDuotone", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Black),
                fillAlpha = 0.16f
            ) {
                moveTo(12f, 3.2f)
                lineTo(14.7f, 8.7f)
                lineTo(20.8f, 9.6f)
                lineTo(16.4f, 13.9f)
                lineTo(17.45f, 19.9f)
                lineTo(12f, 17.05f)
                lineTo(6.55f, 19.9f)
                lineTo(7.6f, 13.9f)
                lineTo(3.2f, 9.6f)
                lineTo(9.3f, 8.7f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_W,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.2f)
                lineTo(14.7f, 8.7f)
                lineTo(20.8f, 9.6f)
                lineTo(16.4f, 13.9f)
                lineTo(17.45f, 19.9f)
                lineTo(12f, 17.05f)
                lineTo(6.55f, 19.9f)
                lineTo(7.6f, 13.9f)
                lineTo(3.2f, 9.6f)
                lineTo(9.3f, 8.7f)
                close()
            }
        }.build()
    }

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

    val MoreHoriz: ImageVector by lazy {
        ImageVector.Builder("MoreHoriz", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 12f)
                moveToRelative(-1.5f, 0f)
                arcToRelative(1.5f, 1.5f, 0f, true, true, 3.0f, 0f)
                arcToRelative(1.5f, 1.5f, 0f, true, true, -3.0f, 0f)
                moveTo(12f, 12f)
                moveToRelative(-1.5f, 0f)
                arcToRelative(1.5f, 1.5f, 0f, true, true, 3.0f, 0f)
                arcToRelative(1.5f, 1.5f, 0f, true, true, -3.0f, 0f)
                moveTo(18f, 12f)
                moveToRelative(-1.5f, 0f)
                arcToRelative(1.5f, 1.5f, 0f, true, true, 3.0f, 0f)
                arcToRelative(1.5f, 1.5f, 0f, true, true, -3.0f, 0f)
            }
        }.build()
    }

    val BrandMark: ImageVector by lazy {
        ImageVector.Builder("BrandMark", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(7.5f, 8.2f)
                arcToRelative(3.8f, 3.8f, 0f, true, false, 0f, 7.6f)
                arcToRelative(3.8f, 3.8f, 0f, true, false, 0f, -7.6f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12.8f, 7.1f)
                arcToRelative(7f, 7f, 0f, false, true, 0f, 9.8f)
                moveTo(15.8f, 4.2f)
                arcToRelative(11f, 11f, 0f, false, true, 0f, 15.6f)
            }
        }.build()
    }

    val Settings: ImageVector by lazy {
        ImageVector.Builder("Settings", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Black),
                fillAlpha = 0.12f
            ) {
                moveTo(12f, 15.2f)
                arcToRelative(3.2f, 3.2f, 0f, true, true, 0f, -6.4f)
                arcToRelative(3.2f, 3.2f, 0f, true, true, 0f, 6.4f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_W,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 15.2f)
                arcToRelative(3.2f, 3.2f, 0f, true, true, 0f, -6.4f)
                arcToRelative(3.2f, 3.2f, 0f, true, true, 0f, 6.4f)
                moveTo(19.4f, 15f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, 0.33f, 1.82f)
                lineToRelative(0.06f, 0.06f)
                arcToRelative(2f, 2f, 0f, true, true, -2.83f, 2.83f)
                lineToRelative(-0.06f, -0.06f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, -1.82f, -0.33f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, -1f, 1.51f)
                verticalLineTo(21f)
                arcToRelative(2f, 2f, 0f, true, true, -4f, 0f)
                verticalLineToRelative(-0.09f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, -1f, -1.51f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, -1.82f, 0.33f)
                lineToRelative(-0.06f, 0.06f)
                arcToRelative(2f, 2f, 0f, true, true, -2.83f, -2.83f)
                lineToRelative(0.06f, -0.06f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, 0.33f, -1.82f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, -1.51f, -1f)
                horizontalLineTo(3f)
                arcToRelative(2f, 2f, 0f, true, true, 0f, -4f)
                horizontalLineToRelative(0.09f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, 1.51f, -1f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, -0.33f, -1.82f)
                lineToRelative(-0.06f, -0.06f)
                arcToRelative(2f, 2f, 0f, true, true, 2.83f, -2.83f)
                lineToRelative(0.06f, 0.06f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, 1.82f, 0.33f)
                horizontalLineToRelative(0.08f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, 1f, -1.51f)
                verticalLineTo(3f)
                arcToRelative(2f, 2f, 0f, true, true, 4f, 0f)
                verticalLineToRelative(0.09f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, 1f, 1.51f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, 1.82f, -0.33f)
                lineToRelative(0.06f, -0.06f)
                arcToRelative(2f, 2f, 0f, true, true, 2.83f, 2.83f)
                lineToRelative(-0.06f, 0.06f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, -0.33f, 1.82f)
                verticalLineToRelative(0.08f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, 1.51f, 1f)
                horizontalLineTo(21f)
                arcToRelative(2f, 2f, 0f, true, true, 0f, 4f)
                horizontalLineToRelative(-0.09f)
                arcToRelative(1.65f, 1.65f, 0f, false, false, -1.51f, 1f)
                close()
            }
        }.build()
    }

    /** Phosphor Duotone Inbox Tray (全部) */
    val Inbox: ImageVector by lazy {
        ImageVector.Builder("Inbox", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Black),
                fillAlpha = DUOTONE_ALPHA
            ) {
                moveTo(3.5f, 13.2f)
                horizontalLineTo(8.3f)
                lineTo(9.7f, 15.6f)
                horizontalLineTo(14.3f)
                lineTo(15.7f, 13.2f)
                horizontalLineTo(20.5f)
                verticalLineTo(17.4f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, -2.2f, 2.2f)
                horizontalLineTo(5.7f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, -2.2f, -2.2f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_W,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.5f, 13.2f)
                lineTo(5.6f, 6.2f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, 2.1f, -1.6f)
                horizontalLineTo(16.3f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, 2.1f, 1.6f)
                lineTo(20.5f, 13.2f)
                verticalLineTo(17.4f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, -2.2f, 2.2f)
                horizontalLineTo(5.7f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, -2.2f, -2.2f)
                close()
                moveTo(3.5f, 13.2f)
                horizontalLineTo(8.3f)
                lineTo(9.7f, 15.6f)
                horizontalLineTo(14.3f)
                lineTo(15.7f, 13.2f)
                horizontalLineTo(20.5f)
            }
        }.build()
    }

    /** Phosphor Duotone Chat Bubble (会话) */
    val ChatBubble: ImageVector by lazy {
        ImageVector.Builder("ChatBubble", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Black),
                fillAlpha = DUOTONE_ALPHA
            ) {
                moveTo(20.4f, 11.5f)
                curveTo(20.4f, 15.8f, 16.65f, 19.2f, 12f, 19.2f)
                curveTo(10.55f, 19.2f, 9.18f, 18.88f, 8.0f, 18.3f)
                lineTo(3.8f, 19.6f)
                lineTo(5.05f, 15.85f)
                curveTo(4.15f, 14.6f, 3.6f, 13.1f, 3.6f, 11.5f)
                curveTo(3.6f, 7.2f, 7.35f, 3.8f, 12f, 3.8f)
                curveTo(16.65f, 3.8f, 20.4f, 7.2f, 20.4f, 11.5f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_W,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20.4f, 11.5f)
                curveTo(20.4f, 15.8f, 16.65f, 19.2f, 12f, 19.2f)
                curveTo(10.55f, 19.2f, 9.18f, 18.88f, 8.0f, 18.3f)
                lineTo(3.8f, 19.6f)
                lineTo(5.05f, 15.85f)
                curveTo(4.15f, 14.6f, 3.6f, 13.1f, 3.6f, 11.5f)
                curveTo(3.6f, 7.2f, 7.35f, 3.8f, 12f, 3.8f)
                curveTo(16.65f, 3.8f, 20.4f, 7.2f, 20.4f, 11.5f)
                close()
                moveTo(8.6f, 10.6f)
                horizontalLineTo(15.4f)
                moveTo(8.6f, 13.8f)
                horizontalLineTo(12.8f)
            }
        }.build()
    }

    /** Phosphor Duotone Diagonal Key (验证码 — balanced 45° optical weight) */
    val KeyCode: ImageVector by lazy {
        ImageVector.Builder("KeyCode", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Black),
                fillAlpha = DUOTONE_ALPHA
            ) {
                moveTo(15.2f, 13.2f)
                arcToRelative(4.4f, 4.4f, 0f, true, true, 0f, -8.8f)
                arcToRelative(4.4f, 4.4f, 0f, true, true, 0f, 8.8f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_W,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15.2f, 13.2f)
                arcToRelative(4.4f, 4.4f, 0f, true, true, 0f, -8.8f)
                arcToRelative(4.4f, 4.4f, 0f, true, true, 0f, 8.8f)
                moveTo(12.1f, 11.9f)
                lineTo(4.4f, 19.6f)
                moveTo(7.2f, 16.8f)
                lineTo(9.4f, 19.0f)
                moveTo(5.0f, 19.0f)
                lineTo(7.0f, 21.0f)
            }
        }.build()
    }

    /** Phosphor Duotone Parcel Cube (取件码) */
    val PackageBox: ImageVector by lazy {
        ImageVector.Builder("PackageBox", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Black),
                fillAlpha = DUOTONE_ALPHA
            ) {
                moveTo(4.2f, 7.7f)
                lineTo(12f, 12f)
                verticalLineTo(20.6f)
                lineTo(4.2f, 16.3f)
                close()
                moveTo(12f, 3.4f)
                lineTo(19.8f, 7.7f)
                lineTo(12f, 12f)
                lineTo(4.2f, 7.7f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_W,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.4f)
                lineTo(19.8f, 7.7f)
                verticalLineTo(16.3f)
                lineTo(12f, 20.6f)
                lineTo(4.2f, 16.3f)
                verticalLineTo(7.7f)
                close()
                moveTo(4.2f, 7.7f)
                lineTo(12f, 12f)
                lineTo(19.8f, 7.7f)
                moveTo(12f, 12f)
                verticalLineTo(20.6f)
                moveTo(8.1f, 5.55f)
                lineTo(15.9f, 9.85f)
            }
        }.build()
    }

    /** Phosphor Duotone Receipt Slip (账单) */
    val Receipt: ImageVector by lazy {
        ImageVector.Builder("Receipt", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Black),
                fillAlpha = DUOTONE_ALPHA
            ) {
                moveTo(5.4f, 5.2f)
                arcToRelative(1.8f, 1.8f, 0f, false, true, 1.8f, -1.8f)
                horizontalLineTo(16.8f)
                arcToRelative(1.8f, 1.8f, 0f, false, true, 1.8f, 1.8f)
                verticalLineTo(20.2f)
                lineTo(15.5f, 18.4f)
                lineTo(12f, 20.4f)
                lineTo(8.5f, 18.4f)
                lineTo(5.4f, 20.2f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_W,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.4f, 5.2f)
                arcToRelative(1.8f, 1.8f, 0f, false, true, 1.8f, -1.8f)
                horizontalLineTo(16.8f)
                arcToRelative(1.8f, 1.8f, 0f, false, true, 1.8f, 1.8f)
                verticalLineTo(20.2f)
                lineTo(15.5f, 18.4f)
                lineTo(12f, 20.4f)
                lineTo(8.5f, 18.4f)
                lineTo(5.4f, 20.2f)
                close()
                moveTo(8.8f, 9.0f)
                horizontalLineTo(15.2f)
                moveTo(8.8f, 13.0f)
                horizontalLineTo(13.2f)
            }
        }.build()
    }

    /** Phosphor Duotone Image Frame (图片) */
    val ImageFrame: ImageVector by lazy {
        ImageVector.Builder("ImageFrame", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Black),
                fillAlpha = DUOTONE_ALPHA
            ) {
                moveTo(4.0f, 16.8f)
                lineTo(9.2f, 11.8f)
                lineTo(13.0f, 15.6f)
                lineTo(16.2f, 12.6f)
                lineTo(20.0f, 16.4f)
                verticalLineTo(17.8f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, -2.2f, 2.2f)
                horizontalLineTo(6.2f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, -2.2f, -2.2f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_W,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.0f, 6.2f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, 2.2f, -2.2f)
                horizontalLineTo(17.8f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, 2.2f, 2.2f)
                verticalLineTo(17.8f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, -2.2f, 2.2f)
                horizontalLineTo(6.2f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, -2.2f, -2.2f)
                close()
                moveTo(4.2f, 16.6f)
                lineTo(9.2f, 11.8f)
                lineTo(13.0f, 15.6f)
                lineTo(16.2f, 12.6f)
                lineTo(19.8f, 16.2f)
                moveTo(9.0f, 9.2f)
                arcToRelative(1.2f, 1.2f, 0f, true, true, 0f, -2.4f)
                arcToRelative(1.2f, 1.2f, 0f, true, true, 0f, 2.4f)
            }
        }.build()
    }

    /** Phosphor Duotone Clipboard (剪贴板) */
    val ClipboardNote: ImageVector by lazy {
        ImageVector.Builder("ClipboardNote", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Black),
                fillAlpha = DUOTONE_ALPHA
            ) {
                moveTo(6.5f, 5.2f)
                horizontalLineTo(17.5f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, 2f)
                verticalLineTo(18.4f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, 2f)
                horizontalLineTo(6.5f)
                arcToRelative(2f, 2f, 0f, false, true, -2f, -2f)
                verticalLineTo(7.2f)
                arcToRelative(2f, 2f, 0f, false, true, 2f, -2f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_W,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.2f, 4.0f)
                arcToRelative(1f, 1f, 0f, false, true, 1f, -1f)
                horizontalLineTo(13.8f)
                arcToRelative(1f, 1f, 0f, false, true, 1f, 1f)
                verticalLineTo(6.6f)
                horizontalLineTo(9.2f)
                close()
                moveTo(9.2f, 5.2f)
                horizontalLineTo(6.5f)
                arcToRelative(2f, 2f, 0f, false, false, -2f, 2f)
                verticalLineTo(18.4f)
                arcToRelative(2f, 2f, 0f, false, false, 2f, 2f)
                horizontalLineTo(17.5f)
                arcToRelative(2f, 2f, 0f, false, false, 2f, -2f)
                verticalLineTo(7.2f)
                arcToRelative(2f, 2f, 0f, false, false, -2f, -2f)
                horizontalLineTo(14.8f)
                moveTo(8.6f, 11.6f)
                horizontalLineTo(15.4f)
                moveTo(8.6f, 15.2f)
                horizontalLineTo(13.0f)
            }
        }.build()
    }

    /** Phosphor Duotone Shield (已拦截 / 本地隐私) */
    val ShieldOff: ImageVector by lazy {
        ImageVector.Builder("ShieldOff", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Black),
                fillAlpha = DUOTONE_ALPHA
            ) {
                moveTo(12f, 3.2f)
                lineTo(19f, 6.1f)
                verticalLineTo(11.6f)
                curveTo(19f, 16.0f, 16.0f, 19.3f, 12f, 20.7f)
                curveTo(8.0f, 19.3f, 5.0f, 16.0f, 5.0f, 11.6f)
                verticalLineTo(6.1f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_W,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3.2f)
                lineTo(19f, 6.1f)
                verticalLineTo(11.6f)
                curveTo(19f, 16.0f, 16.0f, 19.3f, 12f, 20.7f)
                curveTo(8.0f, 19.3f, 5.0f, 16.0f, 5.0f, 11.6f)
                verticalLineTo(6.1f)
                close()
                moveTo(8.8f, 12f)
                horizontalLineTo(15.2f)
            }
        }.build()
    }

    /** Phosphor Duotone 4-Tile Grid (其他) */
    val MoreGrid: ImageVector by lazy {
        ImageVector.Builder("MoreGrid", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Black),
                fillAlpha = DUOTONE_ALPHA
            ) {
                moveTo(4.4f, 6.0f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, 1.6f, -1.6f)
                horizontalLineTo(8.8f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, 1.6f, 1.6f)
                verticalLineTo(8.8f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, -1.6f, 1.6f)
                horizontalLineTo(6.0f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, -1.6f, -1.6f)
                close()
                moveTo(13.6f, 6.0f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, 1.6f, -1.6f)
                horizontalLineTo(18.0f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, 1.6f, 1.6f)
                verticalLineTo(8.8f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, -1.6f, 1.6f)
                horizontalLineTo(15.2f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, -1.6f, -1.6f)
                close()
                moveTo(4.4f, 15.2f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, 1.6f, -1.6f)
                horizontalLineTo(8.8f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, 1.6f, 1.6f)
                verticalLineTo(18.0f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, -1.6f, 1.6f)
                horizontalLineTo(6.0f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, -1.6f, -1.6f)
                close()
                moveTo(13.6f, 15.2f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, 1.6f, -1.6f)
                horizontalLineTo(18.0f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, 1.6f, 1.6f)
                verticalLineTo(18.0f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, -1.6f, 1.6f)
                horizontalLineTo(15.2f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, -1.6f, -1.6f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = STROKE_W,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.4f, 6.0f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, 1.6f, -1.6f)
                horizontalLineTo(8.8f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, 1.6f, 1.6f)
                verticalLineTo(8.8f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, -1.6f, 1.6f)
                horizontalLineTo(6.0f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, -1.6f, -1.6f)
                close()
                moveTo(13.6f, 6.0f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, 1.6f, -1.6f)
                horizontalLineTo(18.0f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, 1.6f, 1.6f)
                verticalLineTo(8.8f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, -1.6f, 1.6f)
                horizontalLineTo(15.2f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, -1.6f, -1.6f)
                close()
                moveTo(4.4f, 15.2f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, 1.6f, -1.6f)
                horizontalLineTo(8.8f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, 1.6f, 1.6f)
                verticalLineTo(18.0f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, -1.6f, 1.6f)
                horizontalLineTo(6.0f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, -1.6f, -1.6f)
                close()
                moveTo(13.6f, 15.2f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, 1.6f, -1.6f)
                horizontalLineTo(18.0f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, 1.6f, 1.6f)
                verticalLineTo(18.0f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, -1.6f, 1.6f)
                horizontalLineTo(15.2f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, -1.6f, -1.6f)
                close()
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
}
