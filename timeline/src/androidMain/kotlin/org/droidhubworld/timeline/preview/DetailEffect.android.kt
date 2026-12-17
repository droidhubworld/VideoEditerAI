package org.droidhubworld.timeline.preview

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect

// sutra `Adjust.curve` wala hi
private const val SHADER = """
uniform shader content;
uniform float highlights; uniform float shadows; uniform float sharpen;
half4 main(float2 p) {
    half4 c = content.eval(p);
    float3 x = c.rgb;
    if (sharpen > 0.0) x += sharpen * 0.6 * (4.0 * x - content.eval(p + float2(1.5, 0.0)).rgb - content.eval(p - float2(1.5, 0.0)).rgb
        - content.eval(p + float2(0.0, 1.5)).rgb - content.eval(p - float2(0.0, 1.5)).rgb);
    x = clamp(x, 0.0, 1.0);
    x += shadows * 0.6 * x * (1.0 - x) * (1.0 - x) + highlights * 0.6 * x * x * (1.0 - x);
    return half4(clamp(x, 0.0, 1.0), c.a);
}
"""

internal actual fun detailEffect(highlights: Float, shadows: Float, sharpen: Float): RenderEffect? {
    if (Build.VERSION.SDK_INT < 33 || (highlights == 0f && shadows == 0f && sharpen == 0f)) return null
    val shader = RuntimeShader(SHADER)
    shader.setFloatUniform("highlights", highlights); shader.setFloatUniform("shadows", shadows); shader.setFloatUniform("sharpen", sharpen)
    return android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
}
