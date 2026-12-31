package com.jugnuclip.app.model

import org.droidhubworld.timeline.model.Adjust
import org.droidhubworld.timeline.model.Grade
import org.droidhubworld.timeline.model.Keys
import org.droidhubworld.timeline.model.Mask
import org.droidhubworld.timeline.model.MaskKeys
import org.droidhubworld.timeline.model.Rest
import org.droidhubworld.timeline.model.SoundTune
import org.droidhubworld.timeline.model.SpeedCurve
import org.droidhubworld.timeline.model.Filters
import org.droidhubworld.timeline.model.Hsl
import kotlinx.serialization.json.*

/**
 * reel.json. UI jin fields ko jaanta hai wo typed hain; baaki (topic, search, bg_hint, ...)
 * `extra` me jaise ke taise bache rehte hain, taaki save karne par kuch khoye nahi.
 */
data class Line(
    val text: String = "", val color: String = "white", val anim: String = "zin", val size: Int = 110,
    val extra: Map<String, JsonElement> = emptyMap(),
    val look: String = "",   // `TextLook`
) {
    fun toJson() = JsonObject(extra + mapOf(
        "text" to JsonPrimitive(text), "color" to JsonPrimitive(color),
        "anim" to JsonPrimitive(anim), "size" to JsonPrimitive(size),
    ) + if (look.isEmpty()) emptyMap() else mapOf("look" to JsonPrimitive(look)))

    companion object {
        private val known = setOf("text", "color", "anim", "size", "look")
        fun from(o: JsonObject) = Line(
            o["text"]?.jsonPrimitive?.contentOrNull ?: "",
            o["color"]?.jsonPrimitive?.contentOrNull ?: "white",
            o["anim"]?.jsonPrimitive?.contentOrNull ?: "zin",
            o["size"]?.jsonPrimitive?.intOrNull ?: 110,
            o.filterKeys { it !in known }, o["look"]?.jsonPrimitive?.contentOrNull ?: "",
        )
    }
}

data class Scene(
    val video: String = "", val start: Double = 0.0, val speed: Double = 1.0,
    val motion: String = "out", val duration: Double = 3.0, val lines: List<Line> = emptyList(),
    val extra: Map<String, JsonElement> = emptyMap(),
    val volume: Double = 1.0, val filter: String = "", val transition: String = "", val transitionSeconds: Double = 0.5,
    val rotate: Int = 0, val opacity: Double = 1.0, val zoom: Double = 1.0, val panX: Double = 0.5, val panY: Double = 0.5,
    val adjust: Map<String, Double> = emptyMap(),
    val animIn: String = "", val animOut: String = "",
    val original: String = "",   // audio cleanup se pehle wali file
    val effects: String = "",
    val crop: List<Double> = emptyList(),   // x, y, w, h (0..1); khali = poora
    val chroma: String = "",
    val fadeIn: Double = 0.0, val fadeOut: Double = 0.0,
    val curve: String = "",   // `SpeedCurve`
    val mask: String = "", val keys: String = "",
    val place: String = "", val grade: String = "", val off: Boolean = false,
    val strength: Double = 1.0, val ease: String = "", val preset: String = "", val rest: String = "",   // `Clip` jaise hi
    val sound: String = "", val animSeconds: Double = 0.5, val transitionAt: String = "", val lut: String = "", val remade: String = "", val follow: String = "", val under: String = "",
) {
    /** makereel.py ke liye taiyar ganit, taki wahan alag table na ho. */
    private fun look() = takeIf { adjust.any { it.value != 0.0 } || Filters.made(filter) }?.let {
        val (black, white, gain) = Filters.tone(adjust)
        JsonObject(mapOf("matrix" to JsonArray(Filters.grade(filter, adjust).map { JsonPrimitive(it) }), "black" to JsonPrimitive(black), "white" to JsonPrimitive(white), "contrast" to JsonPrimitive(gain), "add" to JsonArray(Filters.shift(filter, adjust).map { JsonPrimitive(it) })) +
            Adjust.lit(adjust).let { lit -> (Adjust.DETAIL - "brilliance").associateWith { JsonPrimitive(lit[it] ?: 0.0) } } + listOfNotNull(Hsl.numbers(adjust)?.let { n -> "hsl" to JsonArray(n.map { JsonPrimitive(it) }) }))
    }

    fun toJson() = whenOff(off, rest, extra + mapOf(
        "video" to JsonPrimitive(video), "start" to JsonPrimitive(start), "speed" to JsonPrimitive(speed),
        "motion" to JsonPrimitive(motion), "duration" to JsonPrimitive(duration),
        "lines" to JsonArray(lines.map { it.toJson() }),
    ) + listOfNotNull(   // default ho to likho hi mat: purani reel.json jaisi ki taisi rahe
        ("fadeIn" to JsonPrimitive(fadeIn)).takeIf { fadeIn > 0 }, ("fadeOut" to JsonPrimitive(fadeOut)).takeIf { fadeOut > 0 },
        ("volume" to JsonPrimitive(volume)).takeIf { volume != 1.0 }, ("filter" to JsonPrimitive(filter)).takeIf { filter.isNotBlank() },
        ("transition" to JsonPrimitive(transition)).takeIf { transition.isNotBlank() },
        ("transitionSeconds" to JsonPrimitive(transitionSeconds)).takeIf { transition.isNotBlank() && transitionSeconds != 0.5 },
        ("rotate" to JsonPrimitive(rotate)).takeIf { rotate != 0 }, ("opacity" to JsonPrimitive(opacity)).takeIf { opacity != 1.0 },
        ("zoom" to JsonPrimitive(zoom)).takeIf { zoom != 1.0 }, ("panX" to JsonPrimitive(panX)).takeIf { panX != 0.5 }, ("panY" to JsonPrimitive(panY)).takeIf { panY != 0.5 },
        ("adjust" to JsonObject(adjust.mapValues { JsonPrimitive(it.value) })).takeIf { adjust.isNotEmpty() },
        look()?.let { "look" to it },
        ("animIn" to JsonPrimitive(animIn)).takeIf { animIn.isNotBlank() }, ("animOut" to JsonPrimitive(animOut)).takeIf { animOut.isNotBlank() },
        ("curve" to JsonPrimitive(curve)).takeIf { curve.isNotEmpty() },
        ("speeds" to JsonArray(SpeedCurve.speeds(curve).map { JsonPrimitive(it) })).takeIf { SpeedCurve.exists(curve) },   // makereel.py ke liye
        ("original" to JsonPrimitive(original)).takeIf { original.isNotBlank() }, ("effects" to JsonPrimitive(effects)).takeIf { effects.isNotBlank() },
        ("crop" to JsonArray(crop.map { JsonPrimitive(it) })).takeIf { crop.size == 4 }, ("chroma" to JsonPrimitive(chroma)).takeIf { chroma.isNotEmpty() },
        ("place" to JsonPrimitive(place)).takeIf { place.isNotEmpty() },
        ("grade" to JsonPrimitive(grade)).takeIf { grade.isNotEmpty() },
        ("gradeCurves" to JsonArray(Grade.parse(grade).table(33).map { c -> JsonArray(c.map { JsonPrimitive((it * 10000).toInt() / 10000.0) }) })).takeIf { grade.isNotEmpty() },   // makereel.py ke liye
        ("ease" to JsonPrimitive(ease)).takeIf { ease.isNotEmpty() && transition.isNotBlank() },
        ("animSeconds" to JsonPrimitive(animSeconds)).takeIf { animSeconds != 0.5 }, ("transitionAt" to JsonPrimitive(transitionAt)).takeIf { transitionAt.isNotEmpty() && transition.isNotBlank() },
        ("lut" to JsonPrimitive(lut)).takeIf { lut.isNotEmpty() }, ("remade" to JsonPrimitive(remade)).takeIf { remade.isNotEmpty() }, ("follow" to JsonPrimitive(follow)).takeIf { follow.isNotEmpty() },
    ) + kept(strength, preset, rest, under) + soundFields(sound) + motionFields(mask, keys, duration))

    companion object {
        private val known = setOf("video", "start", "speed", "motion", "duration", "lines", "volume", "filter", "transition", "transitionSeconds", "rotate", "opacity", "zoom", "panX", "panY", "adjust", "look", "animIn", "animOut", "original", "effects", "crop", "chroma", "sound", "soundMix", "fadeIn", "fadeOut", "curve", "speeds", "mask", "maskShape", "maskTrack", "keys", "keyTrack", "place", "grade", "gradeCurves", "strength", "ease", "preset", "rest", "animSeconds", "transitionAt", "lut", "remade", "follow", "under")
        fun from(json: JsonObject) = json.merged().let { o -> Scene(
            o["video"]?.jsonPrimitive?.contentOrNull ?: "",
            o["start"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
            o["speed"]?.jsonPrimitive?.doubleOrNull ?: 1.0,
            o["motion"]?.jsonPrimitive?.contentOrNull ?: "out",
            o["duration"]?.jsonPrimitive?.doubleOrNull ?: 3.0,
            o["lines"]?.jsonArray?.map { Line.from(it.jsonObject) } ?: emptyList(),
            o.filterKeys { it !in known },
            o["volume"]?.jsonPrimitive?.doubleOrNull ?: 1.0,
            o["filter"]?.jsonPrimitive?.contentOrNull ?: "",
            o["transition"]?.jsonPrimitive?.contentOrNull ?: "",
            o["transitionSeconds"]?.jsonPrimitive?.doubleOrNull ?: 0.5,
            o["rotate"]?.jsonPrimitive?.intOrNull ?: 0, o["opacity"]?.jsonPrimitive?.doubleOrNull ?: 1.0, o["zoom"]?.jsonPrimitive?.doubleOrNull ?: 1.0,
            o["panX"]?.jsonPrimitive?.doubleOrNull ?: 0.5, o["panY"]?.jsonPrimitive?.doubleOrNull ?: 0.5,
            (o["adjust"] as? JsonObject).orEmpty().mapNotNull { (k, v) -> v.jsonPrimitive.doubleOrNull?.let { k to it } }.toMap(),
            o["animIn"]?.jsonPrimitive?.contentOrNull ?: "", o["animOut"]?.jsonPrimitive?.contentOrNull ?: "",
            o["original"]?.jsonPrimitive?.contentOrNull ?: "",
            o["effects"]?.jsonPrimitive?.contentOrNull ?: "",
            (o["crop"] as? JsonArray).orEmpty().mapNotNull { it.jsonPrimitive.doubleOrNull }, o["chroma"]?.jsonPrimitive?.contentOrNull ?: "",
            o["fadeIn"]?.jsonPrimitive?.doubleOrNull ?: 0.0, o["fadeOut"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
            o["curve"]?.jsonPrimitive?.contentOrNull ?: "",
            o["mask"]?.jsonPrimitive?.contentOrNull ?: "", o["keys"]?.jsonPrimitive?.contentOrNull ?: "",
            o["place"]?.jsonPrimitive?.contentOrNull ?: "", o["grade"]?.jsonPrimitive?.contentOrNull ?: "", json["off"] is JsonObject,
            o["strength"]?.jsonPrimitive?.doubleOrNull ?: 1.0, o["ease"]?.jsonPrimitive?.contentOrNull ?: "", o["preset"]?.jsonPrimitive?.contentOrNull ?: "", o["rest"]?.jsonPrimitive?.contentOrNull ?: "", o["sound"]?.jsonPrimitive?.contentOrNull ?: "",
            o["animSeconds"]?.jsonPrimitive?.doubleOrNull ?: 0.5, o["transitionAt"]?.jsonPrimitive?.contentOrNull ?: "", o["lut"]?.jsonPrimitive?.contentOrNull ?: "", o["remade"]?.jsonPrimitive?.contentOrNull ?: "", o["follow"]?.jsonPrimitive?.contentOrNull ?: "", under = o["under"]?.jsonPrimitive?.contentOrNull ?: "",
        ) }
    }
}

/** Inspector OFF par jo cheezein render me nahi lagti; `off` ke andar bachi rehti hain. */
private val LOOK = setOf("filter", "adjust", "look", "grade", "gradeCurves", "mask", "maskShape", "maskTrack", "keys", "keyTrack", "animIn", "animOut", "zoom", "panX", "panY", "place", "rotate", "opacity", "crop", "lut", "follow")

/** Inspector me sirf ek cheez band (`Rest`): uske naam. */
private val RESTS = mapOf(Rest.EFFECT to setOf("motion", "strength"), Rest.TRANSITION to setOf("transition", "transitionSeconds", "transitionAt", "ease"), Rest.PRESET to setOf("filter", "adjust", "look", "grade", "gradeCurves", "lut"))

/** OFF: makereel.py aur phone ka export `LOOK` dekhte hi nahi, isliye wahan alag se kuchh nahi karna. Ek cheez band ho to wo `held` me. */
private fun whenOff(off: Boolean, rest: String, all: Map<String, JsonElement>): JsonObject {
    val names = RESTS.filterKeys { it in rest }.values.flatten().toSet()
    val held = all.filterKeys { it in names }
    // `motion` na ho to renderer apna default (zoom in) lagata hai
    val some = if (held.isEmpty()) all else all - names + (if ("motion" in held) mapOf("motion" to JsonPrimitive("none")) else emptyMap()) + ("held" to JsonObject(held))
    return JsonObject(if (!off) some else some - LOOK + ("off" to JsonObject(some.filterKeys { it in LOOK })))
}
private fun JsonObject.merged() = listOf("off", "held").fold(this) { o, k -> (o[k] as? JsonObject)?.let { JsonObject(o - k + it) } ?: o }

private fun kept(strength: Double, preset: String, rest: String, under: String): List<Pair<String, JsonElement>> = listOfNotNull(
    ("under" to JsonPrimitive(under)).takeIf { under.isNotEmpty() },
    ("strength" to JsonPrimitive(strength)).takeIf { strength != 1.0 }, ("preset" to JsonPrimitive(preset)).takeIf { preset.isNotEmpty() }, ("rest" to JsonPrimitive(rest)).takeIf { rest.isNotEmpty() })

/** Overlay video ka Motion blur, makereel.py ke `look` me. */
private fun blurFields(adjust: Map<String, Double>) = org.droidhubworld.timeline.model.MotionBlur.KEYS.mapNotNull { k -> adjust[k]?.takeIf { it != 0.0 }?.let { k to JsonPrimitive(it) } }.toMap()

/** Video ke upar tasveer (`overlays`): samay second me, jagah/chaudai frame ke hisse me. */
data class Picture(
    val image: String, val start: Double = 0.0, val duration: Double = 3.0,
    val x: Double = 0.5, val y: Double = 0.5, val width: Double = 0.5,
    val extra: Map<String, JsonElement> = emptyMap(),
    val lane: Int = 0,
    val hidden: Boolean = false,
    val opacity: Double = 1.0,
    val filter: String = "",
    val adjust: Map<String, Double> = emptyMap(),
    val animIn: String = "", val animOut: String = "",
    val zoom: Double = 1.0, val panX: Double = 0.5, val panY: Double = 0.5,
    val motion: String = "",
    val from: Double = 0.0, val total: Double = 0.0, val speed: Double = 1.0, val volume: Double = 1.0,   // video overlay
    val original: String = "", val effects: String = "",
    val crop: List<Double> = emptyList(),
    val chroma: String = "",
    val fadeIn: Double = 0.0, val fadeOut: Double = 0.0,
    val curve: String = "",
    val mask: String = "", val keys: String = "",
    val place: String = "", val off: Boolean = false,
    val strength: Double = 1.0, val preset: String = "", val rest: String = "", val blend: String = "", val sound: String = "", val animSeconds: Double = 0.5, val remade: String = "", val under: String = "", val grade: String = "",
) {
    /** Desktop ke renderer ke liye Adjust ka hisaab (scene ke `look` jaisa). */
    private fun look() = takeIf { adjust.any { it.value != 0.0 } || Filters.made(filter) }?.let {
        val (black, white, gain) = Filters.tone(adjust)
        JsonObject(blurFields(adjust) + colourFields(adjust) + Adjust.overDetail(adjust).mapValues { v -> JsonPrimitive(v.value) } + mapOf("matrix" to JsonArray(Filters.grade(filter, adjust).map { JsonPrimitive(it) }), "black" to JsonPrimitive(black), "white" to JsonPrimitive(white), "contrast" to JsonPrimitive(gain), "add" to JsonArray(Filters.shift(filter, adjust).map { JsonPrimitive(it) })))
    }

    fun toJson() = whenOff(off, rest, extra + mapOf(
        "image" to JsonPrimitive(image), "start" to JsonPrimitive(start), "duration" to JsonPrimitive(duration),
        "x" to JsonPrimitive(x), "y" to JsonPrimitive(y), "width" to JsonPrimitive(width), "lane" to JsonPrimitive(lane),
    ) + listOfNotNull(("hidden" to JsonPrimitive(true)).takeIf { hidden }, ("opacity" to JsonPrimitive(opacity)).takeIf { opacity != 1.0 },
        ("filter" to JsonPrimitive(filter)).takeIf { filter.isNotBlank() }, ("adjust" to JsonObject(adjust.mapValues { JsonPrimitive(it.value) })).takeIf { adjust.isNotEmpty() }, look()?.let { "look" to it },
        ("animIn" to JsonPrimitive(animIn)).takeIf { animIn.isNotBlank() }, ("animOut" to JsonPrimitive(animOut)).takeIf { animOut.isNotBlank() },
        ("zoom" to JsonPrimitive(zoom)).takeIf { zoom != 1.0 }, ("panX" to JsonPrimitive(panX)).takeIf { panX != 0.5 }, ("panY" to JsonPrimitive(panY)).takeIf { panY != 0.5 },
        ("motion" to JsonPrimitive(motion)).takeIf { motion.isNotBlank() }, ("from" to JsonPrimitive(from)).takeIf { from > 0 }, ("total" to JsonPrimitive(total)).takeIf { total > 0 },
        ("speed" to JsonPrimitive(speed)).takeIf { speed != 1.0 }, ("volume" to JsonPrimitive(volume)).takeIf { volume != 1.0 },
        ("fadeIn" to JsonPrimitive(fadeIn)).takeIf { fadeIn > 0 }, ("fadeOut" to JsonPrimitive(fadeOut)).takeIf { fadeOut > 0 },
        ("curve" to JsonPrimitive(curve)).takeIf { curve.isNotEmpty() },
        ("speeds" to JsonArray(SpeedCurve.speeds(curve).map { JsonPrimitive(it) })).takeIf { SpeedCurve.exists(curve) },
        ("original" to JsonPrimitive(original)).takeIf { original.isNotBlank() }, ("effects" to JsonPrimitive(effects)).takeIf { effects.isNotBlank() },
        ("crop" to JsonArray(crop.map { JsonPrimitive(it) })).takeIf { crop.size == 4 }, ("chroma" to JsonPrimitive(chroma)).takeIf { chroma.isNotEmpty() },
        ("grade" to JsonPrimitive(grade)).takeIf { grade.isNotEmpty() }, ("gradeCurves" to JsonArray(Grade.parse(grade).table(33).map { c -> JsonArray(c.map { JsonPrimitive((it * 10000).toInt() / 10000.0) }) })).takeIf { grade.isNotEmpty() },
        ("place" to JsonPrimitive(place)).takeIf { place.isNotEmpty() }, ("blend" to JsonPrimitive(blend)).takeIf { blend.isNotEmpty() }, ("animSeconds" to JsonPrimitive(animSeconds)).takeIf { animSeconds != 0.5 }, ("remade" to JsonPrimitive(remade)).takeIf { remade.isNotEmpty() }) + kept(strength, preset, rest, under) + soundFields(sound) + motionFields(mask, keys, duration))

    companion object {
        private val known = setOf("image", "grade", "gradeCurves", "blend", "start", "duration", "x", "y", "width", "lane", "hidden", "opacity", "filter", "adjust", "look", "animIn", "animOut", "zoom", "panX", "panY", "motion", "from", "total", "speed", "volume", "original", "effects", "crop", "chroma", "sound", "soundMix", "fadeIn", "fadeOut", "curve", "speeds", "mask", "maskShape", "maskTrack", "keys", "keyTrack", "place", "strength", "preset", "rest", "animSeconds", "remade", "under")
        fun from(json: JsonObject): Picture {
            val o = json.merged()
            fun num(k: String, d: Double) = o[k]?.jsonPrimitive?.doubleOrNull ?: d
            return Picture(o["image"]?.jsonPrimitive?.contentOrNull ?: "", num("start", 0.0), num("duration", 3.0),
                num("x", 0.5), num("y", 0.5), num("width", 0.5), o.filterKeys { it !in known }, o["lane"]?.jsonPrimitive?.intOrNull ?: 0, o["hidden"]?.jsonPrimitive?.booleanOrNull ?: false, num("opacity", 1.0),
                o["filter"]?.jsonPrimitive?.contentOrNull ?: "", (o["adjust"] as? JsonObject).orEmpty().mapNotNull { (k, v) -> v.jsonPrimitive.doubleOrNull?.let { k to it } }.toMap(),
                o["animIn"]?.jsonPrimitive?.contentOrNull ?: "", o["animOut"]?.jsonPrimitive?.contentOrNull ?: "", num("zoom", 1.0), num("panX", 0.5), num("panY", 0.5),
                o["motion"]?.jsonPrimitive?.contentOrNull ?: "", num("from", 0.0), num("total", 0.0), num("speed", 1.0), num("volume", 1.0),
                o["original"]?.jsonPrimitive?.contentOrNull ?: "", o["effects"]?.jsonPrimitive?.contentOrNull ?: "",
                (o["crop"] as? JsonArray).orEmpty().mapNotNull { it.jsonPrimitive.doubleOrNull }, o["chroma"]?.jsonPrimitive?.contentOrNull ?: "", num("fadeIn", 0.0), num("fadeOut", 0.0), o["curve"]?.jsonPrimitive?.contentOrNull ?: "",
                o["mask"]?.jsonPrimitive?.contentOrNull ?: "", o["keys"]?.jsonPrimitive?.contentOrNull ?: "", o["place"]?.jsonPrimitive?.contentOrNull ?: "", json["off"] is JsonObject,
                num("strength", 1.0), o["preset"]?.jsonPrimitive?.contentOrNull ?: "", o["rest"]?.jsonPrimitive?.contentOrNull ?: "", o["blend"]?.jsonPrimitive?.contentOrNull ?: "", o["sound"]?.jsonPrimitive?.contentOrNull ?: "", num("animSeconds", 0.5), o["remade"]?.jsonPrimitive?.contentOrNull ?: "", under = o["under"]?.jsonPrimitive?.contentOrNull ?: "", grade = o["grade"]?.jsonPrimitive?.contentOrNull ?: "")
        }
    }
}

/** `SoundTune`: apna string aur (export / preview ke ffmpeg ke liye) khula hua roop. */
fun soundFields(sound: String): List<Pair<String, JsonElement>> = if (sound.isEmpty()) emptyList() else listOf("sound" to JsonPrimitive(sound), "soundMix" to soundMix(sound))
fun soundMix(sound: String) = SoundTune.parse(sound).let { x ->
    JsonObject(mapOf("points" to JsonArray(x.points.map { (t, v) -> JsonArray(listOf(JsonPrimitive(t), JsonPrimitive(v))) }), "left" to JsonPrimitive(x.left), "right" to JsonPrimitive(x.right), "tape" to JsonPrimitive(x.tape)))
}

private fun shapeFields(m: Mask) = JsonObject(mapOf("x" to JsonPrimitive(m.x), "y" to JsonPrimitive(m.y), "w" to JsonPrimitive(m.w), "h" to JsonPrimitive(m.h),
        "half" to JsonPrimitive(m.half ?: 99.0), "turn" to JsonPrimitive(m.turn), "feather" to JsonPrimitive(m.feather), "reverse" to JsonPrimitive(m.reverse),
        "points" to JsonArray(m.unit().map { (x, y) -> JsonArray(listOf(JsonPrimitive(x), JsonPrimitive(y))) })))

/** Mask aur keyframe: apna string (dobara kholne ko) aur makereel.py ke liye taiyar ganit. */
internal fun motionFields(mask: String, keys: String, duration: Double): List<Pair<String, JsonElement>> = listOfNotNull(
    ("mask" to JsonPrimitive(mask)).takeIf { mask.isNotEmpty() },
    Mask.parse(mask)?.let { "maskShape" to shapeFields(it) },
    // keyframe wala mask: [[samay, aakar], ...]; beech ka hisaab makereel.py seedhi rekha se
    ("maskTrack" to JsonArray(MaskKeys.track(mask, duration).map { (t, m) -> JsonArray(listOf(JsonPrimitive(t), shapeFields(m))) })).takeIf { MaskKeys.moving(mask) },
    ("keys" to JsonPrimitive(keys)).takeIf { keys.isNotEmpty() },
    ("keyTrack" to JsonArray(Keys.track(keys, duration).map { step -> JsonArray(step.map { JsonPrimitive(it) }) })).takeIf { keys.isNotEmpty() },
)

data class Reel(
    val format: String = "9:16", val raw: String? = null, val music: String? = null,
    val scenes: List<Scene> = emptyList(), val extra: Map<String, JsonElement> = emptyMap(),
    val overlays: List<Picture> = emptyList(),
    val voices: JsonArray? = null,   // [{audio,start,duration,volume,from?,total?}]
    val captions: JsonObject? = null,   // {style, look, lines} — editor ka adapter padhta/likhta hai
) {
    val totalSeconds get() = scenes.sumOf { it.duration }

    fun toJson(): String = Json { prettyPrint = true; prettyPrintIndent = " " }.encodeToString(
        JsonObject.serializer(),
        JsonObject(extra + mapOf(
            "format" to JsonPrimitive(format), "raw" to JsonPrimitive(raw), "music" to JsonPrimitive(music),
            "scenes" to JsonArray(scenes.map { it.toJson() }),
        ) + listOfNotNull(("overlays" to JsonArray(overlays.map { it.toJson() })).takeIf { overlays.isNotEmpty() }, captions?.let { "captions" to it }, voices?.takeIf { it.isNotEmpty() }?.let { "voices" to it })),
    )

    companion object {
        private val known = setOf("format", "raw", "music", "scenes", "overlays", "captions", "voices")
        fun parse(json: String): Reel {
            val o = Json.parseToJsonElement(json).jsonObject
            return Reel(
                o["format"]?.jsonPrimitive?.contentOrNull ?: "9:16",
                o["raw"]?.jsonPrimitive?.contentOrNull?.ifBlank { null },
                o["music"]?.jsonPrimitive?.contentOrNull,
                o["scenes"]?.jsonArray?.map { Scene.from(it.jsonObject) } ?: emptyList(),
                o.filterKeys { it !in known },
                o["overlays"]?.jsonArray?.map { Picture.from(it.jsonObject) }?.filter { it.image.isNotBlank() } ?: emptyList(),
                o["voices"] as? JsonArray,
                o["captions"] as? JsonObject,
            )
        }
    }
}

/** Overlay ke Vibrance aur HSL (makereel.py `hsl_filter`); na hon to kuchh nahi. */
private fun colourFields(adjust: Map<String, Double>): Map<String, kotlinx.serialization.json.JsonElement> =
    (Hsl.numbers(adjust)?.let { n -> mapOf("hsl" to JsonArray(n.map { JsonPrimitive(it) })) } ?: emptyMap()) + (adjust[Hsl.VIBRANCE]?.takeIf { it != 0.0 }?.let { mapOf("vibrance" to JsonPrimitive(it)) } ?: emptyMap())
