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

import android.os.Build
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import top.uxjl.echo.ui.backdrop.BackdropEffectScope
import top.uxjl.echo.ui.backdrop.RuntimeShader
import top.uxjl.echo.ui.backdrop.internal.RuntimeShaderEffect
import top.uxjl.echo.ui.backdrop.internal.chain
import top.uxjl.echo.ui.backdrop.isRenderEffectSupported
import top.uxjl.echo.ui.backdrop.isRuntimeShaderSupported

fun BackdropEffectScope.effect(effect: RenderEffect) {
    if (!isRenderEffectSupported()) return
    renderEffect = renderEffect.chain(effect)
}

fun BackdropEffectScope.effect(effect: android.graphics.RenderEffect) {
    if (!isRenderEffectSupported()) return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        renderEffect = renderEffect.chain(effect.asComposeRenderEffect())
    }
}

fun BackdropEffectScope.runtimeShaderEffect(
    key: String,
    shaderString: String,
    uniformShaderName: String,
    block: RuntimeShader.() -> Unit
) {
    if (!isRuntimeShaderSupported()) return
    val effect =
        RuntimeShaderEffect(
            runtimeShader = obtainRuntimeShader(key, shaderString).apply(block),
            uniformShaderName = uniformShaderName
        )
    renderEffect = renderEffect.chain(effect)
}
