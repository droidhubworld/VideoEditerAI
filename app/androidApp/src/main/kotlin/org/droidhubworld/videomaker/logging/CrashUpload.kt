package org.droidhubworld.videomaker.logging

import kotlinx.serialization.json.*

/** Jama reports cloud ko (login ho tabhi), purani pehle. `post` HTTP status lautata hai; 201 ya "report galat" par file hat jaati hai. */
object CrashUpload {
    /** Cloud ki seema 32 KB (Devanagari ek akshar 3 byte). */
    private const val MAX_CHARS = 9_000

    fun send(store: CrashStore, installId: String, appVersion: String, max: Int = 5, post: (JsonObject) -> Int): Int {
        var n = 0
        for (f in store.pending()) {
            if (n >= max) break
            val text = runCatching { f.readText() }.getOrNull() ?: continue
            val body = buildJsonObject {
                put("installId", installId); put("platform", "Android"); put("appVersion", appVersion)
                put("kind", if (f.name.endsWith("-job.log")) "job" else "crash")
                put("title", text.lineSequence().first()); put("body", text.take(MAX_CHARS))
            }
            val code = runCatching { post(body) }.getOrDefault(0)
            if (code == 201) { f.delete(); n++ }
            else if (code == 400 || code == 413) f.delete()   // ye kabhi nahi jayegi; line na ruke
            else break                                        // net / server: baad me
        }
        return n
    }
}
