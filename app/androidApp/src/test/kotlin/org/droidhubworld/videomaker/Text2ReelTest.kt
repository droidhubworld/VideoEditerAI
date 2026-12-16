package org.droidhubworld.videomaker

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import org.droidhubworld.videomaker.jobs.ToolContext
import org.droidhubworld.videomaker.model.EngineEvent
import org.droidhubworld.videomaker.storage.AppPaths
import org.droidhubworld.videomaker.tools.text2reel.*
import java.io.File
import kotlin.test.*

/** Kotlin planner ka nateeja text2reel.py se milta hai: `text2reel_gold.json` Python se banayi gayi hai. */
class Text2ReelTest {
    private val baseJson = File("src/main/assets/bg_keywords.json").readText()
    private val kw = KeywordSet.parse(baseJson)

    @Test fun matchesPythonOnCardsDurationStyleAndBackground() {
        val gold = Json.parseToJsonElement(javaClass.getResource("/text2reel_gold.json")!!.readText()).jsonArray
        var cards = 0
        for (g in gold) {
            val o = g.jsonObject; val fmt = o["fmt"]!!.jsonPrimitive.content
            val plan = ReelPlanner.plan(o["text"]!!.jsonPrimitive.content, kw, fmt)
            val want = o["scenes"]!!.jsonArray
            assertEquals(want.size, plan.scenes.size, "cards: ${o["text"]}")
            want.forEachIndexed { i, w ->
                val s = plan.scenes[i]; val wo = w.jsonObject; cards++
                assertEquals(wo["card"]!!.jsonPrimitive.content, s.card)
                assertEquals(wo["dur"]!!.jsonPrimitive.double, s.duration, 0.0, s.card)
                assertEquals(wo["bg"]!!.jsonPrimitive.content, s.bg, s.card)
                assertEquals(wo["sp"]!!.jsonPrimitive.double, s.speed, 0.0)
                assertEquals(wo["mo"]!!.jsonPrimitive.content, s.motion)
                assertEquals(wo["why"]!!.jsonPrimitive.content, s.why, s.card)
                val wl = wo["lines"]!!.jsonArray
                assertEquals(wl.size, s.lines.size, s.card)
                wl.forEachIndexed { k, l ->
                    val lo = l.jsonObject; val m = s.lines[k]
                    assertEquals(lo["text"]!!.jsonPrimitive.content, m.text)
                    assertEquals(lo["color"]!!.jsonPrimitive.content, m.color, m.text)
                    assertEquals(lo["anim"]!!.jsonPrimitive.content, m.anim, m.text)
                    assertEquals(lo["size"]!!.jsonPrimitive.int, m.size, m.text)
                }
            }
        }
        assertTrue(cards >= 20, "$cards cards")
    }

    @Test fun toolWritesReelJsonAndPlan() = runBlocking {
        val home = java.nio.file.Files.createTempDirectory("t2r").toFile()
        try {
            val paths = AppPaths(home)
            val proj = File(paths.projects, "p1").apply { mkdirs() }
            val txt = File(File(proj, "input").apply { mkdirs() }, "text.txt").apply { writeText("गंगा बहुत पवित्र है। 5 लाख लोग आते हैं! जय गंगा मैया") }
            val ev = mutableListOf<EngineEvent>()
            val code = Text2ReelTool(paths, { baseJson }).run(listOf(txt.path, "--out", proj.path, "--format", "9:16", "--yes"), ToolContext(home, { ev += it }, { false }))
            assertEquals(0, code, ev.toString())
            val reel = Json.parseToJsonElement(File(proj, "reel.json").readText()).jsonObject
            assertEquals("9:16", reel["format"]!!.jsonPrimitive.content)
            val sc = reel["scenes"]!!.jsonArray
            assertTrue(sc.isNotEmpty())
            assertEquals("", sc[0].jsonObject["video"]!!.jsonPrimitive.content)
            assertTrue(sc[0].jsonObject["lines"]!!.jsonArray.isNotEmpty())
            assertTrue(File(proj, "plan.txt").isFile)
            // khaali text par saaf galti
            txt.writeText("  ")
            val ev2 = mutableListOf<EngineEvent>()
            assertEquals(2, Text2ReelTool(paths, { baseJson }).run(listOf(txt.path, "--out", proj.path), ToolContext(home, { ev2 += it }, { false })))
            assertTrue(ev2.any { it is EngineEvent.Error })
        } finally { home.deleteRecursively() }
    }
}
