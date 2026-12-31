package org.droidhubworld.timeline

import androidx.compose.ui.geometry.Rect
import org.droidhubworld.timeline.desk.*
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Guide ka "Animation" hissa: `m-<naam>-before`, `m-<naam>` aur beech ki screens. */
internal class GuideMotion : GuideBase() {
    /** Itni der baad tasveer: animation beech me ho. */
    private val MID = 150
    private fun one(id: String, body: () -> Unit) { val only = System.getenv("GUIDE_ONLY")?.ifEmpty { null }?.split(','); if (only == null || id in only) runCatching(body).onFailure { println("GALTI $id ${it.message}") } }
    private fun stage(t: Timeline, scene: String = "temple", body: Desk.() -> Unit) = desk(t.copy(clips = t.clips.map { if (it.source == "temple.jpg") it.copy(source = "$scene.jpg") else it }), w = 390, h = 844, big = 2f, photo = pic("$scene.jpg"), setup = { photos["temple-2.jpg"] = pic("visit.jpg", "friend.jpg"); photos["friend.jpg"] = pic("visit.jpg", "friend.jpg") }) {
        wait(300); place("Pinch the timeline to zoom in and out")?.let { click(it.right + 12f, it.center.y) }; wait(300); body() }
    private fun Desk.show(name: String): Rect { var at = place(name, last = true)!!; repeat(5) { if (at.center.x !in 60f..340f) { wheel(200f, at.center.y, (at.center.x - 220f) / 10f); at = place(name, last = true)!! } }; wait(300); return place(name, last = true)!!.icon() }
    private fun Desk.band(t: String, up: Float = 16f, down: Float = 16f) = place(t)!!.let { Rect(8f, it.center.y - up, 382f, it.center.y + down) }
    private fun Desk.card(t: String) = place(t, last = true)!!.let { Rect(it.center.x - 36f, it.top - 70f, it.center.x + 36f, it.bottom + 4f) }
    private fun Desk.tab(t: String) = place(t, last = true)!!.grow(9f)
    private fun Desk.pickClip() { click(320f, mainY); wait(300) }
    private fun ruler(y: Float) = Rect(8f, y - 22f, 384f, y + 38f)
    @Test fun motion() {
        if (System.getenv("GUIDE") == null) return
        one("in") { stage(one()) { pickClip(); shot("m-clip", "tool" to show("Animation")); tool("Animation"); wait(700); shot("m-in-before", "in" to tab("In"), "groups" to band("Trending")); tap("Cross open"); wait(MID)
            shot("m-in", "in" to tab("In"), "groups" to band("Trending"), "one" to card("Cross open"), "all" to word("Apply to all")!!.let { Rect(it.left - 6f, it.top - 10f, it.right + 42f, it.bottom + 10f) }, "done" to done()) } }
        one("out") { stage(one()) { pickClip(); tool("Animation"); wait(700); tap("Out"); wait(500); shot("m-out-before", "out" to tab("Out")); tap("Eye open"); wait(MID); shot("m-out", "out" to tab("Out"), "one" to card("Eye open"), "done" to done()) } }
        one("combo") { stage(one()) { pickClip(); tool("Animation"); wait(700); tap("Combo"); wait(500); shot("m-combo-before", "combo" to tab("Combo")); tap("Rock"); wait(MID); shot("m-combo", "combo" to tab("Combo"), "one" to card("Rock"), "done" to done()) } }
        one("time") { stage(one()) { pickClip(); tool("Animation"); wait(700); tap("Zoom"); wait(900); shot("m-time-before", "one" to card("Zoom"), "time" to tab("Duration")); tap("Duration"); wait(500); drag(195f, 705f, 120f, 705f); wait(600); shot("m-time", "time" to tab("Duration"), "ruler" to ruler(690f), "done" to done()) } }
        one("strips") { stage(one()) { pickClip(); tool("Animation"); wait(700); tap("Strips"); wait(600); shot("m-strips-before", "group" to tab("Strips")); click(place("Zip strips")!!.center.x, near("Zip strips") - 30f); wait(560); shot("m-strips", "group" to tab("Strips"), "one" to card("Zip strips"), "done" to done()) } }
        one("over") { stage(one().copy(overlays = listOf(Overlay("friend.jpg", 0.0, 4.0, x = .5, y = .45, width = .6)))) { shot("m-over-pick", "layer" to Rect(105f, 90f, 285f, 400f)); click(195f, 250f); wait(400); shot("m-over-tool", "tool" to show("Animation")); tool("Animation"); wait(700); tap("Smoke"); wait(500); click(place("Inky smoke")!!.center.x, near("Inky smoke") - 30f); wait(620)
            shot("m-over", "in" to tab("In"), "group" to place("Smoke")!!.grow(9f), "one" to card("Inky smoke"), "done" to done()) } }
        val two = Timeline(clips = listOf(Clip("temple.jpg", duration = 1.5, motion = "none"), Clip("temple-2.jpg", duration = 4.0, motion = "none")))
        one("trans") { stage(two) { val x = 195f + 1.5f * 71f; shot("m-trans-before", "joint" to Rect(x - 18f, mainY - 18f, x + 18f, mainY + 18f)); click(x, mainY); wait(700); shot("m-trans-open", "groups" to band("Trending")); tap("White Line"); wait(1500)
            shot("m-trans-pick", "groups" to band("Trending"), "one" to card("White Line"), "all" to word("Apply to all")!!.let { Rect(it.left - 6f, it.top - 10f, it.right + 42f, it.bottom + 10f) }, "done" to done()); 
            val n = names().firstOrNull { it == "Duration" || it == "Adjust" }; if (n != null) { tap(n); wait(500); drag(195f, 623f, 125f, 623f); wait(1500); shot("m-ttime", "time" to tab(n), "ruler" to ruler(612f), "done" to done()) } } }
        one("mid") { stage(two.copy(clips = two.clips.mapIndexed { i, c -> if (i == 1) c.copy(transition = "j_white_line", transitionSeconds = 1.4) else c })) { drag(300f, 560f, 300f - 1.5f * 71f, 560f); wait(700); shot("m-trans") } }
        write("motion")
    }
}
