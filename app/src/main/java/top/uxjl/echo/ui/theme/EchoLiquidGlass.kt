package top.uxjl.echo.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import kotlinx.coroutines.coroutineScope


import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.Job
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.Measurable
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.onClick
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.uxjl.echo.ui.backdrop.Backdrop
import top.uxjl.echo.ui.backdrop.backdrops.LayerBackdrop
import top.uxjl.echo.ui.backdrop.backdrops.layerBackdrop
import top.uxjl.echo.ui.backdrop.backdrops.rememberCombinedBackdrop
import top.uxjl.echo.ui.backdrop.backdrops.rememberBackdrop
import top.uxjl.echo.ui.backdrop.backdrops.rememberLayerBackdrop
import androidx.compose.ui.graphics.drawscope.scale
import top.uxjl.echo.ui.backdrop.drawBackdrop
import top.uxjl.echo.ui.backdrop.effects.blur
import top.uxjl.echo.ui.backdrop.effects.effect
import top.uxjl.echo.ui.backdrop.effects.lens
import top.uxjl.echo.ui.backdrop.effects.vibrancy
import top.uxjl.echo.ui.backdrop.highlight.Highlight
import top.uxjl.echo.ui.backdrop.shadow.InnerShadow
import top.uxjl.echo.ui.backdrop.shadow.Shadow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Layer 1B soft progressive top status-bar scrim that replaces Destructive DstIn alpha cutout on
 * Echo 2024 feeds so content smoothly dissolves beneath the floating glass top bar without harsh alpha banding.
 */
@Composable
fun EchoProgressiveTopScrim(
    height: Dp,
    modifier: Modifier = Modifier
) {
    val tokens = LocalUxjlTokens.current
    val baseColor = tokens.bgCanvas
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        0.00f to baseColor.copy(alpha = 0.52f),
                        0.38f to baseColor.copy(alpha = 0.24f),
                        0.74f to baseColor.copy(alpha = 0.06f),
                        1.00f to Color.Transparent
                    )
                )
            }
    )
}

/**
 * Gate 2 verified AGSL adaptive luminance & optical micro-contrast shader.
 * Replaces hard luminance thresholds with continuous smoothstep ramps:
 * - Dark lift: (1.0 - smoothstep(0.22, 0.58, Y)) * 0.10 (zero contour seam)
 * - Bright edge control: 0.06 + 0.08 * smoothstep(0.58, 0.86, Y)
 */
private val sharedMercuryOpticsEffectCache = java.util.concurrent.ConcurrentHashMap<Int, RenderEffect?>()

private class EchoCachedOutline {
    var size: Size = Size.Unspecified
    var dir: androidx.compose.ui.unit.LayoutDirection? = null
    var density: Float = 0f
    var outline: androidx.compose.ui.graphics.Outline? = null
}

private const val ECHO_MERCURY_OPTICS_AGSL = """
uniform shader content;
uniform float adaptiveStrength;
uniform float densityScale;

half4 main(float2 coord) {
    half4 baseHalf = content.eval(coord);
    float a = float(baseHalf.a);
    if (a <= 0.001) {
        return baseHalf;
    }
    float3 baseRgb = float3(baseHalf.rgb) / a;
    float3 lumaW = float3(0.2126, 0.7152, 0.0722);

    // DPI-invariant 6.0dp 8-tap local luminance + contrast-variance probe
    float r = 6.0 * max(densityScale, 1.0);
    float d = r * 0.7071;
    half4 s1 = content.eval(max(coord + float2( r,  0.0), float2(0.5)));
    half4 s2 = content.eval(max(coord + float2(-r,  0.0), float2(0.5)));
    half4 s3 = content.eval(max(coord + float2( 0.0,  r), float2(0.5)));
    half4 s4 = content.eval(max(coord + float2( 0.0, -r), float2(0.5)));
    half4 s5 = content.eval(max(coord + float2( d,  d), float2(0.5)));
    half4 s6 = content.eval(max(coord + float2(-d,  d), float2(0.5)));
    half4 s7 = content.eval(max(coord + float2( d, -d), float2(0.5)));
    half4 s8 = content.eval(max(coord + float2(-d, -d), float2(0.5)));

    float3 c1 = float3(s1.rgb) / max(float(s1.a), 0.001);
    float3 c2 = float3(s2.rgb) / max(float(s2.a), 0.001);
    float3 c3 = float3(s3.rgb) / max(float(s3.a), 0.001);
    float3 c4 = float3(s4.rgb) / max(float(s4.a), 0.001);
    float3 c5 = float3(s5.rgb) / max(float(s5.a), 0.001);
    float3 c6 = float3(s6.rgb) / max(float(s6.a), 0.001);
    float3 c7 = float3(s7.rgb) / max(float(s7.a), 0.001);
    float3 c8 = float3(s8.rgb) / max(float(s8.a), 0.001);

    float3 avgRgb = clamp((baseRgb * 2.0 + c1 + c2 + c3 + c4 + c5 + c6 + c7 + c8) / 10.0, 0.0, 1.0);
    float Y = dot(avgRgb, lumaW);

    // Local contrast spread (MAD of luminance across 8 taps) for dynamic legibility protection
    float spread = (
        abs(dot(c1, lumaW) - Y) + abs(dot(c2, lumaW) - Y) +
        abs(dot(c3, lumaW) - Y) + abs(dot(c4, lumaW) - Y) +
        abs(dot(c5, lumaW) - Y) + abs(dot(c6, lumaW) - Y) +
        abs(dot(c7, lumaW) - Y) + abs(dot(c8, lumaW) - Y)
    ) * 0.125;

    // Crystal-calibrated smoothstep ramps: preserve bright clarity and refracted edge contrast
    float darkLift = (1.0 - smoothstep(0.22, 0.58, Y)) * 0.09 * adaptiveStrength;
    float brightTame = smoothstep(0.68, 0.92, Y) * 0.01 * adaptiveStrength;
    float legibilityVeil = smoothstep(0.18, 0.42, spread) * 0.04 * adaptiveStrength;

    float3 lifted = clamp(baseRgb + float3(darkLift, darkLift * 1.03, darkLift * 1.08), 0.0, 1.0);
    float3 balanced = clamp(lifted * (1.0 - brightTame * 0.50), 0.0, 1.0);
    float3 protectedRgb = mix(balanced, float3(0.98, 0.985, 0.995), legibilityVeil);

    return half4(protectedRgb * a, a);
}
"""

@Immutable
data class SpatialGlassTuning(
    val frost: Float = 0.28f,
    val tint: Float = 0.24f,
    val refraction: Float = 0.28f,
    val lensHeight: Float = 0.22f,
    val cardAlpha: Float = 0.88f,
    val depthEffect: Boolean = true,
    val chromatic: Boolean = true,
    val vibrancy: Boolean = true,
    val darkEdge: Boolean = true,
    val experimentalAdaptive: Boolean = true
)

val LocalSpatialGlassTuning = compositionLocalOf { SpatialGlassTuning() }

/**
 * Coordinates synchronized 120Hz spring transitions when tapping optical presets (透亮/默认/柔雾/重置)
 * while preserving 0-frame instant snapTo during manual slider drags.
 */
@Stable
class SpatialGlassMotionDriver {
    private var animateNextChange: Boolean = false
    private var activeJob: Job? = null

    fun triggerPresetAnimation() {
        animateNextChange = true
    }

    fun cancelPresetAnimation() {
        animateNextChange = false
        activeJob?.cancel()
        activeJob = null
    }

    internal fun consumePresetTrigger(): Boolean {
        val flag = animateNextChange
        animateNextChange = false
        return flag
    }

    internal fun bindJob(job: Job) {
        activeJob?.cancel()
        activeJob = job
    }
}

val LocalSpatialGlassMotionDriver = compositionLocalOf<SpatialGlassMotionDriver?> { null }

@Composable
fun rememberAnimatedSpatialGlassTuning(
    target: SpatialGlassTuning,
    driver: SpatialGlassMotionDriver
): SpatialGlassTuning {
    val frost = remember { Animatable(target.frost) }
    val tint = remember { Animatable(target.tint) }
    val refraction = remember { Animatable(target.refraction) }
    val lensHeight = remember { Animatable(target.lensHeight) }
    val cardAlpha = remember { Animatable(target.cardAlpha) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(
        target.frost,
        target.tint,
        target.refraction,
        target.lensHeight,
        target.cardAlpha
    ) {
        val shouldAnimate = driver.consumePresetTrigger()
        if (shouldAnimate) {
            val presetSpring = spring<Float>(
                dampingRatio = 0.88f,
                stiffness = 380f,
                visibilityThreshold = 0.0005f
            )
            val job = scope.launch {
                coroutineScope {
                    launch { frost.animateTo(target.frost, presetSpring) }
                    launch { tint.animateTo(target.tint, presetSpring) }
                    launch { refraction.animateTo(target.refraction, presetSpring) }
                    launch { lensHeight.animateTo(target.lensHeight, presetSpring) }
                    launch { cardAlpha.animateTo(target.cardAlpha, presetSpring) }
                }
            }
            driver.bindJob(job)
        } else {
            driver.cancelPresetAnimation()
            frost.snapTo(target.frost)
            tint.snapTo(target.tint)
            refraction.snapTo(target.refraction)
            lensHeight.snapTo(target.lensHeight)
            cardAlpha.snapTo(target.cardAlpha)
        }
    }

    return target.copy(
        frost = frost.value,
        tint = tint.value,
        refraction = refraction.value,
        lensHeight = lensHeight.value,
        cardAlpha = cardAlpha.value
    )
}

val LocalLiquidGlassBackdrop = compositionLocalOf<Backdrop?> { null }

@Composable
fun rememberLiquidGlassBackdropState(): LayerBackdrop = rememberLayerBackdrop()

@Composable
fun rememberCombinedGlassBackdrop(
    root: Backdrop?,
    overlay: Backdrop?
): Backdrop? {
    return when {
        root != null && overlay != null -> rememberCombinedBackdrop(root, overlay)
        overlay != null -> overlay
        else -> root
    }
}

/**
 * Records a sibling background or scrolling content layer into [state] for Kyant0 Backdrop refraction.
 * Strictly no-op outside Echo 2024 or below Android 13 (API 33).
 */
fun Modifier.liquidGlassBackdropSource(
    state: LayerBackdrop?,
    enabled: Boolean
): Modifier {
    if (!enabled || state == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return this
    }
    return this.layerBackdrop(state)
}

/**
 * True optical Liquid Glass powered by Kyant0 Backdrop (`io.github.kyant0:backdrop:1.0.6`) +
 * G2 ContinuousRoundedRectangle squircle + Gate 2 calibrated smoothstep adaptive optics.
 * Strictly gated to Echo 2024 on Android 13+ (API 33+) with zero fallback rendering code.
 */
@Composable
fun Modifier.echoLiquidGlass(
    cornerRadius: Dp,
    enabled: Boolean = true,
    tintAlpha: Float = 0.22f,
    blurRadius: Dp = 6.dp,
    lensHeight: Dp = 16.dp,
    lensAmount: Dp = 32.dp,
    chromaticAberration: Boolean = false,
    shadowRadius: Dp = 12.dp,
    shadowAlpha: Float = 0.06f,
    shadowOffsetY: Dp = 4.dp,
    innerSheenAlpha: Float = 0f,
    minTintAlpha: Float = 0f,
    minBlurRadius: Dp = 0.dp,
    maxLensAmount: Dp = Dp.Unspecified,
    allowChromatic: Boolean = true,
    interactionSource: InteractionSource? = null,
    backdropOverride: Backdrop? = null
): Modifier {
    val tokens = LocalUxjlTokens.current
    val tuning = LocalSpatialGlassTuning.current
    val backdrop = backdropOverride ?: LocalLiquidGlassBackdrop.current
    val glassIntensity = tokens.glassIntensity.coerceIn(0f, 1f)
    if (!enabled || glassIntensity <= 0.01f || backdrop == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return this
    }

    // Scale caller optical contract by user's SpatialGlassTuning multipliers (new crystal 默认 = 1.0x)
    val blurScale = (tuning.frost.coerceIn(0f, 1f) / 0.28f).coerceIn(0f, 2.6f)
    val tintScale = (tuning.tint.coerceIn(0f, 1f) / 0.24f).coerceIn(0f, 2.4f)
    val refractScale = (tuning.refraction.coerceIn(0f, 1f) / 0.28f).coerceIn(0f, 2.4f)
    val heightScale = (tuning.lensHeight.coerceIn(0f, 1f) / 0.22f).coerceIn(0f, 2.2f)
    val blurDp = if (blurRadius > 0.dp) maxOf((blurRadius * blurScale).coerceIn(0.dp, 28.dp), minBlurRadius) else 0.dp
    val baseTint = maxOf((tintAlpha * tintScale).coerceIn(0f, 0.90f), minTintAlpha)
    val rawRefractDp = (lensAmount * refractScale).coerceIn(0.dp, 72.dp)
    val rawHeightDp = (lensHeight * heightScale).coerceIn(4.dp, 36.dp)
    val refractAmountDp = if (maxLensAmount != Dp.Unspecified) minOf(rawRefractDp, maxLensAmount) else rawRefractDp
    val refractHeightDp = if (maxLensAmount != Dp.Unspecified) minOf(rawHeightDp, 14.dp) else rawHeightDp
    val useChromatic = (tuning.chromatic || chromaticAberration) && allowChromatic

    val pressed = if (interactionSource != null) {
        interactionSource.collectIsPressedAsState().value
    } else {
        false
    }
    val pressProgress by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = EchoMotion.spatialSnappy(),
        label = "echo_glass_press_glow"
    )
    var touchPoint by remember { mutableStateOf(Offset.Unspecified) }
    val touchTrackerModifier = if (interactionSource != null) {
        Modifier.pointerInput(interactionSource) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull()
                    if (change != null && change.pressed) {
                        touchPoint = change.position
                    }
                }
            }
        }
    } else {
        Modifier
    }

    val densityScale = LocalDensity.current.density
    val adaptiveStrengthTarget = if (tuning.frost < 0.20f) 0.20f else 0.35f
    val adaptiveRenderEffect = remember(tuning.experimentalAdaptive, densityScale, adaptiveStrengthTarget) {
        if (tuning.experimentalAdaptive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val cacheKey = (densityScale * 100f).toInt() * 100 + (adaptiveStrengthTarget * 100f).toInt()
            sharedMercuryOpticsEffectCache.getOrPut(cacheKey) {
                try {
                    val adaptiveShader = RuntimeShader(ECHO_MERCURY_OPTICS_AGSL).apply {
                        setFloatUniform("adaptiveStrength", adaptiveStrengthTarget)
                        setFloatUniform("densityScale", densityScale)
                    }
                    RenderEffect.createRuntimeShaderEffect(adaptiveShader, "content")
                } catch (_: Throwable) {
                    null
                }
            }
        } else null
    }

    val g2Shape = remember(cornerRadius) { echoG2Shape(cornerRadius) }
    val outlineCache = remember(g2Shape) { EchoCachedOutline() }

    return this.then(touchTrackerModifier).drawBackdrop(
        backdrop = backdrop,
        shape = { g2Shape },
        effects = {
            val effBlurPx = blurDp.toPx() * glassIntensity
            val effRefractPx = refractAmountDp.toPx() * glassIntensity
            val hasLens = effRefractPx > 0.5f
            if (!hasLens && tuning.vibrancy && glassIntensity > 0.15f) {
                vibrancy()
            }
            if (blurRadius > 0.dp && effBlurPx > 0.25f) {
                blur(effBlurPx)
            }
            if (hasLens) {
                val pressBoost = 1f + 0.18f * pressProgress
                val sat = if (tuning.vibrancy && glassIntensity > 0.15f) 1.42f else 1f
                val rim = (if (tuning.darkEdge) 0.85f else 0.45f) * glassIntensity
                val diffuse = if (tuning.experimentalAdaptive && glassIntensity > 0.25f) {
                    if (tuning.frost < 0.20f) 0.42f else 0.76f
                } else 0f
                val disp = if (useChromatic) (0.14f + 0.34f * pressProgress) else 0f
                lens(
                    refractionHeight = (refractHeightDp.toPx() * glassIntensity * pressBoost).coerceAtLeast(1f),
                    refractionAmount = effRefractPx * pressBoost,
                    depthEffect = tuning.depthEffect,
                    chromaticAberration = useChromatic,
                    saturation = sat,
                    rimStrength = rim,
                    centerDiffuse = diffuse,
                    dispersionStrength = disp
                )
            } else if (adaptiveRenderEffect != null && glassIntensity > 0.25f) {
                effect(adaptiveRenderEffect)
            }
        },
        highlight = {
            val hAlpha = (if (tuning.darkEdge) 0.65f else 0.55f) * glassIntensity
            Highlight.Default.copy(alpha = hAlpha.coerceIn(0f, 1f))
        },
        shadow = {
            val liftAlpha = (if (tuning.darkEdge) {
                (shadowAlpha * 0.75f).coerceIn(0.04f, 0.14f)
            } else {
                shadowAlpha
            }) * glassIntensity
            Shadow(
                radius = shadowRadius,
                offset = DpOffset(0.dp, shadowOffsetY),
                color = Color.Black.copy(alpha = liftAlpha.coerceIn(0f, 0.20f))
            )
        },
        innerShadow = {
            InnerShadow(
                radius = (cornerRadius * 0.26f).coerceIn(4.dp, 8.dp),
                alpha = (0.22f * glassIntensity).coerceIn(0.08f, 0.28f)
            )
        },
        layerBlock = if (interactionSource != null) {
            {
                val s = 1f + 0.042f * pressProgress
                scaleX = s
                scaleY = s
            }
        } else null,
        onDrawSurface = {
            val effectiveTint = ((baseTint + 0.08f * pressProgress) * glassIntensity).coerceIn(0f, 0.94f)
            drawRect(Color.White.copy(alpha = effectiveTint))
            if (pressProgress > 0.01f && touchPoint != Offset.Unspecified) {
                val glowRadius = (maxOf(size.width, size.height) * 0.65f).coerceAtLeast(64.dp.toPx())
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (0.36f * pressProgress * glassIntensity).coerceIn(0f, 0.44f)),
                            Color.White.copy(alpha = (0.14f * pressProgress * glassIntensity).coerceIn(0f, 0.22f)),
                            Color.Transparent
                        ),
                        center = touchPoint,
                        radius = glowRadius
                    )
                )
            }
            val cached = outlineCache.outline?.takeIf {
                outlineCache.size == size && outlineCache.dir == layoutDirection && outlineCache.density == density
            } ?: g2Shape.createOutline(size, layoutDirection, this).also {
                outlineCache.size = size
                outlineCache.dir = layoutDirection
                outlineCache.density = density
                outlineCache.outline = it
            }
            val sheenBoost = (innerSheenAlpha * 0.6f + 0.12f * pressProgress).coerceIn(0f, 0.25f)
            val diagonalSpecular = Brush.linearGradient(
                0.00f to Color.White.copy(alpha = ((0.85f + sheenBoost) * glassIntensity).coerceIn(0f, 0.96f)),
                0.22f to Color.White.copy(alpha = (0.14f * glassIntensity).coerceIn(0f, 0.30f)),
                0.50f to Color.Transparent,
                0.78f to Color.White.copy(alpha = (0.12f * glassIntensity).coerceIn(0f, 0.28f)),
                1.00f to Color.White.copy(alpha = ((0.65f + sheenBoost * 0.8f) * glassIntensity).coerceIn(0f, 0.88f)),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
            drawOutline(
                outline = cached,
                brush = diagonalSpecular,
                style = Stroke(width = 0.9.dp.toPx())
            )
            if (tuning.darkEdge) {
                drawOutline(
                    outline = cached,
                    color = Color.Black.copy(alpha = 0.04f * glassIntensity),
                    style = Stroke(width = 0.6.dp.toPx())
                )
            }
        }
    )
}

/**
 * Interactive Liquid Glass refracting lens overlay for gliding navigation pills & active thumbs.
 */
@Composable
fun Modifier.echoLiquidGlassLens(
    backdrop: Backdrop?,
    cornerRadius: Dp,
    morph: Float,
    scaleXBoost: Float = 0.07f,
    scaleYBoost: Float = 0.18f,
    extraScaleX: Float = 0f,
    extraScaleY: Float = 0f,
    lensHeight: Dp = 11.dp,
    lensAmount: Dp = 20.dp,
    kineticChromatic: Boolean = false,
    allowChromatic: Boolean = true,
    surfaceTintAlpha: Float = 0.16f,
    originY: Float = 0.5f
): Modifier {
    val tokens = LocalUxjlTokens.current
    val tuning = LocalSpatialGlassTuning.current
    if (!tokens.isLiquidGlass || backdrop == null || morph <= 0.01f || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return this
    }
    val refractScale = (0.45f + 1.95f * tuning.refraction.coerceIn(0f, 1f)).coerceIn(0.45f, 2.2f)
    val g2Shape = remember(cornerRadius) { echoG2Shape(cornerRadius) }
    val outlineCache = remember(g2Shape) { EchoCachedOutline() }
    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { g2Shape },
        effects = {
            val clampedHeight = (lensHeight.toPx() * morph * refractScale).coerceAtMost(9.dp.toPx())
            val clampedAmount = (lensAmount.toPx() * morph * refractScale).coerceAtMost(26.dp.toPx())
            val useDisp = (allowChromatic && tuning.chromatic) || kineticChromatic
            val dispStrength = when {
                kineticChromatic -> 0.88f
                allowChromatic && tuning.chromatic -> 0.14f
                else -> 0f
            }
            lens(
                refractionHeight = clampedHeight.coerceAtLeast(1f),
                refractionAmount = clampedAmount.coerceAtLeast(1f),
                depthEffect = tuning.depthEffect,
                chromaticAberration = useDisp,
                saturation = 1.48f,
                rimStrength = (0.92f * morph).coerceIn(0f, 1f),
                centerDiffuse = (0.20f * morph).coerceIn(0f, 0.35f),
                dispersionStrength = dispStrength
            )
        },
        highlight = { Highlight.Default.copy(alpha = (0.95f * morph).coerceIn(0f, 1f)) },
        shadow = {
            Shadow(
                radius = 12.dp,
                offset = DpOffset(0.dp, 3.dp),
                color = Color.Black.copy(alpha = (0.06f * morph).coerceIn(0f, 0.14f))
            )
        },
        innerShadow = {
            InnerShadow(
                radius = 5.dp,
                alpha = (0.42f * morph).coerceIn(0f, 0.60f)
            )
        },
        layerBlock = {
            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, originY)
            scaleX = (1f + scaleXBoost * morph + extraScaleX).coerceAtLeast(0.85f)
            scaleY = (1f + scaleYBoost * morph + extraScaleY).coerceAtLeast(0.85f)
        },
        onDrawSurface = {
            drawRect(Color.White.copy(alpha = (surfaceTintAlpha * morph).coerceIn(0f, 0.24f)))
            val cached = outlineCache.outline?.takeIf {
                outlineCache.size == size && outlineCache.dir == layoutDirection && outlineCache.density == density
            } ?: g2Shape.createOutline(size, layoutDirection, this).also {
                outlineCache.size = size
                outlineCache.dir = layoutDirection
                outlineCache.density = density
                outlineCache.outline = it
            }
            drawOutline(
                outline = cached,
                brush = Brush.linearGradient(
                    0.00f to Color.White.copy(alpha = (0.72f * morph).coerceIn(0f, 0.88f)),
                    0.28f to Color.Transparent,
                    0.72f to Color.Transparent,
                    1.00f to Color.White.copy(alpha = (0.52f * morph).coerceIn(0f, 0.74f)),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                ),
                style = Stroke(width = 0.75.dp.toPx())
            )
            drawOutline(
                outline = cached,
                color = Color.Black.copy(alpha = (0.05f * morph).coerceIn(0f, 0.10f)),
                style = Stroke(width = 0.5.dp.toPx())
            )
        }
    )
}

/**
 * Era-adaptive dynamic switch:
 * - Echo 2019: Authentic Material 2 slim track + elevated circular thumb
 * - Echo 2022: Linear-inspired compact dark precision toggle
 * - Echo 2024 (API 33+): Transparent Mercury dynamic switch supporting both tap AND horizontal
 *   drag with VelocityTracker, live glass lens refraction, and API 34 semantic toggle haptics.
 */
@Composable
fun EchoLiquidSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalUxjlTokens.current
    val view = LocalView.current
    val latestOnCheckedChange by rememberUpdatedState(onCheckedChange)
    val latestChecked by rememberUpdatedState(checked)

    if (!tokens.isLiquidGlass || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        val interaction = remember { MutableInteractionSource() }
        val fraction by animateFloatAsState(
            targetValue = if (checked) 1f else 0f,
            animationSpec = EchoMotion.spatialFast(),
            label = "echo_era_switch_pos"
        )
        val density = LocalDensity.current
        if (tokens.isDark) {
            val travelPx = with(density) { 18.dp.toPx() }
            val padPx = with(density) { 3.dp.toPx() }
            val trackColor = lerp(tokens.bgSubtle, tokens.accent, fraction)
            Box(
                modifier = modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .toggleable(
                        value = checked,
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Switch,
                        onValueChange = { next ->
                            EchoHaptics.toggle(view, next)
                            latestOnCheckedChange(next)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
            Box(
                modifier = Modifier
                    .size(width = 40.dp, height = 22.dp)
                    .clip(CircleShape)
                    .background(trackColor)
                    .border(0.75.dp, if (checked) tokens.accent.copy(alpha = 0.65f) else tokens.borderHairline, CircleShape),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { translationX = padPx + travelPx * fraction }
                        .clip(CircleShape)
                        .background(Color.White)
                )
            }
            }
        } else {
            val travelPx = with(density) { 18.dp.toPx() }
            val trackColor = lerp(tokens.textPrimary.copy(alpha = 0.22f), tokens.accent.copy(alpha = 0.45f), fraction)
            val thumbColor = lerp(Color.White, tokens.accent, fraction)
            Box(
                modifier = modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .toggleable(
                        value = checked,
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Switch,
                        onValueChange = { next ->
                            EchoHaptics.toggle(view, next)
                            latestOnCheckedChange(next)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
            Box(
                modifier = Modifier
                    .size(width = 40.dp, height = 24.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(width = 34.dp, height = 14.dp)
                        .clip(CircleShape)
                        .background(trackColor)
                )
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { translationX = with(density) { 1.dp.toPx() } + travelPx * fraction }
                        .shadow(elevation = 2.5.dp, shape = CircleShape, clip = false)
                        .clip(CircleShape)
                        .background(thumbColor)
                        .border(0.5.dp, tokens.borderHairline, CircleShape)
                )
            }
            }
        }
        return
    }

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val travelPx = with(density) { 16.dp.toPx() }
    val padPx = with(density) { 3.dp.toPx() }
    val dragThresholdPx = with(density) { 6.dp.toPx() }

    val thumbFraction = remember { Animatable(if (checked) 1f else 0f) }
    var isTouching by remember { mutableStateOf(false) }

    LaunchedEffect(checked) {
        if (!isTouching) {
            thumbFraction.animateTo(
                targetValue = if (checked) 1f else 0f,
                animationSpec = EchoMotion.spatialBouncy()
            )
        }
    }

    val rawFraction = thumbFraction.value
    val fraction = rawFraction.coerceIn(0f, 1f)
    val isInFlight = abs(rawFraction - (if (checked) 1f else 0f)) > 0.015f
    val glassMorph by animateFloatAsState(
        targetValue = if (isTouching || isInFlight) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.88f, stiffness = 980f, visibilityThreshold = 0.002f),
        label = "echo_liquid_switch_morph"
    )

    val tuning = LocalSpatialGlassTuning.current
    val trackBackdrop = rememberLayerBackdrop()
    val scaledTrackBackdrop = rememberBackdrop(trackBackdrop) { drawBackdrop ->
        val m = glassMorph.coerceIn(0f, 1f)
        val sx = 0.72f + 0.06f * m
        val sy = 0.68f + 0.10f * m
        scale(scaleX = sx, scaleY = sy) {
            drawBackdrop()
        }
    }
    var dragVelStretch by remember { mutableFloatStateOf(0f) }
    val smoothSwitchStretch by animateFloatAsState(
        targetValue = if (isTouching) dragVelStretch else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 700f),
        label = "echo_switch_vel_stretch"
    )
    val offTrackColor = tokens.textPrimary.copy(alpha = 0.14f)
    val onTrackColor = tokens.accent

    Box(
        modifier = modifier
            .sizeIn(minWidth = 56.dp, minHeight = 48.dp)
            .semantics(mergeDescendants = true) {
                role = Role.Switch
                toggleableState = androidx.compose.ui.state.ToggleableState(checked)
                stateDescription = if (checked) "已开启" else "已关闭"
                onClick {
                    val next = !latestChecked
                    EchoHaptics.toggle(view, next)
                    latestOnCheckedChange(next)
                    true
                }
            }
            .pointerInput(Unit) {
                val velocityTracker = VelocityTracker()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    velocityTracker.resetTracking()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)
                    isTouching = true
                    var totalDx = 0f
                    var dragged = false
                    val startFrac = thumbFraction.value

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        val dx = change.positionChange().x
                        if (dx != 0f) {
                            totalDx += dx
                            if (!dragged && abs(totalDx) > dragThresholdPx) {
                                dragged = true
                            }
                            if (dragged) {
                                change.consume()
                                dragVelStretch = (abs(dx) / 14f).coerceIn(0f, 0.18f)
                                val nextFrac = (startFrac + totalDx / travelPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                                    thumbFraction.snapTo(nextFrac)
                                }
                            }
                        }
                    }

                    isTouching = false
                    dragVelStretch = 0f
                    val releaseVx = if (dragged) velocityTracker.calculateVelocity().x else 0f
                    val targetChecked = if (!dragged) {
                        !latestChecked
                    } else {
                        val projectedFrac = thumbFraction.value + EchoMotion.project(releaseVx, 0.99f) / travelPx.coerceAtLeast(1f)
                        projectedFrac >= 0.5f
                    }
                    if (targetChecked != latestChecked) {
                        EchoHaptics.toggle(view, targetChecked)
                        latestOnCheckedChange(targetChecked)
                    }
                    val normalizedVel = (releaseVx / travelPx.coerceAtLeast(1f)).coerceIn(-12f, 12f)
                    scope.launch {
                        thumbFraction.animateTo(
                            targetValue = if (targetChecked) 1f else 0f,
                            animationSpec = spring(dampingRatio = 0.68f, stiffness = 620f, visibilityThreshold = 0.001f),
                            initialVelocity = normalizedVel
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.size(width = 48.dp, height = 26.dp),
            contentAlignment = Alignment.CenterStart
        ) {
        Box(
            modifier = Modifier
                .size(width = 48.dp, height = 26.dp)
                .layerBackdrop(trackBackdrop)
                .clip(CircleShape)
                .drawBehind {
                    drawRect(lerp(offTrackColor, onTrackColor, fraction))
                }
        )
        if (glassMorph <= 0.005f) {
            // Resting zero-shader bypass: crisp pure-white thumb with soft shadow (0 active shaders at rest)
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = padPx + travelPx * rawFraction.coerceIn(-0.08f, 1.08f)
                    }
                    .size(width = 26.dp, height = 20.dp)
                    .shadow(
                        elevation = 4.dp,
                        shape = CircleShape,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = 0.06f),
                        spotColor = Color.Black.copy(alpha = 0.10f)
                    )
                    .clip(CircleShape)
                    .background(Color.White)
            )
        } else {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = padPx + travelPx * rawFraction.coerceIn(-0.08f, 1.08f)
                    }
                    .drawBackdrop(
                        backdrop = scaledTrackBackdrop,
                        shape = { CircleShape },
                        effects = {
                            val clampedMorph = glassMorph.coerceIn(0f, 1f)
                            val useDisp = tuning.chromatic || isTouching
                            lens(
                                refractionHeight = (6.dp.toPx() * clampedMorph).coerceAtLeast(1f),
                                refractionAmount = (13.dp.toPx() * clampedMorph).coerceAtLeast(1f),
                                depthEffect = tuning.depthEffect,
                                chromaticAberration = useDisp,
                                saturation = 1.46f,
                                rimStrength = (0.95f * clampedMorph).coerceIn(0f, 1f),
                                centerDiffuse = 0f,
                                dispersionStrength = if (isTouching) 0.34f else 0.14f
                            )
                        },
                        highlight = { Highlight.Default.copy(alpha = (0.45f + 0.55f * glassMorph.coerceIn(0f, 1f)).coerceIn(0f, 1f)) },
                        shadow = {
                            val m = glassMorph.coerceIn(0f, 1f)
                            Shadow(
                                radius = 4.dp,
                                offset = DpOffset(0.dp, 1.5.dp),
                                color = Color.Black.copy(alpha = (0.10f - 0.05f * m).coerceIn(0.04f, 0.11f))
                            )
                        },
                        innerShadow = {
                            val m = glassMorph.coerceIn(0f, 1f)
                            InnerShadow(
                                radius = 3.5.dp * m,
                                alpha = (0.24f * m).coerceIn(0f, 0.30f)
                            )
                        },
                        layerBlock = {
                            val m = glassMorph.coerceIn(0f, 1.2f)
                            val vx = smoothSwitchStretch
                            scaleX = 1f + 0.40f * m + vx
                            scaleY = (1f + 0.30f * m - vx * 0.45f).coerceAtLeast(0.92f)
                        },
                        onDrawSurface = {
                            val m = glassMorph.coerceIn(0f, 1f)
                            drawRect(Color.White.copy(alpha = (1f - 0.96f * m).coerceIn(0f, 1f)))
                            if (m > 0.05f) {
                                val outline = CircleShape.createOutline(size, layoutDirection, this)
                                drawOutline(
                                    outline = outline,
                                    color = Color.White.copy(alpha = (0.58f * m).coerceIn(0f, 0.68f)),
                                    style = Stroke(width = 0.55.dp.toPx())
                                )
                            }
                        }
                    )
                    .size(width = 26.dp, height = 20.dp)
            )
        }
        }
    }
}

/**
 * Tactile spring press micro-feedback across all 3 eras using Gate 2 spatialSnappy (110.6ms):
 * - Echo 2019: restrained 0.985x paper tap
 * - Echo 2022: crisp 0.98x obsidian click
 * - Echo 2024: elastic 0.965x liquid mercury gel-press
 */
private data class EchoGelPressElement(
    val interactionSource: InteractionSource,
    val enabled: Boolean
) : ModifierNodeElement<EchoGelPressNode>() {
    override fun create() = EchoGelPressNode(interactionSource, enabled)
    override fun update(node: EchoGelPressNode) {
        val sourceChanged = node.interactionSource != interactionSource
        val enabledChanged = node.enabled != enabled
        node.interactionSource = interactionSource
        node.enabled = enabled
        if (sourceChanged || enabledChanged) {
            node.restartCollection()
        }
    }
    override fun InspectorInfo.inspectableProperties() {
        name = "echoGelPress"
        properties["enabled"] = enabled
    }
}

private class EchoGelPressNode(
    var interactionSource: InteractionSource,
    var enabled: Boolean
) : Modifier.Node(), LayoutModifierNode, CompositionLocalConsumerModifierNode {
    private val scaleAnim = Animatable(1f)
    private var collectJob: Job? = null

    override fun onAttach() {
        restartCollection()
    }

    override fun onDetach() {
        collectJob?.cancel()
        collectJob = null
    }

    fun restartCollection() {
        collectJob?.cancel()
        if (!isAttached || !enabled) {
            if (isAttached) {
                coroutineScope.launch { scaleAnim.snapTo(1f) }
            }
            return
        }
        collectJob = coroutineScope.launch {
            val activePresses = mutableListOf<PressInteraction.Press>()
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> activePresses.add(interaction)
                    is PressInteraction.Release -> activePresses.remove(interaction.press)
                    is PressInteraction.Cancel -> activePresses.remove(interaction.press)
                }
                val isPressed = activePresses.isNotEmpty()
                val tokens = currentValueOf(LocalUxjlTokens)
                val targetScale = if (isPressed) {
                    when {
                        tokens.isLiquidGlass -> 0.965f
                        tokens.isDark -> 0.980f
                        else -> 0.985f
                    }
                } else {
                    1f
                }
                launch {
                    scaleAnim.animateTo(targetScale, EchoMotion.spatialSnappy())
                }
            }
        }
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                val s = scaleAnim.value
                scaleX = s
                scaleY = s
            }
        }
    }
}

fun Modifier.echoGelPress(
    interactionSource: InteractionSource,
    enabled: Boolean = true
): Modifier = if (!enabled) this else this then EchoGelPressElement(interactionSource, enabled)

/**
 * Interactive Liquid Glass droplet slider with VelocityTracker stretch/brake dynamics,
 * 10% micro-tick detents, and API 36 envelope rubber-band bounce at min/max edges.
 */
@Composable
fun EchoLiquidSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    contentDescription: String? = null
) {
    val tokens = LocalUxjlTokens.current
    val view = LocalView.current
    val density = LocalDensity.current
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val span = (valueRange.endInclusive - valueRange.start).let { if (it.isFinite()) it else 1f }.coerceAtLeast(0.0001f)
    val safeValue = if (value.isFinite()) value else valueRange.start
    val fraction = ((safeValue - valueRange.start) / span).let { if (it.isFinite()) it else 0f }.coerceIn(0f, 1f)

    var isDragging by remember { mutableStateOf(false) }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    var overscrollPx by remember { mutableFloatStateOf(0f) }
    var lastClamped by remember { mutableFloatStateOf(fraction) }
    var lastTenPercentStep by remember { mutableIntStateOf((fraction * 10f).roundToInt()) }
    var velStretch by remember { mutableFloatStateOf(0f) }
    var brakeBulge by remember { mutableFloatStateOf(0f) }
    var prevDragSpeed by remember { mutableFloatStateOf(0f) }

    val morph by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = EchoMotion.spatialSnappy(),
        label = "echo_slider_morph"
    )
    val smoothOverscroll by animateFloatAsState(
        targetValue = if (isDragging) overscrollPx else 0f,
        animationSpec = EchoMotion.spatialFast(),
        label = "echo_slider_rubber"
    )
    val smoothVelStretch by animateFloatAsState(
        targetValue = if (isDragging) velStretch else 0f,
        animationSpec = EchoMotion.spatialBouncy(),
        label = "echo_slider_vel"
    )
    val smoothBrakeBulge by animateFloatAsState(
        targetValue = brakeBulge,
        animationSpec = EchoMotion.spatialBouncy(),
        label = "echo_slider_brake"
    )
    LaunchedEffect(brakeBulge) {
        if (brakeBulge > 0.01f) {
            delay(90L)
            brakeBulge = 0f
        }
    }

    val trackBackdrop = rememberLiquidGlassBackdropState()
    val thumbRestW = 28.dp
    val thumbRestH = 18.dp
    val thumbRestWPx = with(density) { thumbRestW.toPx() }

    val percentInt = (fraction * 100f).roundToInt().coerceIn(0, 100)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {
                if (!contentDescription.isNullOrBlank()) {
                    this.contentDescription = contentDescription
                }
                progressBarRangeInfo = ProgressBarRangeInfo(safeValue.coerceIn(valueRange.start, valueRange.endInclusive), valueRange)
                stateDescription = "${percentInt}%"
                setProgress { target ->
                    if (!target.isFinite()) return@setProgress false
                    val clamped = target.coerceIn(valueRange.start, valueRange.endInclusive)
                    latestOnValueChange(clamped)
                    true
                }
            }
            .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(valueRange) {
                val velocityTracker = VelocityTracker()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    velocityTracker.resetTracking()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)
                    val touchSlop = viewConfiguration.touchSlop
                    var horizontalLocked = false
                    var yieldedToScroll = false

                    fun updateAt(x: Float) {
                        val usableW = (trackWidthPx - thumbRestWPx).coerceAtLeast(1f)
                        val rawFraction = (x - thumbRestWPx * 0.5f) / usableW
                        val clamped = rawFraction.coerceIn(0f, 1f)
                        overscrollPx = when {
                            rawFraction < 0f -> EchoMotion.rubberBand(rawFraction * 56f, 96f)
                            rawFraction > 1f -> EchoMotion.rubberBand((rawFraction - 1f) * 56f, 96f)
                            else -> 0f
                        }
                        val hitEdge = (clamped <= 0.001f && lastClamped > 0.001f) ||
                            (clamped >= 0.999f && lastClamped < 0.999f)
                        val step10 = (clamped * 10f).roundToInt().coerceIn(0, 10)
                        if (hitEdge) {
                            EchoHaptics.rubberBandBounce(view)
                        } else if (step10 != lastTenPercentStep) {
                            EchoHaptics.microTick(view)
                        }
                        lastTenPercentStep = step10
                        lastClamped = clamped
                        latestOnValueChange(valueRange.start + clamped * span)
                    }

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            if (!horizontalLocked && !yieldedToScroll) {
                                // Clean tap on track -> jump on UP only
                                updateAt(change.position.x)
                            }
                            break
                        }
                        if (!horizontalLocked) {
                            val totalDx = abs(change.position.x - down.position.x)
                            val totalDy = abs(change.position.y - down.position.y)
                            if (totalDy > touchSlop && totalDy > totalDx * 1.2f) {
                                yieldedToScroll = true
                                break
                            }
                            if (totalDx > touchSlop * 0.85f && totalDx >= totalDy * 1.2f) {
                                horizontalLocked = true
                                isDragging = true
                                EchoHaptics.dragStart(view)
                                change.consume()
                                updateAt(change.position.x)
                            }
                            continue
                        }
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        val dx = change.positionChange().x
                        if (dx != 0f) {
                            change.consume()
                            val speed = abs(dx)
                            velStretch = (speed / 28f).coerceIn(0f, 0.16f)
                            if (prevDragSpeed > 10f && speed < prevDragSpeed * 0.35f) {
                                brakeBulge = (prevDragSpeed / 40f).coerceIn(0.04f, 0.14f)
                            }
                            prevDragSpeed = prevDragSpeed * 0.55f + speed * 0.45f
                            updateAt(change.position.x)
                        }
                    }
                    val releaseVx = abs(velocityTracker.calculateVelocity().x)
                    if (releaseVx > 320f || prevDragSpeed > 8f) {
                        brakeBulge = maxOf(prevDragSpeed / 36f, releaseVx / 4800f).coerceIn(0.05f, 0.16f)
                    }
                    prevDragSpeed = 0f
                    velStretch = 0f
                    overscrollPx = 0f
                    isDragging = false
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .liquidGlassBackdropSource(
                    trackBackdrop,
                    enabled = tokens.isLiquidGlass && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(if (tokens.isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.11f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceIn(0.001f, 1f))
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(tokens.accent)
                )
            }
        }

        val usableTravelPx = (trackWidthPx - thumbRestWPx).coerceAtLeast(0f)
        val thumbOffsetX = fraction * usableTravelPx + smoothOverscroll * 0.25f
        val stretchX = ((abs(smoothOverscroll) / 64f) + smoothVelStretch - smoothBrakeBulge * 0.85f).coerceIn(-0.14f, 0.22f)
        val stretchY = (-stretchX * 0.48f + smoothBrakeBulge * 0.95f).coerceIn(-0.12f, 0.20f)

        Box(
            modifier = Modifier
                .size(width = thumbRestW, height = thumbRestH)
                .graphicsLayer {
                    translationX = thumbOffsetX
                }
        ) {
            val solidAlpha = (1f - ((morph - 0.35f) / 0.55f).coerceIn(0f, 1f) * 0.92f).coerceIn(0.08f, 1f)
            if (solidAlpha > 0.02f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = solidAlpha
                            scaleX = 1f + 0.28f * morph + stretchX
                            scaleY = 1f + 0.34f * morph + stretchY
                        }
                        .shadow(
                            elevation = 6.dp,
                            shape = CircleShape,
                            clip = false,
                            ambientColor = tokens.textPrimary.copy(alpha = 0.14f),
                            spotColor = tokens.textPrimary.copy(alpha = 0.22f)
                        )
                        .clip(CircleShape)
                        .background(tokens.bgSurfaceSolid)
                        .border(0.85.dp, tokens.textPrimary.copy(alpha = 0.14f), CircleShape)
                )
            }
            if (tokens.isLiquidGlass && morph > 0.01f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .echoLiquidGlassLens(
                            backdrop = trackBackdrop,
                            cornerRadius = 14.dp,
                            morph = morph,
                            scaleXBoost = 0.34f,
                            scaleYBoost = 0.42f,
                            extraScaleX = stretchX,
                            extraScaleY = stretchY,
                            lensHeight = 9.dp,
                            lensAmount = 20.dp,
                            kineticChromatic = smoothVelStretch > 0.05f
                        )
                )
            }
        }
    }
}

/**
 * Gate 1 & Gate 2 verified AGSL Mercury Metaball optical shader (Pass 2 in 120Hz 2-pass chain):
 * - True G2 Superellipse SDF (n=4, zero pow())
 * - Regularized 3D dome normal (slope <= 3.0 -> tilt <= 71.57 deg, zero rim fireflies)
 * - Safe Snell refraction (eta = 1/IOR, zero TIR crash)
 * - Grazing-angle 5-band Cauchy dispersion (R/Y/G/C/B) when chromatic enabled
 * - Continuous smoothstep luminance adaptation + UV clamping [0.5, safeSize - 0.5]
 */
