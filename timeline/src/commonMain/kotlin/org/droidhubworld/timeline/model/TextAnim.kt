package org.droidhubworld.timeline.model

import kotlin.math.max
import kotlin.math.min

/** Ek line ya poore text ka ek pal: opacity, scale, x-khiskav (render px), skew (degree), dhundhlapan (render px); `shown` = kitna likha ja chuka (typewriter). */
data class TextPose(val alpha: Float, val scale: Float = 1f, val dx: Float = 0f, val skew: Float = 0f, val blur: Float = 0f,
    val dy: Float = 0f, val turn: Float = 0f, val shown: Float = 1f)

/** Text card ka animation (Tools/textanim/card.html wala ganit): preview aur export dono yahi use karte hain. */
object TextAnim {
    /** CSS cubic-bezier: x (samay) ke liye y. */
    fun bezier(x1: Float, y1: Float, x2: Float, y2: Float, x: Float): Float {
        if (x <= 0f) return 0f
        if (x >= 1f) return 1f
        fun at(a: Float, b: Float, t: Float) = 3 * (1 - t) * (1 - t) * t * a + 3 * (1 - t) * t * t * b + t * t * t
        var lo = 0f; var hi = 1f
        repeat(24) { val m = (lo + hi) / 2; if (at(x1, x2, m) < x) lo = m else hi = m }
        return at(y1, y2, (lo + hi) / 2)
    }

    private fun lerp(a: Float, b: Float, p: Float) = a + (b - a) * p

    /** Line k kab shuru hoti hai (second). */
    fun delay(k: Int, lineCount: Int, duration: Double): Float {
        val step = min(0.45, (duration - 1.6) / max(1, lineCount)).coerceAtLeast(0.0)
        return (0.1 + k * step).toFloat()
    }

    fun animDuration(anim: String): Float = if (anim == "zin") 0.6f else 0.55f

    /** Line ki entry; `t` = clip ke shuru se second. */
    fun entry(anim: String, t: Float, delay: Float): TextPose {
        val x = (t - delay) / animDuration(anim)
        if (x <= 0f) return TextPose(0f)
        return if (x >= 1f) TextPose(1f) else enter(anim, x)
    }

    /** `x` = entry ka hissa 0..1. */
    fun enter(anim: String, x: Float): TextPose {
        fun ease(a: Float, b: Float) = bezier(.2f, .8f, .2f, 1f, ((x - a) / (b - a)).coerceIn(0f, 1f))
        return when (anim) {
            "zout" -> if (x < .7f) ease(0f, .7f).let { TextPose(it, lerp(.35f, 1.06f, it), blur = lerp(10f, 0f, it)) }
                else ease(.7f, 1f).let { TextPose(1f, lerp(1.06f, 1f, it)) }
            "fl", "fr" -> {
                val d = if (anim == "fl") 1f else -1f
                if (x < .7f) ease(0f, .7f).let { TextPose(it, dx = d * lerp(-700f, 30f, it), skew = d * lerp(18f, -4f, it)) }
                else ease(.7f, 1f).let { TextPose(1f, dx = d * lerp(30f, 0f, it), skew = d * lerp(-4f, 0f, it)) }
            }
            else -> {   // zin
                val o = ease(0f, .6f); TextPose(o, lerp(2.2f, 1f, bezier(.2f, .8f, .2f, 1f, x)), blur = lerp(14f, 0f, o))
            }
        }
    }

    /** Aakhri 0.35s: poora text bada hokar gayab. */
    fun exit(t: Float, duration: Float): TextPose {
        val x = ((t - (duration - .35f)) / .35f).coerceIn(0f, 1f)
        val p = bezier(.42f, 0f, 1f, 1f, x)
        return TextPose(1f - p, 1f + .25f * p, blur = 10f * p)
    }

    /** Text ke peeche halka andhera: pehle 8% me aata, aakhri 9% me jaata (10s se lambi clip me bhi 10s wali jitni hi der). */
    fun scrim(t: Float, duration: Float): Float {
        val fade = minOf(duration, 10f)
        return minOf(t / (.08f * fade), (duration - t) / (.09f * fade)).coerceIn(0f, 1f)
    }
}
