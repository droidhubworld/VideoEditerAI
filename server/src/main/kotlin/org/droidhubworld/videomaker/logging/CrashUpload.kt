package org.droidhubworld.videomaker.logging

import kotlinx.serialization.json.*
import org.droidhubworld.videomaker.cloudclient.CloudClient
import org.droidhubworld.videomaker.config.AppSettings
import org.droidhubworld.videomaker.setup.Setup
import org.droidhubworld.videomaker.setup.Telemetry
import java.io.File

/**
 * Crash/fail-job ki report cloud ko bhejna, taaki platform ka maalik sabke bug dekh sake.
 * Hamesha (login ho tab). Cloud ne le li to ye local file turant hata di jaati hai, isliye har report ek hi baar jaati hai.
 * Bheji jaane wali cheez wahi hai jo `logs/crash-*.log` me hai (token/ghar ka naam pehle se chhupa) aur cloud par phir saaf hoti hai.
 * Dev ke apne rebuild se aayi "class nahi mili" galtiyan nahi bheji jaati.
 */
object CrashUpload {
    private val skip = listOf("NoClassDefFoundError", "ClassNotFoundException")
    @Volatile private var last = 0L
    var everyMs = 5 * 60_000L


    fun kindOf(what: String) = when {
        what.startsWith("job failed") || what.startsWith("task failed") -> "job"
        what.startsWith("server error") -> "server"
        else -> "crash"
    }

    fun flushIfDue(now: Long = System.currentTimeMillis(), client: CloudClient? = Setup.client(), max: Int = 5): Int {
        if (client == null || AppSettings.apiKey.isBlank()) return 0
        if (now - last < everyMs) return 0
        last = now
        return sendPending(client, max)
    }

    /** Naye (na bheje hue) reports, purane pehle, `max` tak. Kitne gaye wo lautata hai. */
    fun sendPending(client: CloudClient, max: Int = 5): Int {
        var n = 0
        for (f in CrashLog.list().sortedBy { it.name }) {
            if (n >= max) break
            val text = runCatching { f.readText() }.getOrNull() ?: continue
            if (skip.any { it in text }) { runCatching { f.delete() }; continue }  // dev artifact: bhejne ka matlab nahi
            val what = Regex("(?m)^what\\s*:\\s*(.*)$").find(text)?.groupValues?.get(1).orEmpty()
            val body = buildJsonObject {
                put("installId", AppSettings.installId); put("platform", Telemetry.platform); put("appVersion", Telemetry.appVersion)
                put("kind", kindOf(what)); put("title", what.take(200)); put("body", text.take(20_000))
            }
            val ok = runCatching { client.postCrash(body) }.getOrDefault(false)
            if (!ok) break              // cloud nahi mila / roka: baad me phir
            runCatching { f.delete() }; n++
        }
        return n
    }
}
