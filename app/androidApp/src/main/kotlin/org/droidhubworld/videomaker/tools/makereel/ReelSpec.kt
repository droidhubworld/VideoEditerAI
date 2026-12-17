package org.droidhubworld.videomaker.tools.makereel

import kotlinx.serialization.json.*

data class SpecLine(val text: String, val size: Int, val color: String, val anim: String, val rule: Boolean = false)

data class SpecScene(val video: String, val start: Double, val speed: Double, val motion: String, val duration: Double, val lines: List<SpecLine>,
                     val volume: Double = 1.0, val filter: String = "", val transition: String = "")

/** reel.json (makereel.py wala hi roop). */
data class ReelSpec(val format: String, val raw: String, val music: String?, val scenes: List<SpecScene>) {
    val width: Int get() = if (format == "16:9") 1920 else 1080
    val height: Int get() = if (format == "16:9") 1080 else 1920

    companion object {
        fun parse(text: String): ReelSpec {
            val o = Json.parseToJsonElement(text).jsonObject
            fun JsonObject.str(k: String) = (this[k] as? JsonPrimitive)?.contentOrNull
            fun JsonObject.num(k: String) = (this[k] as? JsonPrimitive)?.doubleOrNull
            val scenes = o["scenes"]?.jsonArray.orEmpty().map { e ->
                val s = e.jsonObject
                SpecScene(
                    s.str("video").orEmpty(), maxOf(0.0, s.num("start") ?: 0.0), (s.num("speed") ?: 1.0).coerceIn(0.25, 4.0),
                    s.str("motion") ?: "in", (s.num("duration") ?: 3.0).coerceIn(0.5, 60.0),
                    s["lines"]?.jsonArray.orEmpty().map { it.jsonObject }.map { l ->
                        SpecLine(l.str("text").orEmpty(), (l.num("size") ?: 90.0).toInt(), l.str("color") ?: "white", l.str("anim") ?: "zin",
                            (l["rule"] as? JsonPrimitive)?.booleanOrNull == true)
                    }.filter { it.text.isNotEmpty() || it.rule },
                    (s.num("volume") ?: 1.0).coerceIn(0.0, 1.0), s.str("filter").orEmpty(), s.str("transition").orEmpty(),
                )
            }
            return ReelSpec(o.str("format") ?: "9:16", o.str("raw").orEmpty(), o.str("music")?.takeIf { it.isNotBlank() }, scenes)
        }
    }
}

/** Ek line ya poore stage ka ek pal: opacity, scale, x-khiskav (px), skew (degree), dhundhlapan (px). */
data class Pose(val alpha: Float, val scale: Float = 1f, val dx: Float = 0f, val skew: Float = 0f, val blur: Float = 0f)

/** card.html (CSS animation) aur makereel.py (zoompan) ka wahi ganit. */
object CardAnim {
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
        val step = minOf(0.45, (duration - 1.6) / maxOf(1, lineCount)).coerceAtLeast(0.0)
        return (0.1 + k * step).toFloat()
    }

    fun animDuration(anim: String): Float = if (anim == "zin") 0.6f else 0.55f

    /** Line ki entry; `t` = scene ke shuru se second. */
    fun entry(anim: String, t: Float, delay: Float): Pose {
        val x = (t - delay) / animDuration(anim)
        if (x <= 0f) return Pose(0f)
        if (x >= 1f) return Pose(1f)
        fun ease(a: Float, b: Float) = bezier(.2f, .8f, .2f, 1f, ((x - a) / (b - a)).coerceIn(0f, 1f))
        return when (anim) {
            "zout" -> if (x < .7f) ease(0f, .7f).let { Pose(it, lerp(.35f, 1.06f, it), blur = lerp(10f, 0f, it)) }
                else ease(.7f, 1f).let { Pose(1f, lerp(1.06f, 1f, it)) }
            "fl", "fr" -> {
                val d = if (anim == "fl") 1f else -1f
                if (x < .7f) ease(0f, .7f).let { Pose(it, dx = d * lerp(-700f, 30f, it), skew = d * lerp(18f, -4f, it)) }
                else ease(.7f, 1f).let { Pose(1f, dx = d * lerp(30f, 0f, it), skew = d * lerp(-4f, 0f, it)) }
            }
            else -> {   // zin
                val o = ease(0f, .6f); Pose(o, lerp(2.2f, 1f, bezier(.2f, .8f, .2f, 1f, x)), blur = lerp(14f, 0f, o))
            }
        }
    }

    /** Aakhri 0.35s: poora text bada hokar gayab. */
    fun exit(t: Float, duration: Float): Pose {
        val x = ((t - (duration - .35f)) / .35f).coerceIn(0f, 1f)
        val p = bezier(.42f, 0f, 1f, 1f, x)
        return Pose(1f - p, 1f + .25f * p, blur = 10f * p)
    }

    /** Text ke peeche halka andhera: pehle 8% me aata, aakhri 9% me jaata. */
    fun scrim(t: Float, duration: Float): Float {
        val x = (t / duration).coerceIn(0f, 1f)
        return if (x < .08f) x / .08f else if (x > .91f) (1f - x) / .09f else 1f
    }

    /** Zoom aur crop ki jagah (xFrac/yFrac 0..1) `motion` ke hisaab se; `p` = scene ka hissa 0..1, `t` second. */
    fun camera(motion: String, p: Float, t: Float): Triple<Float, Float, Float> {
        val punch = .15f * maxOf(0f, 1f - t * 30f / 8f)   // cut par chhota sa jhatka
        return when (motion) {
            "in" -> Triple(1.05f + .10f * p + punch, .5f, .5f)
            "out" -> Triple(1.17f - .10f * p + punch, .5f, .5f)
            "left" -> Triple(1.14f + punch, 1f - p, .5f)
            "right" -> Triple(1.14f + punch, p, .5f)
            else -> Triple(1.1f, .5f, .5f)
        }
    }
}
