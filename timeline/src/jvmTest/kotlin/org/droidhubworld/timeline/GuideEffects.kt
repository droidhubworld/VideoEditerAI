package org.droidhubworld.timeline

import androidx.compose.ui.geometry.Rect
import org.droidhubworld.timeline.desk.*
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Guide ka "Effects aur Filters" hissa: `f-<naam>-before`, `f-<naam>` aur beech ki screens. */
internal class GuideEffects : GuideBase() {
    private fun one(id: String, body: () -> Unit) { val only = System.getenv("GUIDE_ONLY")?.ifEmpty { null }?.split(','); if (only == null || id in only) runCatching(body).onFailure { println("GALTI $id ${it.message}") } }
    private fun Desk.show(name: String): Rect { var at = place(name, last = true)!!; repeat(5) { if (at.center.x !in 60f..340f) { wheel(200f, at.center.y, (at.center.x - 220f) / 10f); at = place(name, last = true)!! } }; wait(300); return place(name, last = true)!!.icon() }
    private fun Desk.band(t: String, up: Float = 16f, down: Float = 16f) = place(t)!!.let { Rect(8f, it.center.y - up, 382f, it.center.y + down) }
    private fun Desk.card(t: String) = place(t, last = true)!!.let { Rect(it.center.x - 36f, it.top - 70f, it.center.x + 36f, it.bottom + 4f) }
    private val fx = Fx("camcorder", 0.0, 4.0)
    private fun Desk.strip(): Rect { val at = place("Main", last = true)!!; return Rect(195f, at.center.y - 15f, 384f, at.center.y + 15f) }
    private fun Desk.pickStrip() { val r = strip(); click(330f, r.center.y); wait(600) }
    private fun stage(t: Timeline, scene: String = "temple", body: Desk.() -> Unit) = desk(t.copy(clips = t.clips.map { if (it.source == "temple.jpg") it.copy(source = "$scene.jpg") else it }), w = 390, h = 844, big = 2f, photo = pic("$scene.jpg")) {
        wait(300); place("Pinch the timeline to zoom in and out")?.let { click(it.right + 12f, it.center.y) }; wait(300); body() }
    @Test fun effects() {
        if (System.getenv("GUIDE") == null) return
        one("filter") { stage(one()) { click(320f, mainY); wait(300); shot("f-clip", "tool" to show("Filters")); tool("Filters"); wait(700); shot("f-before", "groups" to band("Trending")); tap("Cine Rich"); wait(700)
            shot("f-filter", "groups" to band("Trending"), "one" to card("Cine Rich"), "amount" to band("Intensity", 14f, 14f).let { Rect(it.left, it.top, 236f, it.bottom) }, "all" to word("Apply to all")!!.let { Rect(it.left - 12f, it.top - 10f, 378f, it.bottom + 10f) }, "compare" to word("Compare")!!.grow(10f), "done" to done()) } }
        one("look") { stage(one()) { click(320f, mainY); wait(300); tool("Filters"); wait(700); tap("Presets"); wait(700); shot("f-look-before", "tab" to word("Presets")!!.grow(8f)); tap("4K"); wait(900)
            shot("f-look", "tab" to word("Presets")!!.grow(8f), "one" to card("4K").let { Rect(it.left - 8f, it.top, it.right + 8f, it.bottom) }, "amount" to band("Intensity", 14f, 14f), "compare" to word("Compare")!!.grow(10f), "done" to done()) } }
        one("mine") { stage(Timeline(clips = one().clips.mapIndexed { i, c -> if (i == 0) c.copy(filter = "warm", adjust = mapOf("contrast" to .3, "vignette" to .5)) else c })) { click(320f, mainY); wait(300); tool("Filters"); wait(700); tap("Presets"); wait(700)
            shot("f-mine", "save" to word("＋ Save current as preset")!!.grow(10f)); tap("＋ Save current as preset"); wait(600); type("Mera look"); wait(300); shot("f-mine-name", "name" to word("Preset name")!!.let { Rect(it.left - 6f, it.bottom + 10f, it.left + 292f, it.bottom + 66f) }, "ok" to word("Done", true)!!.grow(10f)); check("niyam", word("Cancel") != null); tap("Done", last = true); wait(800); near("Mera look")
            shot("f-mine-done", "one" to card("Mera look")) } }
        one("find") { stage(one()) { click(320f, mainY); wait(300); tool("Filters"); wait(700); val y = place("Trending")!!.center.y; shot("f-find-before", "find" to Rect(10f, y - 16f, 44f, y + 16f), "saved" to Rect(46f, y - 16f, 80f, y + 16f)); click(27f, y); wait(500); type("gold"); wait(600); shot("f-find", "box" to Rect(8f, popupTop()!! + 48f, 382f, popupTop()!! + 86f)) } }
        one("effect") { stage(one(), "portrait") { click(320f, mainY); wait(300); shot("f-effect-clip", "tool" to show("Effects")); tool("Effects"); wait(700); shot("f-effect-before"); tap("Light leak"); wait(1200)
            shot("f-effect", "groups" to band("Trending"), "one" to card("Light leak"), "tabs" to word("Speed / Intensity")?.grow(8f), "done" to done()) } }
        one("strip") { stage(one()) { shot("f-strip-main", "tool" to show("Effects")); tool("Effects"); wait(700); shot("f-strip-mode", "add" to show("Add")); tool("Add"); wait(700); tap("Retro TV"); wait(900); shot("f-strip-pick", "one" to card("Retro TV"), "done" to done()); tap("Done"); wait(800); shot("f-strip", "strip" to strip()) } }
        one("tune") { stage(one().copy(fx = listOf(fx))) { shot("f-tune-before", "strip" to strip()); pickStrip(); shot("f-tune-pick", "tool" to show("Adjust")); tool("Adjust"); wait(700); tap("Size"); wait(300); val y = place("Speed")!!.center.y + 40f; drag(195f, y, 130f, y); wait(500); shot("f-tune", "names" to Rect(8f, place("Speed")!!.top - 10f, 384f, place("Speed")!!.bottom + 10f), "ruler" to Rect(8f, y - 22f, 384f, y + 30f), "reset" to word("↺  Reset")!!.grow(8f), "done" to done()) } }
        one("keys") { stage(one().copy(fx = listOf(fx))) { pickStrip(); shot("f-keys-pick", "tool" to show("Keyframe")); tool("Keyframe"); wait(700); tap("◇ Add"); wait(400); val y = place("‹", last = true)!!.center.y; shot("f-keys", "ruler" to Rect(8f, y - 72f, 384f, y - 20f), "add" to Rect(112f, y - 18f, 214f, y + 18f), "done" to done()) } }
        one("object") { stage(one().copy(fx = listOf(Fx("retrotv", 0.0, 4.0)), overlays = listOf(Overlay("friend.jpg", 0.0, 4.0, x = .5, y = .62, width = .55)))) { pickStrip(); val n = names().last { it.startsWith("Applies to") }; shot("f-object-pick", "tool" to show(n)); tool(n); wait(600); tap("All", last = true); wait(500); shot("f-object", "all" to place("All", last = true)!!.let { Rect(it.center.x - 36f, it.top - 72f, it.center.x + 36f, it.bottom + 6f) }, "main" to place("Main", last = true)!!.let { Rect(it.center.x - 36f, it.top - 72f, it.center.x + 36f, it.bottom + 6f) }, "done" to done()) } }
        one("colour") { stage(one()) { tool("Effects"); wait(700); shot("f-colour-mode", "filters" to show("Filters"), "adjust" to show("Adjust")); tool("Filters"); wait(700); tap("Teal And Orange"); wait(700); tap("Done"); wait(700); shot("f-colour", "strip" to strip()) } }
        write("effects")
    }
}
