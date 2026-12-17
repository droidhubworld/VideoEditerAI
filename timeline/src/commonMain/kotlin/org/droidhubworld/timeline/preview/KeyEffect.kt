package org.droidhubworld.timeline.preview

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RenderEffect
import org.droidhubworld.timeline.model.ChromaKey

// `ChromaKey.alpha` wala hi sutra (AGSL / SkSL dono me chalta hai); nikalta rang premultiplied
internal const val KEY_SHADER = """
uniform shader content;
uniform float3 key; uniform float sim; uniform float blend; uniform float neutral;
float2 uv(float3 c) { return float2(dot(c, float3(-0.148, -0.289, 0.437)), dot(c, float3(0.437, -0.367, -0.071))); }
half4 main(float2 p) {
    half4 c = content.eval(p);
    float3 x = float3(c.rgb) / max(float(c.a), 0.0001);
    float d;
    if (neutral > 0.5) { float3 n = x - key; d = sqrt(dot(n, n) / 3.0); }
    else { float2 n = uv(x) - uv(key); d = sqrt(dot(n, n) / 2.0); }
    float a = clamp((d - sim) / blend, 0.0, 1.0);
    return c * half(a);
}
"""

/** Preview me chroma key. null = is platform / Android version par live nahi dikhta (export me lagta hai). */
internal expect fun keyEffect(key: ChromaKey): RenderEffect?

/** Jahan shader nahi (Android 12 aur neeche) wahan rang kati hui nakal; warna wahi tasveer. */
internal expect fun keyedCopy(image: ImageBitmap, key: ChromaKey): ImageBitmap

/** Safed tasveer jiska alpha diya hua (mask). */
internal expect fun alphaBitmap(width: Int, height: Int, alpha: IntArray): ImageBitmap
