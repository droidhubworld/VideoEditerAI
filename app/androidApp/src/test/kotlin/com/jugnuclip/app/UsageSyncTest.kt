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

    /** Wahi phone: wahi chhaap; asli number bahar nahi; kharab / khali number par kuchh nahi. */
    @Test fun phoneMarkIsSteadyAndOneWay() {
        val raw = "a1b2c3d4e5f60718"; val mark = com.jugnuclip.app.usage.DeviceId.mark(raw)
        assertTrue(Regex("[0-9a-f]{64}").matches(mark)); assertEquals(mark, com.jugnuclip.app.usage.DeviceId.mark(raw)); assertFalse(raw in mark); assertNotEquals(mark, com.jugnuclip.app.usage.DeviceId.mark("a1b2c3d4e5f60719"))
        for (bad in listOf(null, "", "9774d56d682e549c", "0000000000000000")) assertEquals("", com.jugnuclip.app.usage.DeviceId.mark(bad))
        var sent: JsonObject? = null; UsageTelemetry.flush(true, "id1", "1.0", mark) { sent = it; 201 }; assertEquals(mark, sent!!["deviceId"]!!.jsonPrimitive.content)
        UsageTelemetry.flush(true, "id1", "1.0") { sent = it; 201 }; assertNull(sent!!["deviceId"])
    }

    /** Server band tha: reel log ruke, order me jaye, do baar nahi; kharab wala atkaye nahi; 20 se zyada nahi. */
    @Test fun reelLogWaitsForTheServer() {
        val dir = kotlin.io.path.createTempDirectory("lk").toFile()
        fun box() = com.jugnuclip.app.usage.LookOutbox(dir)
        fun n(i: Int) = buildJsonObject { put("n", i) }
        box().add(n(1), 111L); box().add(n(2)); box().add(n(3)); val got = mutableListOf<Int>()
        for (bad in listOf(0, 500, 401, 429)) box().flush { bad }; assertEquals(3, box().size)
        box().flush { b -> val i = b["n"]!!.jsonPrimitive.int; got += i; if (i == 1) { assertEquals(111L, b["when"]!!.jsonPrimitive.long); 201 } else if (i == 2) 400 else 0 }
        assertEquals(listOf(1, 2, 3), got); assertEquals(1, box().size); box().flush { 200 }; box().flush { fail("dobara nahi") }
        repeat(30) { box().add(n(it)) }; assertEquals(20, box().size); box().flush { got += it["n"]!!.jsonPrimitive.int; 201 }; assertEquals(29, got.last()); box().add(n(1)); box().clear(); assertEquals(0, box().size)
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
