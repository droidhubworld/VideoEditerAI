package com.jugnuclip.app.usage

import kotlinx.coroutines.*
import kotlinx.serialization.json.*
import java.io.File
import java.util.Base64

/**
 * Editor ke REC-log: pehle hamesha phone ke folder me (bina internet bhi), phir server par. File tabhi hatti hai jab server ne le li (201).
 * `post` = HTTP status, net na ho to 0.
 */
class LogOutbox(private val dir: File, private val installId: () -> String, private val version: String, private val post: (JsonObject) -> Int) {
    private val refused = mutableSetOf<String>()   // server ne is file ko hi mana kiya: app dobara khulne tak na bhejo, par rakho
    fun waiting(): List<File> = dir.listFiles { f -> f.extension == "txt" && f.name !in refused }.orEmpty().sortedBy { it.lastModified() }

    /** Kitni pahunchin. Net na ho ya server kahe "abhi nahi" to wahin ruko. */
    @Synchronized fun flush(): Int {
        var sent = 0
        for (txt in waiting()) {
            val m4a = File(dir, txt.nameWithoutExtension + ".m4a")
            val code = post(buildJsonObject {
                put("installId", installId()); put("appVersion", version); put("when", txt.lastModified()); put("text", txt.readText())
                if (m4a.length() in 1..8_000_000) put("audio", Base64.getEncoder().encodeToString(m4a.readBytes()))
            })
            when (code) {
                201 -> { sent++; txt.delete(); m4a.delete() }
                400, 413 -> refused += txt.name
                else -> return sent
            }
        }
        return sent
    }
}

/** Ruke hue log aur test ke nateeje: kuchh ruka ho to har 30 second koshish, warna chup. */
object DebugSync {
    private var job: Job? = null
    @Synchronized fun start(ready: () -> Boolean, waiting: () -> Boolean, flush: () -> Unit) {
        if (job != null) return
        job = CoroutineScope(SupervisorJob() + Dispatchers.IO).launch { while (true) { if (ready() && waiting()) runCatching(flush); delay(30_000L) } }
    }
}
