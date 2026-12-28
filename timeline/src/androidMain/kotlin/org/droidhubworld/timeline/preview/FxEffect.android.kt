package org.droidhubworld.timeline.preview

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.ui.graphics.RenderEffect
import org.droidhubworld.timeline.model.FxPass
import androidx.compose.ui.graphics.asComposeRenderEffect

private val sources = List(FX_GROUPS) { group -> lazy { fxSksl(group) } }

internal actual fun passEffect(pass: FxPass, width: Float, height: Float): RenderEffect? {
    if (Build.VERSION.SDK_INT < 33 || pass.kind <= 0 || width < 1f || height < 1f) return null
    return runCatching {
        val shader = RuntimeShader(sources[fxGroup(pass.kind)].value)
        shader.setFloatUniform("uKind", pass.kind.toFloat()); shader.setFloatUniform("uTime", pass.seconds); shader.setFloatUniform("uMix", pass.mix); shader.setFloatUniform("uSize", width, height)
        val m = pass.more
        shader.setFloatUniform("uRow0", m[0], m[1], m[2]); shader.setFloatUniform("uRow1", m[3], m[4], m[5]); shader.setFloatUniform("uRow2", m[6], m[7], m[8])
        if (pass.kind == FxPass.CAMERA) shader.setFloatUniform("uAdd", m[0], m[1], m[2]) else shader.setFloatUniform("uAdd", m[9], m[10], m[11])
        android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
    }.getOrNull()
}
