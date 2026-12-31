package org.droidhubworld.timeline

import androidx.compose.ui.geometry.Rect
import org.droidhubworld.timeline.desk.*
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Guide ka "Timeline" hissa: `c-<naam>-before`, `c-<naam>` aur beech ki screens. */
internal class GuideTimeline : GuideBase() {
    private fun one(id: String, body: () -> Unit) { val only = System.getenv("GUIDE_ONLY")?.ifEmpty { null }?.split(','); if (only == null || id in only) runCatching(body).onFailure { println("GALTI $id ${it.message}") } }
    private fun stage(t: Timeline, scene: String = "temple", body: Desk.() -> Unit) = desk(t.copy(clips = t.clips.map { if (it.source == "temple.jpg") it.copy(source = "$scene.jpg") else it }), w = 390, h = 844, big = 2f, photo = pic("$scene.jpg"), setup = { photos["b.mp4"] = pic("visit.jpg", "friend.jpg"); photos["c.mp4"] = pic("trees.jpg") }) {
        wait(300); place("Pinch the timeline to zoom in and out")?.let { click(it.right + 12f, it.center.y) }; wait(300); body() }
    private fun Desk.show(name: String): Rect { fun at(): Rect { return place(name, last = true) ?: place(name.replace(' ', '\n'), last = true)!! }; repeat(8) { val a = at(); if (a.center.x !in 60f..340f) wheel(200f, a.center.y, (a.center.x - 220f) / 10f) }; wait(300); return at().icon() }
    private fun Desk.pill(t: String, last: Boolean = true) = place(t, last)!!.grow(9f)
    private fun Desk.pick(x: Float = 320f) { click(x, mainY); wait(300) }
    private fun Desk.forward(seconds: Float, y: Float = 640f) { drag(330f, y, 330f - seconds * 71f, y); wait(500) }
    private fun Desk.film() = Rect(108f, mainY - 28f, 386f, mainY + 28f)
    private val cut = Rect(106f, 480f, 142f, 514f); private val undo = Rect(40f, 480f, 76f, 514f)
    private val film = Timeline(clips = listOf(Clip("a.mp4", duration = 3.0, motion = "none"), Clip("b.mp4", duration = 3.0, motion = "none"), Clip("c.mp4", duration = 3.0, motion = "none")))
    @Test fun timeline() {
        if (System.getenv("GUIDE") == null) return
        one("move") { stage(film) { forward(1f); shot("c-move", "film" to Rect(8f, 525f, 384f, mainY + 28f), "play" to Rect(8f, 478f, 42f, 514f), "undo" to Rect(40f, 480f, 110f, 514f), "full" to place("0:01 / 0:09")!!.let { Rect(it.left - 48f, 480f, it.left - 10f, 514f) }) } }
        one("split") { stage(film) { pick(); shot("c-clip", "clip" to film()); forward(1.5f); shot("c-split-before", "film" to film(), "cut" to cut); click(124f, 497f); wait(500); shot("c-split", "film" to film(), "cut" to cut, "undo" to undo) } }
        one("trim") { stage(film) { pick(); forward(2f); val x = 195f + 71f; shot("c-trim-before", "edge" to Rect(x - 4f, mainY - 28f, x + 22f, mainY + 28f)); drag(x + 8f, mainY, x - 50f, mainY); wait(600); shot("c-trim", "film" to film()) } }
        one("delete") { stage(film) { pick(); shot("c-delete-before", "tool" to show("Delete")); tool("Delete"); wait(600); shot("c-delete", "film" to film(), "undo" to undo) } }
        one("copy") { stage(film) { pick(); shot("c-copy-before", "tool" to show("Duplicate")); shot("c-copy-tools", "copy" to show("Copy"), "paste" to place("Paste", last = true)!!.icon()); tool("Duplicate"); wait(600); shot("c-copy", "film" to film()) } }
        one("order") { stage(film) { pick(); shot("c-order-before", "tool" to show("Rearrange")); tool("Rearrange"); wait(700); val y = place("#1 · 0:03")!!.center.y; shot("c-order", "cards" to Rect(8f, y - 74f, 384f, y + 28f), "sort" to pill("⇅  Sort by name"), "reset" to pill("↺  Reset order"), "done" to done()) } }
        one("speed") { stage(film) { pick(); shot("c-speed-before", "tool" to show("Speed")); tool("Speed"); wait(700); tap("2x"); wait(500); val y = place("0.5x")!!.center.y; shot("c-speed", "quick" to Rect(90f, y - 16f, 384f, y + 16f), "ruler" to Rect(8f, y + 18f, 384f, y + 66f), "smooth" to place("Smooth")!!.center.y.let { Rect(8f, it - 16f, 250f, it + 16f) }, "pitch" to pill("Keep pitch"), "done" to done()) } }
        one("freeze") { stage(film) { host.makes = true; pick(); forward(1f); val n = names().last { "freeze" in it.lowercase() }; shot("c-freeze-before", "tool" to show(n)); tool(n); wait(700); shot("c-freeze", "film" to film()) } }
        one("reverse") { stage(film) { host.makes = true; pick(); shot("c-reverse-before", "tool" to show("Reverse")); tool("Reverse"); wait(900); shot("c-reverse", "play" to pill("Preview"), "mute" to pill("Mute audio"), "done" to done()) } }
        one("replace") { stage(film) { pick(); shot("c-replace-before", "tool" to show("Replace")); tool("Replace"); wait(700); val y = near("Browse gallery"); click(60f, y + 60f); wait(600); shot("c-replace", "media" to Rect(8f, y + 22f, 384f, y + 104f), "browse" to pill("Browse gallery"), "keep" to pill("Keep effects"), "done" to done()) } }
        one("crop") { stage(film) { pick(); shot("c-crop-before", "tool" to show("Crop")); tool("Crop"); wait(700); tap("1:1"); wait(500); val y = place("1:1")!!.center.y; shot("c-crop", "shapes" to Rect(8f, y - 46f, 384f, y + 14f), "ruler" to Rect(8f, y + 18f, 384f, y + 66f), "picture" to Rect(40f, 20f, 350f, 540f), "done" to done()) } }
        one("rotate") { stage(film) { pick(); shot("c-rotate-before", "tool" to show("Rotate")); tool("Rotate"); wait(700); tap("Flip H"); wait(500); val y = place("Flip H")!!.center.y; shot("c-rotate", "turn" to Rect(8f, y - 44f, 384f, y + 16f), "ruler" to Rect(8f, y + 26f, 384f, y + 82f), "level" to pill("Auto-Level"), "done" to done()) } }
        one("ratio") { stage(film) { shot("c-ratio-before", "tool" to show("Ratio")); tool("Ratio"); wait(700); place("16:9", last = true)!!.center.let { click(it.x, it.y - 34f) }; wait(700); val y = place("16:9", last = true)!!.center.y; shot("c-ratio", "shapes" to Rect(8f, y - 66f, 384f, y + 30f), "fit" to place("Fit (whole video)")!!.center.y.let { Rect(8f, it - 20f, 384f, it + 20f) }, "face" to place("Follow the face")!!.let { Rect(8f, it.top - 10f, 384f, it.bottom + 26f) }, "done" to done()) } }
        one("back") { stage(film) { tool("Ratio"); wait(600); place("16:9", last = true)!!.center.let { click(it.x, it.y - 34f) }; wait(500); tap("Fit (whole video)"); wait(500); tap("Done"); wait(500); shot("c-back-before", "tool" to show("BG")); tool("BG"); wait(600); val y = place("Sunset")!!.center.y; tap("Blur"); wait(600); click(place("Medium")!!.center.x, near("Medium") - 30f); wait(700); shot("c-back", "kinds" to place("Pattern", last = true)!!.let { Rect(8f, it.top - 28f, 384f, it.bottom + 6f) }, "done" to done()) } }
        one("collage") { stage(film) { shot("c-collage-before", "tool" to show("Collage")); tool("Collage"); wait(700); val y = place("All")!!.center.y; shot("c-collage-pick", "count" to Rect(8f, y - 16f, 384f, y + 16f), "shapes" to Rect(8f, y + 18f, 384f, y + 160f)); click(195f, y + 56f); wait(900); click(195f, 154f); wait(700); shot("c-collage-media", "media" to Rect(8f, 218f, 384f, 344f), "phone" to pill("＋  From phone"), "ok" to pill("Done")); click(59f, 290f); wait(200); click(183f, 290f); wait(200); tap("Done", last = true); wait(900); shot("c-collage", "done" to done(), "spacing" to pill("Spacing")) } }
        write("timeline")
    }
}
