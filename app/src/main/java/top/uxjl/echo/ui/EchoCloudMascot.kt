package top.uxjl.echo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.uxjl.echo.ui.theme.EchoUiZhFontFamily
import top.uxjl.echo.ui.theme.LocalUxjlTokens

enum class EchoCloudMood {
    CALM,
    SERENE,
    CURIOUS
}

/**
 * Lightweight vector-drawn Echo cloud mascot (transparent background, blush-pink cheeks,
 * dark-mode adaptive ink outline) reserved strictly for quiet empty states.
 */
@Composable
fun EchoCloudIllustration(
    mood: EchoCloudMood = EchoCloudMood.CALM,
    width: Dp = 84.dp,
    modifier: Modifier = Modifier
) {
    val tokens = LocalUxjlTokens.current
    val fillColor = tokens.bgSurface
    val strokeColor = tokens.textPrimary.copy(alpha = if (tokens.isDark) 0.78f else 0.76f)
    val blushColor = if (tokens.isDark) Color(0xFFF2A7B8).copy(alpha = 0.55f) else Color(0xFFF8B4C0).copy(alpha = 0.80f)

    Canvas(modifier = modifier.size(width = width, height = width * 0.78f)) {
        val sx = size.width / 120f
        val sy = size.height / 94f
        fun px(x: Float) = x * sx
        fun py(y: Float) = y * sy

        // Soft 3-lobe speech-bubble cloud silhouette with small lower-left tail
        val cloudPath = Path().apply {
            moveTo(px(30f), py(72f))
            // Speech tail down-left
            cubicTo(px(22f), py(78f), px(15f), py(81f), px(13f), py(79f))
            cubicTo(px(12f), py(77f), px(18f), py(71f), px(20f), py(66f))
            // Left lobe
            cubicTo(px(11f), py(61f), px(9f), py(47f), px(16f), py(37f))
            cubicTo(px(21f), py(30f), px(29f), py(27f), px(37f), py(29f))
            // Top main crown lobe
            cubicTo(px(41f), py(15f), px(57f), py(10f), px(71f), py(16f))
            cubicTo(px(79f), py(19f), px(85f), py(26f), px(87f), py(34f))
            // Right lobe
            cubicTo(px(99f), py(33f), px(109f), py(43f), px(108f), py(55f))
            cubicTo(px(107f), py(66f), px(97f), py(73f), px(85f), py(73f))
            // Flat-soft bottom back to tail
            lineTo(px(36f), py(73f))
            cubicTo(px(33f), py(73f), px(31.5f), py(72.5f), px(30f), py(72f))
            close()
        }

        val outlineStroke = Stroke(
            width = 2.6f * sx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        drawPath(path = cloudPath, color = fillColor)
        drawPath(path = cloudPath, color = strokeColor, style = outlineStroke)

        // Blush cheeks
        drawOval(
            color = blushColor,
            topLeft = Offset(px(37f), py(51.5f)),
            size = Size(px(10.5f), py(6.2f))
        )
        drawOval(
            color = blushColor,
            topLeft = Offset(px(73.5f), py(51.5f)),
            size = Size(px(10.5f), py(6.2f))
        )

        val faceStroke = Stroke(
            width = 2.4f * sx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        when (mood) {
            EchoCloudMood.CALM -> {
                // Classic gentle dot eyes
                drawCircle(color = strokeColor, radius = 2.7f * sx, center = Offset(px(49f), py(47f)))
                drawCircle(color = strokeColor, radius = 2.7f * sx, center = Offset(px(72f), py(47f)))
                // Small soft smile
                val smile = Path().apply {
                    moveTo(px(56.5f), py(51.5f))
                    quadraticTo(px(60.5f), py(55.8f), px(64.5f), py(51.5f))
                }
                drawPath(path = smile, color = strokeColor, style = faceStroke)
            }

            EchoCloudMood.SERENE -> {
                // Relaxed happy closed arcs
                val leftEye = Path().apply {
                    moveTo(px(44.5f), py(48.5f))
                    quadraticTo(px(48.8f), py(43.2f), px(53.2f), py(48.5f))
                }
                val rightEye = Path().apply {
                    moveTo(px(67.8f), py(48.5f))
                    quadraticTo(px(72.2f), py(43.2f), px(76.5f), py(48.5f))
                }
                val smile = Path().apply {
                    moveTo(px(56.5f), py(52.2f))
                    quadraticTo(px(60.5f), py(56.4f), px(64.5f), py(52.2f))
                }
                drawPath(path = leftEye, color = strokeColor, style = faceStroke)
                drawPath(path = rightEye, color = strokeColor, style = faceStroke)
                drawPath(path = smile, color = strokeColor, style = faceStroke)
            }

            EchoCloudMood.CURIOUS -> {
                // Slightly asymmetric curious eyes + tiny "o" mouth
                drawCircle(color = strokeColor, radius = 2.8f * sx, center = Offset(px(49f), py(46.5f)))
                drawCircle(color = strokeColor, radius = 2.3f * sx, center = Offset(px(72f), py(47.8f)))
                drawCircle(
                    color = strokeColor,
                    radius = 2.5f * sx,
                    center = Offset(px(60.5f), py(53.5f)),
                    style = Stroke(width = 2.1f * sx)
                )
            }
        }
    }
}

@Composable
fun EchoCloudEmptyState(
    title: String,
    subtitle: String? = null,
    mood: EchoCloudMood = EchoCloudMood.CALM,
    modifier: Modifier = Modifier
) {
    val tokens = LocalUxjlTokens.current
    Column(
        modifier = modifier.padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        EchoCloudIllustration(mood = mood)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            color = tokens.textPrimary.copy(alpha = 0.85f),
            fontSize = 14.5.sp,
            fontFamily = EchoUiZhFontFamily,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = subtitle,
                color = tokens.textMuted,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                fontFamily = EchoUiZhFontFamily,
                textAlign = TextAlign.Center
            )
        }
    }
}
