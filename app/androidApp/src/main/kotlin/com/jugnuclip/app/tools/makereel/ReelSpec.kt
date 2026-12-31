package com.jugnuclip.app.tools.makereel

import org.droidhubworld.timeline.model.Voice
import org.droidhubworld.timeline.model.CropRect
import org.droidhubworld.timeline.model.Cutout
import org.droidhubworld.timeline.model.Effects
import org.droidhubworld.timeline.model.Follow
import org.droidhubworld.timeline.model.Overlay
import org.droidhubworld.timeline.model.isVideo
import org.droidhubworld.timeline.model.Caption
import kotlinx.serialization.json.*
import org.droidhubworld.timeline.model.TextAnim
import org.droidhubworld.timeline.model.Rows
import org.droidhubworld.timeline.model.SpeedCurve
import org.droidhubworld.timeline.model.TextPose
import org.droidhubworld.timeline.model.TimelineModel

/** Ek line ya poore stage ka ek pal. */
typealias Pose = TextPose

data class SpecLine(val text: String, val size: Int, val color: String, val anim: String, val rule: Boolean = false, val look: String = "")

/** Samay poori video ka. */
/** `pivot` = text ka beech (frame ke hisse): keyframe ki dhuri aur mask ka beech. */
data class SpecWord(val line: SpecLine, val start: Double, val duration: Double, val keys: String = "", val mask: String = "", val pivot: Pair<Double, Double> = .5 to .5, val blend: String = "")

data class SpecScene(val video: String, val start: Double, val speed: Double, val motion: String, val duration: Double, val lines: List<SpecLine>,
                     val volume: Double = 1.0, val filter: String = "", val transition: String = "", val transitionSeconds: Double = 0.5,
                     val rotate: Int = 0, val opacity: Double = 1.0, val zoom: Double = 1.0, val panX: Double = 0.5, val panY: Double = 0.5,
                     val adjust: Map<String, Double> = emptyMap(),
                     val animIn: String = "", val animOut: String = "", val crop: CropRect? = null, val chroma: String = "",
                     val fadeIn: Double = 0.0, val fadeOut: Double = 0.0, val curve: String = "",
    val mask: String = "", val keys: String = "", val place: String = "", val grade: String = "", val strength: Double = 1.0, val ease: String = "", val sound: String = "", val animSeconds: Double = 0.5, val transitionAt: String = "", val lut: String = "", val follow: List<Follow.Point> = emptyList()) {
    /** Insaan ka mask chahiye (background hatana ya body effect). */
    val needsMask get() = Cutout.base(chroma) == Cutout.MODE || Effects.body(motion) > 0 && !Cutout.isCustom(chroma)   // brush wale mask pehle se bane hain
    /** Frame chehre ke saath: is scene me lagega ya nahi (`Follow.fits` jaisa). */
    val follows get() = follow.isNotEmpty() && rotate == 0 && crop == null && place.isEmpty() && zoom >= 1
}

/** reel.json (makereel.py wala hi roop). */
data class SpecPicture(val image: String, val start: Double, val duration: Double, val x: Float, val y: Float, val width: Float, val opacity: Float = 1f,
    val filter: String = "", val adjust: Map<String, Double> = emptyMap(), val animIn: String = "", val animOut: String = "",
    val zoom: Double = 1.0, val panX: Double = 0.5, val panY: Double = 0.5,
    val motion: String = "", val from: Double = 0.0, val speed: Double = 1.0, val volume: Double = 1.0, val crop: CropRect? = null,
    val chroma: String = "",
    val fadeIn: Double = 0.0, val fadeOut: Double = 0.0, val curve: String = "",
    val mask: String = "", val keys: String = "", val place: String = "", val strength: Double = 1.0, val blend: String = "", val sound: String = "", val animSeconds: Double = 0.5, val grade: String = "", val lane: Int = 0)

data class ReelSpec(val format: String, val raw: String, val music: String?, val scenes: List<SpecScene>, val overlays: List<SpecPicture> = emptyList(),
    val captions: List<Caption> = emptyList(), val captionStyle: String = "",
    val voices: List<Voice> = emptyList(), val canvas: String = "", val export: org.droidhubworld.timeline.model.ExportSettings = org.droidhubworld.timeline.model.ExportSettings(), val limiter: Boolean = false, val fx: List<org.droidhubworld.timeline.model.Fx> = emptyList(),
    /** Apni patti wale text (`Timeline.words`). */
    val words: List<SpecWord> = emptyList(),
    /** Cover ki tasveer, aur wo video ke shuru me dikhe ya nahi. */ val cover: String = "", val coverFirst: Boolean = false) {
    val width: Int get() = org.droidhubworld.timeline.model.FrameSize.of(format).first
    val height: Int get() = org.droidhubworld.timeline.model.FrameSize.of(format).second

    companion object {
        fun parse(text: String): ReelSpec {
            val o = Json.parseToJsonElement(text).jsonObject
            fun JsonObject.str(k: String) = (this[k] as? JsonPrimitive)?.contentOrNull
            fun JsonObject.num(k: String) = (this[k] as? JsonPrimitive)?.doubleOrNull
            fun JsonObject.crop() = CropRect.from((this["crop"] as? kotlinx.serialization.json.JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.doubleOrNull })
            val rows = o.str("hiddenRows").orEmpty()
            val scenes = o["scenes"]?.jsonArray.orEmpty().map { e ->
                val s = e.jsonObject
                SpecScene(
                    s.str("video").orEmpty(), maxOf(0.0, s.num("start") ?: 0.0), (s.num("speed") ?: 1.0).coerceIn(SpeedCurve.SLOWEST, SpeedCurve.FASTEST),
                    s.str("motion") ?: "in", (s.num("duration") ?: 3.0).coerceIn(.05, TimelineModel.MAX),
                    s["lines"]?.jsonArray.orEmpty().map { it.jsonObject }.map { l ->
                        SpecLine(l.str("text").orEmpty(), (l.num("size") ?: 90.0).toInt(), l.str("color") ?: "white", l.str("anim") ?: "zin",
                            (l["rule"] as? JsonPrimitive)?.booleanOrNull == true, l.str("look").orEmpty())
                    }.filter { it.text.isNotEmpty() || it.rule },
                    (s.num("volume") ?: 1.0).coerceIn(0.0, 2.0), s.str("filter").orEmpty(), s.str("transition").orEmpty(), s.num("transitionSeconds") ?: 0.5,
                    ((s.num("rotate") ?: 0.0).toInt() % 360 + 360) % 360, (s.num("opacity") ?: 1.0).coerceIn(0.0, 1.0),
                    (s.num("zoom") ?: 1.0).coerceIn(0.15, 4.0), (s.num("panX") ?: 0.5).coerceIn(0.0, 1.0), (s.num("panY") ?: 0.5).coerceIn(0.0, 1.0),
                    (s["adjust"] as? JsonObject).orEmpty().mapNotNull { (k, v) -> (v as? JsonPrimitive)?.doubleOrNull?.let { k to it.coerceIn(-1.0, 1.0) } }.toMap(),
                    s.str("animIn").orEmpty(), s.str("animOut").orEmpty(), s.crop(), s.str("chroma").orEmpty(), s.num("fadeIn") ?: 0.0, s.num("fadeOut") ?: 0.0, s.str("curve").orEmpty(), s.str("mask").orEmpty(), s.str("keys").orEmpty(),
                    s.str("place").orEmpty(), s.str("grade").orEmpty(), (s.num("strength") ?: 1.0).coerceIn(0.0, 1.0), s.str("ease").orEmpty(), s.str("sound").orEmpty(), s.num("animSeconds") ?: 0.5, s.str("transitionAt").orEmpty(), s.str("lut").orEmpty(),
                    s.str("follow")?.let { Follow.read(it, s.str("video").orEmpty()) }.orEmpty(),
                ).let { one ->   // chhupi pattiyan (`Timeline.shown` jaisa)
                    val quiet = if (Rows.TEXT in rows) one.copy(lines = emptyList()) else one
                    if (Rows.VIDEO in rows) quiet.copy(opacity = 0.0, motion = "none", transition = "") else quiet
                }
            }
            val overlays = o["overlays"]?.jsonArray.orEmpty().map { it.jsonObject }.sortedBy { it.num("lane") ?: 0.0 }.mapNotNull { p ->   // upar wali patti baad me bane
                if (p.str("hidden") == "true") return@mapNotNull null
                SpecPicture(p.str("image")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null, p.num("start") ?: 0.0, p.num("duration") ?: 3.0,
                    (p.num("x") ?: 0.5).toFloat(), (p.num("y") ?: 0.5).toFloat(), (p.num("width") ?: 0.5).toFloat(), (p.num("opacity") ?: 1.0).coerceIn(0.0, 1.0).toFloat(),
                    p.str("filter").orEmpty(), (p["adjust"] as? JsonObject).orEmpty().mapNotNull { (k, v) -> (v as? JsonPrimitive)?.doubleOrNull?.let { k to it.coerceIn(-1.0, 1.0) } }.toMap(),
                    p.str("animIn").orEmpty(), p.str("animOut").orEmpty(),
                    (p.num("zoom") ?: 1.0).coerceIn(1.0, 4.0), (p.num("panX") ?: 0.5).coerceIn(0.0, 1.0), (p.num("panY") ?: 0.5).coerceIn(0.0, 1.0),
                    p.str("motion").orEmpty(), maxOf(0.0, p.num("from") ?: 0.0), (p.num("speed") ?: 1.0).coerceIn(SpeedCurve.SLOWEST, SpeedCurve.FASTEST), (p.num("volume") ?: 1.0).coerceIn(0.0, 2.0), p.crop(), p.str("chroma").orEmpty(), p.num("fadeIn") ?: 0.0, p.num("fadeOut") ?: 0.0, p.str("curve").orEmpty(), p.str("mask").orEmpty(), p.str("keys").orEmpty(), p.str("place").orEmpty(), strength = (p.num("strength") ?: 1.0).coerceIn(0.0, 1.0), blend = p.str("blend").orEmpty(), sound = p.str("sound").orEmpty(), animSeconds = p.num("animSeconds") ?: 0.5, grade = p.str("grade").orEmpty(), lane = (p.num("lane") ?: 0.0).toInt())
            }
            val fx = (o["fx"] as? kotlinx.serialization.json.JsonArray).orEmpty().map { it.jsonObject }.map { f ->
                org.droidhubworld.timeline.model.Fx(f.str("id").orEmpty(), f.num("start") ?: 0.0, f.num("duration") ?: 3.0, (f.num("strength") ?: 1.0).coerceIn(0.0, 1.0), (f["all"] as? JsonPrimitive)?.booleanOrNull == true,
                    (f["adjust"] as? kotlinx.serialization.json.JsonObject).orEmpty().mapNotNull { (k, _) -> f["adjust"]!!.jsonObject.num(k)?.let { k to it } }.toMap(), (f.num("level") ?: 0.0).toInt(), f.str("keys").orEmpty()) }
            val words = (o["words"] as? kotlinx.serialization.json.JsonArray).orEmpty().takeIf { Rows.TEXT !in rows }.orEmpty().map { it.jsonObject }.map { w ->
                SpecWord(SpecLine(w.str("text").orEmpty(), (w.num("size") ?: 110.0).toInt(), w.str("color") ?: "white", w.str("anim") ?: "zin", false, w.str("look").orEmpty()), w.num("start") ?: 0.0, (w.num("duration") ?: 3.0).coerceAtLeast(.1), w.str("keys").orEmpty(), w.str("mask").orEmpty(),
                    (w["pivot"] as? kotlinx.serialization.json.JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.doubleOrNull }?.takeIf { it.size == 2 }?.let { it[0] to it[1] } ?: (.5 to .5), w.str("blend").orEmpty())
            }.filter { it.line.text.isNotBlank() }
            return ReelSpec(o.str("format") ?: "9:16", o.str("raw").orEmpty(), o.str("music")?.takeIf { it.isNotBlank() }, scenes, overlays,
                (o["captions"] as? JsonObject)?.takeIf { Rows.CAPTIONS !in rows }?.get("lines")?.jsonArray.orEmpty().map { it.jsonObject }.map { Caption(it.num("start") ?: 0.0, it.num("end") ?: 0.0, it.str("text").orEmpty()) },
                (o["captions"] as? JsonObject)?.str("style").orEmpty(),
                o["voices"]?.jsonArray.orEmpty().map { it.jsonObject }.filter { it["mute"]?.jsonPrimitive?.booleanOrNull != true }.map { Voice(it.str("audio").orEmpty(), it.num("start") ?: 0.0, it.num("duration") ?: 1.0, it.num("volume") ?: 1.0, it.num("from") ?: 0.0, fadeIn = it.num("fadeIn") ?: 0.0, fadeOut = it.num("fadeOut") ?: 0.0, fade = (it.num("fade") ?: 0.0).toInt(), sound = it.str("sound").orEmpty()) } +
                    // video overlay ki apni aawaz bhi voiceover ki tarah milti hai
                    overlays.filter { it.volume > 0 && Overlay(it.image).isVideo }.map { Voice(it.image, it.start, it.duration, it.volume, it.from, speed = it.speed, fadeIn = it.fadeIn, fadeOut = it.fadeOut, curve = it.curve, sound = it.sound) }, canvas = o.str("canvas").orEmpty(), export = org.droidhubworld.timeline.model.ExportSettings.parse(o.str("export").orEmpty()), limiter = o["limiter"] != null,
                cover = (o["cover"] as? kotlinx.serialization.json.JsonObject)?.str("image").orEmpty(), coverFirst = (o["cover"] as? kotlinx.serialization.json.JsonObject)?.str("show") == "1").copy(fx = fx, words = words)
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
    fun camera(motion: String, p: Float, t: Float, strength: Double = 1.0): Triple<Float, Float, Float> =
        Effects.camera(motion, p.toDouble(), t.toDouble(), strength = strength).let { Triple(it.first.toFloat(), it.second.toFloat(), it.third.toFloat()) }
}
