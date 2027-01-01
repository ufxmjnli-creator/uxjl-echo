package top.uxjl.echo.ui.theme


import androidx.compose.material3.MaterialTheme

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import top.uxjl.echo.ui.backdrop.backdrops.layerBackdrop
import top.uxjl.echo.ui.backdrop.backdrops.rememberLayerBackdrop
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.star
import top.uxjl.echo.ui.backdrop.effects.blur
import top.uxjl.echo.ui.backdrop.effects.effect
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val MERCURY_METABALL_AGSL = """
uniform shader content;
uniform float2 size;
uniform float2 centerA;
uniform float2 halfA;
uniform float radiusA;
uniform float2 centerB;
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
    // True circular SDF for the draggable mercury bead (eliminates rounded-square tofu look)
    float dB = length(p - centerB) - radiusB;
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
    // Gate 1 regularized 3D dome normal for the capsule (caps tilt <= 71.57 deg)
    float h = sqrt(max(1.0 - u * u, 1e-4));
    float slope = min(u / h, 3.0);
    float3 Ncap = normalize(float3(n2 * slope, 1.0));

    // True 3D spherical hemisphere dome normal inside the mercury bead
    float dAOnly = sdG2Box(coord - centerA, halfA, radiusA);
    float dBOnly = length(coord - centerB) - radiusB;
    float beadWeight = (1.0 - smoothstep(-radiusB * 0.15, radiusB * 0.35, dBOnly - dAOnly));
    float2 uSphere = (coord - centerB) / max(radiusB, 1.0);
    float rrSphere = clamp(dot(uSphere, uSphere), 0.0, 0.992);
    float zSphere = sqrt(max(1.0 - rrSphere, 0.008));
    float3 Nsphere = normalize(float3(uSphere.x, uSphere.y, zSphere));

    float3 N = normalize(mix(Ncap, Nsphere, beadWeight));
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
    float darkLift = (1.0 - smoothstep(0.22, 0.58, Y)) * 0.10;
    float brightDarkRim = (0.06 + 0.08 * smoothstep(0.58, 0.86, Y)) * (0.45 + 0.55 * darkEdge);

    // Mercury bead keeps crystal-clear lens core while capsule follows tintAlpha
    float effectiveTint = clamp(tintAlpha * mix(1.0, 0.42, beadWeight), 0.0, 0.78);
    float3 tinted = mix(refracted + float3(darkLift), float3(1.0, 1.0, 1.0), effectiveTint);
    float topLight = clamp(-n2.y, 0.0, 1.0) * (u * u) * 0.70;
    float exitRim = clamp(n2.y, 0.0, 1.0) * (u * u * u) * 0.32;
    float rimMask = 1.0 - smoothstep(0.0, 2.4, depth);

    // Dual spherical speculars + liquid dark rim for 3D mercury volume
    float3 V = float3(0.0, 0.0, 1.0);
    float3 L1 = normalize(float3(-0.45, -0.60, 0.66));
    float3 L2 = normalize(float3(0.55, 0.65, 0.52));
    float spec1 = pow(max(dot(reflect(-L1, N), V), 0.0), 38.0) * 0.85 * beadWeight;
    float spec2 = pow(max(dot(reflect(-L2, N), V), 0.0), 14.0) * 0.32 * beadWeight;
    float rNorm = sqrt(rrSphere);
    float sphereDarkRim = smoothstep(0.74, 0.95, rNorm) * (1.0 - smoothstep(0.95, 1.0, rNorm)) * beadWeight * 0.24;

    float3 col = clamp(
        tinted * (1.0 - rimMask * brightDarkRim - sphereDarkRim) +
            float3(topLight + exitRim + fresnel * 0.34 + spec1 + spec2),
        0.0,
        1.0
    );
    float aa = clamp(-d * 0.9, 0.0, 1.0);
    return half4(mix(float3(bg.rgb), col, aa), float(bg.a));
}
"""

/**
 * Echo 2024 exclusive interactive Mercury Metaball optical ruler preview:
 * - 120Hz 2-pass decoupled RenderEffect chain (hardware separable blur -> AGSL metaball optics)
 * - Animatable + VelocityTracker flick physics + mercuryFuse / mercurySplit composition haptics.
 */
private class MetaballRenderCache {
    var key: Int = 0
    var effect: androidx.compose.ui.graphics.RenderEffect? = null
}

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

    val refractPx = with(density) { (tuning.refraction.coerceIn(0f, 1f) * 72f).dp.toPx() }
    val bevelPx = with(density) { (4f + tuning.lensHeight.coerceIn(0f, 1f) * 32f).dp.toPx() }
    val frostPx = with(density) { (tuning.frost.coerceIn(0f, 1f) * 14f).dp.toPx() }
    val blendKPx = with(density) { 26.dp.toPx() }
    val restRadiusPx = with(density) { 20.dp.toPx() }
    val beadRightPadPx = with(density) { 14.dp.toPx() }
    val beadRadiusPx by animateFloatAsState(
        targetValue = with(density) { (if (isDraggingBead) 23.dp else 20.dp).toPx() },
        animationSpec = EchoMotion.spatialSnappy(),
        label = "mercury_bead_radius"
    )

    LaunchedEffect(boxSize) {
        if (boxSize.width > 1f && !isDraggingBead) {
            beadX.snapTo((boxSize.width - restRadiusPx - beadRightPadPx).coerceAtLeast(boxSize.width * 0.78f))
            beadY.snapTo(boxSize.height * 0.5f)
        }
    }

    val halfAH = with(density) { 23.dp.toPx() }
    val cachedMetaballShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try { RuntimeShader(MERCURY_METABALL_AGSL) } catch (_: Throwable) { null }
        } else null
    }
    val renderCache = remember { MetaballRenderCache() }
    val cachedBlurEffect = remember(frostPx) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && frostPx > 0.6f) {
            try { RenderEffect.createBlurEffect(frostPx, frostPx, Shader.TileMode.CLAMP) } catch (_: Throwable) { null }
        } else null
    }

    // Effect-phase fusion/split haptics (zero composition-phase side effects or per-frame recomposition)
    LaunchedEffect(boxSize, isDraggingBead, beadRadiusPx, blendKPx, halfAH) {
        if (!isDraggingBead || boxSize.width <= 10f || boxSize.height <= 10f) {
            wasFused = false
            return@LaunchedEffect
        }
        val cAx = boxSize.width * 0.5f
        val cAy = boxSize.height * 0.5f
        val halfAW = (boxSize.width * 0.28f).coerceAtLeast(48f)
        val defaultRestX = (boxSize.width - restRadiusPx - beadRightPadPx).coerceAtLeast(boxSize.width * 0.78f)
        snapshotFlow { beadX.value to beadY.value }.collect { (bx, by) ->
            val cBx = if (bx > 1f) bx else defaultRestX
            val cBy = if (by > 1f) by else boxSize.height * 0.5f
            val gapX = abs(cBx - cAx) - halfAW - beadRadiusPx
            val fusedNow = gapX < blendKPx * 0.45f && abs(cBy - cAy) < halfAH + beadRadiusPx
            if (fusedNow != wasFused) {
                wasFused = fusedNow
                if (fusedNow) {
                    EchoHaptics.mercuryFuse(view)
                } else {
                    EchoHaptics.mercurySplit(view)
                }
            }
        }
    }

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
                    scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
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
                            scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                                beadX.snapTo(nx)
                                beadY.snapTo(ny)
                            }
                        }
                    }
                    val vel = velocityTracker.calculateVelocity()
                    isDraggingBead = false
                    wasFused = false
                    val restX = (boxSize.width - restRadiusPx - beadRightPadPx).coerceAtLeast(boxSize.width * 0.78f)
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
                .graphicsLayer {
                    if (cachedMetaballShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && size.width > 10f && size.height > 10f) {
                        val cAx = size.width * 0.5f
                        val cAy = size.height * 0.5f
                        val halfAW = (size.width * 0.28f).coerceAtLeast(48f)
                        val defaultRestX = (size.width - restRadiusPx - beadRightPadPx).coerceAtLeast(size.width * 0.78f)
                        val cBx = if (beadX.value > 1f) beadX.value else defaultRestX
                        val cBy = if (beadY.value > 1f) beadY.value else size.height * 0.5f
                        val frameKey = (((((size.width.toRawBits() * 31 + size.height.toRawBits()) * 31 +
                            (cBx * 2f).toInt()) * 31 + (cBy * 2f).toInt()) * 31 +
                            beadRadiusPx.toRawBits()) * 31 + tuning.hashCode()) * 31 + (cachedBlurEffect?.hashCode() ?: 0)
                        if (renderCache.key != frameKey || renderCache.effect == null) {
                            renderCache.key = frameKey
                            renderCache.effect = try {
                                cachedMetaballShader.apply {
                                    setFloatUniform("size", size.width, size.height)
                                    setFloatUniform("centerA", cAx, cAy)
                                    setFloatUniform("halfA", halfAW, halfAH)
                                    setFloatUniform("radiusA", halfAH)
                                    setFloatUniform("centerB", cBx, cBy)
                                    setFloatUniform("radiusB", beadRadiusPx)
                                    setFloatUniform("blendK", blendKPx)
                                    setFloatUniform("refractPx", refractPx)
                                    setFloatUniform("bevelPx", bevelPx)
                                    setFloatUniform("tintAlpha", tuning.tint.coerceIn(0f, 1f) * 0.72f)
                                    setFloatUniform("darkEdge", if (tuning.darkEdge) 1.0f else 0.0f)
                                    setFloatUniform("chromatic", if (tuning.chromatic) 1.0f else 0.0f)
                                }
                                val opticsEffect = RenderEffect.createRuntimeShaderEffect(cachedMetaballShader, "content")
                                val finalEffect = if (cachedBlurEffect != null) {
                                    RenderEffect.createChainEffect(opticsEffect, cachedBlurEffect)
                                } else {
                                    opticsEffect
                                }
                                finalEffect.asComposeRenderEffect()
                            } catch (_: Throwable) {
                                null
                            }
                        }
                        renderEffect = renderCache.effect
                    } else {
                        renderEffect = null
                    }
                }
                .background(tokens.bgCanvas)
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
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "拖动水银珠",
                color = tokens.textPrimary,
                style = MaterialTheme.typography.bodySmall,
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
private const val MERCURY_SPLIT_BRIDGE_AGSL = """
uniform float2 resolution;
uniform float strength;

float sdEllipse(float2 p, float2 r) {
    float2 q = p / max(r, float2(0.001));
    return (length(q) - 1.0) * min(r.x, r.y);
}

float smin(float a, float b, float k) {
    float h = clamp(0.5 + 0.5 * (b - a) / max(k, 0.001), 0.0, 1.0);
    return mix(b, a, h) - k * h * (1.0 - h);
}

half4 main(float2 coord) {
    float2 res = max(resolution, float2(1.0));
    float2 uv = (coord - 0.5 * res) / res.y;
    float aspect = res.x / res.y;
    // Pinched concave catenoid waist between two smooth liquid domes outside the gap
    float lobeW = min(aspect * (0.20 * strength + 0.07), aspect * 0.34);
    float sep = mix(0.62, 0.98, 1.0 - strength);
    float dTop = sdEllipse(uv - float2(0.0, -sep), float2(lobeW, 0.52));
    float dBot = sdEllipse(uv - float2(0.0,  sep), float2(lobeW, 0.52));
    float k = 0.52 * strength + 0.08;
    float d = smin(dTop, dBot, k);

    float aa = 1.6 / res.y;
    float mask = 1.0 - smoothstep(-aa, aa, d);
    // Smooth horizontal taper so the meniscus never clips against canvas bounds
    float xTaper = 1.0 - smoothstep(aspect * 0.24, aspect * 0.46, abs(uv.x));
    mask *= xTaper;
    if (mask <= 0.001) {
        return half4(0.0);
    }
    // Luminous pearlescent liquid-mercury Fresnel highlight (no dark grey box border)
    float edgeSheen = exp(-abs(d) * 26.0);
    float waistGlow = exp(-uv.x * uv.x * 5.0) * (1.0 - abs(uv.y) * 0.35);
    float3 baseCol = mix(float3(0.86, 0.91, 0.98), float3(1.0, 1.0, 1.0), clamp(waistGlow * 0.72 + edgeSheen * 0.50, 0.0, 1.0));
    float alpha = clamp((0.36 + 0.38 * edgeSheen + 0.16 * waistGlow) * strength * mask, 0.0, 0.78);
    return half4(baseCol * alpha, alpha);
}
"""

@Composable
fun MercurySplitBridge(
    splitProgress: Float,
    modifier: Modifier = Modifier,
    bridgeWidth: Dp = 148.dp,
    bridgeHeight: Dp = 14.dp,
    active: Boolean = true
) {
    if (!active || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val bridgeStrength = when {
        splitProgress <= 0.04f || splitProgress >= 0.88f -> 0f
        splitProgress < 0.28f -> ((splitProgress - 0.04f) / 0.24f).coerceIn(0f, 1f)
        else -> (1f - (splitProgress - 0.28f) / 0.60f).coerceIn(0f, 1f)
    }
    if (bridgeStrength <= 0.01f) return

    val bridgeShader = remember {
        try { RuntimeShader(MERCURY_SPLIT_BRIDGE_AGSL) } catch (_: Throwable) { null }
    } ?: return
    val bridgeBrush = remember(bridgeShader) { ShaderBrush(bridgeShader) }

    Canvas(
        modifier = modifier
            .width(bridgeWidth)
            .height(bridgeHeight)
    ) {
        bridgeShader.setFloatUniform("resolution", size.width, size.height)
        bridgeShader.setFloatUniform("strength", bridgeStrength)
        drawRect(brush = bridgeBrush)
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
    if (labels.isEmpty()) return
    val tokens = LocalUxjlTokens.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val hasSelection = selectedIndex in labels.indices
    val slidePos = remember { Animatable(if (hasSelection) selectedIndex.toFloat() else 1f) }
    val pressStretch = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var isPressed by remember { mutableStateOf(false) }

    LaunchedEffect(selectedIndex, isDragging) {
        if (!isDragging && selectedIndex in labels.indices) {
            slidePos.animateTo(
                targetValue = selectedIndex.toFloat(),
                animationSpec = spring(
                    dampingRatio = 0.66f,
                    stiffness = 460f,
                    visibilityThreshold = 0.001f
                )
            )
        }
    }

    val lensMorph by animateFloatAsState(
        targetValue = if (tokens.isLiquidGlass && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && (isDragging || isPressed)) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 680f),
        label = "echo_seg_lens_morph"
    )
    val thumbAlpha by animateFloatAsState(
        targetValue = if (hasSelection || isDragging) 1f else 0f,
        animationSpec = EchoMotion.effectsFast(),
        label = "echo_seg_thumb_alpha"
    )

    val trackShape = if (tokens.isLiquidGlass) CircleShape else echoG2Shape(tokens.navPillCorner)
    val trackColor = if (tokens.isDark) {
        Color.White.copy(alpha = 0.10f)
    } else {
        Color.Black.copy(alpha = 0.06f)
    }
    val thumbColor = if (tokens.isDark) {
        tokens.bgSurfaceSolid
    } else {
        Color.White.copy(alpha = 0.96f)
    }
    val segTrackBackdrop = if (tokens.isLiquidGlass && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        rememberLayerBackdrop()
    } else null

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .background(trackColor, trackShape)
            .border(0.5.dp, tokens.borderHairline, trackShape)
            .padding(3.dp)
    ) {
        val count = labels.size.coerceAtLeast(1)
        val slotWidthDp = maxWidth / count
        val slotWidthPx = with(density) { slotWidthDp.toPx() }.coerceAtLeast(1f)
        val restingThumbAlpha = (thumbAlpha * (1f - lensMorph * 0.92f)).coerceIn(0f, 1f)

        // Layer 1: Calm resting milky pill (fades out into crystal droplet on press/drag)
        if (restingThumbAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(slotWidthDp)
                    .graphicsLayer {
                        val stretch = pressStretch.value
                        translationX = slidePos.value * slotWidthPx
                        scaleX = 1f + 0.06f * stretch
                        scaleY = 1f - 0.03f * stretch
                        alpha = restingThumbAlpha
                        transformOrigin = TransformOrigin.Center
                    }
                    .shadow(
                        elevation = 4.dp,
                        shape = trackShape,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = 0.06f),
                        spotColor = Color.Black.copy(alpha = 0.10f)
                    )
                    .clip(trackShape)
                    .background(thumbColor)
                    .border(0.5.dp, Color.Black.copy(alpha = 0.06f), trackShape)
            )
        }

        // Layer 2: Segment labels captured into trackBackdrop for live refractive lens magnification
        Row(
            modifier = Modifier
                .fillMaxSize()
                .then(if (segTrackBackdrop != null) Modifier.layerBackdrop(segTrackBackdrop) else Modifier)
                .pointerInput(labels.size, slotWidthPx) {
                    val velocityTracker = VelocityTracker()
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            velocityTracker.resetTracking()
                            val idxPos = (offset.x / slotWidthPx - 0.5f).coerceIn(0f, (count - 1).toFloat())
                            scope.launch {
                                slidePos.snapTo(idxPos)
                                pressStretch.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 760f))
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            val next = (slidePos.value + dragAmount / slotWidthPx).coerceIn(-0.12f, (count - 1) + 0.12f)
                            scope.launch { slidePos.snapTo(next) }
                        },
                        onDragEnd = {
                            val vx = velocityTracker.calculateVelocity().x / slotWidthPx
                            val projected = (slidePos.value + vx * 0.08f).coerceIn(0f, (count - 1).toFloat())
                            val targetIdx = projected.roundToInt().coerceIn(0, count - 1)
                            isDragging = false
                            EchoHaptics.tick(view)
                            onSelect(targetIdx)
                            scope.launch {
                                pressStretch.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = 520f))
                            }
                            scope.launch {
                                slidePos.animateTo(
                                    targetValue = targetIdx.toFloat(),
                                    initialVelocity = vx.coerceIn(-8f, 8f),
                                    animationSpec = spring(dampingRatio = 0.66f, stiffness = 460f, visibilityThreshold = 0.001f)
                                )
                            }
                        },
                        onDragCancel = {
                            isDragging = false
                            val fallbackIdx = selectedIndex.coerceIn(0, count - 1)
                            scope.launch {
                                pressStretch.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = 520f))
                                slidePos.animateTo(fallbackIdx.toFloat(), spring(dampingRatio = 0.66f, stiffness = 460f))
                            }
                        }
                    )
                }
        ) {
            labels.forEachIndexed { idx, label ->
                val selected = idx == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(trackShape)
                        .pointerInput(idx) {
                            detectTapGestures(
                                onPress = {
                                    isPressed = true
                                    val pressJob = scope.launch {
                                        pressStretch.animateTo(
                                            1f,
                                            spring(dampingRatio = 0.70f, stiffness = 900f)
                                        )
                                    }
                                    val startNs = withFrameNanos { it }
                                    tryAwaitRelease()
                                    val elapsedMs = (withFrameNanos { it } - startNs) / 1_000_000L
                                    if (elapsedMs < 65L) {
                                        delay(65L - elapsedMs)
                                    }
                                    pressJob.cancel()
                                    isPressed = false
                                    scope.launch {
                                        pressStretch.animateTo(
                                            0f,
                                            spring(dampingRatio = 0.65f, stiffness = 520f)
                                        )
                                    }
                                },
                                onTap = {
                                    EchoHaptics.tick(view)
                                    onSelect(idx)
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (selected) tokens.textPrimary else tokens.textSecondary,
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = EchoUiZhFontFamily,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }

        // Layer 3: Echo 2024 active 2-state Transparent Mercury refracting lens overflowing track lip
        if (segTrackBackdrop != null && lensMorph > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(slotWidthDp)
                    .graphicsLayer {
                        translationX = slidePos.value * slotWidthPx
                    }
                    .echoLiquidGlassLens(
                        backdrop = segTrackBackdrop,
                        cornerRadius = tokens.navPillCorner,
                        morph = lensMorph,
                        scaleXBoost = 0.08f,
                        scaleYBoost = 0.18f,
                        extraScaleX = 0.06f * pressStretch.value,
                        extraScaleY = -0.02f * pressStretch.value,
                        lensHeight = 11.dp,
                        lensAmount = 20.dp,
                        kineticChromatic = isDragging
                    )
            )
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

    val path = remember { Path() }
    Canvas(modifier = modifier.size(size)) {
        val radius = this.size.minDimension * 0.44f
        val cx = this.size.width * 0.5f
        val cy = this.size.height * 0.5f
        path.rewind()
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
