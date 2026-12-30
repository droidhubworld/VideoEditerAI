package com.jugnuclip.app.usage

import kotlinx.serialization.json.*
import java.util.concurrent.ConcurrentHashMap

/**
 * Upyog ka chhota saar (desktop ke `Telemetry` jaisa). Bheji jaati hai SIRF ginti: kaun si script kitni baar chali,
 * platform, ऐप ka version, gumnaam install id aur phone ka ek-tarfa chhaap (`DeviceId`). Video, text, file ya folder ka naam kabhi nahi.
 * Settings me `shareUsage` band ho to kuch nahi jaata.
 */
object UsageTelemetry {
    private val counts = ConcurrentHashMap<String, Long>()
    private val name = Regex("[a-z0-9_]{1,30}")

    fun recordJob(script: String) { if (name.matches(script)) counts.merge("job:$script", 1L, Long::plus) }

    /**
     * Jama ginti bhejo. `post` HTTP status lautata hai; 201 nahi to ginti wapas rakh do, agli baar phir.
     * true = bheja gaya.
     */
    fun flush(enabled: Boolean, installId: String, appVersion: String, deviceId: String = "", post: (JsonObject) -> Int): Boolean {
        if (!enabled) { counts.clear(); return false }
        val snapshot = counts.keys.toList().associateWith { counts.remove(it) ?: 0L }.filterValues { it > 0 }
        val body = buildJsonObject {
            put("installId", installId); put("platform", "Android"); put("appVersion", appVersion); if (deviceId.isNotEmpty()) put("deviceId", deviceId)
            put("counts", buildJsonObject { put("heartbeat", 1); snapshot.forEach { (k, v) -> put(k, v) } })
        }
        val ok = runCatching { post(body) }.getOrDefault(0) == 201
        if (!ok) snapshot.forEach { (k, v) -> counts.merge(k, v, Long::plus) }
        return ok
    }
}
