package org.droidhubworld.timeline.preview

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RenderEffect
import org.droidhubworld.timeline.model.ChromaKey

// `ChromaKey.alpha` wala hi sutra (AGSL / SkSL dono me chalta hai); nikalta rang premultiplied
internal const val KEY_SHADER = """
uniform shader content;
uniform float3 key; uniform float sim; uniform float blend; uniform float neutral; uniform float3 spill;
float2 uv(float3 c) { return float2(dot(c, float3(-0.148, -0.289, 0.437)), dot(c, float3(0.437, -0.367, -0.071))); }
half4 main(float2 p) {
    half4 c = content.eval(p);
    float3 x = float3(c.rgb) / max(float(c.a), 0.0001);
    float d;
    if (neutral > 0.5) { float3 n = x - key; d = sqrt(dot(n, n) / 3.0); }
    else { float2 n = uv(x) - uv(key); d = sqrt(dot(n, n) / 2.0); }
    float a = clamp((d - sim) / blend, 0.0, 1.0);
    float amount = spill.x + spill.y + spill.z;
    if (amount > 0.0) {
        float dom = dot(x, spill) / amount;
        float oth = (x.x + x.y + x.z - dom) / 2.0;
        x = clamp(x - spill * max(dom - oth, 0.0), 0.0, 1.0);
    }
    return half4(half3(x) * half(c.a * a), c.a * a);
}
"""

/** Preview me chroma key. null = is platform / Android version par live nahi dikhta (export me lagta hai). */
internal expect fun keyEffect(key: ChromaKey): RenderEffect?

/** Jahan shader nahi (Android 12 aur neeche) wahan rang kati hui nakal; warna wahi tasveer. */
internal expect fun keyedCopy(image: ImageBitmap, key: ChromaKey): ImageBitmap

/** Safed tasveer jiska alpha diya hua (mask). */
internal expect fun alphaBitmap(width: Int, height: Int, alpha: IntArray): ImageBitmap

/** Tasveer ki PNG file ke bytes. */
internal expect fun pngBytes(image: ImageBitmap): ByteArray
