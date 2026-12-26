package top.uxjl.echo.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.getValue
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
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
import top.uxjl.echo.config.EchoUiTheme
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
    val isDark: Boolean,
    val isLiquidGlass: Boolean = false,
    val theme: EchoUiTheme = EchoUiTheme.ECHO_2019,
    val containerCorner: Dp = 12.dp,
    val navPillCorner: Dp = 10.dp,
    val tagCorner: Dp = 7.dp
)

// Echo 2019: Warm Paper & Ink palette (#F6F6F4 warm off-white canvas + crisp #FFFFFF surfaces + black@6% hairlines)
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
    isDark = false,
    isLiquidGlass = false,
    theme = EchoUiTheme.ECHO_2019,
    containerCorner = 12.dp,
    navPillCorner = 10.dp,
    tagCorner = 7.dp
)

// Echo 2022: Linear-inspired pure obsidian dark surface with crisp white@9% top specular highlight
val DarkUxjlTokens = UxjlTokens(
    bgCanvas = Color(0xFF0A0B0E),
    bgSurface = Color(0xFF13161C),
    bgSurfaceSolid = Color(0xFF13161C),
    bgSubtle = Color(0xFF1C2029),
    borderHairline = Color(0x12FFFFFF),
    borderSpecularTop = Color(0x18FFFFFF),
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
    bloomTopLeft = Color(0xFF0A0B0E),
    bloomTopRight = Color(0xFF0A0B0E),
    bloomLower = Color(0xFF0A0B0E),
    isDark = true,
    isLiquidGlass = false,
    theme = EchoUiTheme.ECHO_2022,
    containerCorner = 12.dp,
    navPillCorner = 10.dp,
    tagCorner = 7.dp
)

// Echo 2024: iOS 27-calibrated restrained Liquid Glass (API 33+ only)
// Concentric 22dp containers + full-capsule nav pills + luminous ambient blooms for live AGSL refraction.
val LiquidGlassUxjlTokens = UxjlTokens(
    bgCanvas = Color(0xFFEEF2F8),
    bgSurface = Color(0xFAFFFFFF),
    bgSurfaceSolid = Color(0xFFFAFBFE),
    bgSubtle = Color(0xC8FFFFFF),
    borderHairline = Color(0x160F172A),
    borderSpecularTop = Color(0xE6FFFFFF),
    borderSpecularBottom = Color(0x1A0F172A),
    textPrimary = Color(0xFF10131A),
    textSecondary = Color(0xFF475061),
    textMuted = Color(0xFF7E8799),
    iconDefault = Color(0xFF333C4D),
    accent = Color(0xFF2563EB),
    accentSoft = Color(0x142563EB),
    green = Color(0xFF1B7A4A),
    greenSoft = Color(0x141B7A4A),
    amber = Color(0xFF9A6524),
    amberSoft = Color(0x149A6524),
    bloomTopLeft = Color(0xFFA8CCFF),
    bloomTopRight = Color(0xFFD0BEFC),
    bloomLower = Color(0xFFB2E5F5),
    isDark = false,
    isLiquidGlass = true,
    theme = EchoUiTheme.ECHO_2024,
    containerCorner = 22.dp,
    navPillCorner = 50.dp,
    tagCorner = 10.dp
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
    val isGlass = tokens.isLiquidGlass
    val topLeftBrush = if (isGlass) {
        Brush.radialGradient(
            colorStops = easedRadialStops(tokens.bloomTopLeft, 0.42f),
            center = Offset(size.width * 0.12f, size.height * 0.08f),
            radius = maxOf(size.width, size.height) * 0.62f
        )
    } else null
    val topRightBrush = if (isGlass) {
        Brush.radialGradient(
            colorStops = easedRadialStops(tokens.bloomTopRight, 0.36f),
            center = Offset(size.width * 0.86f, size.height * 0.16f),
            radius = maxOf(size.width, size.height) * 0.56f
        )
    } else null
    val lowerBrush = if (isGlass) {
        Brush.radialGradient(
            colorStops = easedRadialStops(tokens.bloomLower, 0.34f),
            center = Offset(size.width * 0.28f, size.height * 0.86f),
            radius = maxOf(size.width, size.height) * 0.58f
        )
    } else null
    onDrawBehind {
        drawRect(color = tokens.bgCanvas)
        if (topLeftBrush != null) drawRect(brush = topLeftBrush)
        if (topRightBrush != null) drawRect(brush = topRightBrush)
        if (lowerBrush != null) drawRect(brush = lowerBrush)
    }
}

/**
 * Crisp hairline border; Echo 2022 adds a subtle top specular highlight,
 * Echo 2024 adds a crisp top-bright / bottom-subtle glass rim.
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
    if (tokens.isLiquidGlass) {
        return BorderStroke(
            width = 0.75.dp,
            brush = Brush.verticalGradient(
                0.0f to tokens.borderSpecularTop,
                0.45f to tokens.borderHairline,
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
    theme: EchoUiTheme = if (isSystemInDarkTheme()) EchoUiTheme.ECHO_2022 else EchoUiTheme.ECHO_2019,
    content: @Composable () -> Unit
) {
    val targetTokens = when (theme) {
        EchoUiTheme.ECHO_2019 -> LightUxjlTokens
        EchoUiTheme.ECHO_2022 -> DarkUxjlTokens
        EchoUiTheme.ECHO_2024 -> LiquidGlassUxjlTokens
    }
    val animBgCanvas by animateColorAsState(targetTokens.bgCanvas, EchoMotion.effectsDefault(), label = "theme_bg_canvas")
    val animBgSurface by animateColorAsState(targetTokens.bgSurface, EchoMotion.effectsDefault(), label = "theme_bg_surface")
    val animBgSurfaceSolid by animateColorAsState(targetTokens.bgSurfaceSolid, EchoMotion.effectsDefault(), label = "theme_bg_surface_solid")
    val animBgSubtle by animateColorAsState(targetTokens.bgSubtle, EchoMotion.effectsDefault(), label = "theme_bg_subtle")
    val animBorder by animateColorAsState(targetTokens.borderHairline, EchoMotion.effectsDefault(), label = "theme_border")
    val animTextPrimary by animateColorAsState(targetTokens.textPrimary, EchoMotion.effectsDefault(), label = "theme_text_primary")
    val animTextSecondary by animateColorAsState(targetTokens.textSecondary, EchoMotion.effectsDefault(), label = "theme_text_secondary")
    val animTextMuted by animateColorAsState(targetTokens.textMuted, EchoMotion.effectsDefault(), label = "theme_text_muted")
    val tokens = targetTokens.copy(
        bgCanvas = animBgCanvas,
        bgSurface = animBgSurface,
        bgSurfaceSolid = animBgSurfaceSolid,
        bgSubtle = animBgSubtle,
        borderHairline = animBorder,
        textPrimary = animTextPrimary,
        textSecondary = animTextSecondary,
        textMuted = animTextMuted
    )
    val darkTheme = tokens.isDark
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
