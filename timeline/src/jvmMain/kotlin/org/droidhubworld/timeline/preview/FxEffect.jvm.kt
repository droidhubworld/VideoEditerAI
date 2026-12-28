package org.droidhubworld.timeline.preview

import androidx.compose.ui.graphics.RenderEffect
import org.droidhubworld.timeline.model.FxPass
import androidx.compose.ui.graphics.asComposeRenderEffect
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder

private val effects = List(FX_GROUPS) { group -> lazy { RuntimeEffect.makeForShader(fxSksl(group)) } }

internal actual fun passEffect(pass: FxPass, width: Float, height: Float): RenderEffect? {
    if (pass.kind <= 0 || width < 1f || height < 1f) return null
    return runCatching {
        val builder = RuntimeShaderBuilder(effects[fxGroup(pass.kind)].value)
        builder.uniform("uKind", pass.kind.toFloat()); builder.uniform("uTime", pass.seconds); builder.uniform("uMix", pass.mix); builder.uniform("uSize", width, height)
        val m = pass.more
        builder.uniform("uRow0", m[0], m[1], m[2]); builder.uniform("uRow1", m[3], m[4], m[5]); builder.uniform("uRow2", m[6], m[7], m[8])
        if (pass.kind == FxPass.CAMERA) builder.uniform("uAdd", m[0], m[1], m[2]) else builder.uniform("uAdd", m[9], m[10], m[11])
        ImageFilter.makeRuntimeShader(builder, "content", null).asComposeRenderEffect()
    }.getOrNull()
}
