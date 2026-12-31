package org.droidhubworld.timeline.preview

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.RenderEffect
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.Lut

/**
 * Preview me wo sudhaar jo color matrix se nahi hote: highlights / shadows (-1..1); sharpen, softness, glow, grain, retouch (0..1).
 * `unit` = frame ki chhoti bhuja / 1080 (phailav export jaisa rahe), `seed` = daane ka beej (har frame naya). null = kuchh nahi lagana / is platform par nahi.
 */
internal data class Detail(val highlights: Float, val shadows: Float, val sharpen: Float, val softness: Float = 0f, val glow: Float = 0f, val grain: Float = 0f, val retouch: Float = 0f, val clarity: Float = 0f) {
    val none get() = highlights == 0f && shadows == 0f && sharpen == 0f && softness == 0f && glow == 0f && grain == 0f && retouch == 0f && clarity == 0f
    val numbers get() = listOf("highlights" to highlights, "shadows" to shadows, "sharpen" to sharpen, "softness" to softness, "glow" to glow, "grain" to grain, "retouch" to retouch, "clarity" to clarity)
    companion object { fun of(v: (String) -> Float) = Detail(v("highlights"), v("shadows"), v("sharpen"), v("softness"), v("glow"), v("grain"), v("retouch"), v("clarity")) }
}

internal expect fun detailEffect(d: Detail, unit: Float, seed: Float, under: RenderEffect? = null): RenderEffect?

/** Overlay par Sharpen, Clarity, Highlights, Shadows (`Adjust.overDetail`); `unit` = parde ki chhoti bhuja / 1080. null = kuchh nahi. */
internal fun overDetail(adjust: Map<String, Double>, unit: Float): RenderEffect? = org.droidhubworld.timeline.model.Adjust.overDetail(adjust).let { d -> if (d.isEmpty()) null else detailEffect(Detail.of { (d[it] ?: 0.0).toFloat() }, unit, 0f) }
/** Android ke video overlay tak wahi asar. */
val LocalOverDetail = compositionLocalOf<RenderEffect?> { null }

/** `.cube` ka asar (`under` ke baad). */
internal expect fun lutEffect(lut: Lut, under: RenderEffect?): RenderEffect?

/** `Clip.lut` ki file, padhi hui (ek baar); kharab / gayab = null. */
@Composable
internal fun rememberLut(host: TimelineHost, lut: String): Lut? {
    val path = Lut.path(lut)
    val whole by produceState<Lut?>(null, path) { value = if (path.isEmpty()) null else host.readText(path)?.let(Lut::parse) }
    val amount = Lut.amount(lut)
    return remember(whole, amount) { whole?.mixed(amount) }
}

/** Android (AGSL) aur desktop (SkSL) dono ka shader; export wala jodi `DetailShader.kt` (Media3) aur makereel.py `look_filter` me. Sutra `Adjust.curve`. */
internal const val DETAIL_SHADER = """
uniform shader content;
uniform float highlights; uniform float shadows; uniform float sharpen; uniform float softness; uniform float glow; uniform float grain; uniform float retouch; uniform float clarity;
uniform float unit; uniform float seed;
// paardarshi padosi (kata overlay, tasveer ka kinara) ginti me nahi: uski jagah beech wala rang
float3 at(float2 p, float3 own) { half4 q = content.eval(p); return q.a > 0.02 ? float3(q.rgb) / float(q.a) : own; }
float noise(float2 p) { return fract(sin(dot(p, float2(12.9898, 78.233)) + seed * 1.37) * 43758.5453); }
float skin(float3 c) {
    float cb = -0.169 * c.r - 0.331 * c.g + 0.5 * c.b; float cr = 0.5 * c.r - 0.419 * c.g - 0.081 * c.b;
    return smoothstep(0.02, 0.06, cr) * (1.0 - smoothstep(0.17, 0.23, cr)) * (1.0 - smoothstep(-0.02, 0.03, cb)) * smoothstep(-0.26, -0.2, cb);
}
half4 main(float2 p) {
    half4 c = content.eval(p);
    if (c.a <= 0.0) return c;
    float3 x = float3(c.rgb) / float(c.a); float3 own = x;
    if (retouch > 0.0 || softness > 0.0 || glow > 0.0 || clarity != 0.0) {
        float3 near3 = x; float3 smooth3 = x; float weight = 1.0; float3 wide = x; float3 lit = max(x - 0.5, 0.0);
        for (int i = 0; i < 16; i++) {
            float a = float(i) * 2.39996; float r = sqrt((float(i) + 0.5) / 16.0);
            float2 d = float2(cos(a), sin(a)) * r;
            if (retouch > 0.0) { float3 s = at(p + d * 9.0 * unit, own); float w = exp(-dot(s - x, s - x) * 90.0); smooth3 += s * w; weight += w; }
            if (softness > 0.0) wide += at(p + d * 14.0 * softness * unit, own);
            if (clarity != 0.0) near3 += at(p + d * 30.0 * unit, own);
            if (glow > 0.0) lit += max(at(p + d * 36.0 * unit, own) - 0.5, 0.0) + max(at(p + d * 16.0 * unit, own) - 0.5, 0.0);
        }
        if (retouch > 0.0) x = mix(x, smooth3 / weight, skin(x) * retouch);
        if (softness > 0.0) x = mix(x, wide / 17.0, min(1.0, softness * 1.5));
        if (clarity != 0.0) x += clarity * 0.9 * (x - near3 / 17.0) * 4.0 * x * (1.0 - x);
        if (glow > 0.0) x = 1.0 - (1.0 - x) * (1.0 - clamp(lit / 33.0 * 2.0 * glow, 0.0, 1.0));
    }
    if (sharpen > 0.0) x += sharpen * 0.6 * (4.0 * x - at(p + float2(1.5, 0.0), own) - at(p - float2(1.5, 0.0), own) - at(p + float2(0.0, 1.5), own) - at(p - float2(0.0, 1.5), own));
    x = clamp(x, 0.0, 1.0);
    x += shadows * 0.6 * x * (1.0 - x) * (1.0 - x) + highlights * 0.6 * x * x * (1.0 - x);
    if (grain > 0.0) x += (noise(floor(p / max(1.0, 1.5 * unit))) - 0.5) * grain * 0.28;
    return half4(half3(clamp(x, 0.0, 1.0)) * c.a, c.a);
}
"""

/** 3D table ek patti me: n tasveerein (neela) saath-saath, har ek n x n. */
internal const val LUT_SHADER = """
uniform shader content;
uniform shader table;
uniform float n;
half4 main(float2 p) {
    half4 c = content.eval(p);
    if (c.a <= 0.0) return c;
    float3 x = clamp(float3(c.rgb) / float(c.a), 0.0, 1.0) * (n - 1.0);
    float b = floor(x.b); float k = x.b - b; float next = min(b + 1.0, n - 1.0);
    half3 lo = table.eval(float2(b * n + x.r + 0.5, x.g + 0.5)).rgb;
    half3 hi = table.eval(float2(next * n + x.r + 0.5, x.g + 0.5)).rgb;
    return half4(mix(lo, hi, half(k)) * c.a, c.a);
}
"""

/** `LUT_SHADER` ki patti ke pixel (ARGB), chaudai n*n, unchai n. */
internal fun lutPixels(lut: Lut) = lut.size.let { n -> IntArray(n * n * n) { i ->
    val x = i % (n * n); val g = i / (n * n); val b = x / n; val r = x % n; val at = (b * n * n + g * n + r) * 3
    fun v(k: Int) = (lut.table[at + k] * 255 + .5f).toInt()
    (0xFF shl 24) or (v(0) shl 16) or (v(1) shl 8) or v(2)
} }
