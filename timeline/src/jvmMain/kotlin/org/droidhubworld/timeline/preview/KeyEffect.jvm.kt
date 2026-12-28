package org.droidhubworld.timeline.preview

import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import org.droidhubworld.timeline.model.ChromaKey
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder

private val effect by lazy { RuntimeEffect.makeForShader(KEY_SHADER) }

internal actual fun keyEffect(key: ChromaKey): RenderEffect? = runCatching {
    val builder = RuntimeShaderBuilder(effect)
    builder.uniform("key", key.r, key.g, key.b)
    builder.uniform("sim", key.similarity); builder.uniform("blend", key.blend)
    builder.uniform("neutral", if (key.neutral) 1f else 0f)
    key.spill.let { builder.uniform("spill", it[0], it[1], it[2]) }
    ImageFilter.makeRuntimeShader(builder, "content", null).asComposeRenderEffect()
}.getOrNull()

internal actual fun keyedCopy(image: ImageBitmap, key: ChromaKey): ImageBitmap = image

internal actual fun alphaBitmap(width: Int, height: Int, alpha: IntArray): ImageBitmap {
    val bytes = ByteArray(width * height * 4)
    for (i in alpha.indices) { bytes[i * 4] = -1; bytes[i * 4 + 1] = -1; bytes[i * 4 + 2] = -1; bytes[i * 4 + 3] = alpha[i].toByte() }
    return Image.makeRaster(ImageInfo(width, height, ColorType.BGRA_8888, ColorAlphaType.UNPREMUL), bytes, width * 4).toComposeImageBitmap()
}

internal actual fun pngBytes(image: ImageBitmap): ByteArray = org.jetbrains.skia.Image.makeFromBitmap(image.asSkiaBitmap()).encodeToData(org.jetbrains.skia.EncodedImageFormat.PNG)!!.bytes
