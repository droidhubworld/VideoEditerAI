package com.jugnuclip.app.usage

import com.jugnuclip.app.storage.JsonFile
import kotlinx.serialization.json.*
import java.io.File

/** "Reel log" jo abhi server tak nahi pahuncha: phone me ruka rahta hai, server milte hi jata hai. Sirf ank aur option ke naam. */
class LookOutbox(config: File) {
    private val f = JsonFile(File(config, "look-outbox.json"))
    private fun all() = (f.read()["items"] as? JsonArray).orEmpty()
    private fun put(l: List<JsonElement>) = f.write(buildJsonObject { put("items", JsonArray(l)) })
    val size get() = all().size

    @Synchronized fun add(body: JsonObject, now: Long = System.currentTimeMillis()) = put((all() + JsonObject(body + ("when" to JsonPrimitive(now)))).takeLast(KEEP))
    @Synchronized fun clear() { if (size > 0) put(emptyList()) }

    /** `post` HTTP status deta hai (net nahi: 0). Pahuncha ya server ne galat kaha: hatao. Net / server / login ki dikkat: ruko, agli baar. */
    @Synchronized fun flush(post: (JsonObject) -> Int) {
        for (b in all()) { val code = post(b.jsonObject); if (code in 200..299 || code == 400 || code == 413) put(all().drop(1)) else return }
    }
    companion object { const val KEEP = 20 }
}
