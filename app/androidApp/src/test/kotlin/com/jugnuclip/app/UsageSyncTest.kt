package com.jugnuclip.app

import com.jugnuclip.app.usage.KeywordSync
import com.jugnuclip.app.usage.UsageTelemetry
import kotlinx.serialization.json.*
import kotlin.test.*

class UsageSyncTest {
    @Test fun usageSendsOnlyCountsAndRetriesOnFailure() {
        UsageTelemetry.flush(true, "i", "1") { 201 }   // purani ginti saaf
        UsageTelemetry.recordJob("autocut"); UsageTelemetry.recordJob("autocut"); UsageTelemetry.recordJob("/sdcard/My Video.mp4")
        var sent: JsonObject? = null
        assertFalse(UsageTelemetry.flush(true, "id1", "1.0") { sent = it; 500 })
        val counts = sent!!["counts"]!!.jsonObject
        assertEquals(2, counts["job:autocut"]!!.jsonPrimitive.int)
        assertEquals(setOf("heartbeat", "job:autocut"), counts.keys)            // file ka naam kabhi nahi
        assertEquals("Android", sent!!["platform"]!!.jsonPrimitive.content)
        assertTrue(UsageTelemetry.flush(true, "id1", "1.0") { sent = it; 201 })   // fail hua tha: ginti wapas aayi
        assertEquals(2, sent!!["counts"]!!.jsonObject["job:autocut"]!!.jsonPrimitive.int)
    }

    @Test fun switchedOffSendsNothing() {
        UsageTelemetry.recordJob("makereel")
        var called = false
        assertFalse(UsageTelemetry.flush(false, "i", "1") { called = true; 201 })
        assertFalse(called)
        UsageTelemetry.flush(true, "i", "1") { assertNull(it["counts"]!!.jsonObject["job:makereel"]); 201 }   // band rehte jama nahi hui
    }

    @Test fun keywordsSyncKeepsEtagAndIgnoresBadFile() {
        val dir = kotlin.io.path.createTempDirectory("kw").toFile()
        val k = KeywordSync(dir)
        assertEquals("asset", k.read { "asset" })
        assertTrue(k.sync { assertNull(it); Triple(200, """{"rules":[{"words":["a"]}]}""", "\"v1\"") })
        assertTrue("words" in k.read { "asset" })
        assertFalse(k.sync { assertEquals("\"v1\"", it); Triple(304, null, "\"v1\"") })
        assertFalse(k.sync { Triple(200, "not json", "\"v2\"") })                 // galat file: purani rahe
        assertTrue("words" in k.read { "asset" })
        assertFalse(k.sync { Triple(200, """{"x":1}""", "\"v3\"") })
    }
}
