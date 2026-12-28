package com.jugnuclip.app

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.toList
import com.jugnuclip.app.device.DeviceDoctor
import com.jugnuclip.app.device.DeviceFacts
import com.jugnuclip.app.jobs.*
import com.jugnuclip.app.model.EngineEvent
import com.jugnuclip.app.mvi.MviStore
import com.jugnuclip.app.storage.AppPaths
import com.jugnuclip.app.tools.autocut.*
import com.jugnuclip.app.storage.ProjectStore
import com.jugnuclip.app.storage.ProjectScope
import java.io.File
import kotlin.test.*

class DeviceDoctorTest {
    private fun f(ram: Long = 3_800_000_000, free: Long = 8_000_000_000, abis: List<String> = listOf("arm64-v8a", "armeabi-v7a")) = DeviceFacts(ram, free, abis, 34)
    private fun bad(x: DeviceFacts) = DeviceDoctor.checks(x, false).filter { !it.ok && it.required }.map { it.name }

    @Test fun fourGbPhoneThatReports3_8GbPasses() = assertTrue(bad(f()).isEmpty())
    @Test fun twoGbPhoneFails() = assertEquals(listOf("RAM"), bad(f(ram = 2_000_000_000)))
    @Test fun lowStorageFails() = assertEquals(listOf("Storage"), bad(f(free = 100_000_000)))
    @Test fun only32BitFails() = assertEquals(listOf("64-bit processor"), bad(f(abis = listOf("armeabi-v7a"))))
    @Test fun modelsMissingIsNotBlocking() = assertTrue(DeviceDoctor.checks(f(), false).first { it.name.startsWith("Voice") }.required.not())
}

class MviStoreTest {
    @Test fun stateChangesOnlyThroughIntents() {
        val s = MviStore(0) { a: Int, i: Int -> a + i }
        s.dispatch(2); s.dispatch(3); assertEquals(5, s.state.value)
    }
}

class JobHostTest {
    private class Ok : AndroidTool {
        override suspend fun run(args: List<String>, ctx: ToolContext): Int { ctx.emit(EngineEvent.Log("hi ${args.joinToString()}")); return 0 }
    }
    private class Slow : AndroidTool {
        override suspend fun run(args: List<String>, ctx: ToolContext): Int { delay(60_000); return 0 }
    }
    private fun host(scope: CoroutineScope, vararg t: Pair<String, AndroidTool>) =
        JobHost(scope, ToolRegistry(mapOf(*t)), kotlin.io.path.createTempDirectory("work").toFile())

    @Test fun runsToolAndReplaysEventsThenEnds() = runBlocking {
        val h = host(this, "autocut" to Ok())
        val j = h.start("autocut.py", listOf("a", "b"))
        val ev = withTimeout(5000) { h.events(j.id).toList() }
        assertEquals(listOf(EngineEvent.Log("hi a, b"), EngineEvent.End), ev)
        assertEquals("done", h.job(j.id).status); assertEquals(0, h.job(j.id).exitCode)
        assertEquals(ev, withTimeout(5000) { h.events(j.id).toList() })     // baad me dekhne par bhi wahi
    }

    @Test fun unknownToolSaysComingSoonAndFails() = runBlocking {
        val h = host(this)
        val j = h.start("makereel.py", emptyList())
        val ev = withTimeout(5000) { h.events(j.id).toList() }
        assertTrue(ev.first() is EngineEvent.Error && ev.last() == EngineEvent.End)
        assertEquals("failed", h.job(j.id).status)
    }

    @Test fun stopCancelsRunningTool() = runBlocking {
        val h = host(this, "bestclips" to Slow())
        val j = h.start("bestclips.py", emptyList())
        delay(100); h.stop(j.id)
        withTimeout(5000) { h.events(j.id).toList() }
        assertEquals("stopped", h.job(j.id).status)
    }
}

class LocalProjectStoreTest {
    private fun store() = ProjectStore(AppPaths(kotlin.io.path.createTempDirectory("home").toFile()))

    @Test fun createdInsidePrivateFolderAndNoDuplicates() {
        val s = store(); val p = s.create(" Meri reel ")
        assertEquals("Meri reel", p.name); assertTrue(File(p.path).isDirectory)
        assertFailsWith<IllegalArgumentException> { s.create("meri REEL") }
        assertFailsWith<IllegalArgumentException> { s.create("   ") }
        assertEquals("raw", s.setRaw(p.id, "raw").raw)
    }

    /** Home ka "Video editor" isi code se agla naam aazmata hai; galat code par button chupchaap kuchh nahi karta tha. */
    @Test fun saysWhyTheNameWasRefused() {
        val s = store(); s.create("Video 1")
        assertEquals("nameTaken", s.nameProblem(" video 1 ")); assertEquals("nameEmpty", s.nameProblem("  ")); assertEquals("badRequest", s.nameProblem("Video 2"))
    }

    @Test fun deleteRemovesFolderAndEntry() {
        val s = store(); val p = s.create("x"); File(p.path, "a.txt").writeText("1")
        s.delete(p.id); assertTrue(s.list().isEmpty()); assertFalse(File(p.path).exists())
    }

    @Test fun safeBlocksOutsideAndPrivateFolders() {
        val home = kotlin.io.path.createTempDirectory("home").toFile(); val a = AppPaths(home)
        assertNotNull(a.safe(File(a.projects, "p1").path))
        assertNull(a.safe(home.parentFile.path)); assertNull(a.safe(home.path + "/../x"))
        assertNull(a.safe(a.config.path)); assertNull(a.safe(a.models.path)); assertNull(a.safe(File(a.models, "w.bin").path))
    }
}

class DeadAirTest {
    private val cues = listOf(
        Cue(0.0, 2.0, " Hello everyone welcome to the channel"), Cue(2.1, 2.6, " um"), Cue(3.5, 6.0, " Today we will talk about editing"),
        Cue(6.2, 8.0, " Today we will talk about editing videos"), Cue(8.1, 8.5, " so yeah"), Cue(9.0, 10.0, " um"), Cue(10.2, 12.0, " Let's begin now"))

    @Test fun matchesPythonDeadairOnEnglish() {
        // Python (Tools/deadair.py --floor 0.45) ka asli nateeja
        val expected = listOf(
            Triple("FILLER", 2.1, 2.6), Triple("DEAD", 2.825, 3.275), Triple("REPEAT", 3.5, 6.0), Triple("FILLER", 8.1, 8.5),
            Triple("DEAD", 8.725, 8.775), Triple("FILLER", 9.0, 10.0))
        val got = DeadAir.plan(cues + Cue(14.0, 16.0, " Another line here"), 0.45)
        assertEquals(expected + Triple("DEAD", 12.225, 13.775), got.map { Triple(it.kind, it.start, it.end) })
    }

    @Test fun hindiRepeatIsCaughtToo() {
        val c = DeadAir.plan(listOf(Cue(14.0, 16.0, " हम शुरू करते हैं"), Cue(16.1, 18.0, " हम शुरू करते हैं")))
        assertEquals(listOf("REPEAT"), c.map { it.kind }); assertEquals(14.0, c[0].start)
    }

    @Test fun keepRangesLikeAutocutPy() {
        val cuts = listOf(Cut("DEAD", 2.0, 3.0, ""), Cut("FILLER", 2.5, 4.0, ""), Cut("DEAD", 9.0, 10.0, ""))
        assertEquals(listOf(0.0 to 2.0, 4.0 to 9.0, 10.0 to 12.0), DeadAir.keepRanges(cuts, 12.0))
        assertEquals(listOf(0.0 to 5.0), DeadAir.keepRanges(emptyList(), 5.0))
    }
}

class SpeechGateTest {
    private fun energy(vararg segs: Pair<Double, Double>, total: Double = 10.0): DoubleArray =
        DoubleArray((total / 0.02).toInt()) { i -> val t = i * 0.02; if (segs.any { t >= it.first && t < it.second }) 0.2 else 0.001 }

    @Test fun findsSpeechAndGaps() {
        val c = SpeechGate.cues(energy(1.0 to 3.0, 5.0 to 8.0), 0.02)
        assertEquals(2, c.size); assertEquals(1.0, c[0].start, 0.03); assertEquals(8.0, c[1].end, 0.03)
        val cuts = DeadAir.plan(c, 0.45)
        assertEquals(listOf("DEAD"), cuts.map { it.kind }); assertEquals(3.2, cuts[0].start, 0.05)   // 3.0 + floor/2
    }

    @Test fun shortDipsInsideSpeechAreKept() = assertEquals(1, SpeechGate.cues(energy(1.0 to 2.0, 2.1 to 4.0), 0.02).size)
    @Test fun clicksAreNotSpeech() = assertTrue(SpeechGate.cues(energy(1.0 to 1.04), 0.02).isEmpty())
    @Test fun silenceOnlyGivesNothing() = assertTrue(SpeechGate.cues(energy(), 0.02).isEmpty())
}

class AutocutToolTest {
    private val home = kotlin.io.path.createTempDirectory("ac").toFile()
    private val paths = AppPaths(home)
    private fun video(): File = File(paths.projects, "p1/in.mp4").apply { parentFile.mkdirs(); writeText("x") }
    private fun ctx(ev: MutableList<EngineEvent>) = ToolContext(File(home, "w").apply { mkdirs() }, { ev += it }, { false })
    private val speech = DoubleArray(500) { i -> val t = i * 0.02; if (t in 1.0..3.0 || t in 5.0..8.0) 0.2 else 0.001 }

    @Test fun plansCutsAndCallsCutterWithKeepRanges() = runBlocking {
        var got: List<Pair<Double, Double>>? = null
        val tool = AutocutTool(paths, { _, _ -> speech }, { 10.0 }, { _, keep, out, p -> got = keep; p(1f); out.writeText("mp4") })
        val ev = mutableListOf<EngineEvent>(); val v = video()
        assertEquals(0, tool.run(listOf(v.path, "--out", File(paths.projects, "p1/autocut").path, "--floor", "0.45", "--yes"), ctx(ev)))
        assertEquals(2, got!!.size); assertEquals(0.0, got!![0].first, 0.01); assertEquals(3.2, got!![0].second, 0.05); assertEquals(4.8, got!![1].first, 0.05)
        assertTrue(File(paths.projects, "p1/autocut/in_cut.mp4").isFile && File(paths.projects, "p1/autocut/cuts.txt").isFile)
        assertTrue(ev.any { it is EngineEvent.Step && it.step == 3 })
    }

    @Test fun noAudioAndOutsideFileAreRefused() = runBlocking {
        val tool = AutocutTool(paths, { _, _ -> null }, { 10.0 }, { _, _, _, _ -> error("na chale") })
        val ev = mutableListOf<EngineEvent>()
        assertEquals(2, tool.run(listOf(video().path), ctx(ev))); assertTrue(ev.last() is EngineEvent.Error)
        ev.clear(); assertEquals(2, tool.run(listOf("/etc/hosts"), ctx(ev))); assertTrue(ev.single() is EngineEvent.Error)
    }

    @Test fun tightVideoCutsNothing() = runBlocking {
        val tight = DoubleArray(500) { 0.2 }
        val tool = AutocutTool(paths, { _, _ -> tight }, { 10.0 }, { _, _, _, _ -> error("na chale") })
        val ev = mutableListOf<EngineEvent>(); assertEquals(0, tool.run(listOf(video().path), ctx(ev)))
    }
}


class ProjectScopeTest {
    @Test fun videosChosenInSceneEditorMoveIntoProject() {
        val paths = AppPaths(kotlin.io.path.createTempDirectory("h").toFile())
        val clip = File(paths.inputs, "1-a.mp4").apply { writeText("x") }
        val project = File(paths.projects, "p1").apply { mkdirs() }
        val out = ProjectScope.adoptText(paths, project, """{"video": "${clip.path}"}""")
        val moved = File(project, "inputs/1-a.mp4")
        assertTrue(moved.isFile); assertFalse(clip.exists()); assertTrue(moved.name in out && "p1" in out)
    }

    @Test fun sharedOutputFolderIsNotAProject() {
        val paths = AppPaths(kotlin.io.path.createTempDirectory("h").toFile())
        assertNull(ProjectScope.projectOf(paths, listOf("--out", File(paths.projects, "Output/autocut_1").path)))
    }

    private val paths = AppPaths(kotlin.io.path.createTempDirectory("home").toFile())
    private val store = ProjectStore(paths)

    @Test fun inputMovesIntoOwnProjectAndOtherProjectUntouched() {
        val a = store.create("A"); val b = store.create("B")
        val picked = File(paths.inputs, "1-clip.mp4").apply { writeText("v") }
        File(b.path, "keep.txt").writeText("b")
        val args = listOf(picked.path, "--out", File(a.path, "autocut").path)
        val proj = ProjectScope.projectOf(paths, args)!!
        assertEquals(File(a.path).canonicalFile, proj.canonicalFile)
        val new = ProjectScope.adopt(paths, proj, args)
        assertEquals(File(a.path, "inputs/1-clip.mp4").canonicalPath, File(new[0]).canonicalPath)
        assertTrue(File(new[0]).isFile && !picked.exists())
        assertTrue(File(b.path, "keep.txt").isFile)
    }

    @Test fun deleteProjectRemovesEverythingInsideItself() {
        val a = store.create("A"); val b = store.create("B")
        File(a.path, "inputs").mkdirs(); File(a.path, "inputs/x.mp4").writeText("1")
        File(a.path, "autocut").mkdirs(); File(a.path, "autocut/x_cut.mp4").writeText("2")
        ProjectScope.workDir(File(a.path), "job-1").mkdirs()
        store.delete(a.id)
        assertFalse(File(a.path).exists()); assertTrue(File(b.path).isDirectory)
        assertEquals(listOf(b.id), store.list().map { it.id })
    }

    @Test fun outsideProjectsNotAdoptedAndStaleInputsPruned() {
        assertNull(ProjectScope.projectOf(paths, listOf("/etc/hosts", paths.inputs.path)))
        val old = File(paths.inputs, "old.mp4").apply { writeText("1"); setLastModified(System.currentTimeMillis() - 3 * 24 * 3600_000L) }
        val fresh = File(paths.inputs, "new.mp4").apply { writeText("1") }
        ProjectScope.pruneStaleInputs(paths); assertFalse(old.exists()); assertTrue(fresh.exists())
    }
}


class FadeAndTightTest {
    @Test fun fadeRampsAtBothEndsOnly() {
        assertEquals(0.0, FadeMath.gain(0, 48000, 2400), 1e-9)
        assertEquals(0.5, FadeMath.gain(1200, 48000, 2400), 1e-9)
        assertEquals(1.0, FadeMath.gain(24000, 48000, 2400), 1e-9)
        assertEquals(0.0, FadeMath.gain(47999, 48000, 2400), 1e-9)
        assertTrue(FadeMath.gain(10, 20, 2400) in 0.0..1.0)      // bahut chhota tukda bhi theek
    }

    @Test fun tightLeavesOnlyShortPauseOnEachSide() {
        val cues = listOf(Cue(0.0, 2.0, "a b c d"), Cue(5.0, 6.0, "e f g h"))        // 3s ki chuppi
        val normal = DeadAir.plan(cues, 0.45).single(); val tight = DeadAir.plan(cues, 0.45, 0.1).single()
        assertEquals(2.225, normal.start, 1e-6); assertEquals(4.775, normal.end, 1e-6)  // 2.55s kata, 0.45s bacha
        assertEquals(2.1, tight.start, 1e-6); assertEquals(4.9, tight.end, 1e-6)        // 2.8s kata, 0.2s bacha
    }

    @Test fun flooringToTwoSecondsKeepsShortPauses() {
        val cues = listOf(Cue(0.0, 2.0, "a b c d"), Cue(3.0, 4.0, "e f g h"), Cue(7.0, 8.0, "i j k l"))   // 1s aur 3s ki chuppi
        assertEquals(1, DeadAir.plan(cues, 2.0).size)
    }
}


class ResamplerAndTranscriptTest {
    @Test fun resamples48kTo16kInChunksSameAsOneShot() {
        val src = FloatArray(4800) { i -> Math.sin(i * 0.01).toFloat() }
        val one = ArrayList<Float>().also { Resampler(48000).feed(src, src.size, it) }
        val r = Resampler(48000); val chunked = ArrayList<Float>()
        var i = 0; while (i < src.size) { val n = minOf(1000, src.size - i); r.feed(src.copyOfRange(i, i + n), n, chunked); i += n }
        assertTrue(kotlin.math.abs(one.size - 1600) <= 2)
        assertEquals(one.size, chunked.size)
        for (k in one.indices) assertEquals(one[k], chunked[k], 1e-5f)
    }

    @Test fun sameRateIsPassThrough() {
        val out = ArrayList<Float>(); Resampler(16000).feed(floatArrayOf(0.1f, 0.2f, 0.3f), 3, out); assertEquals(listOf(0.1f, 0.2f, 0.3f), out)
    }

    @Test fun transcriptRoundTripAndNonSpeechTagsDropped() {
        val cleaned = com.jugnuclip.app.whisper.Transcript.clean(listOf(
            Cue(0.0, 2.0, " नमस्ते दोस्तों "), Cue(2.0, 3.0, " [BLANK_AUDIO]"), Cue(3.0, 4.0, "(music)"), Cue(4.0, 4.0, "x"), Cue(5.0, 6.0, "फिर मिलेंगे")))
        assertEquals(listOf("नमस्ते दोस्तों", "फिर मिलेंगे"), cleaned.map { it.text })
        val f = File.createTempFile("trj", ".json"); com.jugnuclip.app.whisper.Transcript.write(f, cleaned)
        assertEquals(cleaned, com.jugnuclip.app.whisper.Transcript.read(f))
        assertNull(com.jugnuclip.app.whisper.Transcript.read(File("/nonexistent.json")))
    }

    @Test fun whisperJsonFromPythonStillReadable() {
        val f = File.createTempFile("pyj", ".json"); f.writeText("""{"text":"x","segments":[{"id":0,"start":0.0,"end":1.5,"text":" hello"}],"language":"en"}""")
        assertEquals(listOf(Cue(0.0, 1.5, " hello")), com.jugnuclip.app.whisper.Transcript.read(f))
    }
}

class ModelDownloaderTest {
    private val body = ByteArray(300_000) { (it * 31 % 251).toByte() }
    private val sha = com.jugnuclip.app.whisper.ModelDownloader().let { d -> File.createTempFile("bin", ".bin").also { it.writeBytes(body) }.let(d::sha256) }
    private fun server(rangeOk: Boolean = true, data: ByteArray = body, stopAfter: Int = -1, hits: MutableList<String> = mutableListOf()): com.sun.net.httpserver.HttpServer =
        com.sun.net.httpserver.HttpServer.create(java.net.InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/m") { ex ->
                hits += (ex.requestHeaders.getFirst("Range") ?: "-") + "|" + (ex.requestHeaders.getFirst("X-Api-Key") ?: "nokey")
                val range = ex.requestHeaders.getFirst("Range")?.let { Regex("bytes=(\\d+)-").find(it)?.groupValues?.get(1)?.toInt() }
                if (range != null && rangeOk) { ex.sendResponseHeaders(206, (data.size - range).toLong()); ex.responseBody.use { it.write(data, range, data.size - range) } }
                else { ex.sendResponseHeaders(200, data.size.toLong()); ex.responseBody.use { it.write(data) } }
            }
            start()
        }
    private fun spec(vararg urls: String) = com.jugnuclip.app.whisper.ModelSpec("m.bin", body.size.toLong(), sha, urls.toList())
    private fun dir() = kotlin.io.path.createTempDirectory("md").toFile()

    @Test fun downloadsVerifiesAndMarksReady() {
        val s = server(); val d = dir(); val dest = File(d, "m.bin")
        try { com.jugnuclip.app.whisper.ModelDownloader().download(spec("http://127.0.0.1:${s.address.port}/m"), dest, { false }) { _, _ -> } } finally { s.stop(0) }
        assertTrue(dest.isFile && dest.length() == body.size.toLong() && File(dest.path + ".ok").isFile && !File(dest.path + ".part").exists())
    }

    @Test fun badFirstSourceFallsBackToSecondAndKeyOnlyGoesToOwnServer() {
        val bad = server(data = ByteArray(body.size)); val good = server(hits = mutableListOf())
        val hitsBad = mutableListOf<String>(); val own = server(hits = hitsBad)
        val dest = File(dir(), "m.bin")
        try {
            val ownBase = "http://127.0.0.1:${own.address.port}"
            com.jugnuclip.app.whisper.ModelDownloader { url -> if (url.startsWith(ownBase)) "KEY123" else null }
                .download(spec("http://127.0.0.1:${bad.address.port}/m", "$ownBase/m"), dest, { false }) { _, _ -> }
        } finally { bad.stop(0); good.stop(0); own.stop(0) }
        assertTrue(dest.isFile)
        assertEquals(listOf("-|KEY123"), hitsBad)        // apne server ko chaabi gayi, kharab wale ko nahi
    }

    @Test fun resumesFromPartAndStopKeepsPart() {
        val hits = mutableListOf<String>(); val s = server(hits = hits); val d = dir(); val dest = File(d, "m.bin")
        File(d, "m.bin.part").writeBytes(body.copyOf(100_000))
        try { com.jugnuclip.app.whisper.ModelDownloader().download(spec("http://127.0.0.1:${s.address.port}/m"), dest, { false }) { _, _ -> } } finally { s.stop(0) }
        assertEquals("bytes=100000-|nokey", hits.single()); assertEquals(sha, com.jugnuclip.app.whisper.ModelDownloader().sha256(dest))

        val s2 = server(); val d2 = dir(); var calls = 0
        try {
            assertFailsWith<java.util.concurrent.CancellationException> {
                com.jugnuclip.app.whisper.ModelDownloader().download(spec("http://127.0.0.1:${s2.address.port}/m"), File(d2, "m.bin"), { ++calls > 2 }) { _, _ -> }
            }
        } finally { s2.stop(0) }
        assertTrue(File(d2, "m.bin.part").isFile && !File(d2, "m.bin").exists())
    }

    @Test fun allSourcesBadFailsClearly() {
        val bad = server(data = ByteArray(body.size)); val d = dir()
        try { assertFailsWith<java.io.IOException> { com.jugnuclip.app.whisper.ModelDownloader().download(spec("http://127.0.0.1:${bad.address.port}/m"), File(d, "m.bin"), { false }) { _, _ -> } } } finally { bad.stop(0) }
        assertFalse(File(d, "m.bin").exists()); assertFalse(File(d, "m.bin.part").exists())
    }
}
