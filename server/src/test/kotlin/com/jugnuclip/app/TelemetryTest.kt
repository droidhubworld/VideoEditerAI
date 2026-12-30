package com.jugnuclip.app

import com.sun.net.httpserver.HttpServer
import kotlinx.serialization.json.*
import com.jugnuclip.app.cloudclient.CloudClient
import com.jugnuclip.app.config.AppSettings
import com.jugnuclip.app.setup.Telemetry
import java.net.InetSocketAddress
import kotlin.test.*

class TelemetryTest {
    private fun fakeCloud(onUsage: (String, String?) -> Unit, notices: String): HttpServer =
        HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/v1/usage") { ex -> onUsage(ex.requestBody.readBytes().toString(Charsets.UTF_8), ex.requestHeaders.getFirst("X-Api-Key")); ex.sendResponseHeaders(201, -1); ex.close() }
            createContext("/v1/notifications") { ex ->
                val b = (if (ex.requestURI.query.contains("after=0")) notices else """{"items":[]}""").toByteArray()
                ex.sendResponseHeaders(200, b.size.toLong()); ex.responseBody.use { it.write(b) }
            }
            start()
        }

    @Test fun sendsOnlyCountsAndNoticesComeOnce() {
        java.io.File(com.jugnuclip.app.config.Config.appHome, ".notice-seen").delete()
        var got: String? = null; var key: String? = null
        val srv = fakeCloud({ b, k -> got = b; key = k }, """{"items":[{"id":7,"title":"Hello","body":"World","createdAt":1}]}""")
        try {
            val c = CloudClient("http://127.0.0.1:${srv.address.port}", "vm_testkey")
            AppSettings.apply(buildJsonObject { put("apiKey", "vm_testkey") })
            Telemetry.flushEveryMs = 0
            Telemetry.recordJob("text2reel"); Telemetry.recordJob("text2reel"); Telemetry.recordJob("../etc/passwd")
            Telemetry.flushIfDue(client = c)
            val j = Json.parseToJsonElement(got!!).jsonObject
            assertEquals("vm_testkey", key)
            assertEquals(2L, j["counts"]!!.jsonObject["job:text2reel"]!!.jsonPrimitive.long)
            assertEquals(setOf("heartbeat", "job:text2reel"), j["counts"]!!.jsonObject.keys) // gandi script nahi gayi
            j["deviceId"]?.let { assertTrue(Regex("[0-9a-f]{64}").matches(it.jsonPrimitive.content)) }   // sirf chhaap
            assertEquals(setOf("installId", "platform", "appVersion", "counts"), j.keys - "deviceId")    // path/video/text ka koi field nahi

            // Settings me band karo to kuch nahi jaata
            got = null; AppSettings.apply(buildJsonObject { put("shareUsage", false) })
            Telemetry.flushIfDue(client = c); assertNull(got)
            AppSettings.apply(buildJsonObject { put("shareUsage", true) })

            // notification ek baar aati hai, dobara nahi
            Telemetry.pollEveryMs = 0
            assertEquals(1, Telemetry.newNotices(c).size)
            assertEquals(0, Telemetry.newNotices(c).size)
        } finally { srv.stop(0); AppSettings.apply(buildJsonObject { put("apiKey", "") }) }
    }

    @Test fun failedSendKeepsCounts() {
        val c = CloudClient("http://127.0.0.1:1", "vm_k") // koi sunta nahi
        AppSettings.apply(buildJsonObject { put("apiKey", "vm_k") })
        Telemetry.flushEveryMs = 0; Telemetry.recordJob("makereel")
        Telemetry.flushIfDue(client = c)
        var got: String? = null
        val srv = fakeCloud({ b, _ -> got = b }, """{"items":[]}""")
        try {
            Telemetry.flushIfDue(client = CloudClient("http://127.0.0.1:${srv.address.port}", "vm_k"))
            assertTrue(got!!.contains("job:makereel"), got) // pehli baar fail hua, ginti khoyi nahi
        } finally { srv.stop(0); AppSettings.apply(buildJsonObject { put("apiKey", "") }) }
    }
}
