package top.uxjl.echo.ui.theme

import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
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
import kotlin.math.abs

val LocalLiquidGlassBackdrop = compositionLocalOf<Backdrop?> { null }

@Composable
internal fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
}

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
    val backdrop = backdropOverride ?: LocalLiquidGlassBackdrop.current
    if (!enabled || !tokens.isLiquidGlass || backdrop == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return@composed this
    }

    val reducedMotion = rememberReducedMotion()
    val pressed = if (interactionSource != null && !reducedMotion) {
        interactionSource.collectIsPressedAsState().value
    } else {
        false
    }
    val pressProgress by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 520f),
        label = "echo_glass_press_glow"
    )

    this.drawBackdrop(
        backdrop = backdrop,
        shape = { RoundedCornerShape(cornerRadius) },
        effects = {
            vibrancy()
            if (blurRadius > 0.dp) {
                blur(blurRadius.toPx())
            }
            val boost = 1f + 0.14f * pressProgress
            lens(
                refractionHeight = lensHeight.toPx() * boost,
                refractionAmount = lensAmount.toPx() * boost,
                chromaticAberration = chromaticAberration || pressProgress > 0.05f
            )
        },
        highlight = { Highlight.Default },
        shadow = {
            Shadow(
                radius = shadowRadius,
                offset = DpOffset(0.dp, shadowOffsetY),
                color = Color.Black.copy(alpha = shadowAlpha)
            )
        },
        innerShadow = null,
        layerBlock = if (interactionSource != null) {
            {
                val s = 1f - 0.03f * pressProgress
                scaleX = s
                scaleY = s
            }
        } else null,
        onDrawSurface = {
            val effectiveTint = (tintAlpha + 0.16f * pressProgress).coerceIn(0.05f, 0.50f)
            drawRect(Color.White.copy(alpha = effectiveTint))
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
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
            colors = SwitchDefaults.colors(
                checkedThumbColor = tokens.bgSurface,
                checkedTrackColor = tokens.textPrimary,
                uncheckedThumbColor = tokens.bgSurface,
                uncheckedTrackColor = tokens.borderHairline,
                uncheckedBorderColor = Color.Transparent
            )
        )
        return
    }

    val view = LocalView.current
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val targetFraction = if (checked) 1f else 0f
    val fraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 460f),
        label = "echo_liquid_switch_pos"
    )
    val isInFlight = abs(fraction - targetFraction) > 0.04f
    val glassMorph by animateFloatAsState(
        targetValue = if (!reducedMotion && (pressed || isInFlight)) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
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
    val reducedMotion = rememberReducedMotion()
    if (!enabled || !tokens.isLiquidGlass || reducedMotion) return@composed this
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 480f),
        label = "echo_gel_press"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
