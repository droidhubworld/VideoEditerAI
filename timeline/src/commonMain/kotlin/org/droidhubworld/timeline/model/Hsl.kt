package org.droidhubworld.timeline.model

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Aath rangon par alag-alag Hue / Saturation / Lightness (-1..1). `adjust` me "hsl0h", "hsl0s", "hsl0l" ... "hsl7l".
 * Teeno jagah (preview, Android export, makereel.py `hsl_filter`) isi hisaab ki 3D table chalti hai.
 */
object Hsl {
    /** Laal, narangi, peela, hara, firozi, neela, baingani, gulabi: rang ke pahiye par jagah (degree). */
    val CENTRES = floatArrayOf(0f, 30f, 60f, 120f, 180f, 230f, 275f, 320f)
    const val SIZE = 25
    /** Vibrance: feeke rang zyada uthein, pehle se gehre kam, twacha kam se kam. */
    const val VIBRANCE = "vibrance"
    fun key(color: Int, what: Char) = "hsl$color$what"
    fun owns(key: String) = key.length == 5 && key.startsWith("hsl") && key[3] in '0'..'7' && key[4] in "hsl"

    /** 24 ank (har rang ke h, s, l); sab shunya ho to null. */
    fun numbers(adjust: Map<String, Double>): FloatArray? = FloatArray(24) { (adjust[key(it / 3, "hsl"[it % 3])] ?: 0.0).toFloat().coerceIn(-1f, 1f) }.takeIf { n -> n.any { it != 0f } }

    private var last: Pair<List<Float>, Lut>? = null
    fun lut(adjust: Map<String, Double>): Lut? {
        val vib = (adjust[VIBRANCE] ?: 0.0).toFloat().coerceIn(-1f, 1f); if (vib == 0f && numbers(adjust) == null) return null
        val n = numbers(adjust) ?: FloatArray(24); val key = n.asList() + vib
        last?.takeIf { it.first == key }?.let { return it.second }
        val t = FloatArray(SIZE * SIZE * SIZE * 3); val c = FloatArray(3)
        for (i in 0 until SIZE * SIZE * SIZE) {
            c[0] = i % SIZE / (SIZE - 1f); c[1] = i / SIZE % SIZE / (SIZE - 1f); c[2] = i / SIZE / SIZE / (SIZE - 1f)
            change(c, n, vib); for (k in 0..2) t[i * 3 + k] = c[k]
        }
        return Lut(SIZE, t).also { last = key to it }
    }

    /** `c` = R, G, B (0..1), wahin badalta hai. */
    fun change(c: FloatArray, n: FloatArray, vib: Float = 0f) {
        val top = max(c[0], max(c[1], c[2])); val low = min(c[0], min(c[1], c[2])); val d = top - low
        if (d < 1e-4f) return   // slaty: koi rang nahi
        var h = 60 * when (top) { c[0] -> ((c[1] - c[2]) / d).let { if (it < 0) it + 6 else it }; c[1] -> (c[2] - c[0]) / d + 2; else -> (c[0] - c[1]) / d + 4 }
        val l = (top + low) / 2; val s = d / (1 - abs(2 * l - 1)).coerceAtLeast(1e-4f)
        var k = 7; for (i in 0 until 7) if (h >= CENTRES[i] && h < CENTRES[i + 1]) k = i
        val a = CENTRES[k]; val b = if (k == 7) 360f else CENTRES[k + 1]; val f = (h - a) / (b - a); val o = (k + 1) % 8
        fun mix(w: Int) = n[k * 3 + w] * (1 - f) + n[o * 3 + w] * f
        val sure = min(1f, d * 4)   // lagbhag slaty rang par asar dheere-dheere
        val skin = 1 - .45f * kotlin.math.exp(-((h - 25) / 22) * ((h - 25) / 22)); val s0 = (s * (1 + mix(1) * sure)).coerceIn(0f, 1f)
        h = (h + mix(0) * 30 * sure + 360) % 360
        val s2 = (s0 * (1 + sure * if (vib > 0) vib * 1.1f * (1 - s0) * skin else vib * .85f * (1 - .5f * s0))).coerceIn(0f, 1f); val l2 = (l + mix(2) * .28f * sure * (1 - abs(2 * l - 1))).coerceIn(0f, 1f)
        val q = (1 - abs(2 * l2 - 1)) * s2; val x = q * (1 - abs(h / 60 % 2 - 1)); val m = l2 - q / 2
        val (r, g, bl) = when ((h / 60).toInt()) { 0 -> Triple(q, x, 0f); 1 -> Triple(x, q, 0f); 2 -> Triple(0f, q, x); 3 -> Triple(0f, x, q); 4 -> Triple(x, 0f, q); else -> Triple(q, 0f, x) }
        c[0] = (r + m).coerceIn(0f, 1f); c[1] = (g + m).coerceIn(0f, 1f); c[2] = (bl + m).coerceIn(0f, 1f)
    }
}
