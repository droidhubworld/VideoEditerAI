package com.jugnuclip.app.tools.makereel

import org.droidhubworld.timeline.model.Voice
import org.droidhubworld.timeline.model.Caption
import kotlinx.serialization.json.*
import org.droidhubworld.timeline.model.TextAnim
import org.droidhubworld.timeline.model.TextPose

/** Ek line ya poore stage ka ek pal. */
typealias Pose = TextPose

data class SpecLine(val text: String, val size: Int, val color: String, val anim: String, val rule: Boolean = false)

data class SpecScene(val video: String, val start: Double, val speed: Double, val motion: String, val duration: Double, val lines: List<SpecLine>,
                     val volume: Double = 1.0, val filter: String = "", val transition: String = "", val transitionSeconds: Double = 0.5,
                     val rotate: Int = 0, val opacity: Double = 1.0, val zoom: Double = 1.0, val panX: Double = 0.5, val panY: Double = 0.5,
                     val brightness: Double = 0.0, val contrast: Double = 0.0, val saturation: Double = 0.0, val warmth: Double = 0.0,
                     val animIn: String = "", val animOut: String = "")

/** reel.json (makereel.py wala hi roop). */
data class SpecPicture(val image: String, val start: Double, val duration: Double, val x: Float, val y: Float, val width: Float)

data class ReelSpec(val format: String, val raw: String, val music: String?, val scenes: List<SpecScene>, val overlays: List<SpecPicture> = emptyList(),
    val captions: List<Caption> = emptyList(), val captionStyle: String = "",
    val voices: List<Voice> = emptyList()) {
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
                    (s.num("volume") ?: 1.0).coerceIn(0.0, 1.0), s.str("filter").orEmpty(), s.str("transition").orEmpty(), s.num("transitionSeconds") ?: 0.5,
                    (((s.num("rotate") ?: 0.0).toInt() / 90 * 90) % 360 + 360) % 360, (s.num("opacity") ?: 1.0).coerceIn(0.0, 1.0),
                    (s.num("zoom") ?: 1.0).coerceIn(1.0, 4.0), (s.num("panX") ?: 0.5).coerceIn(0.0, 1.0), (s.num("panY") ?: 0.5).coerceIn(0.0, 1.0),
                    (s.num("brightness") ?: 0.0).coerceIn(-1.0, 1.0), (s.num("contrast") ?: 0.0).coerceIn(-1.0, 1.0),
                    (s.num("saturation") ?: 0.0).coerceIn(-1.0, 1.0), (s.num("warmth") ?: 0.0).coerceIn(-1.0, 1.0),
                    s.str("animIn").orEmpty(), s.str("animOut").orEmpty(),
                )
            }
            val overlays = o["overlays"]?.jsonArray.orEmpty().map { it.jsonObject }.sortedBy { it.num("lane") ?: 0.0 }.mapNotNull { p ->   // upar wali patti baad me bane
                if (p.str("hidden") == "true") return@mapNotNull null
                SpecPicture(p.str("image")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null, p.num("start") ?: 0.0, p.num("duration") ?: 3.0,
                    (p.num("x") ?: 0.5).toFloat(), (p.num("y") ?: 0.5).toFloat(), (p.num("width") ?: 0.5).toFloat())
            }
            return ReelSpec(o.str("format") ?: "9:16", o.str("raw").orEmpty(), o.str("music")?.takeIf { it.isNotBlank() }, scenes, overlays,
                (o["captions"] as? JsonObject)?.get("lines")?.jsonArray.orEmpty().map { it.jsonObject }.map { Caption(it.num("start") ?: 0.0, it.num("end") ?: 0.0, it.str("text").orEmpty()) },
                (o["captions"] as? JsonObject)?.str("style").orEmpty(),
                o["voices"]?.jsonArray.orEmpty().map { it.jsonObject }.map { Voice(it.str("audio").orEmpty(), it.num("start") ?: 0.0, it.num("duration") ?: 1.0, it.num("volume") ?: 1.0, it.num("from") ?: 0.0) })
        }
    }
}

/** card.html (CSS animation) aur makereel.py (zoompan) ka wahi ganit. Text wala hissa library me (preview bhi wahi use karta hai). */
object CardAnim {
    fun bezier(x1: Float, y1: Float, x2: Float, y2: Float, x: Float) = TextAnim.bezier(x1, y1, x2, y2, x)
    fun delay(k: Int, lineCount: Int, duration: Double) = TextAnim.delay(k, lineCount, duration)
    fun entry(anim: String, t: Float, delay: Float) = TextAnim.entry(anim, t, delay)
    fun exit(t: Float, duration: Float) = TextAnim.exit(t, duration)
    fun scrim(t: Float, duration: Float) = TextAnim.scrim(t, duration)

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
