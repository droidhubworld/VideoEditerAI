package org.droidhubworld.timeline.preview

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import org.droidhubworld.timeline.model.Lut

private fun after(mine: android.graphics.RenderEffect, under: RenderEffect?) =
    (if (under == null) mine else android.graphics.RenderEffect.createChainEffect(mine, under.asAndroidRenderEffect())).asComposeRenderEffect()

internal actual fun detailEffect(d: Detail, unit: Float, seed: Float, under: RenderEffect?): RenderEffect? {
    if (Build.VERSION.SDK_INT < 33 || d.none) return null
    val shader = RuntimeShader(DETAIL_SHADER)
    d.numbers.forEach { (name, v) -> shader.setFloatUniform(name, v) }
    shader.setFloatUniform("unit", unit); shader.setFloatUniform("seed", seed)
    return after(android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "content"), under)
}

internal actual fun lutEffect(lut: Lut, under: RenderEffect?): RenderEffect? {
    if (Build.VERSION.SDK_INT < 33) return null
    val n = lut.size
    val table = Bitmap.createBitmap(lutPixels(lut), n * n, n, Bitmap.Config.ARGB_8888)
    val shader = RuntimeShader(LUT_SHADER)
    shader.setFloatUniform("n", n.toFloat())
    shader.setInputShader("table", BitmapShader(table, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { filterMode = BitmapShader.FILTER_MODE_LINEAR })
    return after(android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "content"), under)
}
