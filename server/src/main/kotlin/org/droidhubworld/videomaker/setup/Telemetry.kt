package org.droidhubworld.videomaker.setup

import org.droidhubworld.videomaker.config.LocalEnv

import kotlinx.serialization.json.*
import org.droidhubworld.videomaker.config.AppSettings
import org.droidhubworld.videomaker.config.Config
import java.io.File

/**
 * Upyog ka chhota saar aur cloud ki notifications.
 * Bheji jaati hai SIRF ginti: kaun si script kitni baar chali, platform, ऐप ka version, ek gumnaam install id.
 * Video, text, file ya folder ka naam kabhi nahi. Settings me `shareUsage` band karo to kuch nahi jaata.
 * Kunji isi (local) server me rehti hai, UI tak nahi jaati.
 */
object Telemetry {
    private val counts = java.util.concurrent.ConcurrentHashMap<String, Long>()
    @Volatile private var lastFlush = 0L
    var flushEveryMs = 10 * 60_000L

    fun recordJob(script: String) { if (Regex("[a-z0-9_]{1,30}").matches(script)) counts.merge("job:$script", 1L, Long::plus) }

    val platform: String get() = System.getProperty("os.name").lowercase().let { if (it.contains("mac")) "macOS" else if (it.contains("win")) "Windows" else if (it.contains("linux")) "Linux" else "other" }
    val appVersion: String get() = LocalEnv.get("VIDEOMAKER_VERSION") ?: "1.0.0"

    /** Time ho gaya ho to bhejo. Fail ho to ginti wapas rakh do, agli baar phir koshish. */
    fun flushIfDue(now: Long = System.currentTimeMillis(), client: org.droidhubworld.videomaker.cloudclient.CloudClient? = Setup.client()) {
        if (!AppSettings.shareUsage || client == null || AppSettings.apiKey.isBlank()) return
        if (now - lastFlush < flushEveryMs) return
        lastFlush = now
        val snapshot = counts.keys.associateWith { counts.remove(it) ?: 0L }.filterValues { it > 0 }
        val body = buildJsonObject {
            put("installId", AppSettings.installId); put("platform", platform); put("appVersion", appVersion)
            put("counts", buildJsonObject { put("heartbeat", 1); snapshot.forEach { (k, v) -> put(k, v) } })
        }
        val ok = runCatching { client.postUsage(body) }.getOrDefault(false)
        if (!ok) snapshot.forEach { (k, v) -> counts.merge(k, v, Long::plus) }
    }

    private val seenFile get() = File(Config.appHome, ".notice-seen")
    private fun seen(): Long = runCatching { seenFile.readText().trim().toLong() }.getOrDefault(0L)
    private fun markSeen(id: Long) { seenFile.apply { parentFile.mkdirs() }.writeText(id.toString()) }

    private val pending = java.util.concurrent.ConcurrentLinkedQueue<JsonObject>()
    @Volatile var live = false; private set
    @Volatile private var listenerStarted = false
    @Volatile private var liveSocket: java.net.http.WebSocket? = null
    @Volatile private var lastPoll = 0L
    var pollEveryMs = 60_000L
    var reconnectMs = 5_000L

    /** WebSocket ya catch-up se aaya sandesh: pehle dekha na ho tabhi line me lagao. */
    @Synchronized private fun accept(n: JsonObject) {
        val id = n["id"]?.jsonPrimitive?.longOrNull ?: return
        if (id <= seen()) return
        markSeen(id); pending.add(n)
    }

    /** Peeche ek thread: jude raho, toote to thodi der me phir; har baar jodte hi chhooti hui notifications HTTP se utha lo. */
    @Synchronized fun startLive(clientProvider: () -> org.droidhubworld.videomaker.cloudclient.CloudClient? = { Setup.client() }) {
        if (listenerStarted) return
        listenerStarted = true
        Thread({
            while (true) {
                val client = clientProvider()
                if (client != null && AppSettings.apiKey.isNotBlank()) {
                    val closed = java.util.concurrent.CountDownLatch(1)
                    try {
                        liveSocket = client.listenNotices({ m -> Json.parseToJsonElement(m).jsonObject.let(::accept) }) { live = false; closed.countDown() }
                        live = true
                        runCatching { client.notices(seen()).forEach { accept(it.jsonObject) } }   // jab tak band tha tab ki
                        closed.await()
                    } catch (_: Exception) { live = false }
                    runCatching { liveSocket?.abort() }
                }
                Thread.sleep(reconnectMs)
            }
        }, "notice-live").apply { isDaemon = true }.start()
    }

    /**
     * Nayi notifications. Live jude ho to bas jama hui queue dete hain (cloud ko chhute bhi nahi);
     * warna 60 second me ek baar HTTP se poochte hain.
     */
    fun newNotices(client: org.droidhubworld.videomaker.cloudclient.CloudClient? = Setup.client(), now: Long = System.currentTimeMillis()): JsonArray {
        if (client == null || AppSettings.apiKey.isBlank()) return JsonArray(emptyList())
        if (!live && now - lastPoll >= pollEveryMs) { lastPoll = now; client.notices(seen()).forEach { accept(it.jsonObject) } }
        return JsonArray(generateSequence { pending.poll() }.toList())
    }
}
