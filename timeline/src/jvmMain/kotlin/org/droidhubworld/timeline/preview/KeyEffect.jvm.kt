package org.droidhubworld.timeline.preview

import androidx.compose.ui.graphics.ImageBitmap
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
    ImageFilter.makeRuntimeShader(builder, "content", null).asComposeRenderEffect()
}.getOrNull()

internal actual fun keyedCopy(image: ImageBitmap, key: ChromaKey): ImageBitmap = image
