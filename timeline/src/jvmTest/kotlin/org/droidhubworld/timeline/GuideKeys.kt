package org.droidhubworld.timeline

import androidx.compose.ui.geometry.Rect
import org.droidhubworld.timeline.desk.*
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Guide ka "Keyframe aur Graphs" hissa: `k-<naam>-before`, `k-<naam>` aur beech ki screens. */
internal class GuideKeys : GuideBase() {
    private fun one(id: String, body: () -> Unit) { val only = System.getenv("GUIDE_ONLY")?.ifEmpty { null }?.split(','); if (only == null || id in only) runCatching(body).onFailure { println("GALTI $id ${it.message}") } }
    private fun stage(t: Timeline, scene: String = "temple", body: Desk.() -> Unit) = desk(t.copy(clips = t.clips.map { if (it.source == "temple.jpg") it.copy(source = "$scene.jpg") else it }), w = 390, h = 844, big = 2f, photo = pic("$scene.jpg"), setup = { photos["friend.jpg"] = pic("visit.jpg", "friend.jpg") }) {
        wait(300); place("Pinch the timeline to zoom in and out")?.let { click(it.right + 12f, it.center.y) }; wait(300); body() }
    private fun Desk.show(name: String): Rect { var at = place(name, last = true)!!; repeat(6) { if (at.center.x !in 60f..340f) { wheel(200f, at.center.y, (at.center.x - 220f) / 10f); at = place(name, last = true)!! } }; wait(300); return place(name, last = true)!!.icon() }
    private fun Desk.pill(t: String) = place(t, last = true)!!.grow(9f)
    /** Naamo ke theek neeche ki naap-patti. */
    private fun Desk.ruler(name: String) = place(name)!!.center.y.let { Rect(8f, it + 20f, 384f, it + 72f) }
    private fun Desk.slide(name: String, by: Float) { val y = place(name)!!.center.y + 56f; drag(195f, y, 195f - by, y); wait(500) }
    private fun Desk.forward(seconds: Float) { drag(330f, 560f, 330f - seconds * 71f, 560f); wait(500) }
    private fun Desk.diamond() = word("＋ ◇") ?: word("− ◆")
    private fun Desk.film() = Rect(8f, mainY - 26f, 384f, mainY + 26f)
    private val zoomed = Keys.write(listOf(Key(0.0), Key(3.0, scale = 1.5)))
    private fun clips(keys: String, src: String = "temple.jpg") = listOf(Clip(src, duration = 6.0, motion = "none", keys = keys), Clip("temple-2.jpg", duration = 4.0, motion = "none"))
    private fun friend(keys: String = "") = one().copy(overlays = listOf(Overlay("friend.jpg", 0.0, 4.0, x = .5, y = .5, width = .42, keys = keys)))
    @Test fun keys() {
        if (System.getenv("GUIDE") == null) return
        one("add") { stage(one()) { click(320f, mainY); wait(300); shot("k-clip", "tool" to show("Keyframe")); tool("Keyframe"); wait(600); shot("k-add-before", "add" to diamond()!!.grow(9f)); tap("＋ ◇"); wait(400); forward(2f); shot("k-add-move", "film" to Rect(8f, 535f, 384f, 650f))
            tap("Rotation"); wait(300); slide("Rotation", 60f); shot("k-add", "names" to Rect(8f, place("Rotation")!!.top - 9f, 384f, place("Rotation")!!.bottom + 9f), "ruler" to ruler("Rotation"), "done" to done()) } }
        one("zoom") { stage(one()) { click(320f, mainY); wait(300); tool("Keyframe"); wait(600); tap("Scale"); wait(300); shot("k-zoom-before", "scale" to pill("Scale"), "add" to diamond()!!.grow(9f)); tap("＋ ◇"); wait(300); forward(3f); slide("Scale", 330f); slide("Scale", 60f)
            shot("k-zoom", "scale" to pill("Scale"), "ruler" to ruler("Scale"), "done" to done()) } }
        one("move") { stage(friend()) { click(195f, 250f); wait(400); shot("k-over", "tool" to show("Keyframe")); tool("Keyframe"); wait(600); slide("Left / right", -150f); slide("Up / down", -130f); shot("k-move-before", "x" to pill("Left / right"), "ruler" to ruler("Left / right"), "add" to diamond()!!.grow(9f)) }
            stage(friend(Keys.write(listOf(Key(0.0, x = -.28, y = -.25), Key(2.0, x = .25, y = .2))))) { click(120f, 140f); wait(400); tool("Keyframe"); wait(600); forward(1f); shot("k-move", "x" to pill("Left / right"), "y" to pill("Up / down"), "ruler" to ruler("Left / right"), "done" to done()) } }
        one("fade") { stage(friend(Keys.write(listOf(Key(0.0, alpha = 0.0), Key(2.0))))) { click(320f, place("friend")!!.center.y); wait(400); tool("Keyframe"); wait(600); tap("Opacity"); wait(300); shot("k-fade-before", "opacity" to pill("Opacity"), "ruler" to ruler("Rotation")); forward(1f); shot("k-fade", "opacity" to pill("Opacity"), "ruler" to ruler("Rotation"), "done" to done()) } }
        one("graph") { stage(one().copy(clips = clips(zoomed))) { click(320f, mainY); wait(300); tool("Keyframe"); wait(600); shot("k-graph-before", "tab" to pill("Graphs")); tap("Graphs"); wait(500); forward(1.5f); val n = names().first { it.startsWith("Ease") || it == "Slow in" || it == "Smooth" }; tap(n); wait(500)
            shot("k-graph", "tab" to pill("Graphs"), "tiles" to place(n, last = true)!!.let { Rect(8f, it.top - 48f, 384f, it.bottom + 6f) }, "done" to done())
            tap("Custom"); wait(600); val y = near("Custom", last = true); shot("k-own", "pad" to Rect(12f, y + 20f, 378f, y + 176f), "custom" to place("Custom", last = true)!!.let { Rect(it.center.x - 30f, it.top - 48f, it.center.x + 30f, it.bottom + 4f) }, "done" to done()) } }
        one("volume") { stage(Timeline(clips = listOf(Clip("a.mp4", duration = 6.0, motion = "none")))) { click(320f, mainY); wait(300); tool("Keyframe"); wait(600); shot("k-volume-before", "tab" to pill("Volume")); tap("Volume"); wait(400); tap("＋ ◇"); wait(300); forward(2f); slide("Volume here", 330f * -1);
            shot("k-volume", "tab" to pill("Volume"), "ruler" to ruler("Volume here"), "add" to diamond()!!.grow(9f), "done" to done()) } }
        one("jump") { stage(one().copy(clips = clips(Keys.write(listOf(Key(0.0), Key(1.5, scale = 1.4), Key(3.0, turn = 8.0, scale = 1.2)))))) { click(320f, mainY); wait(300); tool("Keyframe"); wait(600); tap("▶"); wait(500)
            shot("k-jump", "back" to word("◀")!!.grow(9f), "next" to word("▶")!!.grow(9f), "drop" to word("− ◆")!!.grow(9f), "reset" to word("↺  Reset")!!.grow(8f), "film" to Rect(8f, 600f, 384f, 662f), "done" to done()) } }
        one("speed") { stage(Timeline(clips = listOf(Clip("a.mp4", duration = 6.0, motion = "none")))) { click(320f, mainY); wait(300); shot("k-speed-tool", "tool" to show("Speed")); tool("Speed"); wait(600); shot("k-speed-before", "curve" to pill("Curve")); tap("Curve"); wait(600)
            val y = place("Speed: 1.0x")!!.center.y; drag(195f, y + 84f, 195f, y + 126f); wait(400); drag(280f, y + 84f, 280f, y + 40f); wait(600); shot("k-speed", "curve" to pill("Curve"), "graph" to Rect(10f, y + 14f, 380f, y + 156f), "add" to (word("＋  Add point") ?: names().first { "Remove" in it }.let { word(it) })!!.grow(9f), "done" to done()) } }
        write("keys")
    }
}
