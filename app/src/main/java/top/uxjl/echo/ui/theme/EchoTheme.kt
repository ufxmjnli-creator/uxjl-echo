package top.uxjl.echo.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.remember
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.uxjl.echo.R
import kotlin.math.pow

// Minimal-memory unified 2-weight font family:
// Rubik (rounded geometric Latin & digits, SIL OFL 1.1) merged natively with
// Resource Han Rounded CN (6,763 GB2312 Simplified Chinese + full UI coverage) — zero visual seam across UI & notifications.
val EchoUnifiedFontFamily: FontFamily = FontFamily(
    Font(R.font.echo_unified_regular, FontWeight.Normal),
    Font(R.font.echo_unified_regular, FontWeight.Medium),
    Font(R.font.echo_unified_bold, FontWeight.SemiBold),
    Font(R.font.echo_unified_bold, FontWeight.Bold)
)

val EchoBrandFontFamily: FontFamily = EchoUnifiedFontFamily
val EchoUiZhFontFamily: FontFamily = EchoUnifiedFontFamily
val EchoSansFontFamily: FontFamily = EchoUnifiedFontFamily

private val BaseTypography = Typography()
val EchoTypography: Typography = Typography(
    displayLarge = BaseTypography.displayLarge.copy(fontFamily = EchoBrandFontFamily, letterSpacing = (-0.5).sp),
    displayMedium = BaseTypography.displayMedium.copy(fontFamily = EchoBrandFontFamily, letterSpacing = (-0.4).sp),
    displaySmall = BaseTypography.displaySmall.copy(fontFamily = EchoBrandFontFamily, letterSpacing = (-0.3).sp),
    headlineLarge = BaseTypography.headlineLarge.copy(fontFamily = EchoBrandFontFamily, letterSpacing = (-0.3).sp),
    headlineMedium = BaseTypography.headlineMedium.copy(fontFamily = EchoBrandFontFamily, letterSpacing = (-0.25).sp),
    headlineSmall = BaseTypography.headlineSmall.copy(fontFamily = EchoSansFontFamily, letterSpacing = (-0.2).sp),
    titleLarge = BaseTypography.titleLarge.copy(fontFamily = EchoSansFontFamily, letterSpacing = (-0.15).sp),
    titleMedium = BaseTypography.titleMedium.copy(fontFamily = EchoSansFontFamily),
    titleSmall = BaseTypography.titleSmall.copy(fontFamily = EchoSansFontFamily),
    bodyLarge = BaseTypography.bodyLarge.copy(fontFamily = EchoSansFontFamily),
    bodyMedium = BaseTypography.bodyMedium.copy(fontFamily = EchoSansFontFamily),
    bodySmall = BaseTypography.bodySmall.copy(fontFamily = EchoSansFontFamily),
    labelLarge = BaseTypography.labelLarge.copy(fontFamily = EchoSansFontFamily),
    labelMedium = BaseTypography.labelMedium.copy(fontFamily = EchoSansFontFamily),
    labelSmall = BaseTypography.labelSmall.copy(fontFamily = EchoSansFontFamily)
)

@Immutable
data class UxjlTokens(
    val bgCanvas: Color,
    val bgSurface: Color,
    val bgSurfaceSolid: Color,
    val bgSubtle: Color,
    val borderHairline: Color,
    val borderSpecularTop: Color,
    val borderSpecularBottom: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val iconDefault: Color,
    val accent: Color,
    val accentSoft: Color,
    val green: Color,
    val greenSoft: Color,
    val amber: Color,
    val amberSoft: Color,
    val bloomTopLeft: Color,
    val bloomTopRight: Color,
    val bloomLower: Color,
    val isDark: Boolean
)

// Warm Paper & Ink palette: #F6F6F4 warm off-white canvas + crisp #FFFFFF surfaces + black@6% hairlines
val LightUxjlTokens = UxjlTokens(
    bgCanvas = Color(0xFFF6F6F4),
    bgSurface = Color(0xFFFFFFFF),
    bgSurfaceSolid = Color(0xFFFFFFFF),
    bgSubtle = Color(0xFFEFEFED),
    borderHairline = Color(0x0F000000),
    borderSpecularTop = Color(0xFFFFFFFF),
    borderSpecularBottom = Color(0x12000000),
    textPrimary = Color(0xFF111318),
    textSecondary = Color(0xFF4B5563),
    textMuted = Color(0xFF8B92A0),
    iconDefault = Color(0xFF3A4152),
    accent = Color(0xFF2563EB),
    accentSoft = Color(0x122563EB),
    green = Color(0xFF1F7A4C),
    greenSoft = Color(0x121F7A4C),
    amber = Color(0xFF9A6728),
    amberSoft = Color(0x129A6728),
    bloomTopLeft = Color(0xFFF6F6F4),
    bloomTopRight = Color(0xFFF6F6F4),
    bloomLower = Color(0xFFF6F6F4),
    isDark = false
)

// Pure neutral obsidian dark surface with subtle white@6% top specular highlight
val DarkUxjlTokens = UxjlTokens(
    bgCanvas = Color(0xFF0E1014),
    bgSurface = Color(0xFF161920),
    bgSurfaceSolid = Color(0xFF161920),
    bgSubtle = Color(0xFF1F232D),
    borderHairline = Color(0x12FFFFFF),
    borderSpecularTop = Color(0x10FFFFFF),
    borderSpecularBottom = Color(0x08FFFFFF),
    textPrimary = Color(0xFFF3F5F9),
    textSecondary = Color(0xFFA3AAB8),
    textMuted = Color(0xFF7D8596),
    iconDefault = Color(0xFFB8C0D0),
    accent = Color(0xFF60A5FA),
    accentSoft = Color(0x1E60A5FA),
    green = Color(0xFF4ADE80),
    greenSoft = Color(0x184ADE80),
    amber = Color(0xFFD6A461),
    amberSoft = Color(0x18D6A461),
    bloomTopLeft = Color(0xFF0E1014),
    bloomTopRight = Color(0xFF0E1014),
    bloomLower = Color(0xFF0E1014),
    isDark = true
)

val LocalUxjlTokens = staticCompositionLocalOf { LightUxjlTokens }

private fun easedRadialStops(color: Color, maxAlpha: Float, steps: Int = 12): Array<Pair<Float, Color>> {
    return Array(steps) { idx ->
        val t = idx.toFloat() / (steps - 1).toFloat()
        val alpha = maxAlpha * (1f - t).pow(2.4f)
        t to color.copy(alpha = alpha.coerceIn(0f, 1f))
    }
}

fun Modifier.arcAmbientCanvas(tokens: UxjlTokens): Modifier = this.drawWithCache {
    onDrawBehind {
        drawRect(color = tokens.bgCanvas)
    }
}

/**
 * Crisp Arc hairline border without muddy shadow-bleed halos.
 */
fun arcGlassBorder(tokens: UxjlTokens, isSelected: Boolean = false): BorderStroke {
    if (tokens.isDark) {
        return BorderStroke(
            width = 0.75.dp,
            brush = Brush.verticalGradient(
                0.0f to tokens.borderSpecularTop,
                0.35f to tokens.borderHairline,
                1.0f to tokens.borderSpecularBottom
            )
        )
    }
    return BorderStroke(
        width = 0.75.dp,
        color = tokens.borderHairline
    )
}

fun Modifier.verticalFadingEdge(
    topFade: Dp = 0.dp,
    bottomFade: Dp = 0.dp
): Modifier {
    if (topFade <= 0.dp && bottomFade <= 0.dp) return this
    return this
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            val topPx = topFade.toPx().coerceAtMost(size.height * 0.35f)
            if (topPx > 1f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.20f to Color.Black.copy(alpha = 0.14f),
                        0.45f to Color.Black.copy(alpha = 0.52f),
                        0.72f to Color.Black.copy(alpha = 0.86f),
                        1.0f to Color.Black,
                        startY = 0f,
                        endY = topPx
                    ),
                    topLeft = Offset.Zero,
                    size = Size(size.width, topPx),
                    blendMode = BlendMode.DstIn
                )
            }
            val bottomPx = bottomFade.toPx().coerceAtMost(size.height * 0.35f)
            if (bottomPx > 1f) {
                val startY = (size.height - bottomPx).coerceAtLeast(0f)
                drawRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.Black,
                        0.28f to Color.Black.copy(alpha = 0.86f),
                        0.55f to Color.Black.copy(alpha = 0.52f),
                        0.80f to Color.Black.copy(alpha = 0.14f),
                        1.0f to Color.Transparent,
                        startY = startY,
                        endY = size.height
                    ),
                    topLeft = Offset(0f, startY),
                    size = Size(size.width, bottomPx),
                    blendMode = BlendMode.DstIn
                )
            }
        }
}

@Composable
fun EchoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val tokens = if (darkTheme) DarkUxjlTokens else LightUxjlTokens
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = tokens.accent,
            background = tokens.bgCanvas,
            surface = tokens.bgSurfaceSolid,
            onBackground = tokens.textPrimary,
            onSurface = tokens.textPrimary
        )
    } else {
        lightColorScheme(
            primary = tokens.accent,
            background = tokens.bgCanvas,
            surface = tokens.bgSurfaceSolid,
            onBackground = tokens.textPrimary,
            onSurface = tokens.textPrimary
        )
    }

    val selectionColors = remember(darkTheme) {
        TextSelectionColors(
            handleColor = if (darkTheme) Color(0xFFF2A7B8) else Color(0xFFE58599),
            backgroundColor = if (darkTheme) {
                Color(0xFFF8B4C0).copy(alpha = 0.28f)
            } else {
                Color(0xFFF8B4C0).copy(alpha = 0.34f)
            }
        )
    }

    CompositionLocalProvider(
        LocalUxjlTokens provides tokens
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EchoTypography
        ) {
            CompositionLocalProvider(
                LocalTextSelectionColors provides selectionColors,
                content = content
            )
        }
    }
}
