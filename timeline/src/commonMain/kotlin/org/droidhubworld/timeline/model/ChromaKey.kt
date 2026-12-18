package org.droidhubworld.timeline.model

import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Chroma key: `rgb` rang (aur uske aas-paas) paardarshi. Clip / Overlay me "00b140:81" (rang : tezi 0..100).
 * Sutra ffmpeg ke `chromakey` (rangeen) aur `colorkey` (kaala / safed / slaty) jaisa hi, taaki preview,
 * Android export aur makereel.py ek jaisa kaatein.
 */
data class ChromaKey(
    val rgb: Int, val intensity: Int,
    val sensitivity: Int = 30,   // 0..100: kate / bache hisse ke beech ka dhal (neeche blend)
    val reflection: Int = 0,     // 0..100: peechhe ke rang ka jhalak (spill) kam karo
    val edgeBlur: Int = 0,       // 0..100: kinare naram
    val thickness: Int = 0,      // -10..10: kinara patla (-) / moota (+)
) {
    val r get() = (rgb shr 16 and 255) / 255f
    val g get() = (rgb shr 8 and 255) / 255f
    val b get() = (rgb and 255) / 255f
    private fun u(r: Float, g: Float, b: Float) = -.148f * r - .289f * g + .437f * b
    private fun v(r: Float, g: Float, b: Float) = .437f * r - .367f * g - .071f * b
    /** Rang feeka hai (U/V lagbhag khali): tab poore RGB ka fasla dekhte hain. */
    val neutral get() = u(r, g, b).let { x -> v(r, g, b).let { y -> sqrt((x * x + y * y) / 2) < .06f } }
    val similarity get() = maxOf(.005f, .01f + intensity / 100f * (if (neutral) .5f else .25f) - thickness * .01f)
    val blend get() = (if (neutral) .04f else .02f) + sensitivity * .00133f + edgeBlur * .0015f

    /** Despill: kunji rang ka sabse tez channel (one-hot) * matra; kuch nahi to (0,0,0). */
    val spill: FloatArray get() {
        val out = FloatArray(3)
        if (neutral || reflection <= 0) return out
        val c = floatArrayOf(r, g, b)
        out[c.indices.maxByOrNull { c[it] } ?: 0] = reflection / 100f
        return out
    }

    /** Is pixel ki bachi hui paardarshita: 0 = poora gayab. */
    fun alpha(pr: Float, pg: Float, pb: Float): Float {
        val d = if (neutral) sqrt(((pr - r) * (pr - r) + (pg - g) * (pg - g) + (pb - b) * (pb - b)) / 3)
        else { val du = u(pr, pg, pb) - u(r, g, b); val dv = v(pr, pg, pb) - v(r, g, b); sqrt((du * du + dv * dv) / 2) }
        return ((d - similarity) / blend).coerceIn(0f, 1f)
    }

    /** ARGB pixel (bina premultiply) par lagakar. */
    fun apply(argb: Int): Int {
        val pr = (argb shr 16 and 255) / 255f; val pg = (argb shr 8 and 255) / 255f; val pb = (argb and 255) / 255f
        val a = (argb ushr 24) * alpha(pr, pg, pb)
        val s = spill
        val amount = s[0] + s[1] + s[2]
        if (amount == 0f) return (a.roundToInt() shl 24) or (argb and 0xffffff)
        val c = floatArrayOf(pr, pg, pb)
        val k = if (s[0] > 0) 0 else if (s[1] > 0) 1 else 2
        val other = (pr + pg + pb - c[k]) / 2
        c[k] = (c[k] - maxOf(c[k] - other, 0f) * amount).coerceIn(0f, 1f)
        return (a.roundToInt() shl 24) or ((c[0] * 255).roundToInt() shl 16) or ((c[1] * 255).roundToInt() shl 8) or (c[2] * 255).roundToInt()
    }

    val hex get() = rgb.toString(16).padStart(6, '0')
    /** "rrggbb:tezi" (purani file jaisa) ya "rrggbb:tezi:sens:jhalak:naram:moota" jab baaki badle ho. */
    fun encode() = if (sensitivity == 30 && reflection == 0 && edgeBlur == 0 && thickness == 0) "$hex:$intensity" else "$hex:$intensity:$sensitivity:$reflection:$edgeBlur:$thickness"

    companion object {
        fun parse(text: String): ChromaKey? {
            val rgb = text.substringBefore(':').takeIf { it.length == 6 }?.toIntOrNull(16) ?: return null
            val n = text.split(':').drop(1).map { it.toIntOrNull() }
            return ChromaKey(rgb, (n.getOrNull(0) ?: 50).coerceIn(0, 100), (n.getOrNull(1) ?: 30).coerceIn(0, 100), (n.getOrNull(2) ?: 0).coerceIn(0, 100),
                (n.getOrNull(3) ?: 0).coerceIn(0, 100), (n.getOrNull(4) ?: 0).coerceIn(-10, 10))
        }
    }
}
