package org.droidhubworld.videomaker.cloud.catalog

import kotlinx.serialization.json.*
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * User ke diye hue keyword rules. Sirf ye cheezein rakhi jaati hain: shabd, background ka sujhav,
 * English description, speed, motion, aur ek gumnaam random install id. Video, script ka text ya path kabhi nahi.
 */
class Suggestions(private val file: File, private val perDay: Int = 50) {
    private val recent = ConcurrentHashMap<String, ArrayDeque<Long>>()
    private val lock = Any()
    private val idRegex = Regex("[A-Za-z0-9-]{8,64}")
    private val motions = setOf("in", "out", "left", "right")

    sealed interface Result {
        data object Ok : Result
        data class Invalid(val why: String) : Result
        data object RateLimited : Result
    }

    fun add(body: JsonObject, now: Long = System.currentTimeMillis()): Result {
        val id = body["installId"]?.jsonPrimitive?.contentOrNull ?: return Result.Invalid("installId chahiye")
        if (!idRegex.matches(id)) return Result.Invalid("installId galat")
        val rule = body["rule"] as? JsonObject ?: return Result.Invalid("rule chahiye")
        val words = (rule["words"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim() } ?: return Result.Invalid("words chahiye")
        if (words.isEmpty() || words.size > 10) return Result.Invalid("words 1 se 10 honi chahiye")
        if (words.any { it.isEmpty() || it.length > 40 || it.any(Char::isISOControl) }) return Result.Invalid("shabd galat hai")
        val bg = rule["bg"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        val en = rule["en"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (bg.length > 120 || en.length > 120) return Result.Invalid("text bahut lamba hai")
        val speed = rule["speed"]?.jsonPrimitive?.doubleOrNull ?: 1.0
        if (speed !in 0.5..2.0) return Result.Invalid("speed 0.5 se 2 ke beech")
        val motion = rule["motion"]?.jsonPrimitive?.contentOrNull ?: "in"
        if (motion !in motions) return Result.Invalid("motion galat hai")

        synchronized(lock) {
            val q = recent.getOrPut(id) { ArrayDeque() }
            while (q.isNotEmpty() && now - q.first() > 86_400_000L) q.removeFirst()
            if (q.size >= perDay) return Result.RateLimited
            q.addLast(now)
            file.parentFile?.mkdirs()
            file.appendText(buildJsonObject {
                put("ts", now); put("installId", id)
                put("words", JsonArray(words.map { JsonPrimitive(it) }))
                put("bg", bg); put("en", en); put("speed", speed); put("motion", motion)
            }.toString() + "\n")
        }
        return Result.Ok
    }

    /** Admin ke liye: shabd -> kitne alag installs ne manga, sabse zyada pehle. */
    fun aggregate(limit: Int = 200): JsonArray {
        if (!file.isFile) return JsonArray(emptyList())
        data class Agg(val installs: MutableSet<String> = mutableSetOf(), var count: Int = 0, var bg: String = "", var en: String = "")
        val map = linkedMapOf<String, Agg>()
        file.forEachLine { line ->
            val o = runCatching { Json.parseToJsonElement(line).jsonObject }.getOrNull() ?: return@forEachLine
            val id = o["installId"]?.jsonPrimitive?.contentOrNull ?: return@forEachLine
            o["words"]?.jsonArray?.forEach { w ->
                val a = map.getOrPut(w.jsonPrimitive.content.lowercase()) { Agg() }
                a.installs += id; a.count++
                o["bg"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }?.let { a.bg = it }
                o["en"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }?.let { a.en = it }
            }
        }
        return JsonArray(map.entries.sortedByDescending { it.value.installs.size }.take(limit).map { (w, a) ->
            buildJsonObject { put("word", w); put("installs", a.installs.size); put("count", a.count); put("bg", a.bg); put("en", a.en) }
        })
    }
}
