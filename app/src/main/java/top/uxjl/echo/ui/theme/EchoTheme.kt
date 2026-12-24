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

// Arc / Dia inspired "Morning Mist Luminous" palette:
// Cool-air alabaster base + twin off-center pastel sky/lavender blooms + crisp pure-white floating surfaces
val LightUxjlTokens = UxjlTokens(
    bgCanvas = Color(0xFFF6F8FC),
    bgSurface = Color(0xFFFFFFFF),
    bgSurfaceSolid = Color(0xFFFFFFFF),
    bgSubtle = Color(0xFFEFF2F8),
    borderHairline = Color(0x110F172A),
    borderSpecularTop = Color(0xFFFFFFFF),
    borderSpecularBottom = Color(0x140F172A),
    textPrimary = Color(0xFF151821),
    textSecondary = Color(0xFF535B6E),
    textMuted = Color(0xFF7D8597),
    iconDefault = Color(0xFF3A4152),
    accent = Color(0xFF2563EB),
    accentSoft = Color(0x172563EB),
    green = Color(0xFF16A34A),
    greenSoft = Color(0x1A16A34A),
    amber = Color(0xFFD97706),
    amberSoft = Color(0x1AD97706),
    bloomTopLeft = Color(0xFFE2ECFE),
    bloomTopRight = Color(0xFFF0E9FC),
    bloomLower = Color(0xFFFAFBFD),
    isDark = false
)

// Cool Obsidian + subtle Aurora Twilight ambient bloom for Dark Mode
val DarkUxjlTokens = UxjlTokens(
    bgCanvas = Color(0xFF0B0D12),
    bgSurface = Color(0xFF151923),
    bgSurfaceSolid = Color(0xFF151923),
    bgSubtle = Color(0xFF1E2433),
    borderHairline = Color(0x16FFFFFF),
    borderSpecularTop = Color(0x28FFFFFF),
    borderSpecularBottom = Color(0x0AFFFFFF),
    textPrimary = Color(0xFFF3F5F9),
    textSecondary = Color(0xFFABB3C5),
    textMuted = Color(0xFF8B94A8),
    iconDefault = Color(0xFFB8C0D0),
    accent = Color(0xFF3B82F6),
    accentSoft = Color(0x263B82F6),
    green = Color(0xFF22C55E),
    greenSoft = Color(0x2422C55E),
    amber = Color(0xFFF59E0B),
    amberSoft = Color(0x24F59E0B),
    bloomTopLeft = Color(0xFF16223D),
    bloomTopRight = Color(0xFF1E1734),
    bloomLower = Color(0xFF0B0D12),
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
    val w = size.width.coerceAtLeast(1f)
    val h = size.height.coerceAtLeast(1f)
    val maxDim = maxOf(w, h)

    val baseBrush = Brush.verticalGradient(
        0.0f to tokens.bgCanvas,
        0.55f to tokens.bgCanvas,
        1.0f to tokens.bloomLower
    )

    val topLeftBloom = Brush.radialGradient(
        *easedRadialStops(tokens.bloomTopLeft, if (tokens.isDark) 0.58f else 0.92f),
        center = Offset(w * 0.10f, h * 0.04f),
        radius = maxDim * 0.72f
    )

    val topRightBloom = Brush.radialGradient(
        *easedRadialStops(tokens.bloomTopRight, if (tokens.isDark) 0.48f else 0.80f),
        center = Offset(w * 0.92f, h * 0.10f),
        radius = maxDim * 0.64f
    )

    onDrawBehind {
        drawRect(brush = baseBrush)
        drawRect(brush = topLeftBloom)
        drawRect(brush = topRightBloom)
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
