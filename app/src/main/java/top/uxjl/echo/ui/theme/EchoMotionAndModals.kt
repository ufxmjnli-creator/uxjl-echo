package top.uxjl.echo.ui.theme



import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import top.uxjl.echo.ui.backdrop.effects.blur
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.PI
import kotlin.math.abs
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
            val startP = predictiveBackProgress
            if (startP > 0.001f) {
                scope.launch {
                    val bounce = Animatable(startP)
                    bounce.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = 0.86f, stiffness = 500f, visibilityThreshold = 0.001f)
                    ) {
                        predictiveBackProgress = value
                        if (affectDepth) depthController?.interactiveReleaseProgress = value * 0.65f
                    }
                    predictiveBackProgress = 0f
                    if (affectDepth) depthController?.interactiveReleaseProgress = 0f
                }
            } else {
                predictiveBackProgress = 0f
                if (affectDepth) depthController?.interactiveReleaseProgress = 0f
            }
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
                var rawAccumY = 0f
                detectVerticalDragGestures(
                    onDragStart = {
                        velocityTracker.resetTracking()
                        rawAccumY = dragOffsetY.value
                    },
                    onVerticalDrag = { change, dragAmount ->
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        rawAccumY += dragAmount
                        val damped = if (rawAccumY < 0f) {
                            EchoMotion.rubberBand(rawAccumY, 180f, coeff = 0.45f)
                        } else {
                            rawAccumY
                        }
                        dragOffsetY.updateBounds(lowerBound = null, upperBound = null)
                        scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                            dragOffsetY.snapTo(damped)
                        }
                    },
                    onDragEnd = {
                        val vy = velocityTracker.calculateVelocity().y
                        val currentY = dragOffsetY.value
                        val projected = currentY + EchoMotion.project(vy, 0.992f)
                        val dismissThreshold = (cardHeightPx * 0.28f).coerceAtLeast(with(density) { 88.dp.toPx() })
                        val flingThresholdPx = with(density) { 800.dp.toPx() }
                        if ((projected > dismissThreshold || vy >= flingThresholdPx) && currentY > 0f) {
                            EchoHaptics.confirm(view)
                            val flyOutTarget = (cardHeightPx + with(density) { 48.dp.toPx() }).coerceAtLeast(currentY + 240f)
                            scope.launch {
                                dragOffsetY.animateTo(
                                    targetValue = flyOutTarget,
                                    animationSpec = spring(dampingRatio = 0.95f, stiffness = 500f),
                                    initialVelocity = vy.coerceAtLeast(0f)
                                )
                                latestOnDismiss()
                            }
                        } else {
                            if (currentY < -with(density) { 14.dp.toPx() }) {
                                EchoHaptics.rubberBandBounce(view)
                            }
                            scope.launch {
                                dragOffsetY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 440f),
                                    initialVelocity = vy
                                )
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            dragOffsetY.animateTo(0f, spring(dampingRatio = 0.84f, stiffness = 440f))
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

