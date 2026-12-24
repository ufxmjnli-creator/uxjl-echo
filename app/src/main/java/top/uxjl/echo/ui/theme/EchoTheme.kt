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

// Neutral Paper & Ink palette: clean off-white canvas + crisp pure-white cards, zero ambient gradient haze
val LightUxjlTokens = UxjlTokens(
    bgCanvas = Color(0xFFF5F6F8),
    bgSurface = Color(0xFFFFFFFF),
    bgSurfaceSolid = Color(0xFFFFFFFF),
    bgSubtle = Color(0xFFECEEF2),
    borderHairline = Color(0x120F172A),
    borderSpecularTop = Color(0xFFFFFFFF),
    borderSpecularBottom = Color(0x150F172A),
    textPrimary = Color(0xFF151821),
    textSecondary = Color(0xFF555C6E),
    textMuted = Color(0xFF818898),
    iconDefault = Color(0xFF3A4152),
    accent = Color(0xFF2563EB),
    accentSoft = Color(0x142563EB),
    green = Color(0xFF16A34A),
    greenSoft = Color(0x1816A34A),
    amber = Color(0xFFD97706),
    amberSoft = Color(0x18D97706),
    bloomTopLeft = Color(0xFFF5F6F8),
    bloomTopRight = Color(0xFFF5F6F8),
    bloomLower = Color(0xFFF5F6F8),
    isDark = false
)

// Pure neutral obsidian dark surface without purple/blue haze
val DarkUxjlTokens = UxjlTokens(
    bgCanvas = Color(0xFF0D0F13),
    bgSurface = Color(0xFF161920),
    bgSurfaceSolid = Color(0xFF161920),
    bgSubtle = Color(0xFF1F232D),
    borderHairline = Color(0x16FFFFFF),
    borderSpecularTop = Color(0x24FFFFFF),
    borderSpecularBottom = Color(0x0AFFFFFF),
    textPrimary = Color(0xFFF3F5F9),
    textSecondary = Color(0xFFA9B0C0),
    textMuted = Color(0xFF838B9E),
    iconDefault = Color(0xFFB8C0D0),
    accent = Color(0xFF3B82F6),
    accentSoft = Color(0x243B82F6),
    green = Color(0xFF22C55E),
    greenSoft = Color(0x2222C55E),
    amber = Color(0xFFF59E0B),
    amberSoft = Color(0x22F59E0B),
    bloomTopLeft = Color(0xFF0D0F13),
    bloomTopRight = Color(0xFF0D0F13),
    bloomLower = Color(0xFF0D0F13),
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
    if (isSelected) {
        return BorderStroke(1.2.dp, tokens.accent.copy(alpha = 0.75f))
    }
    return BorderStroke(
        width = 0.75.dp,
        brush = Brush.verticalGradient(
            0.0f to tokens.borderHairline,
            1.0f to tokens.borderSpecularBottom
        )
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
