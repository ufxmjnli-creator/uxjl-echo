package top.uxjl.echo.ui.theme

import android.os.Build
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import androidx.compose.ui.geometry.CornerRadius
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
    val tint: Float = 0.26f,
    val refraction: Float = 0.56f,
    val lensHeight: Float = 0.48f,
    val cardAlpha: Float = 0.84f,
    val depthEffect: Boolean = true,
    val chromatic: Boolean = true,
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

    this.drawBackdrop(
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
                Highlight.Default.copy(alpha = 0.96f)
            } else {
                Highlight.Default
            }
        },
        shadow = {
            Shadow(
                radius = shadowRadius,
                offset = DpOffset(0.dp, shadowOffsetY),
                color = Color.Black.copy(alpha = if (tuning.darkEdge) (shadowAlpha + 0.03f).coerceAtMost(0.24f) else shadowAlpha)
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
            val effectiveTint = (baseTint + 0.12f * pressProgress).coerceIn(0f, 0.84f)
            drawRect(Color.White.copy(alpha = effectiveTint))
            val topSheenH = if (tuning.darkEdge) 2.4.dp.toPx() else 2.dp.toPx()
            val topSheenAlpha = if (tuning.darkEdge) {
                (0.84f + 0.12f * pressProgress).coerceIn(0f, 0.96f)
            } else {
                (0.62f + 0.20f * pressProgress).coerceIn(0f, 0.88f)
            }
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = topSheenAlpha), Color.Transparent),
                    startY = 0f,
                    endY = topSheenH
                )
            )
            if (tuning.darkEdge) {
                val bottomSheenH = 1.8.dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.44f)),
                        startY = (size.height - bottomSheenH).coerceAtLeast(0f),
                        endY = size.height
                    )
                )
                val rimStroke = 0.75.dp.toPx()
                val crPx = cornerRadius.toPx()
                drawRoundRect(
                    color = Color(0xFF0F172A).copy(alpha = 0.13f),
                    cornerRadius = CornerRadius(crPx, crPx),
                    style = Stroke(width = rimStroke)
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
    val refractScale = 0.30f + 1.90f * tuning.refraction.coerceIn(0f, 1f)
    this.drawBackdrop(
        backdrop = backdrop,
        shape = { RoundedCornerShape(cornerRadius) },
        effects = {
            vibrancy()
            // Zero blur inside active text lens so Chinese glyphs stay 100% razor-sharp;
            // optical refraction stays confined to the narrow curved perimeter bevel.
            lens(
                refractionHeight = lensHeight.toPx() * morph * refractScale,
                refractionAmount = lensAmount.toPx() * morph * refractScale,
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
