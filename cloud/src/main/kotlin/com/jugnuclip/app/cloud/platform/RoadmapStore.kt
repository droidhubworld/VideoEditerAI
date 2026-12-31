package com.jugnuclip.app.cloud.platform

import kotlinx.serialization.json.*
import java.io.File
import java.util.UUID

/**
 * "Aage ka kaam" (owner): suchi jar me (`resources/guide/roadmap.json`), maalik ke badlaav aur apne jode kaam `<CLOUD_DATA>/roadmap.json` me.
 * Maalik ka chuna haal tabhi tak chalta hai jab tak jar wala haal wahi hai (`base`): kaam ban kar file me "check" / "done" ho to naya haal apne aap dikhe.
 */
class RoadmapStore(private val file: File) {
    private fun saved(): JsonObject = if (!file.isFile) JsonObject(emptyMap()) else Json.parseToJsonElement(file.readText()).jsonObject
    private fun marks(o: JsonObject) = o["marks"]?.jsonObject ?: JsonObject(emptyMap())
    private fun own(o: JsonObject) = o["own"]?.jsonArray?.map { it.jsonObject }.orEmpty()
    private fun write(marks: JsonObject, own: List<JsonObject>) {
        file.absoluteFile.parentFile.mkdirs(); val part = File(file.path + ".part")
        part.writeText(buildJsonObject { put("marks", marks); put("own", JsonArray(own)) }.toString())
        java.nio.file.Files.move(part.toPath(), file.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING)
    }
    private fun JsonObject.s(k: String) = (this[k] as? JsonPrimitive)?.contentOrNull.orEmpty()

    @Synchronized fun items(): List<JsonObject> {
        val o = saved(); val m = marks(o)
        return (built.map { it to false } + own(o).map { it to true }).map { (x, mine) ->
            val k = m[x.s("id")]?.jsonObject; val keep = k != null && k.s("base") == x.s("status")
            JsonObject(x + buildMap { put("own", JsonPrimitive(mine)); put("note", JsonPrimitive(k?.s("note").orEmpty())); put("at", k?.get("at") ?: JsonPrimitive(0)); if (keep) { put("status", k!!["status"]!!); put("first", k["first"]!!) } })
        }
    }

    /** Galat id, haal ya zaroorat ho to false. */
    @Synchronized fun save(id: String, status: String, first: Int, note: String): Boolean {
        val o = saved(); val x = (built + own(o)).firstOrNull { it.s("id") == id } ?: return false
        if (status !in STATUSES || first !in 1..3) return false
        val mark = buildJsonObject { put("status", status); put("first", first); put("note", note.take(2000)); put("base", x.s("status")); put("at", System.currentTimeMillis()) }
        write(JsonObject(marks(o) + (id to mark)), own(o)); return true
    }

    @Synchronized fun add(name: String, about: String, area: String, first: Int): String? {
        val o = saved(); val mine = own(o)
        if (name.isBlank() || area !in areaIds || first !in 1..3 || mine.size >= MAX_OWN) return null
        fun both(v: String, n: Int) = v.trim().take(n).let { buildJsonObject { put("hi", it); put("en", it) } }
        val id = "my-" + UUID.randomUUID().toString().take(8)
        write(marks(o), mine + buildJsonObject { put("id", id); put("area", area); put("status", "next"); put("first", first); put("point", ""); put("name", both(name, 120)); put("about", both(about, 600)) }); return id
    }
    /** Sirf apna joda hua kaam. */
    @Synchronized fun delete(id: String): Boolean {
        val o = saved(); val mine = own(o); if (mine.none { it.s("id") == id }) return false
        write(JsonObject(marks(o) - id), mine.filter { it.s("id") != id }); return true
    }

    companion object {
        /** next = agla, doing = chal raha, check = bana, jaanch baaki, later = baad me, done = ho gaya, no = nahi karna. */
        val STATUSES = setOf("doing", "next", "check", "later", "done", "no")
        const val MAX_OWN = 300
        private val doc: JsonObject by lazy { Json.parseToJsonElement(RoadmapStore::class.java.getResource("/guide/roadmap.json")!!.readText()).jsonObject }
        val areas get() = doc["areas"]!!.jsonArray
        private val areaIds by lazy { areas.map { it.jsonObject["id"]!!.jsonPrimitive.content }.toSet() }
        private val built by lazy { doc["items"]!!.jsonArray.map { it.jsonObject } }
    }
}
