package com.jugnuclip.app.model

import kotlinx.serialization.json.*

/**
 * reel.json. UI jin fields ko jaanta hai wo typed hain; baaki (topic, search, bg_hint, ...)
 * `extra` me jaise ke taise bache rehte hain, taaki save karne par kuch khoye nahi.
 */
data class Line(
    val text: String = "", val color: String = "white", val anim: String = "zin", val size: Int = 110,
    val extra: Map<String, JsonElement> = emptyMap(),
) {
    fun toJson() = JsonObject(extra + mapOf(
        "text" to JsonPrimitive(text), "color" to JsonPrimitive(color),
        "anim" to JsonPrimitive(anim), "size" to JsonPrimitive(size),
    ))

    companion object {
        private val known = setOf("text", "color", "anim", "size")
        fun from(o: JsonObject) = Line(
            o["text"]?.jsonPrimitive?.contentOrNull ?: "",
            o["color"]?.jsonPrimitive?.contentOrNull ?: "white",
            o["anim"]?.jsonPrimitive?.contentOrNull ?: "zin",
            o["size"]?.jsonPrimitive?.intOrNull ?: 110,
            o.filterKeys { it !in known },
        )
    }
}

data class Scene(
    val video: String = "", val start: Double = 0.0, val speed: Double = 1.0,
    val motion: String = "out", val duration: Double = 3.0, val lines: List<Line> = emptyList(),
    val extra: Map<String, JsonElement> = emptyMap(),
    val volume: Double = 1.0, val filter: String = "", val transition: String = "", val transitionSeconds: Double = 0.5,
) {
    fun toJson() = JsonObject(extra + mapOf(
        "video" to JsonPrimitive(video), "start" to JsonPrimitive(start), "speed" to JsonPrimitive(speed),
        "motion" to JsonPrimitive(motion), "duration" to JsonPrimitive(duration),
        "lines" to JsonArray(lines.map { it.toJson() }),
    ) + listOfNotNull(   // default ho to likho hi mat: purani reel.json jaisi ki taisi rahe
        ("volume" to JsonPrimitive(volume)).takeIf { volume != 1.0 }, ("filter" to JsonPrimitive(filter)).takeIf { filter.isNotBlank() },
        ("transition" to JsonPrimitive(transition)).takeIf { transition.isNotBlank() },
        ("transitionSeconds" to JsonPrimitive(transitionSeconds)).takeIf { transition.isNotBlank() && transitionSeconds != 0.5 },
    ))

    companion object {
        private val known = setOf("video", "start", "speed", "motion", "duration", "lines", "volume", "filter", "transition", "transitionSeconds")
        fun from(o: JsonObject) = Scene(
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
        )
    }
}

/** Video ke upar tasveer (`overlays`): samay second me, jagah/chaudai frame ke hisse me. */
data class Picture(
    val image: String, val start: Double = 0.0, val duration: Double = 3.0,
    val x: Double = 0.5, val y: Double = 0.5, val width: Double = 0.5,
    val extra: Map<String, JsonElement> = emptyMap(),
    val lane: Int = 0,
    val hidden: Boolean = false,
) {
    fun toJson() = JsonObject(extra + mapOf(
        "image" to JsonPrimitive(image), "start" to JsonPrimitive(start), "duration" to JsonPrimitive(duration),
        "x" to JsonPrimitive(x), "y" to JsonPrimitive(y), "width" to JsonPrimitive(width), "lane" to JsonPrimitive(lane),
    ) + listOfNotNull(("hidden" to JsonPrimitive(true)).takeIf { hidden }))

    companion object {
        private val known = setOf("image", "start", "duration", "x", "y", "width", "lane", "hidden")
        fun from(o: JsonObject): Picture {
            fun num(k: String, d: Double) = o[k]?.jsonPrimitive?.doubleOrNull ?: d
            return Picture(o["image"]?.jsonPrimitive?.contentOrNull ?: "", num("start", 0.0), num("duration", 3.0),
                num("x", 0.5), num("y", 0.5), num("width", 0.5), o.filterKeys { it !in known }, o["lane"]?.jsonPrimitive?.intOrNull ?: 0, o["hidden"]?.jsonPrimitive?.booleanOrNull ?: false)
        }
    }
}

data class Reel(
    val format: String = "9:16", val raw: String? = null, val music: String? = null,
    val scenes: List<Scene> = emptyList(), val extra: Map<String, JsonElement> = emptyMap(),
    val overlays: List<Picture> = emptyList(),
    val voices: JsonArray? = null,   // [{audio,start,duration,volume}]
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
