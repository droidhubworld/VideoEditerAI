package org.droidhubworld.timeline.preview

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect

private val source by lazy { fxSksl() }

internal actual fun fxEffect(kind: Int, seconds: Float, width: Float, height: Float, strength: Float): RenderEffect? {
    if (Build.VERSION.SDK_INT < 33 || kind <= 0 || width < 1f || height < 1f) return null
    return runCatching {
        val shader = RuntimeShader(source)
        shader.setFloatUniform("uKind", kind.toFloat()); shader.setFloatUniform("uTime", seconds); shader.setFloatUniform("uMix", strength); shader.setFloatUniform("uSize", width, height)
        android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
    }.getOrNull()
}
