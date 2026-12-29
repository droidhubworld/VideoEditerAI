package org.droidhubworld.timeline.preview

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.ui.graphics.RenderEffect
import org.droidhubworld.timeline.model.FxPass
import androidx.compose.ui.graphics.asComposeRenderEffect

/** Jo shader is phone par nahi bane; har ek ki wajah ek hi baar log me. */
private val failed = java.util.Collections.synchronizedSet(HashSet<Int>())
/** Shader ek hi baar bane: har frame naya banana dheema tha (tile ki soochi me ek saath kai). `RenderEffect` maan ki apni nakal rakhta hai. Har dhaage ke apne. */
private val made = object : ThreadLocal<HashMap<Int, RuntimeShader>>() { override fun initialValue() = HashMap<Int, RuntimeShader>() }

internal actual fun passEffect(pass: FxPass, width: Float, height: Float): RenderEffect? {
    if (Build.VERSION.SDK_INT < 33 || pass.kind <= 0 || width < 1f || height < 1f) return null
    return runCatching {
        val shader = fxGroup(pass.kind).let { g -> made.get()!!.getOrPut(g) { RuntimeShader(fxSksl(g)) } }
        shader.setFloatUniform("uKind", pass.code); shader.setFloatUniform("uTime", pass.seconds); shader.setFloatUniform("uMix", pass.mix); shader.setFloatUniform("uSize", width * (pass.box?.w?.toFloat() ?: 1f), height * (pass.box?.h?.toFloat() ?: 1f)); shader.setFloatUniform("uAt", width * (pass.box?.x?.toFloat() ?: 0f), height * (pass.box?.y?.toFloat() ?: 0f))
        val m = pass.more
        shader.setFloatUniform("uRow0", m[0], m[1], m[2]); shader.setFloatUniform("uRow1", m[3], m[4], m[5]); shader.setFloatUniform("uRow2", m[6], m[7], m[8])
        if (pass.kind == FxPass.CAMERA) shader.setFloatUniform("uAdd", m[0], m[1], m[2]) else shader.setFloatUniform("uAdd", m[9], m[10], m[11])
        android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
    }.onFailure { if (failed.add(fxGroup(pass.kind))) android.util.Log.e("JugnuFx", "shader ${pass.kind} (group ${fxGroup(pass.kind)}) nahi bana", it) }.getOrNull()
}
