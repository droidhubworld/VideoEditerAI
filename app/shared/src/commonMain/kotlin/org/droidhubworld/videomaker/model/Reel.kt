package org.droidhubworld.videomaker.model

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
    val volume: Double = 1.0, val filter: String = "", val transition: String = "",
) {
    fun toJson() = JsonObject(extra + mapOf(
        "video" to JsonPrimitive(video), "start" to JsonPrimitive(start), "speed" to JsonPrimitive(speed),
        "motion" to JsonPrimitive(motion), "duration" to JsonPrimitive(duration),
        "lines" to JsonArray(lines.map { it.toJson() }),
    ) + listOfNotNull(   // default ho to likho hi mat: purani reel.json jaisi ki taisi rahe
        ("volume" to JsonPrimitive(volume)).takeIf { volume != 1.0 }, ("filter" to JsonPrimitive(filter)).takeIf { filter.isNotBlank() },
        ("transition" to JsonPrimitive(transition)).takeIf { transition.isNotBlank() },
    ))

    companion object {
        private val known = setOf("video", "start", "speed", "motion", "duration", "lines", "volume", "filter", "transition")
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
        )
    }
}

data class Reel(
    val format: String = "9:16", val raw: String? = null, val music: String? = null,
    val scenes: List<Scene> = emptyList(), val extra: Map<String, JsonElement> = emptyMap(),
) {
    val totalSeconds get() = scenes.sumOf { it.duration }

    fun toJson(): String = Json { prettyPrint = true; prettyPrintIndent = " " }.encodeToString(
        JsonObject.serializer(),
        JsonObject(extra + mapOf(
            "format" to JsonPrimitive(format), "raw" to JsonPrimitive(raw), "music" to JsonPrimitive(music),
            "scenes" to JsonArray(scenes.map { it.toJson() }),
        )),
    )

    companion object {
        private val known = setOf("format", "raw", "music", "scenes")
        fun parse(json: String): Reel {
            val o = Json.parseToJsonElement(json).jsonObject
            return Reel(
                o["format"]?.jsonPrimitive?.contentOrNull ?: "9:16",
                o["raw"]?.jsonPrimitive?.contentOrNull?.ifBlank { null },
                o["music"]?.jsonPrimitive?.contentOrNull,
                o["scenes"]?.jsonArray?.map { Scene.from(it.jsonObject) } ?: emptyList(),
                o.filterKeys { it !in known },
            )
        }
    }
}
