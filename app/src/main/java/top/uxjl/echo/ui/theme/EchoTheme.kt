package top.uxjl.echo.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.luminance
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.capsule.ContinuousRoundedRectangle
import top.uxjl.echo.R
import top.uxjl.echo.config.EchoUiTheme
import kotlin.math.pow

// Unified rounded geometric font family:
// Rubik (Latin & digits) merged natively with Resource Han Rounded CN (6,763 GB2312 Chinese)
val EchoUnifiedFontFamily: FontFamily = FontFamily(
    Font(R.font.echo_unified_regular, FontWeight.Normal),
    Font(R.font.echo_unified_regular, FontWeight.Medium),
    Font(R.font.echo_unified_bold, FontWeight.SemiBold),
    Font(R.font.echo_unified_bold, FontWeight.Bold)
)

val EchoBrandFontFamily: FontFamily = EchoUnifiedFontFamily
val EchoUiZhFontFamily: FontFamily = EchoUnifiedFontFamily
val EchoSansFontFamily: FontFamily = EchoUnifiedFontFamily

private val EchoPlatformTextStyle = PlatformTextStyle(includeFontPadding = false)
private val EchoLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

private fun TextStyle.echoNormalize(
    family: FontFamily,
    lineHeightRatio: Float,
    letterSpacingSp: Float = 0f
): TextStyle = copy(
    fontFamily = family,
    lineHeight = fontSize * lineHeightRatio,
    letterSpacing = letterSpacingSp.sp,
    platformStyle = EchoPlatformTextStyle,
    lineHeightStyle = EchoLineHeightStyle
)

object EchoTextStyles {
    /** Monospace tabular numerals for timestamps, counts, and percentage sliders (zero jitter). */
    val tabularNumber: TextStyle = TextStyle(
        fontFamily = EchoSansFontFamily,
        fontFeatureSettings = "tnum",
        platformStyle = EchoPlatformTextStyle,
        lineHeightStyle = EchoLineHeightStyle
    )
}

private fun echoTypeStyle(
    sizeSp: Int,
    lineHeightSp: Int,
    letterSpacingSp: Float,
    weight: FontWeight,
    family: FontFamily = EchoSansFontFamily
): TextStyle = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = sizeSp.sp,
    lineHeight = lineHeightSp.sp,
    letterSpacing = letterSpacingSp.sp,
    platformStyle = EchoPlatformTextStyle,
    lineHeightStyle = EchoLineHeightStyle
)

/**
 * Calibrated integer-sp CJK+Latin type scale (zero .5.sp magic numbers).
 * Optical letter spacing tightens on display/headlines and opens slightly on dense small labels.
 */
val EchoTypography: Typography = Typography(
    displayLarge = echoTypeStyle(34, 42, -0.5f, FontWeight.Bold, EchoBrandFontFamily),
    displayMedium = echoTypeStyle(30, 38, -0.45f, FontWeight.Bold, EchoBrandFontFamily),
    displaySmall = echoTypeStyle(28, 34, -0.4f, FontWeight.Bold, EchoBrandFontFamily),
    headlineLarge = echoTypeStyle(24, 32, -0.3f, FontWeight.Bold, EchoBrandFontFamily),
    headlineMedium = echoTypeStyle(22, 30, -0.25f, FontWeight.Bold, EchoBrandFontFamily),
    headlineSmall = echoTypeStyle(20, 28, -0.2f, FontWeight.Bold),
    titleLarge = echoTypeStyle(18, 25, -0.15f, FontWeight.Bold),
    titleMedium = echoTypeStyle(16, 24, 0f, FontWeight.Bold),
    titleSmall = echoTypeStyle(15, 21, 0.05f, FontWeight.Bold),
    bodyLarge = echoTypeStyle(15, 23, 0.1f, FontWeight.Normal),
    bodyMedium = echoTypeStyle(14, 22, 0.15f, FontWeight.Normal),
    bodySmall = echoTypeStyle(13, 20, 0.15f, FontWeight.Normal),
    labelLarge = echoTypeStyle(13, 18, 0.15f, FontWeight.Bold),
    labelMedium = echoTypeStyle(12, 16, 0.2f, FontWeight.Normal),
    labelSmall = echoTypeStyle(11, 14, 0.3f, FontWeight.Normal)
)

/**
 * Gate 1 Red-Team verified 3-era concentric inner corner formula:
 * - Preserves exact concentricity (outer - inset) whenever >= minFloor (e.g. Echo 2024: 22 - 10 = 12dp)
 * - Prevents pillow distortion on tight-radius eras (Echo 2019: 8dp outer / 10dp inset -> crisp 2dp)
 */
fun Dp.concentricInner(
    inset: Dp,
    minFloor: Dp = 2.dp,
    maxRatio: Float = 0.5f
): Dp {
    val exact = this - inset
    return if (exact >= minFloor) {
        exact
    } else {
        minOf(minFloor, this * maxRatio)
    }
}

/** G2 curvature-continuous superellipse shape (zero highlight crease at tangent junctions). */
fun echoG2Shape(radius: Dp): Shape = ContinuousRoundedRectangle(radius.coerceAtLeast(0.dp))

fun echoG2Shape(
    topStart: Dp = 0.dp,
    topEnd: Dp = 0.dp,
    bottomEnd: Dp = 0.dp,
    bottomStart: Dp = 0.dp
): Shape = ContinuousRoundedRectangle(
    topStart = topStart.coerceAtLeast(0.dp),
    topEnd = topEnd.coerceAtLeast(0.dp),
    bottomEnd = bottomEnd.coerceAtLeast(0.dp),
    bottomStart = bottomStart.coerceAtLeast(0.dp)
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
    val danger: Color,
    val bloomTopLeft: Color,
    val bloomTopRight: Color,
    val bloomLower: Color,
    val isDark: Boolean,
    val isLiquidGlass: Boolean = false,
    val glassIntensity: Float = 0f,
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
    textMuted = Color(0xFF636873),
    iconDefault = Color(0xFF3A4152),
    accent = Color(0xFF1D4ED8),
    accentSoft = Color(0x121D4ED8),
    green = Color(0xFF1F7A4C),
    greenSoft = Color(0x121F7A4C),
    amber = Color(0xFF8A5400),
    amberSoft = Color(0x128A5400),
    danger = Color(0xFFB91C1C),
    bloomTopLeft = Color(0xFFF6F6F4),
    bloomTopRight = Color(0xFFF6F6F4),
    bloomLower = Color(0xFFF6F6F4),
    isDark = false,
    isLiquidGlass = false,
    theme = EchoUiTheme.ECHO_2019,
    containerCorner = 8.dp,
    navPillCorner = 6.dp,
    tagCorner = 4.dp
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
    textPrimary = Color(0xFFE4E8F0),
    textSecondary = Color(0xFFC2C9D6),
    textMuted = Color(0xFFA4ADC0),
    iconDefault = Color(0xFFB8C0D0),
    accent = Color(0xFF7DB9FF),
    accentSoft = Color(0x1E7DB9FF),
    green = Color(0xFF4ADE80),
    greenSoft = Color(0x184ADE80),
    amber = Color(0xFFE5AA3E),
    amberSoft = Color(0x18E5AA3E),
    danger = Color(0xFFFF8F8F),
    bloomTopLeft = Color(0xFF0A0B0E),
    bloomTopRight = Color(0xFF0A0B0E),
    bloomLower = Color(0xFF0A0B0E),
    isDark = true,
    isLiquidGlass = false,
    theme = EchoUiTheme.ECHO_2022,
    containerCorner = 10.dp,
    navPillCorner = 8.dp,
    tagCorner = 6.dp
)

// Echo 2024: iOS 27-calibrated Transparent Mercury Liquid Glass (API 33+ only)
// Concentric 22dp G2 containers + full-capsule nav pills + luminous ambient blooms for live AGSL refraction.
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
    textMuted = Color(0xFF586070),
    iconDefault = Color(0xFF333C4D),
    accent = Color(0xFF1D4ED8),
    accentSoft = Color(0x141D4ED8),
    green = Color(0xFF1B7A4A),
    greenSoft = Color(0x141B7A4A),
    amber = Color(0xFF8A5400),
    amberSoft = Color(0x148A5400),
    danger = Color(0xFFB91C1C),
    bloomTopLeft = Color(0xFFA8CCFF),
    bloomTopRight = Color(0xFFD0BEFC),
    bloomLower = Color(0xFFB2E5F5),
    isDark = false,
    isLiquidGlass = true,
    glassIntensity = 1f,
    theme = EchoUiTheme.ECHO_2024,
    containerCorner = 22.dp,
    navPillCorner = 50.dp,
    tagCorner = 10.dp
)

val LocalUxjlTokens = compositionLocalOf { LightUxjlTokens }

private fun easedRadialStops(color: Color, maxAlpha: Float, steps: Int = 12): Array<Pair<Float, Color>> {
    return Array(steps) { idx ->
        val t = idx.toFloat() / (steps - 1).toFloat()
        val alpha = maxAlpha * (1f - t).pow(1.8f)
        t to color.copy(alpha = alpha.coerceIn(0f, 1f))
    }
}

fun Modifier.arcAmbientCanvas(tokens: UxjlTokens): Modifier = this.drawWithCache {
    val g = tokens.glassIntensity.coerceIn(0f, 1f)
    val topLeftBrush = if (g > 0.01f) {
        Brush.radialGradient(
            colorStops = easedRadialStops(tokens.bloomTopLeft, 0.50f * g),
            center = Offset(size.width * 0.12f, size.height * 0.08f),
            radius = maxOf(size.width, size.height) * 0.44f
        )
    } else null
    val topRightBrush = if (g > 0.01f) {
        Brush.radialGradient(
            colorStops = easedRadialStops(tokens.bloomTopRight, 0.44f * g),
            center = Offset(size.width * 0.86f, size.height * 0.16f),
            radius = maxOf(size.width, size.height) * 0.40f
        )
    } else null
    val lowerBrush = if (g > 0.01f) {
        Brush.radialGradient(
            colorStops = easedRadialStops(tokens.bloomLower, 0.42f * g),
            center = Offset(size.width * 0.28f, size.height * 0.86f),
            radius = maxOf(size.width, size.height) * 0.42f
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
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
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
    // Single shared Animatable progress driver (replaces 16 independent animate*AsState trackers)
    // to preserve smooth full-token crossfades with minimal per-frame allocation and bookkeeping.
    var fromTokens by remember { mutableStateOf(targetTokens) }
    var activeTarget by remember { mutableStateOf(targetTokens) }
    val transitionProgress = remember { Animatable(1f) }

    LaunchedEffect(targetTokens) {
        if (targetTokens != activeTarget) {
            fromTokens = lerpUxjlTokens(fromTokens, activeTarget, transitionProgress.value)
            activeTarget = targetTokens
            transitionProgress.snapTo(0f)
            transitionProgress.animateTo(
                1f,
                spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = 340f,
                    visibilityThreshold = 0.001f
                )
            )
        }
    }

    val p = transitionProgress.value
    val tokens = if (p >= 0.999f) {
        activeTarget
    } else {
        lerpUxjlTokens(fromTokens, activeTarget, p)
    }
    val darkTheme = tokens.isDark
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = tokens.accent,
            onPrimary = Color(0xFF0A0B0E),
            primaryContainer = tokens.accentSoft,
            onPrimaryContainer = tokens.accent,
            background = tokens.bgCanvas,
            surface = tokens.bgSurfaceSolid,
            surfaceVariant = tokens.bgSubtle,
            onBackground = tokens.textPrimary,
            onSurface = tokens.textPrimary,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.borderHairline,
            outlineVariant = tokens.borderSpecularBottom,
            error = tokens.danger,
            onError = Color(0xFF0A0B0E)
        )
    } else {
        lightColorScheme(
            primary = tokens.accent,
            onPrimary = Color.White,
            primaryContainer = tokens.accentSoft,
            onPrimaryContainer = tokens.accent,
            background = tokens.bgCanvas,
            surface = tokens.bgSurfaceSolid,
            surfaceVariant = tokens.bgSubtle,
            onBackground = tokens.textPrimary,
            onSurface = tokens.textPrimary,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.borderHairline,
            outlineVariant = tokens.borderSpecularBottom,
            error = tokens.danger,
            onError = Color.White
        )
    }

    val selectionColors = remember(tokens.accent, darkTheme) {
        TextSelectionColors(
            handleColor = tokens.accent,
            backgroundColor = tokens.accent.copy(alpha = if (darkTheme) 0.28f else 0.20f)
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

private const val WCAG_MID_LUMINANCE = 0.179f

private fun smoothstep01(edge0: Float, edge1: Float, x: Float): Float {
    val u = ((x - edge0) / (edge1 - edge0).coerceAtLeast(1e-4f)).coerceIn(0f, 1f)
    return u * u * (3f - 2f * u)
}

private fun lerpUxjlTokens(start: UxjlTokens, stop: UxjlTokens, fraction: Float): UxjlTokens {
    val t = fraction.coerceIn(0f, 1f)
    val bgCanvas = lerpColor(start.bgCanvas, stop.bgCanvas, t)
    val bgSurface = lerpColor(start.bgSurface, stop.bgSurface, t)
    val bgSurfaceSolid = lerpColor(start.bgSurfaceSolid, stop.bgSurfaceSolid, t)
    val bgSubtle = lerpColor(start.bgSubtle, stop.bgSubtle, t)

    // Continuous glass intensity with softened leading/trailing edges prevents frame-0 glass pop/evaporation
    val glassCurve = smoothstep01(0.10f, 0.92f, t)
    val glassIntensity = (start.glassIntensity + (stop.glassIntensity - start.glassIntensity) * glassCurve).coerceIn(0f, 1f)

    // On light <-> dark transitions, keep ink locked to the high-contrast side of WCAG mid-luminance (0.179)
    // so text/icons maintain >= 4.0:1 contrast on every frame instead of crossing mid-gray at 1.0:1.
    val crossesPolarity = start.isDark != stop.isDark
    val isDarkNow = if (crossesPolarity) bgCanvas.luminance() < WCAG_MID_LUMINANCE else stop.isDark
    val inkTokens = if (crossesPolarity) {
        if (isDarkNow == stop.isDark) stop else start
    } else null

    return stop.copy(
        bgCanvas = bgCanvas,
        bgSurface = bgSurface,
        bgSurfaceSolid = bgSurfaceSolid,
        bgSubtle = bgSubtle,
        borderHairline = lerpColor(start.borderHairline, stop.borderHairline, t),
        borderSpecularTop = lerpColor(start.borderSpecularTop, stop.borderSpecularTop, t),
        borderSpecularBottom = lerpColor(start.borderSpecularBottom, stop.borderSpecularBottom, t),
        textPrimary = inkTokens?.textPrimary ?: lerpColor(start.textPrimary, stop.textPrimary, t),
        textSecondary = inkTokens?.textSecondary ?: lerpColor(start.textSecondary, stop.textSecondary, t),
        textMuted = inkTokens?.textMuted ?: lerpColor(start.textMuted, stop.textMuted, t),
        iconDefault = inkTokens?.iconDefault ?: lerpColor(start.iconDefault, stop.iconDefault, t),
        accent = inkTokens?.accent ?: lerpColor(start.accent, stop.accent, t),
        accentSoft = inkTokens?.accentSoft ?: lerpColor(start.accentSoft, stop.accentSoft, t),
        green = inkTokens?.green ?: lerpColor(start.green, stop.green, t),
        greenSoft = inkTokens?.greenSoft ?: lerpColor(start.greenSoft, stop.greenSoft, t),
        amber = inkTokens?.amber ?: lerpColor(start.amber, stop.amber, t),
        amberSoft = inkTokens?.amberSoft ?: lerpColor(start.amberSoft, stop.amberSoft, t),
        danger = inkTokens?.danger ?: lerpColor(start.danger, stop.danger, t),
        bloomTopLeft = lerpColor(start.bloomTopLeft, stop.bloomTopLeft, t),
        bloomTopRight = lerpColor(start.bloomTopRight, stop.bloomTopRight, t),
        bloomLower = lerpColor(start.bloomLower, stop.bloomLower, t),
        isDark = isDarkNow,
        isLiquidGlass = glassIntensity > 0.01f,
        glassIntensity = glassIntensity,
        containerCorner = lerpDp(start.containerCorner, stop.containerCorner, t),
        navPillCorner = lerpDp(start.navPillCorner, stop.navPillCorner, t),
        tagCorner = lerpDp(start.tagCorner, stop.tagCorner, t)
    )
}
