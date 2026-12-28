package top.uxjl.echo.ui.theme

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.hypot
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import com.kyant.backdrop.effects.effect
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sign

/**
 * Unified physics-based motion tokens grounded in:
 * 1. Apple SwiftUI `spring(duration:bounce:)` exact conversion:
 *    stiffness k = (2π / duration)², dampingRatio ζ = 1 - bounce (for bounce >= 0)
 * 2. Material 3 Expressive Spatial vs. Effects spring split:
 *    - Spatial springs (position, size, scale, shape): allow subtle physical overshoot
 *    - Effects springs (opacity, color, blur): critically damped (ζ = 1.0, zero overshoot)
 */
object EchoMotion {
    fun <T> appleSpring(
        durationSec: Float,
        bounce: Float = 0f,
        visibilityThreshold: T? = null
    ): SpringSpec<T> {
        val omega = (2.0 * PI / durationSec.coerceAtLeast(0.08f)).toFloat()
        val stiffness = omega * omega
        val dampingRatio = if (bounce >= 0f) {
            (1f - bounce).coerceIn(0.25f, 1.0f)
        } else {
            (1f / (1f + bounce).coerceAtLeast(0.25f)).coerceAtLeast(1.0f)
        }
        return spring(
            dampingRatio = dampingRatio,
            stiffness = stiffness,
            visibilityThreshold = visibilityThreshold
        )
    }

    /** Fast spatial micro-interactions: buttons, pills, toast, chevron, press bounce. */
    fun <T> spatialFast(visibilityThreshold: T? = null): SpringSpec<T> =
        appleSpring(durationSec = 0.28f, bounce = 0.16f, visibilityThreshold = visibilityThreshold)

    /** Primary spatial transitions: modals, sheets, page drill-in, list item placement. */
    fun <T> spatialDefault(visibilityThreshold: T? = null): SpringSpec<T> =
        appleSpring(durationSec = 0.36f, bounce = 0.12f, visibilityThreshold = visibilityThreshold)

    /** Lively liquid droplet glide: sidebar active pill & icon settle. */
    fun <T> spatialBouncy(visibilityThreshold: T? = null): SpringSpec<T> =
        appleSpring(durationSec = 0.34f, bounce = 0.22f, visibilityThreshold = visibilityThreshold)

    /** Apple HIG rule: exits resolve faster than entries with zero overshoot. */
    fun <T> spatialExit(visibilityThreshold: T? = null): SpringSpec<T> =
        appleSpring(durationSec = 0.22f, bounce = 0.0f, visibilityThreshold = visibilityThreshold)

    /** Fast critically-damped effects spring for opacity & color (zero overshoot). */
    fun <T> effectsFast(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = 1.0f, stiffness = 700f, visibilityThreshold = visibilityThreshold)

    /** Smooth critically-damped effects spring for scrim & surface fades (zero overshoot). */
    fun <T> effectsDefault(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = 1.0f, stiffness = 420f, visibilityThreshold = visibilityThreshold)

    /** Apple iOS rubber-band damping formula: b = (1 - 1 / (x * c / d + 1)) * d */
    fun rubberBand(offset: Float, dimension: Float, coeff: Float = 0.55f): Float {
        if (dimension <= 0f || offset == 0f) return 0f
        val absOffset = abs(offset)
        val damped = (1f - 1f / (absOffset * coeff / dimension + 1f)) * dimension
        return damped * sign(offset)
    }
}

/**
 * In-window Liquid Glass modal overlay with Apple-style spring entrance & faster critically-damped exit.
 */
@Composable
fun EchoGlassModalHost(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.Center,
    fromBottom: Boolean = false,
    scrimAlpha: Float = 0.16f,
    content: @Composable () -> Unit
) {
    BackHandler(enabled = visible, onBack = onDismiss)
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = EchoMotion.effectsDefault()),
        exit = fadeOut(animationSpec = EchoMotion.effectsFast()),
        modifier = modifier.fillMaxSize()
    ) {
        val cardEnter: EnterTransition = if (fromBottom) {
            slideInVertically(animationSpec = EchoMotion.spatialDefault()) { it / 3 } +
                scaleIn(animationSpec = EchoMotion.spatialDefault(), initialScale = 0.94f) +
                fadeIn(animationSpec = EchoMotion.effectsFast())
        } else {
            scaleIn(animationSpec = EchoMotion.spatialDefault(), initialScale = 0.90f) +
                fadeIn(animationSpec = EchoMotion.effectsFast())
        }
        val cardExit: ExitTransition = if (fromBottom) {
            slideOutVertically(animationSpec = EchoMotion.spatialExit()) { it / 4 } +
                scaleOut(animationSpec = EchoMotion.spatialExit(), targetScale = 0.96f) +
                fadeOut(animationSpec = EchoMotion.effectsFast())
        } else {
            scaleOut(animationSpec = EchoMotion.spatialExit(), targetScale = 0.94f) +
                fadeOut(animationSpec = EchoMotion.effectsFast())
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrimAlpha))
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onDismiss
                ),
            contentAlignment = alignment
        ) {
            Box(
                modifier = Modifier.animateEnterExit(
                    enter = cardEnter,
                    exit = cardExit
                )
            ) {
                content()
            }
        }
    }
}

private const val PROGRESSIVE_TOP_BLUR_AGSL = """
uniform shader content;
uniform float bandHeight;
uniform float maxRadius;

half4 main(float2 coord) {
    if (coord.y >= bandHeight || maxRadius <= 0.25) {
        return content.eval(coord);
    }
    float t = clamp((bandHeight - coord.y) / max(bandHeight, 1.0), 0.0, 1.0);
    float r = t * t * maxRadius;
    if (r <= 0.35) {
        return content.eval(coord);
    }
    float r2 = r * 0.55;
    float4 acc = float4(content.eval(coord)) * 2.0;
    acc += float4(content.eval(coord + float2( r,  0.0)));
    acc += float4(content.eval(coord + float2(-r,  0.0)));
    acc += float4(content.eval(coord + float2( 0.0,  r)));
    acc += float4(content.eval(coord + float2( 0.0, -r)));
    acc += float4(content.eval(coord + float2( r * 0.707,  r * 0.707)));
    acc += float4(content.eval(coord + float2(-r * 0.707,  r * 0.707)));
    acc += float4(content.eval(coord + float2( r * 0.707, -r * 0.707)));
    acc += float4(content.eval(coord + float2(-r * 0.707, -r * 0.707)));
    acc += float4(content.eval(coord + float2( r2,  r2 * 0.5)));
    acc += float4(content.eval(coord + float2(-r2,  r2 * 0.5)));
    acc += float4(content.eval(coord + float2( r2, -r2 * 0.5)));
    acc += float4(content.eval(coord + float2(-r2, -r2 * 0.5)));
    return half4(acc / 14.0);
}
"""

/**
 * Apple iOS 26/27 progressive variable blur scrollEdgeEffect along the top edge of scrollable lists.
 * Smoothly ramps GPU blur from 0dp at [bandHeight] up to [maxBlurRadius] at y=0 so scrolling text
 * physically dissolves and scatters behind the floating Liquid Glass top bar.
 */
fun Modifier.echoProgressiveTopBlur(
    bandHeight: Dp = 96.dp,
    maxBlurRadius: Dp = 13.dp,
    enabled: Boolean = true
): Modifier = composed {
    if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return@composed this
    }
    val density = LocalDensity.current
    val bandPx = with(density) { bandHeight.toPx() }
    val maxRadiusPx = with(density) { maxBlurRadius.toPx() }
    val composeRenderEffect = remember(bandPx, maxRadiusPx) {
        try {
            val shader = RuntimeShader(PROGRESSIVE_TOP_BLUR_AGSL).apply {
                setFloatUniform("bandHeight", bandPx)
                setFloatUniform("maxRadius", maxRadiusPx)
            }
            RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
        } catch (_: Throwable) {
            null
        }
    }
    if (composeRenderEffect == null) {
        this
    } else {
        this.graphicsLayer {
            renderEffect = composeRenderEffect
        }
    }
}

private const val ADAPTIVE_GLASS_AGSL = """
uniform shader content;
uniform float2 size;
uniform float darkEdgeStrength;
uniform float adaptiveStrength;

half4 main(float2 coord) {
    half4 baseHalf = content.eval(coord);
    float3 baseRgb = float3(baseHalf.rgb);
    float2 safeSize = max(size, float2(1.0, 1.0));
    float2 stepPx = clamp(safeSize * 0.14, float2(6.0, 6.0), float2(36.0, 36.0));
    float3 c1 = float3(content.eval(clamp(coord + float2(stepPx.x, 0.0), float2(0.0, 0.0), safeSize)).rgb);
    float3 c2 = float3(content.eval(clamp(coord - float2(stepPx.x, 0.0), float2(0.0, 0.0), safeSize)).rgb);
    float3 c3 = float3(content.eval(clamp(coord + float2(0.0, stepPx.y), float2(0.0, 0.0), safeSize)).rgb);
    float3 c4 = float3(content.eval(clamp(coord - float2(0.0, stepPx.y), float2(0.0, 0.0), safeSize)).rgb);
    float3 avgRgb = (baseRgb * 2.0 + c1 + c2 + c3 + c4) / 6.0;
    float luma = dot(avgRgb, float3(0.299, 0.587, 0.114));

    float brightFactor = smoothstep(0.55, 0.92, luma);
    float darkFactor = 1.0 - smoothstep(0.12, 0.52, luma);
    float3 lifted = mix(baseRgb, clamp(baseRgb * 1.15 + float3(0.08, 0.08, 0.09), 0.0, 1.0), darkFactor * adaptiveStrength);
    float3 diffused = mix(lifted, mix(lifted, avgRgb * 0.96 + float3(0.05, 0.05, 0.06), 0.34), brightFactor * adaptiveStrength);

    float2 uv = coord / safeSize;
    float edgeDist = min(min(uv.x, 1.0 - uv.x) * safeSize.x, min(uv.y, 1.0 - uv.y) * safeSize.y);
    float rimDark = (1.0 - smoothstep(0.5, 4.2, edgeDist)) * darkEdgeStrength * (0.55 + 0.45 * brightFactor);
    float topGather = (1.0 - smoothstep(0.0, 7.5, coord.y)) * 0.13 * adaptiveStrength;
    float bottomGather = (1.0 - smoothstep(0.0, 6.5, safeSize.y - coord.y)) * 0.08 * adaptiveStrength;

    float3 finalRgb = clamp(diffused * (1.0 - rimDark * 0.17) + float3(topGather + bottomGather), 0.0, 1.0);
    return half4(finalRgb, float(baseHalf.a));
}
"""

data class SpatialGlassTuning(
    val frost: Float = 0.25f,
    val tint: Float = 0.40f,
    val refraction: Float = 0.28f,
    val lensHeight: Float = 0.19f,
    val cardAlpha: Float = 0.84f,
    val depthEffect: Boolean = true,
    val chromatic: Boolean = false,
    val vibrancy: Boolean = true,
    val darkEdge: Boolean = true,
    val experimentalAdaptive: Boolean = false
)

val LocalSpatialGlassTuning = compositionLocalOf { SpatialGlassTuning() }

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
 * Place BEFORE drawing modifiers you want captured (e.g. `.liquidGlassBackdropSource(state).arcAmbientCanvas(tokens)`).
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
 * True optical Liquid Glass powered by Kyant0 Backdrop (`io.github.kyant0:backdrop:1.0.6`):
 * - Fixed pipeline: vibrancy -> crisp light blur -> SDF edge lens refraction -> 45° specular highlight + outer shadow -> light surface tint
 * - Pass [interactionSource] for Apple `.interactive()` behavior: touch-point surface illumination, elastic scale via InverseLayerScope, and transient chromatic aberration while pressed
 * - Strictly gated to Echo 2024 on Android 13+ (API 33+) with zero fallback rendering code.
 */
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
    interactionSource: InteractionSource? = null,
    backdropOverride: Backdrop? = null
): Modifier = composed {
    val tokens = LocalUxjlTokens.current
    val tuning = LocalSpatialGlassTuning.current
    val backdrop = backdropOverride ?: LocalLiquidGlassBackdrop.current
    if (!enabled || !tokens.isLiquidGlass || backdrop == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return@composed this
    }

    val blurDp = (tuning.frost.coerceIn(0f, 1f) * 24f).dp
    val baseTint = (tuning.tint.coerceIn(0f, 1f) * 0.75f)
    val refractAmountDp = (tuning.refraction.coerceIn(0f, 1f) * 72f).dp
    val refractHeightDp = (4f + tuning.lensHeight.coerceIn(0f, 1f) * 32f).dp

    val pressed = if (interactionSource != null) {
        interactionSource.collectIsPressedAsState().value
    } else {
        false
    }
    val pressProgress by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = EchoMotion.spatialFast(),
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

    this.then(touchTrackerModifier).drawBackdrop(
        backdrop = backdrop,
        shape = { RoundedCornerShape(cornerRadius) },
        effects = {
            if (tuning.vibrancy) {
                vibrancy()
            }
            if (blurRadius > 0.dp && blurDp > 0.1.dp) {
                blur(blurDp.toPx())
            }
            if (refractAmountDp > 0.5.dp) {
                val pressBoost = 1f + 0.18f * pressProgress
                lens(
                    refractionHeight = refractHeightDp.toPx() * pressBoost,
                    refractionAmount = refractAmountDp.toPx() * pressBoost,
                    depthEffect = tuning.depthEffect,
                    chromaticAberration = tuning.chromatic
                )
            }
            if (tuning.experimentalAdaptive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                try {
                    val adaptiveShader = RuntimeShader(ADAPTIVE_GLASS_AGSL).apply {
                        setFloatUniform("size", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
                        setFloatUniform("darkEdgeStrength", if (tuning.darkEdge) 1.0f else 0.35f)
                        setFloatUniform("adaptiveStrength", 0.85f)
                    }
                    effect(RenderEffect.createRuntimeShaderEffect(adaptiveShader, "content"))
                } catch (_: Throwable) {
                }
            }
        },
        highlight = {
            if (tuning.darkEdge) {
                Highlight.Default.copy(alpha = 0.90f)
            } else {
                Highlight.Default
            }
        },
        shadow = {
            // Layer 1 (Apple iOS 27): airy 4%~10% ambient lift shadow, never muddy
            val liftAlpha = if (tuning.darkEdge) {
                (shadowAlpha * 0.75f).coerceIn(0.04f, 0.14f)
            } else {
                shadowAlpha
            }
            Shadow(
                radius = shadowRadius,
                offset = DpOffset(0.dp, shadowOffsetY),
                color = Color.Black.copy(alpha = liftAlpha)
            )
        },
        innerShadow = null,
        layerBlock = if (interactionSource != null) {
            {
                val s = 1f + 0.045f * pressProgress
                scaleX = s
                scaleY = s
            }
        } else null,
        onDrawSurface = {
            val effectiveTint = (baseTint + 0.08f * pressProgress).coerceIn(0f, 0.84f)
            drawRect(Color.White.copy(alpha = effectiveTint))
            if (pressProgress > 0.01f && touchPoint != Offset.Unspecified) {
                val glowRadius = (maxOf(size.width, size.height) * 0.65f).coerceAtLeast(64.dp.toPx())
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (0.46f * pressProgress).coerceIn(0f, 0.55f)),
                            Color.White.copy(alpha = (0.14f * pressProgress).coerceIn(0f, 0.22f)),
                            Color.Transparent
                        ),
                        center = touchPoint,
                        radius = glowRadius
                    )
                )
            }
            if (tuning.darkEdge) {
                // Layer 2 (Apple iOS 27 glass/rim-light): straight 0-deg top specular catch-light (white 75%)
                val topRimH = 2.0.dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (0.76f + 0.14f * pressProgress).coerceIn(0f, 0.94f)),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = topRimH
                    )
                )
                // Gentle bottom bounce light for physical glass thickness
                val bottomRimH = 1.4.dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.36f)),
                        startY = (size.height - bottomRimH).coerceAtLeast(0f),
                        endY = size.height
                    )
                )
                // Layer 3 (Apple iOS 27 glass/edge-shade): crisp 1dp inset recessed dark cut-edge (black 8.5%)
                val edgeStroke = 1.0.dp.toPx()
                val halfStroke = edgeStroke * 0.5f
                val crPx = (cornerRadius.toPx() - halfStroke).coerceAtLeast(0f)
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.085f),
                    topLeft = Offset(halfStroke, halfStroke),
                    size = Size(
                        (size.width - edgeStroke).coerceAtLeast(0f),
                        (size.height - edgeStroke).coerceAtLeast(0f)
                    ),
                    cornerRadius = CornerRadius(crPx, crPx),
                    style = Stroke(width = edgeStroke)
                )
            } else {
                // iOS 26 Clear style: airy specular top catch-light without darkened edge-shade
                val sheenHeight = 2.dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (0.64f + 0.20f * pressProgress).coerceIn(0f, 0.88f)),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = sheenHeight
                    )
                )
            }
        }
    )
}

/**
 * Apple iOS 26/27 interactive Liquid Glass refracting lens overlay (used on press-and-drag
 * navigation pills so the indicator morphs from a resting solid pill into a transparent optical
 * lens that refracts underlying icons/labels as the finger glides).
 */
fun Modifier.echoLiquidGlassLens(
    backdrop: Backdrop?,
    cornerRadius: Dp,
    morph: Float,
    scaleXBoost: Float = 0.07f,
    scaleYBoost: Float = 0.18f,
    extraScaleX: Float = 0f,
    extraScaleY: Float = 0f,
    lensHeight: Dp = 6.5.dp,
    lensAmount: Dp = 18.dp
): Modifier = composed {
    val tokens = LocalUxjlTokens.current
    val tuning = LocalSpatialGlassTuning.current
    if (!tokens.isLiquidGlass || backdrop == null || morph <= 0.01f || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return@composed this
    }
    val refractScale = 0.30f + 1.60f * tuning.refraction.coerceIn(0f, 1f)
    this.drawBackdrop(
        backdrop = backdrop,
        shape = { RoundedCornerShape(cornerRadius) },
        effects = {
            vibrancy()
            // Zero blur inside active text lens; cap small-control refraction so Chinese glyphs never tear.
            val clampedHeight = (lensHeight.toPx() * morph * refractScale).coerceAtMost(6.5.dp.toPx())
            val clampedAmount = (lensAmount.toPx() * morph * refractScale).coerceAtMost(10.dp.toPx())
            lens(
                refractionHeight = clampedHeight,
                refractionAmount = clampedAmount,
                depthEffect = tuning.depthEffect,
                chromaticAberration = tuning.chromatic
            )
        },
        highlight = { Highlight.Default.copy(alpha = (0.98f * morph).coerceIn(0f, 1f)) },
        shadow = {
            Shadow(
                radius = 12.dp,
                offset = DpOffset(0.dp, 3.dp),
                color = Color.Black.copy(alpha = 0.05f * morph)
            )
        },
        innerShadow = null,
        layerBlock = {
            scaleX = (1f + scaleXBoost * morph + extraScaleX).coerceAtLeast(0.82f)
            scaleY = (1f + scaleYBoost * morph + extraScaleY).coerceAtLeast(0.82f)
        },
        onDrawSurface = {
            drawRect(Color.White.copy(alpha = 0.08f * morph))
        }
    )
}

/**
 * Apple iOS 26/27 Liquid Glass dynamic switch:
 * - At rest: crisp luminous solid knob over clean capsule track
 * - While pressed or transitioning: knob inflates and morphs into a transparent Liquid Glass lens
 *   with live track refraction, chromatic aberration, and inner specular sheen
 * - Outside Echo 2024 or below API 33: renders standard Material 3 Switch unchanged.
 */
@Composable
fun EchoLiquidSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalUxjlTokens.current
    if (!tokens.isLiquidGlass || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        val view = LocalView.current
        val interaction = remember { MutableInteractionSource() }
        val fraction by animateFloatAsState(
            targetValue = if (checked) 1f else 0f,
            animationSpec = EchoMotion.spatialFast(),
            label = "echo_era_switch_pos"
        )
        val density = LocalDensity.current
        if (tokens.isDark) {
            // Echo 2022: Linear-inspired compact dark precision toggle (40x22dp, crisp hairline + 16dp dot)
            val travelPx = with(density) { 18.dp.toPx() }
            val padPx = with(density) { 3.dp.toPx() }
            val trackColor = lerp(Color(0xFF232833), tokens.accent, fraction)
            Box(
                modifier = modifier
                    .size(width = 40.dp, height = 22.dp)
                    .clip(CircleShape)
                    .background(trackColor)
                    .border(0.75.dp, if (checked) tokens.accent.copy(alpha = 0.65f) else tokens.borderHairline, CircleShape)
                    .toggleable(
                        value = checked,
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Switch,
                        onValueChange = { next ->
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onCheckedChange(next)
                        }
                    ),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { translationX = padPx + travelPx * fraction }
                        .clip(CircleShape)
                        .background(Color(0xFFF8FAFC))
                )
            }
        } else {
            // Echo 2019: Authentic 2019 Material 2 slim track (38x14dp) + elevated 20dp circular thumb
            val travelPx = with(density) { 18.dp.toPx() }
            val trackColor = lerp(Color(0x38111318), tokens.accent.copy(alpha = 0.45f), fraction)
            val thumbColor = lerp(Color(0xFFFFFFFF), tokens.accent, fraction)
            Box(
                modifier = modifier
                    .size(width = 40.dp, height = 24.dp)
                    .toggleable(
                        value = checked,
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Switch,
                        onValueChange = { next ->
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onCheckedChange(next)
                        }
                    ),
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
                        .border(0.5.dp, Color(0x14000000), CircleShape)
                )
            }
        }
        return
    }

    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val targetFraction = if (checked) 1f else 0f
    val fraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = EchoMotion.appleSpring(durationSec = 0.29f, bounce = 0.22f),
        label = "echo_liquid_switch_pos"
    )
    val isInFlight = abs(fraction - targetFraction) > 0.04f
    val glassMorph by animateFloatAsState(
        targetValue = if (pressed || isInFlight) 1f else 0f,
        animationSpec = EchoMotion.spatialFast(),
        label = "echo_liquid_switch_morph"
    )

    val trackBackdrop = rememberLayerBackdrop()
    val offTrackColor = Color(0x280F172A)
    val onTrackColor = tokens.textPrimary
    val density = LocalDensity.current
    val travelPx = with(density) { 20.dp.toPx() }
    val padPx = with(density) { 3.dp.toPx() }

    Box(
        modifier = modifier
            .size(width = 56.dp, height = 30.dp)
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Switch,
                onValueChange = { next ->
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onCheckedChange(next)
                }
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .size(width = 56.dp, height = 30.dp)
                .layerBackdrop(trackBackdrop)
                .clip(CircleShape)
                .drawBehind {
                    drawRect(lerp(offTrackColor, onTrackColor, fraction))
                }
        )
        Box(
            modifier = Modifier
                .graphicsLayer {
                    translationX = padPx + travelPx * fraction
                }
                .drawBackdrop(
                    backdrop = trackBackdrop,
                    shape = { CircleShape },
                    effects = {
                        blur((2.dp.toPx() * (1f - glassMorph)).coerceAtLeast(0.1f))
                        if (glassMorph > 0.02f) {
                            lens(
                                refractionHeight = 6.dp.toPx() * glassMorph,
                                refractionAmount = 14.dp.toPx() * glassMorph,
                                chromaticAberration = true
                            )
                        }
                    },
                    highlight = { Highlight.Default.copy(alpha = 0.35f + 0.65f * glassMorph) },
                    shadow = {
                        Shadow(
                            radius = 5.dp,
                            offset = DpOffset(0.dp, 2.dp),
                            color = Color.Black.copy(alpha = 0.14f)
                        )
                    },
                    innerShadow = {
                        InnerShadow(
                            radius = 4.dp * glassMorph,
                            alpha = 0.55f * glassMorph
                        )
                    },
                    layerBlock = {
                        scaleX = 1f + 0.28f * glassMorph
                        scaleY = 1f + 0.18f * glassMorph
                    },
                    onDrawSurface = {
                        drawRect(Color.White.copy(alpha = 1f - 0.84f * glassMorph))
                    }
                )
                .size(width = 30.dp, height = 24.dp)
        )
    }
}

/**
 * Tactile gel-press spring bounce (0.96x) for Liquid Glass pills and buttons in Echo 2024.
 */
fun Modifier.echoGelPress(
    interactionSource: InteractionSource,
    enabled: Boolean = true
): Modifier = composed {
    val tokens = LocalUxjlTokens.current
    if (!enabled || !tokens.isLiquidGlass) return@composed this
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = EchoMotion.spatialFast(),
        label = "echo_gel_press"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}


/**
 * Apple iOS 26/27 Liquid Glass interactive droplet slider:
 * - Resting: clean luminous white capsule thumb over 6dp track
 * - Dragging: thumb inflates and morphs into a transparent Liquid Glass droplet refracting the
 *   underlying track with rubber-band overscroll at min/max and crisp edge haptic tick.
 */
@Composable
fun EchoLiquidSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f
) {
    val tokens = LocalUxjlTokens.current
    val view = LocalView.current
    val density = LocalDensity.current
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    var isDragging by remember { mutableStateOf(false) }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    var overscrollPx by remember { mutableFloatStateOf(0f) }
    var lastClamped by remember { mutableFloatStateOf(fraction) }
    var velStretch by remember { mutableFloatStateOf(0f) }
    var brakeBulge by remember { mutableFloatStateOf(0f) }
    var prevDragSpeed by remember { mutableFloatStateOf(0f) }

    val morph by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = EchoMotion.spatialFast(),
        label = "echo_slider_morph"
    )
    val smoothOverscroll by animateFloatAsState(
        targetValue = if (isDragging) overscrollPx else 0f,
        animationSpec = EchoMotion.spatialFast(),
        label = "echo_slider_rubber"
    )
    val smoothVelStretch by animateFloatAsState(
        targetValue = if (isDragging) velStretch else 0f,
        animationSpec = EchoMotion.appleSpring(durationSec = 0.20f, bounce = 0.36f),
        label = "echo_slider_vel"
    )
    val smoothBrakeBulge by animateFloatAsState(
        targetValue = brakeBulge,
        animationSpec = EchoMotion.appleSpring(durationSec = 0.24f, bounce = 0.42f),
        label = "echo_slider_brake"
    )
    LaunchedEffect(brakeBulge) {
        if (brakeBulge > 0.01f) {
            kotlinx.coroutines.delay(90L)
            brakeBulge = 0f
        }
    }

    val trackBackdrop = rememberLiquidGlassBackdropState()
    val thumbRestW = 28.dp
    val thumbRestH = 18.dp
    val thumbRestWPx = with(density) { thumbRestW.toPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(valueRange) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isDragging = true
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
                        if (hitEdge) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                        lastClamped = clamped
                        latestOnValueChange(valueRange.start + clamped * span)
                    }
                    updateAt(down.position.x)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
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
                    if (prevDragSpeed > 8f) {
                        brakeBulge = (prevDragSpeed / 36f).coerceIn(0.05f, 0.16f)
                    }
                    prevDragSpeed = 0f
                    velStretch = 0f
                    overscrollPx = 0f
                    isDragging = false
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        // Track layer captured into trackBackdrop for live glass droplet refraction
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
                    .background(tokens.borderHairline.copy(alpha = 0.85f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceIn(0.001f, 1f))
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(tokens.textPrimary)
                )
            }
        }

        // Thumb: solid luminous white capsule at rest -> refracting Liquid Glass droplet while dragging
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
            val solidAlpha = (1f - morph * 0.92f).coerceIn(0.08f, 1f)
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
                            elevation = 4.dp,
                            shape = CircleShape,
                            clip = false,
                            ambientColor = Color.Black.copy(alpha = 0.10f),
                            spotColor = Color.Black.copy(alpha = 0.16f)
                        )
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(0.6.dp, Color.Black.copy(alpha = 0.08f), CircleShape)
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
                            lensHeight = 6.dp,
                            lensAmount = 16.dp
                        )
                )
            }
        }
    }
}


private const val MERCURY_SHOCKWAVE_AGSL = """
uniform shader content;
uniform float2 size;
uniform float2 origin;
uniform float progress;
uniform float amplitude;

half4 main(float2 coord) {
    if (progress <= 0.001 || progress >= 0.999 || amplitude <= 0.01) {
        return content.eval(coord);
    }
    float2 delta = coord - origin;
    float dist = length(delta);
    float maxR = length(size) * 0.92;
    float ringR = progress * maxR;
    float band = 68.0 + progress * 44.0;
    float diff = dist - ringR;
    float env = exp(-(diff * diff) / (2.0 * band * band));
    float env2 = exp(-((diff + 42.0) * (diff + 42.0)) / (2.0 * (band * 0.65) * (band * 0.65))) * 0.45;
    float fade = (1.0 - progress) * (1.0 - progress * 0.35);
    float wave = (sin(diff * 0.095) * env + sin((diff + 42.0) * 0.12) * env2) * amplitude * fade;
    float2 dir = dist > 0.5 ? delta / dist : float2(0.0, 0.0);
    float2 safeSize = max(size, float2(1.0, 1.0));
    float2 sampleCoord = clamp(coord + dir * wave, float2(0.0, 0.0), safeSize);
    float chroma = wave * 0.14;
    float r = float(content.eval(clamp(sampleCoord + dir * chroma, float2(0.0, 0.0), safeSize)).r);
    float g = float(content.eval(sampleCoord).g);
    float b = float(content.eval(clamp(sampleCoord - dir * chroma, float2(0.0, 0.0), safeSize)).b);
    float a = float(content.eval(sampleCoord).a);
    float crest = max(0.0, sin(diff * 0.095)) * env * fade * 0.14;
    return half4(clamp(float3(r, g, b) + float3(crest), 0.0, 1.0), a);
}
"""

class MercuryRippleController(private val scope: CoroutineScope) {
    val progress = Animatable(1f)
    var origin by mutableStateOf(Offset.Zero)
        private set
    var amplitude by mutableFloatStateOf(16f)
        private set

    fun trigger(at: Offset, strength: Float = 16f) {
        origin = at
        amplitude = strength
        scope.launch {
            progress.snapTo(0.002f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
            )
        }
    }
}

@Composable
fun rememberMercuryRippleController(): MercuryRippleController {
    val scope = rememberCoroutineScope()
    return remember(scope) { MercuryRippleController(scope) }
}

val LocalMercuryRippleTrigger = compositionLocalOf<((Offset) -> Unit)?> { null }

/**
 * Echo 2024 exclusive: optical refractive mercury shockwave across the screen on key actions.
 */
fun Modifier.echoMercuryShockwave(
    controller: MercuryRippleController,
    enabled: Boolean
): Modifier = composed {
    if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return@composed this
    }
    var boxSize by remember { mutableStateOf(Size.Zero) }
    val p = controller.progress.value
    val active = p > 0.001f && p < 0.999f && boxSize.width > 1f && boxSize.height > 1f
    val renderEffect = if (active) {
        try {
            val shader = RuntimeShader(MERCURY_SHOCKWAVE_AGSL).apply {
                setFloatUniform("size", boxSize.width, boxSize.height)
                setFloatUniform("origin", controller.origin.x, controller.origin.y)
                setFloatUniform("progress", p)
                setFloatUniform("amplitude", controller.amplitude)
            }
            RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
        } catch (_: Throwable) {
            null
        }
    } else null

    this
        .onSizeChanged { boxSize = Size(it.width.toFloat(), it.height.toFloat()) }
        .then(
            if (renderEffect != null) {
                Modifier.graphicsLayer { this.renderEffect = renderEffect }
            } else Modifier
        )
}

private const val MERCURY_METABALL_AGSL = """
uniform shader content;
uniform float2 size;
uniform float2 centerA;
uniform float2 halfA;
uniform float radiusA;
uniform float2 centerB;
uniform float2 halfB;
uniform float radiusB;
uniform float blendK;
uniform float refractPx;
uniform float bevelPx;
uniform float frostPx;
uniform float tintAlpha;
uniform float darkEdge;
uniform float chromatic;

float3 sampleBlurred(float2 uv, float radius, float2 safeSize) {
    if (radius <= 0.35) {
        return float3(content.eval(clamp(uv, float2(0.0, 0.0), safeSize)).rgb);
    }
    float r = min(radius, 18.0);
    float r2 = r * 0.55;
    float3 acc = float3(content.eval(clamp(uv, float2(0.0, 0.0), safeSize)).rgb) * 2.0;
    acc += float3(content.eval(clamp(uv + float2( r,  0.0), float2(0.0, 0.0), safeSize)).rgb);
    acc += float3(content.eval(clamp(uv + float2(-r,  0.0), float2(0.0, 0.0), safeSize)).rgb);
    acc += float3(content.eval(clamp(uv + float2( 0.0,  r), float2(0.0, 0.0), safeSize)).rgb);
    acc += float3(content.eval(clamp(uv + float2( 0.0, -r), float2(0.0, 0.0), safeSize)).rgb);
    acc += float3(content.eval(clamp(uv + float2( r2,  r2), float2(0.0, 0.0), safeSize)).rgb);
    acc += float3(content.eval(clamp(uv + float2(-r2,  r2), float2(0.0, 0.0), safeSize)).rgb);
    acc += float3(content.eval(clamp(uv + float2( r2, -r2), float2(0.0, 0.0), safeSize)).rgb);
    acc += float3(content.eval(clamp(uv + float2(-r2, -r2), float2(0.0, 0.0), safeSize)).rgb);
    return acc / 10.0;
}

float sdRoundBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r, r);
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

float smin(float a, float b, float k) {
    float h = clamp(0.5 + 0.5 * (b - a) / max(k, 0.001), 0.0, 1.0);
    return mix(b, a, h) - k * h * (1.0 - h);
}

float sceneSdf(float2 p) {
    float dA = sdRoundBox(p - centerA, halfA, radiusA);
    float dB = sdRoundBox(p - centerB, halfB, radiusB);
    return smin(dA, dB, blendK);
}

half4 main(float2 coord) {
    float2 safeSize = max(size, float2(1.0, 1.0));
    float d = sceneSdf(coord);
    half4 bg = content.eval(coord);
    if (d > 10.0) {
        return bg;
    }
    // Soft airy contact shadow just outside the mercury boundary
    if (d > 0.0) {
        float shadow = exp(-d * 0.28) * 0.09;
        return half4(clamp(float3(bg.rgb) * (1.0 - shadow), 0.0, 1.0), float(bg.a));
    }
    // Analytical gradient normal for true liquid lens refraction across the fused bridge
    float eps = 1.5;
    float2 grad = float2(
        sceneSdf(coord + float2(eps, 0.0)) - sceneSdf(coord - float2(eps, 0.0)),
        sceneSdf(coord + float2(0.0, eps)) - sceneSdf(coord - float2(0.0, eps))
    );
    float gLen = max(length(grad), 0.0001);
    float2 n = grad / gLen;
    float depth = -d;
    float edgeT = 1.0 - clamp(depth / max(bevelPx * 1.35, 1.0), 0.0, 1.0);
    float bend = pow(edgeT, 1.45) * (refractPx * 1.45);
    float2 sampleBase = clamp(coord - n * bend, float2(0.0, 0.0), safeSize);

    float3 refracted;
    if (chromatic > 0.5) {
        float cShift = pow(edgeT, 1.6) * 3.2;
        float r = sampleBlurred(sampleBase - n * cShift, frostPx, safeSize).r;
        float g = sampleBlurred(sampleBase, frostPx, safeSize).g;
        float b = sampleBlurred(sampleBase + n * cShift, frostPx, safeSize).b;
        refracted = float3(r, g, b);
    } else {
        refracted = sampleBlurred(sampleBase, frostPx, safeSize);
    }

    // Surface veil + liquid mercury specular + dual-side exit rim + recessed dark edge-shade
    float3 tinted = mix(refracted, float3(1.0, 1.0, 1.0), clamp(tintAlpha, 0.0, 0.78));
    float topLight = clamp(-n.y, 0.0, 1.0) * pow(edgeT, 1.9) * 0.78;
    float exitRim = clamp(n.y, 0.0, 1.0) * pow(edgeT, 2.4) * 0.38;
    float fresnel = pow(edgeT, 3.0) * 0.28;
    float darkRim = (1.0 - smoothstep(0.0, 2.4, depth)) * (0.08 + darkEdge * 0.18);

    float3 col = clamp(tinted * (1.0 - darkRim) + float3(topLight + exitRim + fresnel), 0.0, 1.0);
    // Crisp anti-aliased edge blend
    float aa = clamp(-d * 0.9, 0.0, 1.0);
    return half4(mix(float3(bg.rgb), col, aa), float(bg.a));
}
"""

/**
 * Echo 2024 exclusive interactive Mercury Metaball optical ruler preview:
 * Drag the satellite mercury droplet toward or away from the main capsule to feel live SDF smin
 * liquid surface-tension fusion, optical stripe refraction across the bridge, and snap-apart haptic.
 */
@Composable
fun MercuryMetaballPreview(
    tuning: SpatialGlassTuning,
    modifier: Modifier = Modifier
) {
    val tokens = LocalUxjlTokens.current
    val view = LocalView.current
    val density = LocalDensity.current
    var boxSize by remember { mutableStateOf(Size.Zero) }
    var isDraggingBead by remember { mutableStateOf(false) }
    var beadPos by remember { mutableStateOf(Offset.Unspecified) }
    var wasFused by remember { mutableStateOf(false) }

    val defaultBead = remember(boxSize) {
        if (boxSize.width > 1f) Offset(boxSize.width * 0.84f, boxSize.height * 0.5f) else Offset.Unspecified
    }
    val targetBead = if (isDraggingBead && beadPos != Offset.Unspecified) beadPos else defaultBead
    val animBeadX by animateFloatAsState(
        targetValue = if (targetBead != Offset.Unspecified) targetBead.x else 0f,
        animationSpec = if (isDraggingBead) EchoMotion.appleSpring(0.14f, 0.15f) else EchoMotion.appleSpring(0.38f, 0.32f),
        label = "mercury_bead_x"
    )
    val animBeadY by animateFloatAsState(
        targetValue = if (targetBead != Offset.Unspecified) targetBead.y else 0f,
        animationSpec = if (isDraggingBead) EchoMotion.appleSpring(0.14f, 0.15f) else EchoMotion.appleSpring(0.38f, 0.32f),
        label = "mercury_bead_y"
    )

    val refractPx = with(density) { (tuning.refraction.coerceIn(0f, 1f) * 72f).dp.toPx() }
    val bevelPx = with(density) { (4f + tuning.lensHeight.coerceIn(0f, 1f) * 32f).dp.toPx() }
    val frostPx = with(density) { (tuning.frost.coerceIn(0f, 1f) * 18f).dp.toPx() }
    val blendKPx = with(density) { 26.dp.toPx() }
    val beadRadiusPx = with(density) { (if (isDraggingBead) 22.dp else 19.dp).toPx() }

    val metaballEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && boxSize.width > 10f && boxSize.height > 10f) {
        val cAx = boxSize.width * 0.42f
        val cAy = boxSize.height * 0.5f
        val halfAW = (boxSize.width * 0.30f).coerceAtLeast(48f)
        val halfAH = with(density) { 23.dp.toPx() }
        val cBx = if (animBeadX > 1f) animBeadX else boxSize.width * 0.84f
        val cBy = if (animBeadY > 1f) animBeadY else boxSize.height * 0.5f
        val gapX = abs(cBx - cAx) - halfAW - beadRadiusPx
        val fusedNow = gapX < blendKPx * 0.45f && abs(cBy - cAy) < halfAH + beadRadiusPx
        if (fusedNow != wasFused && isDraggingBead) {
            wasFused = fusedNow
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        try {
            val shader = RuntimeShader(MERCURY_METABALL_AGSL).apply {
                setFloatUniform("size", boxSize.width, boxSize.height)
                setFloatUniform("centerA", cAx, cAy)
                setFloatUniform("halfA", halfAW, halfAH)
                setFloatUniform("radiusA", halfAH)
                setFloatUniform("centerB", cBx, cBy)
                setFloatUniform("halfB", beadRadiusPx, beadRadiusPx)
                setFloatUniform("radiusB", beadRadiusPx)
                setFloatUniform("blendK", blendKPx)
                setFloatUniform("refractPx", refractPx)
                setFloatUniform("bevelPx", bevelPx)
                setFloatUniform("frostPx", frostPx)
                setFloatUniform("tintAlpha", tuning.tint.coerceIn(0f, 1f) * 0.72f)
                setFloatUniform("darkEdge", if (tuning.darkEdge) 1.0f else 0.0f)
                setFloatUniform("chromatic", if (tuning.chromatic) 1.0f else 0.0f)
            }
            RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
        } catch (_: Throwable) {
            null
        }
    } else null

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(104.dp)
            .clip(RoundedCornerShape(14.dp))
            .onSizeChanged { boxSize = Size(it.width.toFloat(), it.height.toFloat()) }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isDraggingBead = true
                    beadPos = Offset(
                        down.position.x.coerceIn(beadRadiusPx, (boxSize.width - beadRadiusPx).coerceAtLeast(beadRadiusPx)),
                        down.position.y.coerceIn(beadRadiusPx, (boxSize.height - beadRadiusPx).coerceAtLeast(beadRadiusPx))
                    )
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        if (change.positionChange() != Offset.Zero) {
                            change.consume()
                            beadPos = Offset(
                                change.position.x.coerceIn(beadRadiusPx, (boxSize.width - beadRadiusPx).coerceAtLeast(beadRadiusPx)),
                                change.position.y.coerceIn(beadRadiusPx, (boxSize.height - beadRadiusPx).coerceAtLeast(beadRadiusPx))
                            )
                        }
                    }
                    isDraggingBead = false
                    wasFused = false
                }
            }
    ) {
        // High-contrast stripe canvas processed by real-time AGSL Metaball refraction shader
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (metaballEffect != null) {
                        Modifier.graphicsLayer { renderEffect = metaballEffect }
                    } else Modifier
                )
                .background(Color(0xFFF4F6FA))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    Color(0xFF2563EB),
                    Color(0xFFEA580C),
                    Color(0xFF2563EB),
                    Color(0xFFEA580C),
                    Color(0xFF2563EB),
                    Color(0xFFEA580C),
                    Color(0xFF2563EB)
                ).forEach { barColor ->
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .fillMaxHeight()
                            .background(barColor)
                    )
                }
            }
        }

        // Crisp foreground label centered on the main capsule
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(end = 68.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "拖动水银珠",
                color = tokens.textPrimary,
                fontSize = 12.5.sp,
                fontFamily = EchoUiZhFontFamily,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/**
 * Echo 2024 exclusive: concave surface-tension liquid mercury bridge connecting a long-pressed card
 * and its emerging Liquid Glass context menu as it stretches and snaps cleanly apart.
 */
@Composable
fun MercurySplitBridge(
    splitProgress: Float,
    modifier: Modifier = Modifier
) {
    val bridgeStrength = when {
        splitProgress <= 0.04f || splitProgress >= 0.86f -> 0f
        splitProgress < 0.35f -> ((splitProgress - 0.04f) / 0.31f).coerceIn(0f, 1f)
        else -> (1f - (splitProgress - 0.35f) / 0.51f).coerceIn(0f, 1f)
    }
    if (bridgeStrength <= 0.01f) return

    Canvas(
        modifier = modifier
            .width(120.dp)
            .height(22.dp)
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val endHalfW = (w * (0.34f * bridgeStrength + 0.08f)).coerceAtMost(w * 0.48f)
        val pinchHalfW = (endHalfW * (0.28f + 0.52f * bridgeStrength)).coerceAtLeast(2.dp.toPx())

        val path = Path().apply {
            moveTo(cx - endHalfW, 0f)
            cubicTo(cx - endHalfW * 0.65f, h * 0.32f, cx - pinchHalfW, h * 0.42f, cx - pinchHalfW, h * 0.5f)
            cubicTo(cx - pinchHalfW, h * 0.58f, cx - endHalfW * 0.65f, h * 0.68f, cx - endHalfW, h)
            lineTo(cx + endHalfW, h)
            cubicTo(cx + endHalfW * 0.65f, h * 0.68f, cx + pinchHalfW, h * 0.58f, cx + pinchHalfW, h * 0.5f)
            cubicTo(cx + pinchHalfW, h * 0.42f, cx + endHalfW * 0.65f, h * 0.32f, cx + endHalfW, 0f)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.72f * bridgeStrength),
                    Color.White.copy(alpha = 0.94f * bridgeStrength),
                    Color.White.copy(alpha = 0.72f * bridgeStrength)
                ),
                startX = cx - endHalfW,
                endX = cx + endHalfW
            )
        )
        drawPath(
            path = path,
            color = Color.Black.copy(alpha = 0.08f * bridgeStrength),
            style = Stroke(width = 0.75.dp.toPx())
        )
    }
}
