package com.droidhubworld.reelbox

import android.content.Context
import kotlinx.serialization.json.*

/** Download ke saath yaad rakhi baatein (system ki soochi me sirf file ka naam rehta hai). `part` = post me kaunsa item. */
data class Note(val code: String, val part: Int, val owner: String, val caption: String, val photo: Boolean)

class Notes(context: Context) {
    private val store = context.getSharedPreferences("notes", Context.MODE_PRIVATE)

    fun put(id: Long, n: Note) = store.edit().putString("$id", buildJsonObject {
        put("code", n.code); put("part", n.part); put("owner", n.owner); put("caption", n.caption); put("photo", n.photo)
    }.toString()).apply()

    fun all(): Map<Long, Note> = store.all.mapNotNull { (id, v) ->
        runCatching {
            val o = Json.parseToJsonElement(v as String).jsonObject
            fun text(key: String) = o.getValue(key).jsonPrimitive.content
            id.toLong() to Note(text("code"), text("part").toInt(), text("owner"), text("caption"), text("photo").toBoolean())
        }.getOrNull()
    }.toMap()

    fun drop(ids: Collection<Long>) = store.edit().apply { ids.forEach { remove("$it") } }.apply()
}
