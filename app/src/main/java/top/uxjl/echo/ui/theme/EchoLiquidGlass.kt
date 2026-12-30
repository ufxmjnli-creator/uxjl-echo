package top.uxjl.echo.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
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
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asComposeRenderEffect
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.star
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.effect
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

/**
 * Gate 2 calibrated unified physics-based motion tokens:
 * - Spatial springs (position, size, scale, shape): allow calibrated physical overshoot
 * - Effects springs (opacity, color, blur): critically damped (ζ = 1.0, zero overshoot)
 * - WWDC18 exact deceleration projection for momentum-preserving flick & detent snap.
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

    /** Crisp micro-tactile press & immediate response (ts=110.6ms, 0.4% overshoot). */
    fun <T> spatialSnappy(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = 0.86f, stiffness = 1755f, visibilityThreshold = visibilityThreshold)

    /** Fast spatial micro-interactions: buttons, pills, leading edge, toast (ts=263.7ms, 3.7% ov). */
    fun <T> spatialFast(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = 0.72f, stiffness = 620f, visibilityThreshold = visibilityThreshold)

    /** Gate 2 calibrated trailing edge for asymmetric mercury pill stretch (ts=315.2ms, 1.64x peak). */
    fun <T> spatialTrailing(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = 0.78f, stiffness = 420f, visibilityThreshold = visibilityThreshold)

    /** Primary spatial transitions: modals, sheets, depth scale, list item placement (ts=322.7ms). */
    fun <T> spatialDefault(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = 0.80f, stiffness = 380f, visibilityThreshold = visibilityThreshold)

    /** Lively liquid droplet glide: metaball flick & morphing indicator settle (ts=348.2ms, 6.7% ov). */
    fun <T> spatialBouncy(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = 0.65f, stiffness = 340f, visibilityThreshold = visibilityThreshold)

    /** Heavy large-surface spatial choreography (ts=445.8ms, 1.5% ov). */
    fun <T> spatialSlow(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = 0.80f, stiffness = 200f, visibilityThreshold = visibilityThreshold)

    /** Apple HIG rule: exits resolve faster than entries with zero overshoot. */
    fun <T> spatialExit(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = 1.0f, stiffness = 920f, visibilityThreshold = visibilityThreshold)

    /** Fast critically-damped effects spring for opacity & color (ts=109.1ms, 0% ov). */
    fun <T> effectsFast(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = 1.0f, stiffness = 3800f, visibilityThreshold = visibilityThreshold)

    /** Smooth critically-damped effects spring for scrim & surface fades (ts=167.7ms, 0% ov). */
    fun <T> effectsDefault(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = 1.0f, stiffness = 1600f, visibilityThreshold = visibilityThreshold)

    /** Slow critically-damped effects spring for ambient theme & lock screen transitions (ts=236.2ms). */
    fun <T> effectsSlow(visibilityThreshold: T? = null): SpringSpec<T> =
        spring(dampingRatio = 1.0f, stiffness = 800f, visibilityThreshold = visibilityThreshold)

    /** Apple iOS rubber-band damping formula: b = (1 - 1 / (x * c / d + 1)) * d */
    fun rubberBand(offset: Float, dimension: Float, coeff: Float = 0.55f): Float {
        if (dimension <= 0f || offset == 0f) return 0f
        val absOffset = abs(offset)
        val damped = (1f - 1f / (absOffset * coeff / dimension + 1f)) * dimension
        return damped * sign(offset)
    }

    /**
     * WWDC18 exact UIScrollView deceleration projection:
     * projects final resting distance in px from initial velocity (px/s).
     */
    fun project(initialVelocityPxPerSec: Float, decelerationRate: Float = 0.998f): Float {
        if (!initialVelocityPxPerSec.isFinite() || abs(initialVelocityPxPerSec) < 0.01f) return 0f
        val d = decelerationRate.coerceIn(0.90f, 0.9995f)
        return (initialVelocityPxPerSec / 1000f) * d / (1f - d)
    }
}

/**
 * Shared 5-layer depth coordinator: tracks active EchoGlassModalHost count and interactive
 * predictive-back / drag-dismiss progress so Layer 1 (MainScreen) scales smoothly 1.0 -> 0.93
 * and hides from accessibility while a modal is presented in Layer 2.
 */
@Stable
class ModalDepthController {
    private var activeCount by mutableIntStateOf(0)
    var interactiveReleaseProgress by mutableFloatStateOf(0f)

    val isModalActive: Boolean
        get() = activeCount > 0

    val targetDepth: Float
        get() = if (activeCount > 0) (1f - interactiveReleaseProgress).coerceIn(0f, 1f) else 0f

    fun acquire() {
        activeCount += 1
    }

    fun release() {
        activeCount = (activeCount - 1).coerceAtLeast(0)
        if (activeCount == 0) {
            interactiveReleaseProgress = 0f
        }
    }
}

val LocalModalDepthController = compositionLocalOf<ModalDepthController?> { null }

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * In-window Liquid Glass modal overlay (Layer 2) with:
 * - Android 14+ PredictiveBackHandler (IME-guarded so keyboard back closes IME first)
 * - Layer 1 depth scaling coordination via LocalModalDepthController
 * - Interactive vertical drag-to-dismiss with VelocityTracker + WWDC18 projection + rubber-band
 * - Automatic status-bar contrast coordination when dimmed scrim is active.
 */
@Composable
fun EchoGlassModalHost(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.Center,
    fromBottom: Boolean = false,
    scrimAlpha: Float = 0.22f,
    enableDragDismiss: Boolean = fromBottom,
    affectDepth: Boolean = true,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val depthController = LocalModalDepthController.current
    val tokens = LocalUxjlTokens.current
    val latestOnDismiss by rememberUpdatedState(onDismiss)

    val isImeOpen = WindowInsets.ime.getBottom(density) > 0
    var predictiveBackProgress by remember { mutableFloatStateOf(0f) }
    val dragOffsetY = remember { Animatable(0f) }
    var cardHeightPx by remember { mutableFloatStateOf(600f) }

    DisposableEffect(visible, affectDepth) {
        if (visible && affectDepth) {
            depthController?.acquire()
            onDispose {
                depthController?.release()
            }
        } else {
            onDispose { }
        }
    }

    // Status-bar icon polarity coordination when modal scrim dims a light theme
    DisposableEffect(visible, scrimAlpha, tokens.isDark) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevLightStatus = controller?.isAppearanceLightStatusBars
        if (visible && scrimAlpha >= 0.20f && !tokens.isDark && controller != null) {
            controller.isAppearanceLightStatusBars = false
        }
        onDispose {
            if (visible && scrimAlpha >= 0.20f && !tokens.isDark && controller != null && prevLightStatus != null) {
                controller.isAppearanceLightStatusBars = prevLightStatus
            }
        }
    }

    LaunchedEffect(visible) {
        if (visible) {
            predictiveBackProgress = 0f
            dragOffsetY.snapTo(0f)
        }
    }

    PredictiveBackHandler(enabled = visible && !isImeOpen) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                val p = backEvent.progress.coerceIn(0f, 1f)
                predictiveBackProgress = p
                if (affectDepth) {
                    depthController?.interactiveReleaseProgress = p * 0.65f
                }
            }
            predictiveBackProgress = 0f
            if (affectDepth) depthController?.interactiveReleaseProgress = 0f
            EchoHaptics.confirm(view)
            latestOnDismiss()
        } catch (_: CancellationException) {
            predictiveBackProgress = 0f
            if (affectDepth) depthController?.interactiveReleaseProgress = 0f
        }
    }

    val dragProgress = if (fromBottom && cardHeightPx > 1f) {
        (dragOffsetY.value / (cardHeightPx * 0.65f)).coerceIn(0f, 1f)
    } else 0f
    val combinedRelease = maxOf(predictiveBackProgress, dragProgress).coerceIn(0f, 1f)

    LaunchedEffect(dragProgress, visible, affectDepth) {
        if (visible && affectDepth && predictiveBackProgress <= 0.001f) {
            depthController?.interactiveReleaseProgress = dragProgress * 0.75f
        }
    }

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

        val dragModifier = if (fromBottom && enableDragDismiss) {
            Modifier.pointerInput(Unit) {
                val velocityTracker = VelocityTracker()
                detectVerticalDragGestures(
                    onDragStart = {
                        velocityTracker.resetTracking()
                    },
                    onVerticalDrag = { change, dragAmount ->
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        val nextRaw = dragOffsetY.value + dragAmount
                        val damped = if (nextRaw < 0f) {
                            EchoMotion.rubberBand(nextRaw, 180f, coeff = 0.45f)
                        } else {
                            nextRaw
                        }
                        scope.launch { dragOffsetY.snapTo(damped) }
                    },
                    onDragEnd = {
                        val vy = velocityTracker.calculateVelocity().y
                        val projected = dragOffsetY.value + EchoMotion.project(vy, 0.992f)
                        val dismissThreshold = (cardHeightPx * 0.28f).coerceAtLeast(with(density) { 88.dp.toPx() })
                        if (projected > dismissThreshold && dragOffsetY.value > 0f) {
                            EchoHaptics.confirm(view)
                            latestOnDismiss()
                        } else {
                            if (dragOffsetY.value < -with(density) { 14.dp.toPx() }) {
                                EchoHaptics.rubberBandBounce(view)
                            }
                            scope.launch {
                                dragOffsetY.animateTo(0f, EchoMotion.spatialDefault())
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            dragOffsetY.animateTo(0f, EchoMotion.spatialDefault())
                        }
                    }
                )
            }
        } else {
            Modifier
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = (scrimAlpha * (1f - combinedRelease * 0.50f)).coerceIn(0f, 0.72f)))
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = latestOnDismiss
                ),
            contentAlignment = alignment
        ) {
            val backTranslatePx = with(density) { 52.dp.toPx() }
            Box(
                modifier = Modifier
                    .animateEnterExit(
                        enter = cardEnter,
                        exit = cardExit
                    )
                    .onSizeChanged { cardHeightPx = it.height.toFloat().coerceAtLeast(240f) }
                    .then(dragModifier)
                    .graphicsLayer {
                        val s = (1f - 0.08f * predictiveBackProgress).coerceIn(0.88f, 1f)
                        scaleX = s
                        scaleY = s
                        translationY = dragOffsetY.value + if (fromBottom) backTranslatePx * predictiveBackProgress else 0f
                    }
            ) {
                content()
            }
        }
    }
}

private const val PROGRESSIVE_TOP_BLUR_AGSL = """
uniform shader content;
uniform float2 resolution;
uniform float bandHeight;
uniform float maxRadius;

half4 main(float2 coord) {
    if (coord.y >= bandHeight || maxRadius <= 0.25) {
        return content.eval(coord);
    }
    float2 safeMax = max(resolution - float2(0.5, 0.5), float2(1.0, 1.0));
    float2 safeMin = float2(0.5, 0.5);
    float t = clamp((bandHeight - coord.y) / max(bandHeight, 1.0), 0.0, 1.0);
    float r = t * t * maxRadius;
    if (r <= 0.35) {
        return content.eval(coord);
    }
    float r2 = r * 0.55;
    float4 acc = float4(content.eval(clamp(coord, safeMin, safeMax))) * 2.0;
    acc += float4(content.eval(clamp(coord + float2( r,  0.0), safeMin, safeMax)));
    acc += float4(content.eval(clamp(coord + float2(-r,  0.0), safeMin, safeMax)));
    acc += float4(content.eval(clamp(coord + float2( 0.0,  r), safeMin, safeMax)));
    acc += float4(content.eval(clamp(coord + float2( 0.0, -r), safeMin, safeMax)));
    acc += float4(content.eval(clamp(coord + float2( r * 0.707,  r * 0.707), safeMin, safeMax)));
    acc += float4(content.eval(clamp(coord + float2(-r * 0.707,  r * 0.707), safeMin, safeMax)));
    acc += float4(content.eval(clamp(coord + float2( r * 0.707, -r * 0.707), safeMin, safeMax)));
    acc += float4(content.eval(clamp(coord + float2(-r * 0.707, -r * 0.707), safeMin, safeMax)));
    acc += float4(content.eval(clamp(coord + float2( r2,  r2 * 0.5), safeMin, safeMax)));
    acc += float4(content.eval(clamp(coord + float2(-r2,  r2 * 0.5), safeMin, safeMax)));
    acc += float4(content.eval(clamp(coord + float2( r2, -r2 * 0.5), safeMin, safeMax)));
    acc += float4(content.eval(clamp(coord + float2(-r2, -r2 * 0.5), safeMin, safeMax)));
    return half4(acc / 14.0);
}
"""

/**
 * Progressive variable blur scrollEdgeEffect along the top edge of scrollable lists (API 33+).
 * Clamps all sampled UVs to [0.5, resolution - 0.5] to prevent Skia kDecal black edge artifacts.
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
    var layerSize by remember { mutableStateOf(Size.Zero) }
    val composeRenderEffect = remember(bandPx, maxRadiusPx, layerSize) {
        if (layerSize.width <= 1f || layerSize.height <= 1f) return@remember null
        try {
            val shader = RuntimeShader(PROGRESSIVE_TOP_BLUR_AGSL).apply {
                setFloatUniform("resolution", layerSize.width, layerSize.height)
                setFloatUniform("bandHeight", bandPx)
                setFloatUniform("maxRadius", maxRadiusPx)
            }
            RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
        } catch (_: Throwable) {
            null
        }
    }
    this
        .onSizeChanged { layerSize = Size(it.width.toFloat(), it.height.toFloat()) }
        .then(
            if (composeRenderEffect == null) {
                Modifier
            } else {
                Modifier.graphicsLayer {
                    renderEffect = composeRenderEffect
                }
            }
        )
}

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
                        0.00f to baseColor.copy(alpha = 0.88f),
                        0.42f to baseColor.copy(alpha = 0.52f),
                        0.76f to baseColor.copy(alpha = 0.16f),
                        1.00f to Color.Transparent
                    )
                )
            }
    )
}

/**
 * Gate 2 verified AGSL adaptive luminance & optical micro-contrast shader.
 * Replaces hard luminance thresholds with continuous smoothstep ramps:
 * - Dark lift: smoothstep(0.58, 0.22, Y) * 0.10 (zero contour seam)
 * - Bright edge control: 0.06 + 0.08 * smoothstep(0.58, 0.86, Y)
 */
private const val ECHO_MERCURY_OPTICS_AGSL = """
uniform shader content;
uniform float adaptiveStrength;

half4 main(float2 coord) {
    half4 baseHalf = content.eval(coord);
    float a = float(baseHalf.a);
    if (a <= 0.001) {
        return baseHalf;
    }
    float3 baseRgb = float3(baseHalf.rgb) / a;

    // Coordinate-invariant 8-tap local luminance probe
    float r = 18.0;
    float d = r * 0.7071;
    half4 s1 = content.eval(coord + float2( r,  0.0));
    half4 s2 = content.eval(coord + float2(-r,  0.0));
    half4 s3 = content.eval(coord + float2( 0.0,  r));
    half4 s4 = content.eval(coord + float2( 0.0, -r));
    half4 s5 = content.eval(coord + float2( d,  d));
    half4 s6 = content.eval(coord + float2(-d,  d));
    half4 s7 = content.eval(coord + float2( d, -d));
    half4 s8 = content.eval(coord + float2(-d, -d));

    float3 sumRgb = baseRgb * 2.0
        + float3(s1.rgb) / max(float(s1.a), 0.001)
        + float3(s2.rgb) / max(float(s2.a), 0.001)
        + float3(s3.rgb) / max(float(s3.a), 0.001)
        + float3(s4.rgb) / max(float(s4.a), 0.001)
        + float3(s5.rgb) / max(float(s5.a), 0.001)
        + float3(s6.rgb) / max(float(s6.a), 0.001)
        + float3(s7.rgb) / max(float(s7.a), 0.001)
        + float3(s8.rgb) / max(float(s8.a), 0.001);
    float3 avgRgb = clamp(sumRgb / 10.0, 0.0, 1.0);
    float Y = dot(avgRgb, float3(0.2126, 0.7152, 0.0722));

    // Gate 2 continuous smoothstep ramps (zero hard contour band)
    float darkLift = smoothstep(0.58, 0.22, Y) * 0.10 * adaptiveStrength;
    float brightTame = smoothstep(0.58, 0.86, Y) * 0.08 * adaptiveStrength;

    float3 lifted = clamp(baseRgb + float3(darkLift, darkLift * 1.03, darkLift * 1.08), 0.0, 1.0);
    float3 balanced = clamp(lifted * (1.0 - brightTame * 0.65), 0.0, 1.0);

    return half4(balanced * a, a);
}
"""

data class SpatialGlassTuning(
    val frost: Float = 0.44f,
    val tint: Float = 0.40f,
    val refraction: Float = 0.22f,
    val lensHeight: Float = 0.18f,
    val cardAlpha: Float = 0.88f,
    val depthEffect: Boolean = true,
    val chromatic: Boolean = false,
    val vibrancy: Boolean = true,
    val darkEdge: Boolean = true,
    val experimentalAdaptive: Boolean = true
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
): Modifier = composed {
    val tokens = LocalUxjlTokens.current
    val tuning = LocalSpatialGlassTuning.current
    val backdrop = backdropOverride ?: LocalLiquidGlassBackdrop.current
    if (!enabled || !tokens.isLiquidGlass || backdrop == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return@composed this
    }

    val blurDp = maxOf((tuning.frost.coerceIn(0f, 1f) * 24f).dp, minBlurRadius)
    val baseTint = maxOf(tuning.tint.coerceIn(0f, 1f) * 0.75f, minTintAlpha)
    val rawRefractDp = (tuning.refraction.coerceIn(0f, 1f) * 72f).dp
    val rawHeightDp = (4f + tuning.lensHeight.coerceIn(0f, 1f) * 32f).dp
    val refractAmountDp = if (maxLensAmount != Dp.Unspecified) minOf(rawRefractDp, maxLensAmount) else rawRefractDp
    val refractHeightDp = if (maxLensAmount != Dp.Unspecified) minOf(rawHeightDp, 10.dp) else rawHeightDp
    val useChromatic = tuning.chromatic && allowChromatic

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

    val adaptiveRenderEffect = remember(tuning.experimentalAdaptive) {
        if (tuning.experimentalAdaptive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                val adaptiveShader = RuntimeShader(ECHO_MERCURY_OPTICS_AGSL).apply {
                    setFloatUniform("adaptiveStrength", 0.90f)
                }
                RenderEffect.createRuntimeShaderEffect(adaptiveShader, "content")
            } catch (_: Throwable) {
                null
            }
        } else null
    }

    val g2Shape = remember(cornerRadius) { echoG2Shape(cornerRadius) }

    this.then(touchTrackerModifier).drawBackdrop(
        backdrop = backdrop,
        shape = { g2Shape },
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
                    chromaticAberration = useChromatic
                )
            }
            if (adaptiveRenderEffect != null) {
                effect(adaptiveRenderEffect)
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
                val s = 1f + 0.042f * pressProgress
                scaleX = s
                scaleY = s
            }
        } else null,
        onDrawSurface = {
            val effectiveTint = (baseTint + 0.08f * pressProgress).coerceIn(0f, 0.94f)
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
                val bottomRimH = 1.4.dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.36f)),
                        startY = (size.height - bottomRimH).coerceAtLeast(0f),
                        endY = size.height
                    )
                )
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
 * Interactive Liquid Glass refracting lens overlay for gliding navigation pills & active thumbs.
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
    val g2Shape = remember(cornerRadius) { echoG2Shape(cornerRadius) }
    this.drawBackdrop(
        backdrop = backdrop,
        shape = { g2Shape },
        effects = {
            vibrancy()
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
                            EchoHaptics.toggle(view, next)
                            latestOnCheckedChange(next)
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
                            EchoHaptics.toggle(view, next)
                            latestOnCheckedChange(next)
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

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val travelPx = with(density) { 20.dp.toPx() }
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

    val fraction = thumbFraction.value.coerceIn(0f, 1f)
    val isInFlight = abs(fraction - (if (checked) 1f else 0f)) > 0.04f
    val glassMorph by animateFloatAsState(
        targetValue = if (isTouching || isInFlight) 1f else 0f,
        animationSpec = EchoMotion.spatialSnappy(),
        label = "echo_liquid_switch_morph"
    )

    val trackBackdrop = rememberLayerBackdrop()
    val offTrackColor = Color(0x280F172A)
    val onTrackColor = tokens.textPrimary

    Box(
        modifier = modifier
            .size(width = 56.dp, height = 30.dp)
            .semantics(mergeDescendants = true) {
                stateDescription = if (checked) "已开启" else "已关闭"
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
                                val nextFrac = (startFrac + totalDx / travelPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                scope.launch { thumbFraction.snapTo(nextFrac) }
                            }
                        }
                    }

                    isTouching = false
                    val targetChecked = if (!dragged) {
                        !latestChecked
                    } else {
                        val vx = velocityTracker.calculateVelocity().x
                        val projectedFrac = thumbFraction.value + EchoMotion.project(vx, 0.99f) / travelPx.coerceAtLeast(1f)
                        projectedFrac >= 0.5f
                    }
                    EchoHaptics.toggle(view, targetChecked)
                    if (targetChecked != latestChecked) {
                        latestOnCheckedChange(targetChecked)
                    }
                    scope.launch {
                        thumbFraction.animateTo(
                            targetValue = if (targetChecked) 1f else 0f,
                            animationSpec = EchoMotion.spatialBouncy()
                        )
                    }
                }
            },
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
                        val clampedMorph = glassMorph.coerceIn(0f, 1f)
                        blur((2.dp.toPx() * (1f - clampedMorph)).coerceAtLeast(0.1f))
                        if (clampedMorph > 0.02f) {
                            lens(
                                refractionHeight = 6.dp.toPx() * clampedMorph,
                                refractionAmount = 14.dp.toPx() * clampedMorph,
                                chromaticAberration = true
                            )
                        }
                    },
                    highlight = { Highlight.Default.copy(alpha = (0.35f + 0.65f * glassMorph.coerceIn(0f, 1f)).coerceIn(0f, 1f)) },
                    shadow = {
                        Shadow(
                            radius = 5.dp,
                            offset = DpOffset(0.dp, 2.dp),
                            color = Color.Black.copy(alpha = 0.14f)
                        )
                    },
                    innerShadow = {
                        val m = glassMorph.coerceIn(0f, 1f)
                        InnerShadow(
                            radius = 4.dp * m,
                            alpha = (0.55f * m).coerceIn(0f, 1f)
                        )
                    },
                    layerBlock = {
                        val m = glassMorph.coerceIn(0f, 1.2f)
                        scaleX = 1f + 0.28f * m
                        scaleY = 1f + 0.18f * m
                    },
                    onDrawSurface = {
                        val m = glassMorph.coerceIn(0f, 1f)
                        drawRect(Color.White.copy(alpha = (1f - 0.84f * m).coerceIn(0f, 1f)))
                    }
                )
                .size(width = 30.dp, height = 24.dp)
        )
    }
}

/**
 * Tactile spring press micro-feedback across all 3 eras using Gate 2 spatialSnappy (110.6ms):
 * - Echo 2019: restrained 0.985x paper tap
 * - Echo 2022: crisp 0.98x obsidian click
 * - Echo 2024: elastic 0.965x liquid mercury gel-press
 */
fun Modifier.echoGelPress(
    interactionSource: InteractionSource,
    enabled: Boolean = true
): Modifier = composed {
    val tokens = LocalUxjlTokens.current
    if (!enabled) return@composed this
    val pressed by interactionSource.collectIsPressedAsState()
    val pressedScale = when {
        tokens.isLiquidGlass -> 0.965f
        tokens.isDark -> 0.980f
        else -> 0.985f
    }
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = EchoMotion.spatialSnappy(),
        label = "echo_gel_press"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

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

                    updateAt(down.position.x)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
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
                        .background(tokens.textPrimary)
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
                            ambientColor = Color.Black.copy(alpha = 0.14f),
                            spotColor = Color.Black.copy(alpha = 0.22f)
                        )
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(0.85.dp, Color.Black.copy(alpha = 0.14f), CircleShape)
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

/**
 * Gate 1 & Gate 2 verified AGSL Mercury Metaball optical shader (Pass 2 in 120Hz 2-pass chain):
 * - True G2 Superellipse SDF (n=4, zero pow())
 * - Regularized 3D dome normal (slope <= 3.0 -> tilt <= 71.57 deg, zero rim fireflies)
 * - Safe Snell refraction (eta = 1/IOR, zero TIR crash)
 * - Grazing-angle 5-band Cauchy dispersion (R/Y/G/C/B) when chromatic enabled
 * - Continuous smoothstep luminance adaptation + UV clamping [0.5, safeSize - 0.5]
 */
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
uniform float tintAlpha;
uniform float darkEdge;
uniform float chromatic;

float sdG2Box(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r, r);
    float2 qPos = max(q, 0.0);
    float2 q2 = qPos * qPos;
    float q4 = dot(q2, q2);
    float outside = (q4 > 0.0) ? sqrt(sqrt(q4)) : 0.0;
    return outside + min(max(q.x, q.y), 0.0) - r;
}

float smin(float a, float b, float k) {
    float h = clamp(0.5 + 0.5 * (b - a) / max(k, 0.001), 0.0, 1.0);
    return mix(b, a, h) - k * h * (1.0 - h);
}

float sceneSdf(float2 p) {
    float dA = sdG2Box(p - centerA, halfA, radiusA);
    float dB = sdG2Box(p - centerB, halfB, radiusB);
    return smin(dA, dB, blendK);
}

float3 safeRefract(float3 I, float3 N, float eta) {
    float cosi = dot(-I, N);
    float k = 1.0 - eta * eta * (1.0 - cosi * cosi);
    return (k <= 0.0) ? reflect(I, N) : (eta * I + (eta * cosi - sqrt(k)) * N);
}

float3 sampleClamped(float2 uv, float2 safeMax) {
    return float3(content.eval(clamp(uv, float2(0.5, 0.5), safeMax)).rgb);
}

half4 main(float2 coord) {
    float2 safeMax = max(size - float2(0.5, 0.5), float2(1.0, 1.0));
    float d = sceneSdf(coord);
    half4 bg = content.eval(clamp(coord, float2(0.5, 0.5), safeMax));
    if (d > 10.0) {
        return bg;
    }
    if (d > 0.0) {
        float shadow = exp(-d * 0.28) * 0.09;
        return half4(clamp(float3(bg.rgb) * (1.0 - shadow), 0.0, 1.0), float(bg.a));
    }
    float eps = 1.5;
    float2 grad = float2(
        sceneSdf(coord + float2(eps, 0.0)) - sceneSdf(coord - float2(eps, 0.0)),
        sceneSdf(coord + float2(0.0, eps)) - sceneSdf(coord - float2(0.0, eps))
    );
    float gLen = max(length(grad), 1e-4);
    float2 n2 = grad / gLen;

    float depth = -d;
    float u = 1.0 - clamp(depth / max(bevelPx * 1.35, 1.0), 0.0, 1.0);
    // Gate 1 regularized 3D dome normal (caps tilt <= 71.57 deg)
    float h = sqrt(max(1.0 - u * u, 1e-4));
    float slope = min(u / h, 3.0);
    float3 N = normalize(float3(n2 * slope, 1.0));
    float3 I = float3(0.0, 0.0, -1.0);

    float ior = 1.54;
    float3 refrDir = safeRefract(I, N, 1.0 / ior);
    float2 baseOffset = refrDir.xy * (refractPx * 1.55);
    float2 sampleBase = coord + baseOffset;

    float3 refracted;
    if (chromatic > 0.5 && u > 0.05) {
        // 5-band Cauchy grazing dispersion (R, Y, G, C, B)
        float disp = u * u * 3.0;
        float3 cR = sampleClamped(sampleBase - n2 * (disp * 1.00), safeMax);
        float3 cY = sampleClamped(sampleBase - n2 * (disp * 0.45), safeMax);
        float3 cG = sampleClamped(sampleBase, safeMax);
        float3 cC = sampleClamped(sampleBase + n2 * (disp * 0.45), safeMax);
        float3 cB = sampleClamped(sampleBase + n2 * (disp * 1.00), safeMax);
        refracted = float3(
            cR.r * 0.65 + cY.r * 0.35,
            cY.g * 0.25 + cG.g * 0.50 + cC.g * 0.25,
            cC.b * 0.35 + cB.b * 0.65
        );
    } else {
        refracted = sampleClamped(sampleBase, safeMax);
    }

    // Schlick Fresnel + Gate 2 smoothstep luminance adaptation
    float cosTheta = clamp(N.z, 0.0, 1.0);
    float f0 = 0.09;
    float fresnel = f0 + (1.0 - f0) * pow(1.0 - cosTheta, 5.0);

    float Y = dot(refracted, float3(0.2126, 0.7152, 0.0722));
    float darkLift = smoothstep(0.58, 0.22, Y) * 0.10;
    float brightDarkRim = (0.06 + 0.08 * smoothstep(0.58, 0.86, Y)) * (0.45 + 0.55 * darkEdge);

    float3 tinted = mix(refracted + float3(darkLift), float3(1.0, 1.0, 1.0), clamp(tintAlpha, 0.0, 0.78));
    float topLight = clamp(-n2.y, 0.0, 1.0) * (u * u) * 0.74;
    float exitRim = clamp(n2.y, 0.0, 1.0) * (u * u * u) * 0.34;
    float rimMask = 1.0 - smoothstep(0.0, 2.4, depth);

    float3 col = clamp(tinted * (1.0 - rimMask * brightDarkRim) + float3(topLight + exitRim + fresnel * 0.34), 0.0, 1.0);
    float aa = clamp(-d * 0.9, 0.0, 1.0);
    return half4(mix(float3(bg.rgb), col, aa), float(bg.a));
}
"""

/**
 * Echo 2024 exclusive interactive Mercury Metaball optical ruler preview:
 * - 120Hz 2-pass decoupled RenderEffect chain (hardware separable blur -> AGSL metaball optics)
 * - Animatable + VelocityTracker flick physics + mercuryFuse / mercurySplit composition haptics.
 */
@Composable
fun MercuryMetaballPreview(
    tuning: SpatialGlassTuning,
    modifier: Modifier = Modifier
) {
    val tokens = LocalUxjlTokens.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var boxSize by remember { mutableStateOf(Size.Zero) }
    var isDraggingBead by remember { mutableStateOf(false) }
    var wasFused by remember { mutableStateOf(false) }

    val beadX = remember { Animatable(0f) }
    val beadY = remember { Animatable(0f) }

    LaunchedEffect(boxSize) {
        if (boxSize.width > 1f && !isDraggingBead) {
            beadX.snapTo(boxSize.width * 0.84f)
            beadY.snapTo(boxSize.height * 0.5f)
        }
    }

    val refractPx = with(density) { (tuning.refraction.coerceIn(0f, 1f) * 72f).dp.toPx() }
    val bevelPx = with(density) { (4f + tuning.lensHeight.coerceIn(0f, 1f) * 32f).dp.toPx() }
    val frostPx = with(density) { (tuning.frost.coerceIn(0f, 1f) * 14f).dp.toPx() }
    val blendKPx = with(density) { 26.dp.toPx() }
    val beadRadiusPx = with(density) { (if (isDraggingBead) 22.dp else 19.dp).toPx() }

    val cachedMetaballShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try { RuntimeShader(MERCURY_METABALL_AGSL) } catch (_: Throwable) { null }
        } else null
    }

    val metaballEffect = if (cachedMetaballShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && boxSize.width > 10f && boxSize.height > 10f) {
        val cAx = boxSize.width * 0.42f
        val cAy = boxSize.height * 0.5f
        val halfAW = (boxSize.width * 0.30f).coerceAtLeast(48f)
        val halfAH = with(density) { 23.dp.toPx() }
        val cBx = if (beadX.value > 1f) beadX.value else boxSize.width * 0.84f
        val cBy = if (beadY.value > 1f) beadY.value else boxSize.height * 0.5f
        val gapX = abs(cBx - cAx) - halfAW - beadRadiusPx
        val fusedNow = gapX < blendKPx * 0.45f && abs(cBy - cAy) < halfAH + beadRadiusPx
        if (fusedNow != wasFused && isDraggingBead) {
            wasFused = fusedNow
            if (fusedNow) {
                EchoHaptics.mercuryFuse(view)
            } else {
                EchoHaptics.mercurySplit(view)
            }
        }
        try {
            val shader = cachedMetaballShader.apply {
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
                setFloatUniform("tintAlpha", tuning.tint.coerceIn(0f, 1f) * 0.72f)
                setFloatUniform("darkEdge", if (tuning.darkEdge) 1.0f else 0.0f)
                setFloatUniform("chromatic", if (tuning.chromatic) 1.0f else 0.0f)
            }
            val opticsEffect = RenderEffect.createRuntimeShaderEffect(shader, "content")
            val finalEffect = if (frostPx > 0.6f) {
                val blurEffect = RenderEffect.createBlurEffect(frostPx, frostPx, Shader.TileMode.CLAMP)
                RenderEffect.createChainEffect(opticsEffect, blurEffect)
            } else {
                opticsEffect
            }
            finalEffect.asComposeRenderEffect()
        } catch (_: Throwable) {
            null
        }
    } else null

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(104.dp)
            .clip(echoG2Shape(14.dp))
            .onSizeChanged { boxSize = Size(it.width.toFloat(), it.height.toFloat()) }
            .pointerInput(Unit) {
                val velocityTracker = VelocityTracker()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    velocityTracker.resetTracking()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)
                    isDraggingBead = true
                    val minX = beadRadiusPx
                    val maxX = (boxSize.width - beadRadiusPx).coerceAtLeast(minX)
                    val minY = beadRadiusPx
                    val maxY = (boxSize.height - beadRadiusPx).coerceAtLeast(minY)
                    scope.launch {
                        beadX.snapTo(down.position.x.coerceIn(minX, maxX))
                        beadY.snapTo(down.position.y.coerceIn(minY, maxY))
                    }
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        if (change.positionChange() != Offset.Zero) {
                            change.consume()
                            val nx = change.position.x.coerceIn(minX, maxX)
                            val ny = change.position.y.coerceIn(minY, maxY)
                            scope.launch {
                                beadX.snapTo(nx)
                                beadY.snapTo(ny)
                            }
                        }
                    }
                    val vel = velocityTracker.calculateVelocity()
                    isDraggingBead = false
                    wasFused = false
                    val restX = boxSize.width * 0.84f
                    val restY = boxSize.height * 0.5f
                    scope.launch {
                        beadX.animateTo(
                            targetValue = restX,
                            animationSpec = EchoMotion.spatialBouncy(),
                            initialVelocity = vel.x.coerceIn(-2400f, 2400f)
                        )
                    }
                    scope.launch {
                        beadY.animateTo(
                            targetValue = restY,
                            animationSpec = EchoMotion.spatialBouncy(),
                            initialVelocity = vel.y.coerceIn(-2400f, 2400f)
                        )
                    }
                }
            }
    ) {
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

/**
 * Material 3 Expressive connected press-expand button group (ExpandedRatio = 0.15f):
 * Pressed button widens smoothly by +15% via spatialSnappy while neighbors compress symmetrically.
 */
@Composable
fun EchoPressExpandButtonGroup(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    expandedRatio: Float = 0.15f
) {
    val tokens = LocalUxjlTokens.current
    val view = LocalView.current
    val interactionSources = remember(labels.size) { List(labels.size) { MutableInteractionSource() } }
    val pressedStates = interactionSources.map { it.collectIsPressedAsState().value }
    val activePressIdx = pressedStates.indexOfFirst { it }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        labels.forEachIndexed { idx, label ->
            val targetWeight = when {
                activePressIdx == -1 -> 1f
                activePressIdx == idx -> 1f + expandedRatio
                else -> (1f - expandedRatio / (labels.size - 1).coerceAtLeast(1)).coerceAtLeast(0.75f)
            }
            val weight by animateFloatAsState(
                targetValue = targetWeight,
                animationSpec = EchoMotion.spatialSnappy(),
                label = "echo_btn_group_weight_$idx"
            )
            val selected = idx == selectedIndex
            val itemShape = echoG2Shape(tokens.pillCorner)
            Box(
                modifier = Modifier
                    .weight(weight)
                    .height(34.dp)
                    .clip(itemShape)
                    .background(
                        if (selected) tokens.textPrimary
                        else tokens.bgSurfaceMuted.copy(alpha = if (tokens.isLiquidGlass) 0.72f else 1f)
                    )
                    .border(
                        width = if (selected) 0.dp else 0.75.dp,
                        color = if (selected) Color.Transparent else tokens.borderHairline,
                        shape = itemShape
                    )
                    .clickable(
                        interactionSource = interactionSources[idx],
                        indication = null
                    ) {
                        EchoHaptics.tick(view)
                        onSelect(idx)
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (selected) tokens.bgSurface else tokens.textPrimary,
                    fontSize = 12.sp,
                    fontFamily = EchoUiZhFontFamily,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Material 3 Expressive polygon-morphing loading indicator powered by androidx.graphics:graphics-shapes:1.1.0.
 * Smoothly morphs between rounded squircle -> 6-lobe clover star -> soft circle using spatialBouncy.
 */
@Composable
fun EchoMorphLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    color: Color = LocalUxjlTokens.current.accent
) {
    val shapes = remember {
        listOf(
            RoundedPolygon(numVertices = 4, rounding = CornerRounding(0.32f)),
            RoundedPolygon.star(numVerticesPerRadius = 6, innerRadius = 0.74f, rounding = CornerRounding(0.24f)),
            RoundedPolygon.circle(numVertices = 8)
        )
    }
    var step by remember { mutableIntStateOf(0) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        while (true) {
            progress.snapTo(0f)
            progress.animateTo(1f, animationSpec = EchoMotion.spatialBouncy())
            step = (step + 1) % shapes.size
            delay(180L)
        }
    }

    val morph = remember(step) {
        Morph(shapes[step], shapes[(step + 1) % shapes.size])
    }

    Canvas(modifier = modifier.size(size)) {
        val radius = this.size.minDimension * 0.44f
        val cx = this.size.width * 0.5f
        val cy = this.size.height * 0.5f
        val path = Path()
        var first = true
        morph.forEachCubic(progress.value.coerceIn(0f, 1f)) { cubic ->
            if (first) {
                path.moveTo(cx + cubic.anchor0X * radius, cy + cubic.anchor0Y * radius)
                first = false
            }
            path.cubicTo(
                cx + cubic.control0X * radius, cy + cubic.control0Y * radius,
                cx + cubic.control1X * radius, cy + cubic.control1Y * radius,
                cx + cubic.anchor1X * radius, cy + cubic.anchor1Y * radius
            )
        }
        path.close()
        drawPath(path = path, color = color)
    }
}
