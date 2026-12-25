package top.uxjl.echo.ui.theme

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/**
 * Holds a recorded backdrop layer for API 33+ AGSL Liquid Glass controls.
 * Can represent either the root ambient canvas or a pane-local scrolling feed layer.
 */
@Stable
class LiquidGlassBackdropState(
    val backdropLayer: GraphicsLayer
) {
    var rootOffset by mutableStateOf(Offset.Zero)
}

val LocalLiquidGlassBackdrop = compositionLocalOf<LiquidGlassBackdropState?> { null }

@Composable
fun rememberLiquidGlassBackdropState(): LiquidGlassBackdropState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { LiquidGlassBackdropState(layer) }
}

/**
 * Records a sibling background or scrolling content layer into [state] with zero recursion.
 * IMPORTANT: Place this modifier BEFORE any background/canvas drawing modifiers you want captured.
 * No-op outside Echo 2024 or below Android 13 (API 33).
 */
fun Modifier.liquidGlassBackdropSource(
    state: LiquidGlassBackdropState?,
    enabled: Boolean
): Modifier {
    if (!enabled || state == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return this
    }
    return this
        .onGloballyPositioned { coords ->
            state.rootOffset = coords.positionInRoot()
        }
        .drawWithContent {
            val w = size.width.roundToInt()
            val h = size.height.roundToInt()
            if (w > 0 && h > 0) {
                state.backdropLayer.record(IntSize(w, h)) {
                    this@drawWithContent.drawContent()
                }
                drawLayer(state.backdropLayer)
            } else {
                drawContent()
            }
        }
}

/**
 * iOS 27-calibrated AGSL Liquid Glass shader:
 * - Premultiplied alpha composite over luminous canvas color so transparent areas never darken to gray
 * - Rounded-box SDF edge refraction (outer bevel only; interior remains undistorted for crisp text)
 * - Subtle 1.24x saturation boost so blurred backdrop stays luminous
 * - Restrained milky-white midpoint tint (WCAG high contrast for #10131A ink)
 * - Directional top-left specular inner rim + subtle crisp outer hairline
 */
private const val ECHO_LIQUID_GLASS_AGSL = """
uniform shader content;
uniform float2 uSize;
uniform float uCornerRadius;
uniform float uBevelWidth;
uniform float uRefraction;
uniform float uTintAlpha;
uniform float3 uCanvasBg;

float sdRoundedBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

float2 calcNormal(float2 p, float2 b, float r) {
    float eps = 1.5;
    float dx = sdRoundedBox(p + float2(eps, 0.0), b, r) - sdRoundedBox(p - float2(eps, 0.0), b, r);
    float dy = sdRoundedBox(p + float2(0.0, eps), b, r) - sdRoundedBox(p - float2(0.0, eps), b, r);
    float2 g = float2(dx, dy);
    float len = length(g);
    return len > 0.0001 ? g / len : float2(0.0, -1.0);
}

half4 main(float2 fragCoord) {
    float2 halfSize = uSize * 0.5;
    float r = min(uCornerRadius, min(halfSize.x, halfSize.y));
    float2 p = fragCoord - halfSize;
    float d = sdRoundedBox(p, halfSize, r);

    float inset = max(-d, 0.0);
    float bevelT = clamp(1.0 - inset / max(uBevelWidth, 1.0), 0.0, 1.0);
    float lensCurve = bevelT * bevelT;

    float2 n = calcNormal(p, halfSize, r);
    float2 sampleCoord = clamp(
        fragCoord - n * (lensCurve * uRefraction),
        float2(0.0),
        uSize - float2(1.0)
    );

    half4 sampled = content.eval(sampleCoord);
    // Composite premultiplied sampled backdrop over luminous canvas so transparent regions never become black/gray
    half3 baseRgb = clamp(sampled.rgb + half3(uCanvasBg) * (1.0 - sampled.a), half3(0.0), half3(1.0));

    float luma = dot(baseRgb, half3(0.299, 0.587, 0.114));
    half3 saturated = clamp(mix(half3(luma), baseRgb, 1.24), half3(0.0), half3(1.0));

    // Luminous iOS 27 frosted milky-white glass tint
    half3 tinted = mix(saturated, half3(1.0, 1.0, 1.0), half(uTintAlpha));

    // Bright top-left inner specular highlight
    float rimMask = smoothstep(2.8, 0.4, inset);
    float topLeftLight = clamp(dot(n, normalize(float2(-0.55, -0.85))) * 0.5 + 0.5, 0.0, 1.0);
    float specular = rimMask * (0.35 + 0.60 * topLeftLight);
    tinted = mix(tinted, half3(1.0), half(specular * 0.85));

    // Crisp subtle outer glass edge (iOS 27 boundary definition)
    float outerEdge = smoothstep(1.3, 0.0, inset);
    tinted = mix(tinted, half3(0.08, 0.12, 0.22), half(outerEdge * 0.09));

    return half4(tinted, 1.0);
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun buildLiquidGlassRenderEffect(
    width: Float,
    height: Float,
    cornerRadiusPx: Float,
    density: Float,
    tintAlpha: Float,
    canvasBg: Color
): RenderEffect {
    val blurPx = (14f * density).coerceIn(10f, 40f)
    val blurEffect = RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
    val shader = RuntimeShader(ECHO_LIQUID_GLASS_AGSL).apply {
        setFloatUniform("uSize", width, height)
        setFloatUniform("uCornerRadius", cornerRadiusPx)
        setFloatUniform("uBevelWidth", (12f * density).coerceAtMost(minOf(width, height) * 0.38f))
        setFloatUniform("uRefraction", 9.0f * density)
        setFloatUniform("uTintAlpha", tintAlpha)
        setFloatUniform("uCanvasBg", canvasBg.red, canvasBg.green, canvasBg.blue)
    }
    val glassEffect = RenderEffect.createRuntimeShaderEffect(shader, "content")
    return RenderEffect.createChainEffect(glassEffect, blurEffect)
}

/**
 * Applies API 33+ AGSL Liquid Glass to navigation/control surfaces when Echo 2024 is active.
 * Pass [backdropOverride] to refract a pane-local scrolling list underneath a floating bar.
 * Completely untouched (zero fallback drawing) on Echo 2019, Echo 2022, or API < 33.
 */
fun Modifier.echoLiquidGlass(
    cornerRadius: Dp,
    enabled: Boolean = true,
    tintAlpha: Float = 0.56f,
    backdropOverride: LiquidGlassBackdropState? = null
): Modifier = composed {
    val tokens = LocalUxjlTokens.current
    val backdrop = backdropOverride ?: LocalLiquidGlassBackdrop.current
    if (!enabled || !tokens.isLiquidGlass || backdrop == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return@composed this
    }

    val density = LocalDensity.current.density
    val cornerRadiusPx = with(LocalDensity.current) { cornerRadius.toPx() }
    val glassLayer = rememberGraphicsLayer()
    var itemOffsetInRoot by remember { mutableStateOf(Offset.Zero) }

    this
        .clip(RoundedCornerShape(cornerRadius))
        .onGloballyPositioned { coords ->
            itemOffsetInRoot = coords.positionInRoot()
        }
        .drawBehind {
            val w = size.width.roundToInt()
            val h = size.height.roundToInt()
            if (w < 2 || h < 2) return@drawBehind

            val relX = itemOffsetInRoot.x - backdrop.rootOffset.x
            val relY = itemOffsetInRoot.y - backdrop.rootOffset.y

            glassLayer.record(IntSize(w, h)) {
                translate(left = -relX, top = -relY) {
                    drawLayer(backdrop.backdropLayer)
                }
            }
            glassLayer.renderEffect = buildLiquidGlassRenderEffect(
                width = size.width,
                height = size.height,
                cornerRadiusPx = cornerRadiusPx,
                density = density,
                tintAlpha = tintAlpha,
                canvasBg = tokens.bgCanvas
            ).asComposeRenderEffect()
            drawLayer(glassLayer)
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
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 480f),
        label = "echo_gel_press"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
