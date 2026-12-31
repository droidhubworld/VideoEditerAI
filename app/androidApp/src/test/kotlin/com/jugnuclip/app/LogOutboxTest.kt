package com.jugnuclip.app

import com.jugnuclip.app.usage.LogOutbox
import com.jugnuclip.app.usage.TestBook
import kotlinx.serialization.json.*
import java.io.File
import kotlin.test.*

/** Bina internet: log, test ki suchi aur nateeje phone me; net aate hi server par, har cheez ek hi baar. */
class LogOutboxTest {
    private val dir = kotlin.io.path.createTempDirectory("log").toFile()
    @AfterTest fun clean() { dir.deleteRecursively() }
    private fun JsonObject.s(k: String) = getValue(k).jsonPrimitive.content

    @Test fun logsWaitOnPhoneThenGo() {
        var code = 0; val got = mutableListOf<JsonObject>(); val box = LogOutbox(dir, { "phone1" }, "1.0") { got += it; code }
        for ((i, n) in listOf("editor-log-1", "editor-log-2", "editor-log-3").withIndex()) File(dir, "$n.txt").apply { writeText("JugnuClip editor log $i") }.setLastModified(1_700_000_000_000 + i * 60_000L)
        File(dir, "editor-log-1.m4a").writeBytes(ByteArray(2000)); File(dir, "editor-log-9.m4a").writeBytes(ByteArray(2000))   // 9 = abhi record ho raha hai
        assertEquals(0, box.flush()); assertEquals(1, got.size, "net nahi: pehli par hi ruko"); assertEquals(3, box.waiting().size); assertTrue(File(dir, "editor-log-1.m4a").exists())
        got.clear(); code = 201; assertEquals(3, box.flush()); assertEquals(listOf("0", "1", "2"), got.map { it.s("text").last().toString() }); assertEquals("1700000000000", got[0].s("when")); assertTrue("audio" in got[0] && "audio" !in got[1])
        assertEquals(listOf("editor-log-9.m4a"), dir.list()!!.toList()); assertEquals(0, box.flush())
    }

    @Test fun refusedLogIsKeptAndDoesNotBlock() {
        File(dir, "a.txt").apply { writeText("galat") }.setLastModified(1000); File(dir, "b.txt").apply { writeText("theek") }.setLastModified(2000)
        val box = LogOutbox(dir, { "" }, "") { if (it.s("text") == "galat") 400 else 201 }
        assertEquals(1, box.flush()); assertTrue(File(dir, "a.txt").exists()); assertTrue(box.waiting().isEmpty())
    }

    @Test fun testListAndResultsOffline() {
        var net = true; val sent = mutableListOf<String>(); val book = { TestBook(dir, { if (net) "{suchi}" else null }) { id, b -> if (!net) 0 else if (id == "nahi") 400 else { sent += "$id ${b.s("status")} ${b.s("when")}"; 200 } } }
        val b = book(); assertNull(b.saved()); assertEquals("{suchi}", b.fetch()); net = false; assertNull(b.fetch()); assertEquals("{suchi}", b.saved())
        assertTrue(b.mark("hsl", "bad", "X", 5)); assertTrue(b.mark("hsl", "ok", "X", 7)); assertTrue(b.mark("tl-split", "ok", "X", 9)); assertTrue(sent.isEmpty())
        val again = book(); assertTrue(again.waiting()); assertEquals(mapOf("hsl" to "ok", "tl-split" to "ok"), again.mine())   // app band hokar khula
        net = true; again.flush(); assertEquals(listOf("hsl ok 7", "tl-split ok 9"), sent.sorted()); assertFalse(again.waiting()); assertFalse(again.mark("nahi", "ok", "X", 1)); assertFalse(again.waiting())
    }
}
