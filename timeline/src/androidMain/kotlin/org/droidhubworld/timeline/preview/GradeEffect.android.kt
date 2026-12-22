package org.droidhubworld.timeline.preview

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Color
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect

// table = 256x1 tasveer: har channel apne ank se
private const val SHADER = """
uniform shader content;
uniform shader table;
half4 main(float2 p) {
    half4 c = content.eval(p);
    if (c.a <= 0.0) return c;
    float3 x = clamp(c.rgb / c.a, 0.0, 1.0) * 255.0 + 0.5;
    return half4(half3(table.eval(float2(x.r, 0.5)).r, table.eval(float2(x.g, 0.5)).g, table.eval(float2(x.b, 0.5)).b) * c.a, c.a);
}
"""

internal actual fun gradeEffect(table: List<FloatArray>, under: RenderEffect?): RenderEffect? {
    if (Build.VERSION.SDK_INT < 33) return null
    val (r, g, b) = table
    fun v(t: FloatArray, i: Int) = (t[i * (t.size - 1) / 255] * 255 + .5f).toInt()
    val line = Bitmap.createBitmap(IntArray(256) { Color.rgb(v(r, it), v(g, it), v(b, it)) }, 256, 1, Bitmap.Config.ARGB_8888)
    val shader = RuntimeShader(SHADER)
    shader.setInputShader("table", BitmapShader(line, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP))
    val mine = android.graphics.RenderEffect.createRuntimeShaderEffect(shader, "content")
    return (if (under == null) mine else android.graphics.RenderEffect.createChainEffect(mine, under.asAndroidRenderEffect())).asComposeRenderEffect()
}
