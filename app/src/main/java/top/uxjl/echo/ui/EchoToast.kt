package top.uxjl.echo.ui

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import top.uxjl.echo.ui.theme.EchoMotion
import top.uxjl.echo.ui.theme.EchoUiZhFontFamily
import top.uxjl.echo.ui.theme.LocalUxjlTokens
import top.uxjl.echo.ui.theme.MercurySplitBridge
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
    val active = state.current
    var lastMessage by rememberLastMessage(active)

    LaunchedEffect(active?.id) {
        if (active != null) {
            val timeoutMs = if (active.actionLabel != null) 4200L else 2000L
            delay(timeoutMs)
            if (state.current?.id == active.id) {
                state.dismiss()
            }
        }
    }

    if (tokens.isLiquidGlass) {
        // Echo 2024 exclusive: Toast emerges from the bottom edge of the top mercury bar with
        // a brief concave surface-tension bridge, then retracts back into the bar on dismiss.
        val mergeProgress by animateFloatAsState(
            targetValue = if (active != null) 1f else 0f,
            animationSpec = if (active != null) {
                EchoMotion.appleSpring(durationSec = 0.34f, bounce = 0.24f)
            } else {
                EchoMotion.spatialExit()
            },
            label = "mercury_toast_merge"
        )
        if (mergeProgress > 0.01f) {
            val msg = active ?: lastMessage ?: return
            val dotColor = when (msg.kind) {
                EchoToastKind.SUCCESS -> Color(0xFF22C55E)
                EchoToastKind.WARNING -> Color(0xFFF59E0B)
                EchoToastKind.INFO -> Color(0xFF3B82F6)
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
                    shape = CircleShape,
                    border = null,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .widthIn(max = 320.dp)
                        .graphicsLayer {
                            val clamped = mergeProgress.coerceIn(0f, 1.15f)
                            transformOrigin = TransformOrigin(0.5f, 0f)
                            translationY = -24.dp.toPx() * (1f - mergeProgress)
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
                                .background(dotColor, CircleShape)
                        )
                        Text(
                            text = msg.text,
                            color = tokens.textPrimary,
                            fontSize = 13.sp,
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
                                fontSize = 13.sp,
                                fontFamily = EchoUiZhFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clickable {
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
                EchoToastKind.SUCCESS -> if (tokens.isDark) tokens.green else Color(0xFF4ADE80)
                EchoToastKind.WARNING -> if (tokens.isDark) tokens.amber else Color(0xFFFBBF24)
                EchoToastKind.INFO -> if (tokens.isDark) tokens.accent else Color(0xFF93C5FD)
            }
            val pillBg = when {
                tokens.isDark -> Color(0xF5252C3C)
                else -> tokens.textPrimary
            }
            val pillText = if (tokens.isDark) tokens.textPrimary else tokens.bgSurface
            Surface(
                color = pillBg,
                shape = RoundedCornerShape(14.dp),
                border = if (tokens.isDark) BorderStroke(0.75.dp, tokens.borderHairline) else null,
                shadowElevation = 0.dp,
                modifier = Modifier.widthIn(max = 320.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(dotColor, CircleShape)
                    )
                    Text(
                        text = msg.text,
                        color = pillText,
                        fontSize = 13.sp,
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
                            color = if (tokens.isDark) tokens.accent else Color(0xFF93C5FD),
                            fontSize = 13.sp,
                            fontFamily = EchoUiZhFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clickable {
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
    val holder = androidx.compose.runtime.remember { mutableStateOf(active) }
    if (active != null) {
        holder.value = active
    }
    return holder
}
