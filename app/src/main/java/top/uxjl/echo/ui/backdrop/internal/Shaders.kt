/*
 * Copyright 2025 Kyant
 * Modifications Copyright 2026 Echo (top.uxjl.echo)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package top.uxjl.echo.ui.backdrop.internal

private const val RoundedRectSDF = """
float radiusAt(float2 centeredCoord, float4 radii) {
    return (centeredCoord.x >= 0.0)
        ? ((centeredCoord.y <= 0.0) ? radii.y : radii.z)
        : ((centeredCoord.y <= 0.0) ? radii.x : radii.w);
}

float sdRoundedRect(float2 coord, float2 halfSize, float radius) {
    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));
    float outside = length(max(cornerCoord, 0.0)) - radius;
    float inside = min(max(cornerCoord.x, cornerCoord.y), 0.0);
    return outside + inside;
}

float2 gradSdRoundedRect(float2 coord, float2 halfSize, float radius) {
    float2 cornerCoord = abs(coord) - (halfSize - float2(radius));
    float2 arcGrad = sign(coord) * normalize(max(cornerCoord, float2(1e-5)));
    float isEdgeX = step(cornerCoord.y, cornerCoord.x);
    float2 edgeGrad = sign(coord) * float2(isEdgeX, 1.0 - isEdgeX);
    float inCorner = step(0.0, max(cornerCoord.x, cornerCoord.y));
    return mix(edgeGrad, arcGrad, inCorner);
}

// C2 quintic Hermite decay on [0, 1]: zero value, slope, and curvature at t=1 (zero hard seam)
float bevelProfileC2(float t) {
    float q = t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
    return 1.0 - q;
}

half4 applyMercuryToneAndRim(
    half4 color,
    float depth,
    float bevel,
    float2 refractDir,
    float safeH,
    float saturation,
    float rimStrength,
    float centerDiffuse,
    float densityScale
) {
    half a = max(color.a, half(0.0001));
    half3 rgb = color.rgb / a;
    half luma = dot(rgb, half3(0.2126, 0.7152, 0.0722));

    // Luminance-preserving chroma preservation
    if (abs(saturation - 1.0) > 0.001) {
        rgb = clamp(mix(half3(luma), rgb, half(saturation)), half(0.0), half(1.0));
    }

    // Gentle dark-lift only (no brightTame so pure whites remain luminous)
    if (centerDiffuse > 0.001) {
        half centerW = half(smoothstep(0.0, safeH, depth) * centerDiffuse);
        half darkLift = (half(1.0) - smoothstep(half(0.18), half(0.54), luma)) * half(0.032) * centerW;
        rgb = clamp(rgb + half3(darkLift, darkLift * half(1.02), darkLift * half(1.05)), half(0.0), half(1.0));
    }

    // Virtual 3D dome normal for Schlick Fresnel + dual grazing specular hairline
    if (rimStrength > 0.001) {
        float tiltSlope = bevel * 1.6;
        half3 n3 = half3(normalize(float3(refractDir * tiltSlope, 1.0)));
        half ndotv = clamp(n3.z, half(0.0), half(1.0));
        half fresnel = half(0.08) + half(0.92) * pow(half(1.0) - ndotv, half(5.0));
        half keySpec = pow(clamp(dot(n3, half3(-0.336, -0.846, 0.308)), half(0.0), half(1.0)), half(14.0));
        half fillSpec = pow(clamp(dot(n3, half3(0.336, 0.846, 0.308)), half(0.0), half(1.0)), half(18.0)) * half(0.42);
        half rimLine = half(1.0 - smoothstep(0.0, max(1.35 * densityScale, 1.0), depth));

        half rs = half(rimStrength);
        half specEnergy = rs * (keySpec * half(0.24) + fillSpec * half(0.12) + fresnel * rimLine * half(0.22));
        half subtleShade = rs * rimLine * (half(0.018) + half(0.028) * smoothstep(half(0.58), half(0.90), luma));
        rgb = clamp(rgb * (half(1.0) - subtleShade) + half3(0.96, 0.98, 1.0) * specEnergy, half(0.0), half(1.0));
    }

    return half4(rgb * color.a, color.a);
}"""

internal const val RoundedRectRefractionShaderString = """
uniform shader content;

uniform float2 size;
uniform float2 offset;
uniform float4 cornerRadii;
uniform float refractionHeight;
uniform float refractionAmount;
uniform float depthEffect;
uniform float saturation;
uniform float rimStrength;
uniform float centerDiffuse;
uniform float densityScale;

$RoundedRectSDF

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 centeredCoord = (coord + offset) - halfSize;
    float radius = radiusAt(centeredCoord, cornerRadii);

    float safeH = max(refractionHeight, 1.0);
    float sd = sdRoundedRect(centeredCoord, halfSize, radius);
    float depth = max(-sd, 0.0);
    float t = clamp(depth / safeH, 0.0, 1.0);
    float bevel = bevelProfileC2(t);

    // Aspect-ratio-safe inward normal (straight edges refract vertically; end-caps curve radially)
    float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
    float2 sdfGrad = gradSdRoundedRect(centeredCoord, halfSize, gradRadius);
    float2 normPos = centeredCoord / max(halfSize, float2(1.0));
    float endCap = smoothstep(0.45, 1.0, abs(normPos.x));
    float2 radial = normalize(normPos + float2(1e-5, 0.0));
    float2 refractDir = normalize(sdfGrad + (depthEffect * 0.35 * endCap) * radial + float2(1e-5, 0.0));

    float disp = bevel * refractionAmount;
    float2 safeMax = max(size - offset * 2.0 - float2(0.5), float2(1.0));
    float2 refractedCoord = clamp(coord + disp * refractDir, float2(0.5), safeMax);
    half4 sampled = content.eval(refractedCoord);
    return applyMercuryToneAndRim(sampled, depth, bevel, refractDir, safeH, saturation, rimStrength, centerDiffuse, densityScale);
}"""

internal val RoundedRectRefractionWithDispersionShaderString = """
uniform shader content;

uniform float2 size;
uniform float2 offset;
uniform float4 cornerRadii;
uniform float refractionHeight;
uniform float refractionAmount;
uniform float depthEffect;
uniform float chromaticAberration;
uniform float saturation;
uniform float rimStrength;
uniform float centerDiffuse;
uniform float densityScale;

$RoundedRectSDF

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 centeredCoord = (coord + offset) - halfSize;
    float radius = radiusAt(centeredCoord, cornerRadii);

    float safeH = max(refractionHeight, 1.0);
    float sd = sdRoundedRect(centeredCoord, halfSize, radius);
    float depth = max(-sd, 0.0);
    float t = clamp(depth / safeH, 0.0, 1.0);
    float bevel = bevelProfileC2(t);

    float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
    float2 sdfGrad = gradSdRoundedRect(centeredCoord, halfSize, gradRadius);
    float2 normPos = centeredCoord / max(halfSize, float2(1.0));
    float endCap = smoothstep(0.45, 1.0, abs(normPos.x));
    float2 radial = normalize(normPos + float2(1e-5, 0.0));
    float2 refractDir = normalize(sdfGrad + (depthEffect * 0.35 * endCap) * radial + float2(1e-5, 0.0));

    float disp = bevel * refractionAmount;
    float2 safeMax = max(size - offset * 2.0 - float2(0.5), float2(1.0));
    float2 uvG = clamp(coord + disp * refractDir, float2(0.5), safeMax);
    half4 base = content.eval(uvG);

    // 3-tap micro-dispersion strictly gated to outer end-cap bevel so interior text stays crisp
    float edgeDisp = clamp(chromaticAberration, 0.0, 0.05) * (1.0 - smoothstep(0.0, 0.45, t)) * endCap;
    if (edgeDisp > 0.001) {
        float2 dVec = disp * refractDir * edgeDisp;
        float2 uvR = clamp(uvG + dVec, float2(0.5), safeMax);
        float2 uvB = clamp(uvG - dVec, float2(0.5), safeMax);
        half4 sR = content.eval(uvR);
        half4 sB = content.eval(uvB);
        base = half4(sR.r, base.g, sB.b, (sR.a + base.a + sB.a) * half(0.3333));
    }

    return applyMercuryToneAndRim(base, depth, bevel, refractDir, safeH, saturation, rimStrength, centerDiffuse, densityScale);
}"""

internal const val ProgressiveVerticalAlphaMaskShaderString = """
uniform shader content;
uniform float2 size;
uniform float2 offset;
uniform float fadeStartFrac;
uniform float masterAlpha;

half4 main(float2 coord) {
    float localY = coord.y + offset.y;
    float yNorm = clamp(localY / max(size.y, 1.0), 0.0, 1.0);
    float mask = (1.0 - smoothstep(fadeStartFrac, 1.0, yNorm)) * clamp(masterAlpha, 0.0, 1.0);
    half4 c = content.eval(coord);
    half m = half(mask);
    return half4(c.rgb * m, c.a * m);
}"""

internal const val DefaultHighlightShaderString = """
uniform float2 size;
uniform float4 cornerRadii;
layout(color) uniform half4 color;
uniform float angle;
uniform float falloff;

$RoundedRectSDF

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 centeredCoord = coord - halfSize;
    float radius = radiusAt(centeredCoord, cornerRadii);

    float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
    float2 grad = gradSdRoundedRect(centeredCoord, halfSize, gradRadius);
    float2 normal = float2(cos(angle), sin(angle));
    float d = dot(grad, normal);
    float intensity = pow(abs(d), falloff);
    return color * intensity;
}"""

internal const val AmbientHighlightShaderString = """
uniform float2 size;
uniform float4 cornerRadii;
uniform float angle;
uniform float falloff;

$RoundedRectSDF

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 centeredCoord = coord - halfSize;
    float radius = radiusAt(centeredCoord, cornerRadii);

    float gradRadius = min(radius * 1.5, min(halfSize.x, halfSize.y));
    float2 grad = gradSdRoundedRect(centeredCoord, halfSize, gradRadius);
    float2 normal = float2(cos(angle), sin(angle));
    float d = dot(grad, normal);
    float intensity = pow(abs(d), falloff);
    float t = step(0.0, d);
    return half4(t, t, t, 1.0) * intensity;
}"""
