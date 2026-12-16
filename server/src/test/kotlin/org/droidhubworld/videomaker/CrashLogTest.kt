package org.droidhubworld.videomaker

import org.droidhubworld.videomaker.logging.CrashLog
import org.droidhubworld.videomaker.config.Config
import org.droidhubworld.videomaker.config.AppSettings
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlinx.serialization.json.*
import kotlin.test.*

class CrashLogTest {
    @AfterTest fun reset() { CrashLog.dirOverride = null }

    @Test fun writesReportWithStackAndHidesSecrets() {
        val dir = createTempDirectory("logs").toFile(); CrashLog.dirOverride = dir
        val e = IllegalStateException("kuch bigda token=abc123 vm_${"A".repeat(30)}")
        val f = CrashLog.record("test crash", e, "line1\nx-token: secret\nline3")!!
        assertTrue(f.parentFile == dir && f.name.startsWith("crash-"))
        val txt = f.readText()
        assertTrue("IllegalStateException" in txt && "CrashLogTest" in txt)          // stack trace
        assertTrue("--- last lines ---" in txt && "line3" in txt && "os      :" in txt)
        assertFalse("abc123" in txt); assertFalse("secret" in txt); assertFalse("A".repeat(30) in txt) // chaabi/token nahi
        val home = System.getProperty("user.home"); assertFalse(home in txt)
    }

    @Test fun keepsOnlyNewest20() {
        val dir = createTempDirectory("logs").toFile(); CrashLog.dirOverride = dir
        repeat(25) { CrashLog.record("n$it", RuntimeException("x")); Thread.sleep(3) }
        assertEquals(20, CrashLog.list().size)
    }

    @Test fun failedJobLeavesReport() {
        val dir = createTempDirectory("logs").toFile(); CrashLog.dirOverride = dir
        val j = org.droidhubworld.videomaker.jobs.Job("t1", "makereel", emptyList())
        j.add("""{"type":"error","text":"ffmpeg fail"}"""); j.finish(2)
        val rep = CrashLog.list().single().readText()
        assertTrue("job failed: makereel (exit 2)" in rep && "ffmpeg fail" in rep)
        val ok = org.droidhubworld.videomaker.jobs.Job("t2", "makereel", emptyList()); ok.finish(0)
        assertEquals(1, CrashLog.list().size) // safal job par koi report nahi
    }
}

class ToolsLocationTest {
    @Test fun rejectsFoldersInsideOrAboveWorkspaceAndRelative() {
        val root = Config.root
        assertFailsWith<IllegalArgumentException> { AppSettings.checkToolsParent("relative/path") }
        assertFailsWith<IllegalArgumentException> { AppSettings.checkToolsParent(File(root, "Output").path) }  // andar
        assertFailsWith<IllegalArgumentException> { AppSettings.checkToolsParent(root.parentFile.path) }        // upar
        assertFailsWith<IllegalArgumentException> { AppSettings.checkToolsParent("") }
    }
    @Test fun acceptsWritableFolderElsewhere() {
        val d = kotlin.io.path.createTempDirectory("ext").toFile()
        assertEquals(d.canonicalPath, AppSettings.checkToolsParent(d.path).path)
    }
}

class StopTaskTest {
    @Test fun stopCancelsInProcessTask() {
        val j = org.droidhubworld.videomaker.jobs.Jobs.startTask("@test") { job -> while (!job.stopRequested) Thread.sleep(20); throw java.util.concurrent.CancellationException("x") }
        assertTrue(org.droidhubworld.videomaker.jobs.Jobs.stop(j))
        repeat(100) { if (j.running) Thread.sleep(30) }
        assertEquals("stopped", j.status)
        assertFalse(org.droidhubworld.videomaker.jobs.Jobs.stop(j)) // dobara roko: kuch nahi
    }
}


class CrashUploadTest {
    @AfterTest fun reset() { CrashLog.dirOverride = null; AppSettings.apply(buildJsonObject { put("apiKey", "") }) }

    @Test fun sendsOnlyWhenUserAllowedOnceEachAndSkipsDevArtifacts() {
        val dir = kotlin.io.path.createTempDirectory("logs").toFile(); CrashLog.dirOverride = dir
        val got = mutableListOf<String>()
        val srv = com.sun.net.httpserver.HttpServer.create(java.net.InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/v1/crash") { ex -> got += ex.requestBody.readBytes().toString(Charsets.UTF_8); ex.sendResponseHeaders(201, -1); ex.close() }
            start()
        }
        try {
            val c = org.droidhubworld.videomaker.cloudclient.CloudClient("http://127.0.0.1:${srv.address.port}", "vm_testkey")
            CrashLog.record("job failed: makereel (exit 2)", null, "line1\nerr")
            Thread.sleep(3)
            CrashLog.record("uncaught crash (thread: x)", IllegalStateException("boom"))
            Thread.sleep(3)
            CrashLog.record("uncaught crash (thread: y)", NoClassDefFoundError("my/Class"))  // dev artifact
            AppSettings.apply(buildJsonObject { put("apiKey", "vm_testkey") })
            org.droidhubworld.videomaker.logging.CrashUpload.everyMs = 0
            // 2 jaate hain (3rd dev artifact), bhejne ke baad local file hat jaati hai, dobara kuch nahi
            assertEquals(2, org.droidhubworld.videomaker.logging.CrashUpload.flushIfDue(client = c))
            assertEquals(0, org.droidhubworld.videomaker.logging.CrashUpload.flushIfDue(client = c))
            assertEquals(2, got.size)
            assertTrue(got.any { """"kind":"job"""" in it } && got.any { """"kind":"crash"""" in it })
            assertFalse(got.any { "NoClassDefFound" in it })
            assertTrue(CrashLog.list().isEmpty(), "bheji hui files device se hat jaani chahiye")
        } finally { srv.stop(0) }
    }
}
