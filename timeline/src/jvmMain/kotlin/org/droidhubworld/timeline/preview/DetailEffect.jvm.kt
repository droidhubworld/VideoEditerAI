package org.droidhubworld.timeline.preview

import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.skiaImageFilter
import org.droidhubworld.timeline.model.Lut
import org.jetbrains.skia.*

private val effect by lazy { RuntimeEffect.makeForShader(DETAIL_SHADER) }
private val lutShader by lazy { RuntimeEffect.makeForShader(LUT_SHADER) }

internal actual fun detailEffect(d: Detail, unit: Float, seed: Float, under: RenderEffect?): RenderEffect? {
    if (d.none) return null
    return runCatching {
        val builder = RuntimeShaderBuilder(effect)
        d.numbers.forEach { (name, v) -> builder.uniform(name, v) }
        builder.uniform("unit", unit); builder.uniform("seed", seed)
        ImageFilter.makeRuntimeShader(builder, "content", under?.skiaImageFilter).asComposeRenderEffect()
    }.getOrNull()
}

internal actual fun lutEffect(lut: Lut, under: RenderEffect?): RenderEffect? = runCatching {
    val n = lut.size
    val map = Bitmap().apply { allocPixels(ImageInfo(n * n, n, ColorType.BGRA_8888, ColorAlphaType.OPAQUE)) }
    map.installPixels(lutPixels(lut).let { p -> ByteArray(p.size * 4) { (p[it / 4] shr (it % 4 * 8)).toByte() } })
    val builder = RuntimeShaderBuilder(lutShader)
    builder.uniform("n", n.toFloat())
    builder.child("table", Image.makeFromBitmap(map).makeShader(FilterTileMode.CLAMP, FilterTileMode.CLAMP, SamplingMode.LINEAR))
    ImageFilter.makeRuntimeShader(builder, "content", under?.skiaImageFilter).asComposeRenderEffect()
}.getOrNull()
