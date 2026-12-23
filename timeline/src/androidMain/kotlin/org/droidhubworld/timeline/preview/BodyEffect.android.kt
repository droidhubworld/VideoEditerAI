package org.droidhubworld.timeline.preview

import android.graphics.BitmapShader
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asComposeRenderEffect

private val source by lazy { bodySksl() }

internal actual fun bodyEffect(kind: Int, seconds: Float, width: Float, height: Float, strength: Float, matte: ImageBitmap): RenderEffect? {
    if (Build.VERSION.SDK_INT < 33 || kind <= 0 || width < 1f || height < 1f) return null
    return runCatching {
        val (cx, cy) = matteCover(matte, width, height)
        val shader = RuntimeShader(source)
        shader.setFloatUniform("uKind", kind.toFloat()); shader.setFloatUniform("uTime", seconds); shader.setFloatUniform("uMix", strength); shader.setFloatUniform("uSize", width, height)
        shader.setFloatUniform("uCover", cx, cy); shader.setFloatUniform("uMatte", matte.width.toFloat(), matte.height.toFloat())
        shader.setInputShader("matte", BitmapShader(matte.asAndroidBitmap(), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { filterMode = BitmapShader.FILTER_MODE_LINEAR })
        android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
    }.getOrNull()
}
