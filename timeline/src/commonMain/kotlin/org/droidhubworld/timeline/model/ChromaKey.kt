package org.droidhubworld.timeline.model

import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Chroma key: `rgb` rang (aur uske aas-paas) paardarshi. Clip / Overlay me "00b140:81" (rang : tezi 0..100).
 * Sutra ffmpeg ke `chromakey` (rangeen) aur `colorkey` (kaala / safed / slaty) jaisa hi, taaki preview,
 * Android export aur makereel.py ek jaisa kaatein.
 */
data class ChromaKey(val rgb: Int, val intensity: Int) {
    val r get() = (rgb shr 16 and 255) / 255f
    val g get() = (rgb shr 8 and 255) / 255f
    val b get() = (rgb and 255) / 255f
    private fun u(r: Float, g: Float, b: Float) = -.148f * r - .289f * g + .437f * b
    private fun v(r: Float, g: Float, b: Float) = .437f * r - .367f * g - .071f * b
    /** Rang feeka hai (U/V lagbhag khali): tab poore RGB ka fasla dekhte hain. */
    val neutral get() = u(r, g, b).let { x -> v(r, g, b).let { y -> sqrt((x * x + y * y) / 2) < .06f } }
    val similarity get() = .01f + intensity / 100f * if (neutral) .5f else .25f
    val blend get() = if (neutral) .08f else .06f

    /** Is pixel ki bachi hui paardarshita: 0 = poora gayab. */
    fun alpha(pr: Float, pg: Float, pb: Float): Float {
        val d = if (neutral) sqrt(((pr - r) * (pr - r) + (pg - g) * (pg - g) + (pb - b) * (pb - b)) / 3)
        else { val du = u(pr, pg, pb) - u(r, g, b); val dv = v(pr, pg, pb) - v(r, g, b); sqrt((du * du + dv * dv) / 2) }
        return ((d - similarity) / blend).coerceIn(0f, 1f)
    }

    /** ARGB pixel (bina premultiply) par lagakar. */
    fun apply(argb: Int): Int {
        val a = (argb ushr 24) * alpha((argb shr 16 and 255) / 255f, (argb shr 8 and 255) / 255f, (argb and 255) / 255f)
        return (a.roundToInt() shl 24) or (argb and 0xffffff)
    }

    val hex get() = rgb.toString(16).padStart(6, '0')
    fun encode() = "$hex:$intensity"

    companion object {
        fun parse(text: String): ChromaKey? {
            val rgb = text.substringBefore(':').takeIf { it.length == 6 }?.toIntOrNull(16) ?: return null
            return ChromaKey(rgb, (text.substringAfter(':', "").toIntOrNull() ?: 50).coerceIn(0, 100))
        }
    }
}
