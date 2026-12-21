package top.uxjl.echo.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object EchoIcons {
    val Search: ImageVector by lazy {
        ImageVector.Builder("Search", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 19f)
                arcToRelative(8f, 8f, 0f, true, true, 0f, -16f)
                arcToRelative(8f, 8f, 0f, true, true, 0f, 16f)
                moveTo(21f, 21f)
                lineTo(16.65f, 16.65f)
            }
        }.build()
    }

    val Copy: ImageVector by lazy {
        ImageVector.Builder("Copy", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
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
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2.5f)
                lineTo(14.9f, 8.4f)
                lineTo(21.4f, 9.3f)
                lineTo(16.7f, 13.9f)
                lineTo(17.8f, 20.4f)
                lineTo(12f, 17.3f)
                lineTo(6.2f, 20.4f)
                lineTo(7.3f, 13.9f)
                lineTo(2.6f, 9.3f)
                lineTo(9.1f, 8.4f)
                close()
            }
        }.build()
    }

    val StarFilled: ImageVector by lazy {
        ImageVector.Builder("StarFilled", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2.5f)
                lineTo(14.9f, 8.4f)
                lineTo(21.4f, 9.3f)
                lineTo(16.7f, 13.9f)
                lineTo(17.8f, 20.4f)
                lineTo(12f, 17.3f)
                lineTo(6.2f, 20.4f)
                lineTo(7.3f, 13.9f)
                lineTo(2.6f, 9.3f)
                lineTo(9.1f, 8.4f)
                close()
            }
        }.build()
    }

    val Trash: ImageVector by lazy {
        ImageVector.Builder("Trash", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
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
                strokeLineWidth = 2.2f,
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
                strokeLineWidth = 1.9f,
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
                strokeLineWidth = 2.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 6f)
                lineTo(18f, 18f)
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
        }.build()
    }

    val BellOff: ImageVector by lazy {
        ImageVector.Builder("BellOff", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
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
                moveToRelative(-1.6f, 0f)
                arcToRelative(1.6f, 1.6f, 0f, true, true, 3.2f, 0f)
                arcToRelative(1.6f, 1.6f, 0f, true, true, -3.2f, 0f)
                moveTo(12f, 12f)
                moveToRelative(-1.6f, 0f)
                arcToRelative(1.6f, 1.6f, 0f, true, true, 3.2f, 0f)
                arcToRelative(1.6f, 1.6f, 0f, true, true, -3.2f, 0f)
                moveTo(18f, 12f)
                moveToRelative(-1.6f, 0f)
                arcToRelative(1.6f, 1.6f, 0f, true, true, 3.2f, 0f)
                arcToRelative(1.6f, 1.6f, 0f, true, true, -3.2f, 0f)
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
                strokeLineWidth = 2.3f,
                strokeLineCap = StrokeCap.Butt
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
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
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

    val Inbox: ImageVector by lazy {
        ImageVector.Builder("Inbox", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 13f)
                lineTo(5.4f, 5.8f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, 2.1f, -1.5f)
                horizontalLineTo(16.5f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, 2.1f, 1.5f)
                lineTo(21f, 13f)
                verticalLineTo(17.5f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, -2.2f, 2.2f)
                horizontalLineTo(5.2f)
                arcToRelative(2.2f, 2.2f, 0f, false, true, -2.2f, -2.2f)
                close()
                moveTo(3f, 13f)
                horizontalLineTo(8.1f)
                lineTo(9.6f, 15.6f)
                horizontalLineTo(14.4f)
                lineTo(15.9f, 13f)
                horizontalLineTo(21f)
            }
        }.build()
    }

    val ChatBubble: ImageVector by lazy {
        ImageVector.Builder("ChatBubble", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20.5f, 11.4f)
                curveTo(20.5f, 15.8f, 16.7f, 19.3f, 12f, 19.3f)
                curveTo(10.55f, 19.3f, 9.18f, 18.96f, 7.98f, 18.35f)
                lineTo(3.5f, 19.8f)
                lineTo(4.85f, 15.85f)
                curveTo(3.98f, 14.55f, 3.5f, 13.02f, 3.5f, 11.4f)
                curveTo(3.5f, 7f, 7.3f, 3.5f, 12f, 3.5f)
                curveTo(16.7f, 3.5f, 20.5f, 7f, 20.5f, 11.4f)
                close()
                moveTo(8.5f, 11.4f)
                horizontalLineTo(15.5f)
                moveTo(8.5f, 14.4f)
                horizontalLineTo(12.5f)
            }
        }.build()
    }

    val KeyCode: ImageVector by lazy {
        ImageVector.Builder("KeyCode", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 16f)
                arcToRelative(4.2f, 4.2f, 0f, true, true, 0f, -8.4f)
                arcToRelative(4.2f, 4.2f, 0f, true, true, 0f, 8.4f)
                moveTo(12.2f, 11.8f)
                horizontalLineTo(20.5f)
                moveTo(17.5f, 11.8f)
                verticalLineTo(15.2f)
                moveTo(20.5f, 11.8f)
                verticalLineTo(14.6f)
            }
        }.build()
    }

    val PackageBox: ImageVector by lazy {
        ImageVector.Builder("PackageBox", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(20f, 7.4f)
                verticalLineTo(16.6f)
                lineTo(12f, 21f)
                lineTo(4f, 16.6f)
                verticalLineTo(7.4f)
                close()
                moveTo(4f, 7.4f)
                lineTo(12f, 11.8f)
                lineTo(20f, 7.4f)
                moveTo(12f, 11.8f)
                verticalLineTo(21f)
                moveTo(8f, 5.2f)
                lineTo(16f, 9.6f)
            }
        }.build()
    }

    val Receipt: ImageVector by lazy {
        ImageVector.Builder("Receipt", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.2f, 4.8f)
                arcToRelative(1.8f, 1.8f, 0f, false, true, 1.8f, -1.8f)
                horizontalLineTo(17f)
                arcToRelative(1.8f, 1.8f, 0f, false, true, 1.8f, 1.8f)
                verticalLineTo(20.5f)
                lineTo(15.6f, 18.6f)
                lineTo(12f, 20.8f)
                lineTo(8.4f, 18.6f)
                lineTo(5.2f, 20.5f)
                close()
                moveTo(8.8f, 8.6f)
                horizontalLineTo(15.2f)
                moveTo(8.8f, 12.6f)
                horizontalLineTo(13.4f)
            }
        }.build()
    }

    val ImageFrame: ImageVector by lazy {
        ImageVector.Builder("ImageFrame", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.8f, 6.2f)
                arcToRelative(2.4f, 2.4f, 0f, false, true, 2.4f, -2.4f)
                horizontalLineTo(17.8f)
                arcToRelative(2.4f, 2.4f, 0f, false, true, 2.4f, 2.4f)
                verticalLineTo(17.8f)
                arcToRelative(2.4f, 2.4f, 0f, false, true, -2.4f, 2.4f)
                horizontalLineTo(6.2f)
                arcToRelative(2.4f, 2.4f, 0f, false, true, -2.4f, -2.4f)
                close()
                moveTo(4.2f, 16.6f)
                lineTo(9.2f, 11.6f)
                lineTo(13.2f, 15.6f)
                lineTo(16.4f, 12.4f)
                lineTo(19.8f, 15.8f)
                moveTo(9f, 9f)
                arcToRelative(1.2f, 1.2f, 0f, true, true, 0f, -2.4f)
                arcToRelative(1.2f, 1.2f, 0f, true, true, 0f, 2.4f)
            }
        }.build()
    }

    val ClipboardNote: ImageVector by lazy {
        ImageVector.Builder("ClipboardNote", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 3.8f)
                arcToRelative(1f, 1f, 0f, false, true, 1f, -1f)
                horizontalLineTo(14f)
                arcToRelative(1f, 1f, 0f, false, true, 1f, 1f)
                verticalLineTo(6.5f)
                horizontalLineTo(9f)
                close()
                moveTo(9f, 5f)
                horizontalLineTo(6.4f)
                arcToRelative(2f, 2f, 0f, false, false, -2f, 2f)
                verticalLineTo(18.6f)
                arcToRelative(2f, 2f, 0f, false, false, 2f, 2f)
                horizontalLineTo(17.6f)
                arcToRelative(2f, 2f, 0f, false, false, 2f, -2f)
                verticalLineTo(7f)
                arcToRelative(2f, 2f, 0f, false, false, -2f, -2f)
                horizontalLineTo(15f)
                moveTo(8.5f, 11.4f)
                horizontalLineTo(15.5f)
                moveTo(8.5f, 15.2f)
                horizontalLineTo(13.2f)
            }
        }.build()
    }

    val ShieldOff: ImageVector by lazy {
        ImageVector.Builder("ShieldOff", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(19.2f, 6f)
                verticalLineTo(11.6f)
                curveTo(19.2f, 16.2f, 16.1f, 19.6f, 12f, 21f)
                curveTo(7.9f, 19.6f, 4.8f, 16.2f, 4.8f, 11.6f)
                verticalLineTo(6f)
                close()
                moveTo(8.8f, 12f)
                horizontalLineTo(15.2f)
            }
        }.build()
    }

    val MoreGrid: ImageVector by lazy {
        ImageVector.Builder("MoreGrid", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.2f, 5.8f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, 1.6f, -1.6f)
                horizontalLineTo(8.8f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, 1.6f, 1.6f)
                verticalLineTo(8.8f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, -1.6f, 1.6f)
                horizontalLineTo(5.8f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, -1.6f, -1.6f)
                close()
                moveTo(13.6f, 5.8f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, 1.6f, -1.6f)
                horizontalLineTo(18.2f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, 1.6f, 1.6f)
                verticalLineTo(8.8f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, -1.6f, 1.6f)
                horizontalLineTo(15.2f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, -1.6f, -1.6f)
                close()
                moveTo(4.2f, 15.2f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, 1.6f, -1.6f)
                horizontalLineTo(8.8f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, 1.6f, 1.6f)
                verticalLineTo(18.2f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, -1.6f, 1.6f)
                horizontalLineTo(5.8f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, -1.6f, -1.6f)
                close()
                moveTo(13.6f, 15.2f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, 1.6f, -1.6f)
                horizontalLineTo(18.2f)
                arcToRelative(1.6f, 1.6f, 0f, false, true, 1.6f, 1.6f)
                verticalLineTo(18.2f)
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
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.5f, 6.5f)
                lineTo(15f, 12f)
                lineTo(9.5f, 17.5f)
            }
        }.build()
    }
}
