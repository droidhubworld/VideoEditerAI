package org.droidhubworld.timeline.preview

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asSkiaBitmap
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder
import org.jetbrains.skia.SamplingMode

private val effect by lazy { RuntimeEffect.makeForShader(bodySksl()) }

internal actual fun bodyEffect(kind: Int, seconds: Float, width: Float, height: Float, strength: Float, matte: ImageBitmap): RenderEffect? {
    if (kind <= 0 || width < 1f || height < 1f) return null
    return runCatching {
        val (cx, cy) = matteCover(matte, width, height)
        val builder = RuntimeShaderBuilder(effect)
        builder.uniform("uKind", kind.toFloat()); builder.uniform("uTime", seconds); builder.uniform("uMix", strength); builder.uniform("uSize", width, height)
        builder.uniform("uCover", cx, cy); builder.uniform("uMatte", matte.width.toFloat(), matte.height.toFloat())
        builder.child("matte", matte.asSkiaBitmap().makeShader(FilterTileMode.CLAMP, FilterTileMode.CLAMP, SamplingMode.LINEAR))
        ImageFilter.makeRuntimeShader(builder, "content", null).asComposeRenderEffect()
    }.getOrNull()
}
