package top.uxjl.echo.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import top.uxjl.echo.ui.theme.EchoUiZhFontFamily
import top.uxjl.echo.ui.theme.LocalUxjlTokens

enum class EchoToastKind { INFO, SUCCESS, WARNING }

data class EchoToastMessage(
    val id: Long,
    val text: String,
    val kind: EchoToastKind
)

@Stable
class EchoToastState {
    private var seq = 0L
    var current by mutableStateOf<EchoToastMessage?>(null)
        private set

    fun show(text: String, kind: EchoToastKind = EchoToastKind.INFO) {
        seq += 1L
        current = EchoToastMessage(id = seq, text = text, kind = kind)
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
            delay(1900L)
            if (state.current?.id == active.id) {
                state.dismiss()
            }
        }
    }

    Box(
        modifier = modifier
            .statusBarsPadding()
            .padding(top = 12.dp, start = 20.dp, end = 20.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = active != null,
            enter = slideInVertically(tween(200, easing = FastOutSlowInEasing)) { -it / 2 } +
                fadeIn(tween(180)) +
                scaleIn(tween(200, easing = FastOutSlowInEasing), initialScale = 0.96f),
            exit = slideOutVertically(tween(160, easing = FastOutSlowInEasing)) { -it / 2 } +
                fadeOut(tween(150))
        ) {
            val msg = active ?: lastMessage ?: return@AnimatedVisibility
            val dotColor = when (msg.kind) {
                EchoToastKind.SUCCESS -> tokens.green
                EchoToastKind.WARNING -> tokens.amber
                EchoToastKind.INFO -> tokens.accent
            }
            val pillBg = if (tokens.isDark) Color(0xF21E2432) else Color(0xF5FFFFFF)
            Surface(
                color = pillBg,
                shape = CircleShape,
                border = BorderStroke(0.75.dp, tokens.borderHairline),
                shadowElevation = if (tokens.isDark) 0.dp else 4.dp,
                modifier = Modifier.widthIn(max = 320.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp),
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
                        fontFamily = EchoUiZhFontFamily,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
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
