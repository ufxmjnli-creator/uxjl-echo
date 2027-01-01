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

package top.uxjl.echo.ui.backdrop.effects

import androidx.annotation.FloatRange
import androidx.compose.foundation.shape.AbsoluteRoundedCornerShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.fastCoerceAtLeast
import androidx.compose.ui.util.fastCoerceAtMost
import top.uxjl.echo.ui.backdrop.BackdropEffectScope
import top.uxjl.echo.ui.backdrop.internal.ProgressiveVerticalAlphaMaskShaderString
import top.uxjl.echo.ui.backdrop.internal.RoundedRectRefractionShaderString
import top.uxjl.echo.ui.backdrop.internal.RoundedRectRefractionWithDispersionShaderString
import top.uxjl.echo.ui.backdrop.internal.RuntimeShaderEffect
import top.uxjl.echo.ui.backdrop.isRuntimeShaderSupported

fun BackdropEffectScope.lens(
    @FloatRange(from = 0.0) refractionHeight: Float,
    @FloatRange(from = 0.0) refractionAmount: Float,
    depthEffect: Boolean = false,
    depthStrength: Float = if (depthEffect) 1f else 0f,
    chromaticAberration: Boolean = false,
    saturation: Float = 1f,
    rimStrength: Float = 0f,
    centerDiffuse: Float = 0f,
    dispersionStrength: Float = 0f
) {
    if (!isRuntimeShaderSupported()) return
    if (refractionHeight <= 0f || refractionAmount <= 0f) return

    if (padding > 0f) {
        padding = (padding - refractionHeight).fastCoerceAtLeast(0f)
    }

    val cornerRadii = cornerRadii
    val effect =
        if (cornerRadii != null) {
            val clampedDisp = dispersionStrength.coerceIn(0f, 0.05f)
            val useDispersion = chromaticAberration && clampedDisp > 0.001f
            val shader =
                if (!useDispersion) {
                    obtainRuntimeShader(
                        "EchoMercuryRefractionC2",
                        RoundedRectRefractionShaderString
                    )
                } else {
                    obtainRuntimeShader(
                        "EchoMercuryRefractionDispersionC2",
                        RoundedRectRefractionWithDispersionShaderString
                    )
                }
            val safeHeight = refractionHeight.coerceAtMost(size.minDimension * 0.45f).coerceAtLeast(1f)
            shader.apply {
                setFloatUniform("size", size.width, size.height)
                setFloatUniform("offset", -padding, -padding)
                setFloatUniform("cornerRadii", cornerRadii)
                setFloatUniform("refractionHeight", safeHeight)
                setFloatUniform("refractionAmount", -refractionAmount)
                setFloatUniform("depthEffect", depthStrength.coerceIn(0f, 1f))
                setFloatUniform("saturation", saturation)
                setFloatUniform("rimStrength", rimStrength)
                setFloatUniform("centerDiffuse", centerDiffuse)
                setFloatUniform("densityScale", density)
                if (useDispersion) {
                    setFloatUniform("chromaticAberration", clampedDisp)
                }
            }
            RuntimeShaderEffect(shader, "content")
        } else {
            throwUnsupportedSDFException()
        }
    effect(effect)
}

fun BackdropEffectScope.progressiveVerticalMask(
    @FloatRange(from = 0.0, to = 1.0) fadeStartFraction: Float = 0.55f,
    @FloatRange(from = 0.0, to = 1.0) masterAlpha: Float = 1f
) {
    if (!isRuntimeShaderSupported()) return
    val shader = obtainRuntimeShader(
        "EchoProgressiveVerticalAlphaMask",
        ProgressiveVerticalAlphaMaskShaderString
    )
    shader.apply {
        setFloatUniform("size", size.width, size.height)
        setFloatUniform("offset", -padding, -padding)
        setFloatUniform("fadeStartFrac", fadeStartFraction.coerceIn(0.05f, 0.95f))
        setFloatUniform("masterAlpha", masterAlpha.coerceIn(0f, 1f))
    }
    effect(RuntimeShaderEffect(shader, "content"))
}

private val BackdropEffectScope.cornerRadii: FloatArray?
    get() = when (val shape = shape) {
        is AbsoluteRoundedCornerShape -> {
            val size = size
            val maxRadius = size.minDimension / 2f
            val topLeft = shape.topStart.toPx(size, this)
            val topRight = shape.topEnd.toPx(size, this)
            val bottomRight = shape.bottomEnd.toPx(size, this)
            val bottomLeft = shape.bottomStart.toPx(size, this)
            floatArrayOf(
                topLeft.fastCoerceAtMost(maxRadius),
                topRight.fastCoerceAtMost(maxRadius),
                bottomRight.fastCoerceAtMost(maxRadius),
                bottomLeft.fastCoerceAtMost(maxRadius)
            )
        }

        is CornerBasedShape -> {
            val size = size
            val maxRadius = size.minDimension / 2f
            val isLtr = layoutDirection == LayoutDirection.Ltr
            val topLeft =
                if (isLtr) shape.topStart.toPx(size, this)
                else shape.topEnd.toPx(size, this)
            val topRight =
                if (isLtr) shape.topEnd.toPx(size, this)
                else shape.topStart.toPx(size, this)
            val bottomRight =
                if (isLtr) shape.bottomEnd.toPx(size, this)
                else shape.bottomStart.toPx(size, this)
            val bottomLeft =
                if (isLtr) shape.bottomStart.toPx(size, this)
                else shape.bottomEnd.toPx(size, this)
            floatArrayOf(
                topLeft.fastCoerceAtMost(maxRadius),
                topRight.fastCoerceAtMost(maxRadius),
                bottomRight.fastCoerceAtMost(maxRadius),
                bottomLeft.fastCoerceAtMost(maxRadius)
            )
        }

        else -> null
    }

private fun throwUnsupportedSDFException(): Nothing {
    throw UnsupportedOperationException(
        "Only CornerBasedShape is supported in lens effects."
    )
}
