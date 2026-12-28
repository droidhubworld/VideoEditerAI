package org.droidhubworld.timeline.preview

import android.graphics.RuntimeShader
import android.os.Build
import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import org.droidhubworld.timeline.model.ChromaKey

internal actual fun keyEffect(key: ChromaKey): RenderEffect? {
    if (Build.VERSION.SDK_INT < 33) return null
    val shader = RuntimeShader(KEY_SHADER)
    shader.setFloatUniform("key", key.r, key.g, key.b)
    shader.setFloatUniform("sim", key.similarity); shader.setFloatUniform("blend", key.blend)
    shader.setFloatUniform("neutral", if (key.neutral) 1f else 0f)
    key.spill.let { shader.setFloatUniform("spill", it[0], it[1], it[2]) }
    return android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
}

internal actual fun keyedCopy(image: ImageBitmap, key: ChromaKey): ImageBitmap {
    if (Build.VERSION.SDK_INT >= 33) return image
    val source = image.asAndroidBitmap()
    val w = source.width; val h = source.height
    val pixels = IntArray(w * h)
    source.getPixels(pixels, 0, w, 0, 0, w, h)
    for (i in pixels.indices) pixels[i] = key.apply(pixels[i])
    return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
}

internal actual fun alphaBitmap(width: Int, height: Int, alpha: IntArray): ImageBitmap =
    Bitmap.createBitmap(IntArray(alpha.size) { (alpha[it] shl 24) or 0xFFFFFF }, width, height, Bitmap.Config.ARGB_8888).asImageBitmap()

internal actual fun pngBytes(image: ImageBitmap): ByteArray = java.io.ByteArrayOutputStream().also { image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
