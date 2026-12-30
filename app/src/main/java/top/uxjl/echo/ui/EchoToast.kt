package top.uxjl.echo.ui

import androidx.compose.material3.MaterialTheme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.uxjl.echo.ui.theme.EchoHaptics
import top.uxjl.echo.ui.theme.EchoMotion
import top.uxjl.echo.ui.theme.EchoUiZhFontFamily
import top.uxjl.echo.ui.theme.DarkUxjlTokens
import top.uxjl.echo.ui.theme.LocalUxjlTokens
import top.uxjl.echo.ui.theme.MercurySplitBridge
import top.uxjl.echo.ui.theme.echoG2Shape
import top.uxjl.echo.ui.theme.echoLiquidGlass

enum class EchoToastKind { INFO, SUCCESS, WARNING }

data class EchoToastMessage(
    val id: Long,
    val text: String,
    val kind: EchoToastKind,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

@Stable
class EchoToastState {
    private var seq = 0L
    var current by mutableStateOf<EchoToastMessage?>(null)
        private set

    fun show(
        text: String,
        kind: EchoToastKind = EchoToastKind.INFO,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null
    ) {
        seq += 1L
        current = EchoToastMessage(
            id = seq,
            text = text,
            kind = kind,
            actionLabel = actionLabel,
            onAction = onAction
        )
    }

    fun dismiss() {
        current = null
    }
}

val LocalEchoToast = staticCompositionLocalOf { EchoToastState() }

@Composable
fun EchoToastHost(
    state: EchoToastState,
    modifier: Modifier = Modifier
) {
    val tokens = LocalUxjlTokens.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val active = state.current
    var lastMessage by rememberLastMessage(active)

    val swipeOffsetY = remember { Animatable(0f) }
    val dotScale = remember { Animatable(1f) }

    LaunchedEffect(active?.id) {
        if (active != null) {
            swipeOffsetY.snapTo(0f)
            when (active.kind) {
                EchoToastKind.SUCCESS -> EchoHaptics.confirm(view)
                EchoToastKind.WARNING -> EchoHaptics.reject(view)
                EchoToastKind.INFO -> EchoHaptics.tick(view)
            }
            launch {
                dotScale.snapTo(0.35f)
                dotScale.animateTo(1f, EchoMotion.spatialBouncy())
            }
            val timeoutMs = if (active.actionLabel != null) 4200L else 2000L
            delay(timeoutMs)
            if (state.current?.id == active.id) {
                state.dismiss()
            }
        }
    }

    val dismissThresholdPx = with(density) { 44.dp.toPx() }

    if (tokens.isLiquidGlass) {
        // Echo 2024 exclusive: Toast emerges from top mercury bar with concave surface-tension bridge
        // and supports swipe-up-to-dismiss with VelocityTracker + rubber-band downward resistance.
        val mergeProgress by animateFloatAsState(
            targetValue = if (active != null) 1f else 0f,
            animationSpec = if (active != null) {
                EchoMotion.spatialBouncy()
            } else {
                EchoMotion.spatialExit()
            },
            label = "mercury_toast_merge"
        )
        if (mergeProgress > 0.01f) {
            val msg = active ?: lastMessage ?: return
            val dotColor = when (msg.kind) {
                EchoToastKind.SUCCESS -> tokens.green
                EchoToastKind.WARNING -> tokens.amber
                EchoToastKind.INFO -> tokens.accent
            }
            Column(
                modifier = modifier
                    .statusBarsPadding()
                    .padding(top = 66.dp, start = 20.dp, end = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.height(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    MercurySplitBridge(splitProgress = mergeProgress)
                }
                Surface(
                    color = Color.White.copy(alpha = 0.26f),
                    shape = echoG2Shape(24.dp),
                    border = null,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .widthIn(max = 320.dp)
                        .pointerInput(msg.id) {
                            val velocityTracker = VelocityTracker()
                            detectVerticalDragGestures(
                                onDragStart = { velocityTracker.resetTracking() },
                                onVerticalDrag = { change, dragAmount ->
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    val nextRaw = swipeOffsetY.value + dragAmount
                                    val damped = if (nextRaw > 0f) {
                                        EchoMotion.rubberBand(nextRaw, 72f, coeff = 0.45f)
                                    } else {
                                        nextRaw
                                    }
                                    scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                                        swipeOffsetY.snapTo(damped)
                                    }
                                },
                                onDragEnd = {
                                    val vy = velocityTracker.calculateVelocity().y
                                    val projected = swipeOffsetY.value + EchoMotion.project(vy, 0.99f)
                                    val flingThresholdPx = with(density) { 650.dp.toPx() }
                                    if ((projected < -dismissThresholdPx || vy <= -flingThresholdPx) && swipeOffsetY.value < 0f) {
                                        EchoHaptics.mercurySplit(view)
                                        val flyTarget = -with(density) { 120.dp.toPx() }
                                        scope.launch {
                                            swipeOffsetY.animateTo(
                                                targetValue = flyTarget,
                                                animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.95f, stiffness = 600f),
                                                initialVelocity = vy.coerceAtMost(0f)
                                            )
                                            state.dismiss()
                                        }
                                    } else {
                                        if (swipeOffsetY.value > with(density) { 10.dp.toPx() }) {
                                            EchoHaptics.rubberBandBounce(view)
                                        }
                                        scope.launch {
                                            swipeOffsetY.animateTo(
                                                targetValue = 0f,
                                                animationSpec = EchoMotion.spatialFast(),
                                                initialVelocity = vy
                                            )
                                        }
                                    }
                                },
                                onDragCancel = {
                                    scope.launch { swipeOffsetY.animateTo(0f, EchoMotion.spatialFast()) }
                                }
                            )
                        }
                        .graphicsLayer {
                            val clamped = mergeProgress.coerceIn(0f, 1.15f)
                            transformOrigin = TransformOrigin(0.5f, 0f)
                            translationY = -24.dp.toPx() * (1f - mergeProgress) + swipeOffsetY.value
                            scaleX = (0.64f + 0.36f * clamped).coerceAtLeast(0.5f)
                            scaleY = (0.72f + 0.28f * clamped).coerceAtLeast(0.5f)
                            alpha = (mergeProgress * 1.4f).coerceIn(0f, 1f)
                        }
                        .echoLiquidGlass(
                            cornerRadius = 24.dp,
                            enabled = true,
                            tintAlpha = 0.50f,
                            blurRadius = 16.dp,
                            lensHeight = 10.dp,
                            lensAmount = 20.dp,
                            shadowRadius = 16.dp,
                            shadowAlpha = 0.10f
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .graphicsLayer {
                                    scaleX = dotScale.value
                                    scaleY = dotScale.value
                                }
                                .background(dotColor, CircleShape)
                        )
                        Text(
                            text = msg.text,
                            color = tokens.textPrimary,
                            style = MaterialTheme.typography.bodySmall,
                            lineHeight = 18.sp,
                            fontFamily = EchoUiZhFontFamily,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        val actionLabel = msg.actionLabel
                        val onAction = msg.onAction
                        if (actionLabel != null && onAction != null) {
                            Text(
                                text = actionLabel,
                                color = tokens.accent,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = EchoUiZhFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clickable {
                                        EchoHaptics.tick(view)
                                        state.dismiss()
                                        onAction()
                                    }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
        return
    }

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 24.dp, start = 20.dp, end = 20.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = active != null,
            enter = slideInVertically(EchoMotion.spatialFast()) { it / 2 } +
                scaleIn(EchoMotion.spatialFast(), initialScale = 0.92f) +
                fadeIn(EchoMotion.effectsFast()),
            exit = slideOutVertically(EchoMotion.spatialExit()) { it / 2 } +
                scaleOut(EchoMotion.spatialExit(), targetScale = 0.95f) +
                fadeOut(EchoMotion.effectsFast())
        ) {
            val msg = active ?: lastMessage ?: return@AnimatedVisibility
            val dotColor = when (msg.kind) {
                EchoToastKind.SUCCESS -> if (tokens.isDark) tokens.green else DarkUxjlTokens.green
                EchoToastKind.WARNING -> if (tokens.isDark) tokens.amber else DarkUxjlTokens.amber
                EchoToastKind.INFO -> if (tokens.isDark) tokens.accent else DarkUxjlTokens.accent
            }
            val pillBg = when {
                tokens.isDark -> DarkUxjlTokens.bgSurfaceSolid.copy(alpha = 0.96f)
                else -> tokens.textPrimary
            }
            val pillText = if (tokens.isDark) tokens.textPrimary else tokens.bgSurface
            Surface(
                color = pillBg,
                shape = echoG2Shape(tokens.containerCorner),
                border = if (tokens.isDark) BorderStroke(0.75.dp, tokens.borderHairline) else null,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .pointerInput(msg.id) {
                        val velocityTracker = VelocityTracker()
                        detectVerticalDragGestures(
                            onDragStart = { velocityTracker.resetTracking() },
                            onVerticalDrag = { change, dragAmount ->
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                val nextRaw = swipeOffsetY.value + dragAmount
                                val damped = if (nextRaw < 0f) {
                                    EchoMotion.rubberBand(nextRaw, 72f, coeff = 0.45f)
                                } else {
                                    nextRaw
                                }
                                scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                                    swipeOffsetY.snapTo(damped)
                                }
                            },
                            onDragEnd = {
                                val vy = velocityTracker.calculateVelocity().y
                                val projected = swipeOffsetY.value + EchoMotion.project(vy, 0.99f)
                                val flingThresholdPx = with(density) { 650.dp.toPx() }
                                if ((projected > dismissThresholdPx || vy >= flingThresholdPx) && swipeOffsetY.value > 0f) {
                                    EchoHaptics.tick(view)
                                    val flyTarget = with(density) { 120.dp.toPx() }
                                    scope.launch {
                                        swipeOffsetY.animateTo(
                                            targetValue = flyTarget,
                                            animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.95f, stiffness = 600f),
                                            initialVelocity = vy.coerceAtLeast(0f)
                                        )
                                        state.dismiss()
                                    }
                                } else {
                                    scope.launch {
                                        swipeOffsetY.animateTo(
                                            targetValue = 0f,
                                            animationSpec = EchoMotion.spatialFast(),
                                            initialVelocity = vy
                                        )
                                    }
                                }
                            },
                            onDragCancel = {
                                scope.launch { swipeOffsetY.animateTo(0f, EchoMotion.spatialFast()) }
                            }
                        )
                    }
                    .graphicsLayer {
                        translationY = swipeOffsetY.value
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .graphicsLayer {
                                scaleX = dotScale.value
                                scaleY = dotScale.value
                            }
                            .background(dotColor, CircleShape)
                    )
                    Text(
                        text = msg.text,
                        color = pillText,
                        style = MaterialTheme.typography.bodySmall,
                        lineHeight = 18.sp,
                        fontFamily = EchoUiZhFontFamily,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    val actionLabel = msg.actionLabel
                    val onAction = msg.onAction
                    if (actionLabel != null && onAction != null) {
                        Text(
                            text = actionLabel,
                            color = if (tokens.isDark) tokens.accent else DarkUxjlTokens.accent,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = EchoUiZhFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clickable {
                                    EchoHaptics.tick(view)
                                    state.dismiss()
                                    onAction()
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberLastMessage(active: EchoToastMessage?): androidx.compose.runtime.MutableState<EchoToastMessage?> {
    val holder = remember { mutableStateOf(active) }
    if (active != null) {
        holder.value = active
    }
    return holder
}
