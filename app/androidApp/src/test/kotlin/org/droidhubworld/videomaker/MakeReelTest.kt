package org.droidhubworld.videomaker

import kotlinx.coroutines.runBlocking
import org.droidhubworld.videomaker.jobs.ToolContext
import org.droidhubworld.videomaker.model.EngineEvent
import org.droidhubworld.videomaker.storage.AppPaths
import org.droidhubworld.videomaker.tools.makereel.*
import org.droidhubworld.videomaker.tools.text2reel.*
import java.io.File
import kotlin.test.*

class MakeReelTest {
    @Test fun animationStartsHiddenAndSettles() {
        for (a in listOf("zin", "zout", "fl", "fr")) {
            assertEquals(0f, CardAnim.entry(a, 0f, .1f).alpha, a)
            assertEquals(Pose(1f), CardAnim.entry(a, 2f, .1f), a)
            assertTrue(CardAnim.entry(a, .4f, .1f).alpha > 0f, a)
        }
        assertTrue(CardAnim.entry("fl", .15f, .1f).dx < 0f); assertTrue(CardAnim.entry("fr", .15f, .1f).dx > 0f)
        assertEquals(0f, CardAnim.exit(3f, 3f).alpha, .001f); assertEquals(1f, CardAnim.exit(1f, 3f).alpha)
        assertEquals(0f, CardAnim.scrim(0f, 4f)); assertEquals(1f, CardAnim.scrim(2f, 4f))
    }

    @Test fun cameraNeverShowsOutsideTheFrame() {
        for (m in listOf("in", "out", "left", "right", "x")) for (i in 0..10) {
            val (z, x, y) = CardAnim.camera(m, i / 10f, i / 3f)
            assertTrue(z >= 1f && x in 0f..1f && y in 0f..1f, "$m $z $x $y")
        }
    }

    @Test fun spreaderGoesRoundAndMovesForwardInTheSameVideo() {
        val got = ClipSpreader.spread(listOf(3.0, 3.0, 3.0, 3.0), listOf("a" to 10.0, "b" to 4.0))
        assertEquals(listOf("a" to 0.0, "b" to 0.0, "a" to 3.0, "b" to 0.0), got)
        assertEquals(listOf(null), ClipSpreader.spread(listOf(3.0), emptyList()))
    }

    @Test fun toolChecksVideosAndFitsShortClips() = runBlocking {
        val home = java.nio.file.Files.createTempDirectory("mr").toFile()
        try {
            val paths = AppPaths(home)
            val proj = File(paths.projects, "p1").apply { mkdirs() }
            val raw = File(proj, "input/raw").apply { mkdirs() }
            File(raw, "a.mp4").writeText("x")
            var got: List<SceneClip> = emptyList(); var exported = ""
            val tool = MakeReelTool(paths, { 4.0 }, { _, clips, _, out, _ -> got = clips; out.writeText("v") }, { f -> exported = f.name; true })
            suspend fun run(json: String): Pair<Int, List<EngineEvent>> {
                File(proj, "reel.json").writeText(json)
                val ev = mutableListOf<EngineEvent>()
                return tool.run(listOf(proj.path), ToolContext(File(home, "work/j"), { ev += it }, { false })) to ev
            }
            val (bad, ev) = run("""{"scenes":[{"video":"","duration":3}]}""")
            assertEquals(2, bad); assertTrue(ev.any { it is EngineEvent.Error })
            // sirf naam: raw folder me dhundho; start itna aage ki video khatam ho jaye; aur chhoti video dheemi
            val (ok, ev2) = run("""{"raw":"${raw.path}","scenes":[{"video":"a.mp4","start":3,"duration":3},{"video":"a.mp4","duration":8}]}""")
            assertEquals(0, ok, ev2.toString())
            assertEquals(1.0, got[0].start, 1e-9); assertEquals(0.5, got[1].speed, 1e-9)
            assertEquals("p1.mp4", exported); assertTrue(File(proj, "final.mp4").isFile)
            // app ke bahar ki file kabhi nahi
            assertEquals(2, run("""{"scenes":[{"video":"/etc/hosts","duration":3}]}""").first)
        } finally { home.deleteRecursively() }
    }
}
