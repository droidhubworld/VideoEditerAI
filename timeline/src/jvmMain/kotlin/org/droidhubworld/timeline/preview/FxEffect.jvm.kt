package org.droidhubworld.timeline.preview

import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder

private val effect by lazy { RuntimeEffect.makeForShader(fxSksl()) }

internal actual fun fxEffect(kind: Int, seconds: Float, width: Float, height: Float, strength: Float): RenderEffect? {
    if (kind <= 0 || width < 1f || height < 1f) return null
    return runCatching {
        val builder = RuntimeShaderBuilder(effect)
        builder.uniform("uKind", kind.toFloat()); builder.uniform("uTime", seconds); builder.uniform("uMix", strength); builder.uniform("uSize", width, height)
        ImageFilter.makeRuntimeShader(builder, "content", null).asComposeRenderEffect()
    }.getOrNull()
}
