package org.droidhubworld.videomaker

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import org.droidhubworld.videomaker.jobs.ToolContext
import org.droidhubworld.videomaker.model.EngineEvent
import org.droidhubworld.videomaker.storage.AppPaths
import org.droidhubworld.videomaker.tools.bestclips.*
import java.io.File
import kotlin.test.*

/** `bestclips_gold.json` asli bestclips.py se bani hai: score, cut aur chune hue pal yahan bhi wahi hone chahiye. */
class BestClipsTest {
    private val gold = Json.parseToJsonElement(javaClass.getResource("/bestclips_gold.json")!!.readText()).jsonObject
    private fun JsonObject.nums(k: String) = this[k]!!.jsonArray.map { it.jsonPrimitive.double }.toDoubleArray()
    private val videos = gold["videos"]!!.jsonArray.map { it.jsonObject }
    private fun stats(v: JsonObject) = VideoStats(v.nums("motion"), v.nums("sharp"), v.nums("bright"), v.nums("sat"), v.nums("loud"))

    @Test fun scoreAndCutsMatchPython() {
        for (v in videos) {
            val (s, cut) = ClipScorer.score(stats(v))
            v.nums("score").forEachIndexed { i, want -> assertEquals(want, s[i], 2e-3, "${v["name"]} @$i") }
            assertEquals(v.nums("cut").map { it > 0 }, cut.toList())
        }
    }

    @Test fun chosenWindowsMatchPython() {
        val (picks, notes) = ClipScorer.best(videos.map { it["name"]!!.jsonPrimitive.content to stats(it) }, 3.0, 8)
        val want = gold["picks"]!!.jsonArray.map { it.jsonArray }
        assertEquals(want.map { it[1].jsonPrimitive.content to it[2].jsonPrimitive.double }, picks.map { it.video to it.start })
        assertFalse(notes.first { it.video == "tiny.mp4" }.used)
    }

    @Test fun statsBuilderMatchesPythonOnSameFrames() {
        val b = StatsBuilder()
        for (k in 0 until 4) b.add(FloatArray(96 * 96) { i -> val x = i % 96; val y = i / 96; ((x * 7 + y * 13 + k * 29 + (x * y) % 11) % 251).toFloat() }, 0.0)
        val st = b.build(null); val f = gold["formula"]!!.jsonObject
        f.nums("motion").forEachIndexed { i, w -> assertEquals(w, st.motion[i], 1e-3) }
        f.nums("sharp").forEachIndexed { i, w -> assertEquals(w, st.sharp[i], w * 1e-4 + 1e-3) }
        f.nums("bright").forEachIndexed { i, w -> assertEquals(w, st.bright[i], 1e-3) }
    }

    @Test fun cardOrderTakesOneFromEachVideoFirst() {
        val got = ClipScorer.forCards(listOf(Pick(3.0, "a", 0.0), Pick(2.0, "a", 5.0), Pick(1.0, "b", 1.0)))
        assertEquals(listOf("a", "b", "a"), got.map { it.video })
    }

    @Test fun toolWritesClipsHighlightAndReport() = runBlocking {
        val home = java.nio.file.Files.createTempDirectory("bc").toFile()
        try {
            val paths = AppPaths(home)
            val src = File(paths.inputs, "v").apply { mkdirs() }
            videos.forEach { File(src, it["name"]!!.jsonPrimitive.content).writeText("x") }
            val byName = videos.associate { it["name"]!!.jsonPrimitive.content to stats(it) }
            val joined = mutableListOf<Int>()
            val media = object : ClipMedia {
                override fun isWide(file: File) = false
                override suspend fun join(parts: List<Part>, width: Int, height: Int, out: File, progress: (Float) -> Unit) { joined += parts.size; out.writeText("v") }
                override fun contactSheet(parts: List<Part>, labels: List<String>, out: File) { out.writeText("s") }
            }
            val out = File(paths.inputs, "out")
            val ev = mutableListOf<EngineEvent>()
            val code = BestClipsTool(paths, { byName[it.name] }, media).run(listOf(src.path, "--out", out.path, "--len", "3", "--top", "4", "--yes"), ToolContext(File(home, "work/j"), { ev += it }, { false }))
            assertEquals(0, code, ev.toString())
            assertTrue(File(out, "highlight.mp4").isFile && File(out, "report.txt").isFile && File(out, "contact_sheet.jpg").isFile)
            assertEquals(joined.size - 1, File(out, "clips").list()!!.size)
            assertEquals(2, BestClipsTool(paths, { null }, media).run(listOf(File(home, "nope").path), ToolContext(home, {}, { false })))
        } finally { home.deleteRecursively() }
    }
}
