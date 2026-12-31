package com.jugnuclip.app.engine

import kotlinx.serialization.json.*
import org.droidhubworld.timeline.model.EditorTest
import org.droidhubworld.timeline.model.Told

/** Server ki `/v1/tests` -> editor ke test, pichhle nateeje ke saath. */
internal object EditorTests {
    fun parse(text: String): List<EditorTest> {
        val o = Json.parseToJsonElement(text).jsonObject
        fun told(e: JsonElement?) = e!!.jsonObject.let { Told(it["hi"]!!.jsonPrimitive.content, it["en"]!!.jsonPrimitive.content) }
        val seen = o["results"]?.jsonArray.orEmpty().associate { it.jsonObject["id"]!!.jsonPrimitive.content to it.jsonObject["status"]?.jsonPrimitive?.contentOrNull.orEmpty() }
        return o["groups"]!!.jsonArray.map { it.jsonObject }.flatMap { g -> val group = told(g["title"]); g["cases"]!!.jsonArray.map { it.jsonObject }.map { c -> val id = c["id"]!!.jsonPrimitive.content
            EditorTest(id, group, told(c["name"]), told(c["where"]), c["steps"]!!.jsonArray.map { told(it.jsonObject["text"]) }, told(c["expect"]), seen[id].orEmpty()) } }
    }
}
