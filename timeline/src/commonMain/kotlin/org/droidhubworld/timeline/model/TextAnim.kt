package org.droidhubworld.timeline.model

import kotlin.math.max
import kotlin.math.min

/** Ek line ya poore text ka ek pal: opacity, scale, x-khiskav (render px), skew (degree), dhundhlapan (render px); `shown` = kitna likha ja chuka (typewriter). */
data class TextPose(val alpha: Float, val scale: Float = 1f, val dx: Float = 0f, val skew: Float = 0f, val blur: Float = 0f,
    val dy: Float = 0f, val turn: Float = 0f, val shown: Float = 1f,
    /** Sirf chaudai ka guna; `cut` = kitna hissa khula (baayen se, - = daayen se); `mask` = apne dabbe ke bahar na dikhe. */
    val wide: Float = 1f, val cut: Float = 1f, val mask: Boolean = false)

/** Ek pal ka poora hisaab: `all` = sajavat samet sab, `ink` = sirf likhai, `spell` = akshar-akshar, `since` / `left` = sajavat ka samay. */
data class TextMove(val all: TextPose, val ink: TextPose = TextPose(1f), val spell: Spell? = null, val since: Float = 1e6f, val left: Float = 1e6f)

/** Akshar-akshar (ya shabd-shabd) ki harkat: aana `p` (0..1), jaana `q` (0..1), baar-baar `loop` ka samay `t`. */
data class Spell(val come: String, val p: Float, val go: String, val q: Float, val loop: String, val t: Float) {
    /** Akshar `k` (kul `n`), shabd `w` (kul `m`) ka roop; dx, dy akshar ki unchai ke hisse me. */
    fun at(k: Int, n: Int, w: Int, m: Int): TextPose {
        val a = part(come, p, k, n, w, m); val b = part(go, 1 - q, k, n, w, m); val c = beat(k)
        return TextPose(a.alpha * b.alpha, a.scale * b.scale, a.dx + b.dx, dy = a.dy + b.dy + c, turn = a.turn - b.turn, wide = a.wide * b.wide)
    }
    private fun beat(k: Int): Float = when (loop) {
        "l_wave" -> .1f * kotlin.math.sin(6.2832 * (t * .9 - k * .12)).toFloat()
        "l_jump" -> -.24f * max(0f, kotlin.math.sin(6.2832 * t * .8 - k * .5).toFloat()).let { it * it }
        else -> 0f
    }
    private fun part(kind: String, p: Float, k: Int, n: Int, w: Int, m: Int): TextPose {
        if (p >= 1f || !TextRich.spelled(kind)) return TextPose(1f)
        val long = .45f; val words = kind[0] == 'w'
        val turn = if (kind == "l_shuffle") TextArt.chance(k, 21) else if (words) w / max(1f, m - 1f) else k / max(1f, n - 1f)
        val x = if (kind == "l_track") p.coerceIn(0f, 1f) else ((p - (1 - long) * turn) / long).coerceIn(0f, 1f)
        val rest = (1 - x) * (1 - x) * (1 - x); val soft = 1 - rest; val back = if (x <= 0f) 0f else 1 + 2.7f * (x - 1) * (x - 1) * (x - 1) + 1.7f * (x - 1) * (x - 1)
        val quick = min(1f, x * 2.2f)
        return when (kind.drop(2)) {
            "up" -> TextPose(quick, dy = .7f * rest)
            "down" -> TextPose(quick, dy = -.7f * rest)
            "left" -> TextPose(quick, dx = -.9f * rest)
            "right" -> TextPose(quick, dx = .9f * rest)
            "pop" -> TextPose(min(1f, x * 8), back)
            "drop" -> TextPose(min(1f, x * 6), dy = -1.6f * (1 - Ease.at("bounce", x.toDouble()).toFloat()))
            "spin" -> TextPose(quick, soft, turn = -180 * rest)
            "flip" -> TextPose(min(1f, x * 6), wide = back)
            "zoom" -> TextPose(quick, 1 + 1.8f * rest)
            "swing" -> TextPose(min(1f, x * 5), turn = 60 * (1 - x) * kotlin.math.cos(9f * x))
            "track" -> TextPose(x, dx = (k - (n - 1) / 2f) * .22f * rest)
            else -> TextPose(x)   // fade, shuffle
        }
    }
}

/**
 * Text jo lagataar chalta aur dohrata rahe (`l_roll` = gol parde par, beech me chhota aur kinaron par bada; `l_tape` = seedha). Har akshar kahan-kahan dikhe.
 * Preview, Android export aur `textanim/rich.js` (`rollAt`) me yahi ganit.
 */
object TextRoll {
    fun has(loop: String) = loop == "l_roll" || loop == "l_tape"
    /** Ek second me aadhi screen ka itna hissa, daayin or. */
    const val SPEED = .8f
    /** `x` = akshar ka beech (text ke beech se), `period` = ek dohrav, `half` = aadhi screen. (kitna khiske, kitna bada). */
    fun places(loop: String, x: Float, period: Float, half: Float, t: Float): List<Pair<Float, Float>> {
        if (period <= 1f) return listOf(0f to 1f)
        val round = loop == "l_roll"; val far = half * if (round) 1.55f else 2.3f; val at = x + SPEED * half * t
        var c = at - kotlin.math.floor((at + far) / period) * period; val out = ArrayList<Pair<Float, Float>>()
        while (c <= far) { val u = c / half; out += if (round) half * (.62f * u + .1833f * u * u * u) - x to .62f + .55f * u * u else c - x to 1f; c += period }
        return out
    }
}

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
