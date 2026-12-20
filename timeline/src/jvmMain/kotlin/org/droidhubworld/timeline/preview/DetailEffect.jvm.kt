package org.droidhubworld.timeline.preview

import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.RuntimeEffect
import org.jetbrains.skia.RuntimeShaderBuilder

// DetailEffect.android.kt wala hi shader
private val effect by lazy {
    RuntimeEffect.makeForShader("""
uniform shader content;
uniform float highlights; uniform float shadows; uniform float sharpen;
half4 main(float2 p) {
    half4 c = content.eval(p);
    float3 x = float3(c.rgb);
    if (sharpen > 0.0) x += sharpen * 0.6 * (4.0 * x - float3(content.eval(p + float2(1.5, 0.0)).rgb) - float3(content.eval(p - float2(1.5, 0.0)).rgb)
        - float3(content.eval(p + float2(0.0, 1.5)).rgb) - float3(content.eval(p - float2(0.0, 1.5)).rgb));
    x = clamp(x, 0.0, 1.0);
    x += shadows * 0.6 * x * (1.0 - x) * (1.0 - x) + highlights * 0.6 * x * x * (1.0 - x);
    return half4(half3(clamp(x, 0.0, 1.0)), c.a);
}
""")
}

internal actual fun detailEffect(highlights: Float, shadows: Float, sharpen: Float): RenderEffect? {
    if (highlights == 0f && shadows == 0f && sharpen == 0f) return null
    return runCatching {
        val builder = RuntimeShaderBuilder(effect)
        builder.uniform("highlights", highlights); builder.uniform("shadows", shadows); builder.uniform("sharpen", sharpen)
        ImageFilter.makeRuntimeShader(builder, "content", null).asComposeRenderEffect()
    }.getOrNull()
}
