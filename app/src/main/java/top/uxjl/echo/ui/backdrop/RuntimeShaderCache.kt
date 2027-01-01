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

package top.uxjl.echo.ui.backdrop

import android.os.Build
import java.util.concurrent.ConcurrentHashMap

sealed interface RuntimeShaderCache {
    fun obtainRuntimeShader(key: String, string: String): RuntimeShader
}

internal object GlobalRuntimeShaderCache {
    private val sharedShaders = ConcurrentHashMap<String, RuntimeShader>()

    fun obtain(key: String, string: String): RuntimeShader {
        val cacheKey = "$key:${string.hashCode()}"
        return sharedShaders.getOrPut(cacheKey) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                RuntimeShader(string)
            } else {
                error("RuntimeShader requires Android 13 (API 33)+")
            }
        }
    }
}

internal class RuntimeShaderCacheImpl : RuntimeShaderCache {
    override fun obtainRuntimeShader(key: String, string: String): RuntimeShader {
        return GlobalRuntimeShaderCache.obtain(key, string)
    }

    fun clear() {
        // Shared process-wide cache stays warm across detach/reattach.
    }
}
