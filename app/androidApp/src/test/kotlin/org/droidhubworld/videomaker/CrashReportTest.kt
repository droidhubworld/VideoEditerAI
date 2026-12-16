package org.droidhubworld.videomaker

import kotlinx.serialization.json.jsonPrimitive
import org.droidhubworld.videomaker.logging.CrashStore
import org.droidhubworld.videomaker.logging.CrashUpload
import java.io.File
import kotlin.test.*

class CrashReportTest {
    private fun store() = CrashStore(kotlin.io.path.createTempDirectory("crash").toFile(), "app test")

    @Test fun fileNamesAndPathsNeverLeave() {
        val home = kotlin.io.path.createTempDirectory("h").toFile()
        val out = CrashStore(home, "i").redact("open ${home.absolutePath}/inputs/My Holiday 2026.mp4 failed; /storage/emulated/0/x content://media/1 token=abc")
        listOf("Holiday", home.absolutePath, "/storage", "content://", "abc").forEach { assertFalse(it in out, "$it in $out") }
    }

    @Test fun sentReportsAreDeletedAndFailedOnesStay() {
        val s = store()
        s.record("job", "job failed: autocut (exit 1)", RuntimeException("boom"))
        s.record("crash", "uncaught X", null, "d")
        assertEquals(0, CrashUpload.send(s, "install-1234", "1.0") { 0 })
        assertEquals(2, s.pending().size)
        val kinds = ArrayList<String>()
        assertEquals(2, CrashUpload.send(s, "install-1234", "1.0") { kinds += it["kind"]!!.jsonPrimitive.content; 201 })
        assertEquals(listOf("job", "crash"), kinds); assertTrue(s.pending().isEmpty())
    }
}
