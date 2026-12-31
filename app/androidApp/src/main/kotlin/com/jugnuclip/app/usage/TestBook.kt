package com.jugnuclip.app.usage

import kotlinx.serialization.json.*
import java.io.File

/** Editor ke test ki suchi aur nateeje phone me: bina internet suchi purani wali, nateeje ruke rahein aur baad me jayein. `get` = suchi (null = nahi mili); `put` = HTTP status, net na ho to 0. */
class TestBook(dir: File, private val get: () -> String?, private val put: (String, JsonObject) -> Int) {
    private val list = File(dir, "editor-tests.json"); private val wait = File(dir, "editor-tests-waiting.json")
    private fun held(): JsonObject = runCatching { Json.parseToJsonElement(wait.readText()).jsonObject }.getOrDefault(JsonObject(emptyMap()))
    private fun hold(o: JsonObject) { if (o.isEmpty()) wait.delete() else { val p = File(wait.path + ".part"); p.writeText(o.toString()); if (!p.renameTo(wait)) { p.copyTo(wait, true); p.delete() } } }

    fun waiting() = wait.isFile
    fun saved(): String? = list.takeIf { it.isFile }?.readText()
    fun fetch(): String? = get()?.also { t -> val p = File(list.path + ".part"); p.writeText(t); if (!p.renameTo(list)) { p.copyTo(list, true); p.delete() } }
    /** Abhi tak na bheje nateeje: suchi par upar se. */
    @Synchronized fun mine(): Map<String, String> = held().mapValues { it.value.jsonObject["status"]!!.jsonPrimitive.content }

    /** Pehle phone me likho, phir bhejo. false = server ne nateeja maana hi nahi. */
    fun mark(id: String, status: String, device: String, now: Long): Boolean {
        synchronized(this) { hold(JsonObject(held() + (id to buildJsonObject { put("status", status); put("device", device); put("when", now) }))) }
        return id !in flush()
    }
    /** Wapas: jinhe server ne mana kiya. */
    @Synchronized fun flush(): Set<String> {
        val no = mutableSetOf<String>()
        for ((id, body) in held()) when (put(id, body.jsonObject)) { 200 -> hold(JsonObject(held() - id)); 400 -> { no += id; hold(JsonObject(held() - id)) }; else -> return no }
        return no
    }
    @Synchronized fun clear() { list.delete(); wait.delete() }
}
