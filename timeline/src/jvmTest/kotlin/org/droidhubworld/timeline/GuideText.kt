package org.droidhubworld.timeline

import androidx.compose.ui.geometry.Rect
import org.droidhubworld.timeline.desk.*
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Guide ka "Text" hissa: `t-<naam>-before`, `t-<naam>` aur beech ki screens. */
internal class GuideText : GuideBase() {
    private val main = Clip("a.jpg", duration = 6.0, motion = "none")
    private fun word(t: String = "Jai Mata Di", size: Int = 135, look: TextLook = TextLook(x = .5, y = .3)) = TextBlock(TextItem(t, "#FFFFFF", "none", size, look = look.write()), 0.0, 4.0)
    private fun with(vararg w: TextBlock) = Timeline(clips = listOf(main), words = w.toList())
    private fun stage(t: Timeline, scene: String = "temple", body: Desk.() -> Unit) = desk(t.copy(clips = t.clips.map { if (it.source == "a.jpg") it.copy(source = "$scene.jpg") else it }), w = 390, h = 844, big = 2f, photo = pic("$scene.jpg"), setup = { photos["friend.jpg"] = pic("night.jpg", "friend.jpg"); mattes["friend"] = pic("night-mask.png", "friend-mask.png"); person = true; makes = true }) {
        wait(300); place("Pinch the timeline to zoom in and out")?.let { click(it.right + 12f, it.center.y) }; wait(300); body() }
    private fun Desk.pick(t: String = "Jai Mata Di") { place(t, last = true)!!.center.let { click(it.x, it.y) }; wait(500) }
    private fun one(id: String, body: () -> Unit) { val only = System.getenv("GUIDE_ONLY")?.split(','); if (only == null || id in only) runCatching(body).onFailure { println("GALTI $id ${it.message} ${it.stackTraceToString().lines().firstOrNull { l -> "GuideText.kt" in l }}"); if (only == null) throw it } }

    /** Patti ka tool: pehle saamne lao (tasveer me dikhe), phir jagah do. */
    private fun Desk.show(name: String): Rect { var at = place(name, last = true)!!; repeat(5) { if (at.center.x !in 60f..340f) { wheel(200f, at.center.y, (at.center.x - 220f) / 10f); at = place(name, last = true)!! } }; return at.icon() }
    /** Poori chaudai ki patti: naam `t` se `up` upar se `down` neeche tak. */
    private fun Desk.band(t: String, up: Float = 10f, down: Float = 10f) = place(t)!!.let { Rect(8f, it.center.y - up, 382f, it.center.y + down) }
    private val Desk.looks get() = place("Style")!!.let { Rect(10f, it.bottom + 12f, 384f, it.bottom + 62f) }
    private fun Desk.ink(k: Int, y: Float, none: Boolean = false) = click((if (none) 39f else 0f) + if (k < 2) 30f + 39f * k else 115f + 37f * (k - 2), y)
    private fun Desk.tile(name: String, k: Int) { click(54f + 93f * (k % 4), near(name) + 50f + 66f * (k / 4)); wait(400) }
    private fun Desk.box(name: String, k: Int) = near(name).let { y -> Rect(54f + 93f * (k % 4) - 44f, y + 50f + 66f * (k / 4) - 31f, 54f + 93f * (k % 4) + 44f, y + 50f + 66f * (k / 4) + 31f) }
    /** Text chuno, `tool` kholo, Style ka hissa `part` ho to wo bhi. */
    private fun Desk.open(tool: String, part: String? = null) { pick(); tool(tool); wait(600); if (part != null) { tap(part); wait(400) } }
    private fun Desk.part(t: String) = place(t)!!.grow(8f)

    @Test fun text() {
        if (System.getenv("GUIDE") == null) return
        one("pick") { stage(with(word())) { pick()
            for (n in listOf("Edit text", "Style", "Font", "Template", "Art", "Animation")) { val r = show(n); shot("t-pick-" + n.lowercase().substringBefore(' '), "tool" to r, "text" to Rect(78f, 84f, 312f, 178f)) } } }
        one("add") { stage(Timeline(clips = listOf(main))) {
            shot("t-add-before", "tool" to show("Text")); tool("Text"); wait(400); shot("t-add-mode", "add" to show("Add"), "captions" to show("Captions")); tool("Add"); wait(500); type("Jai Mata Di"); wait(300)
            shot("t-add", "write" to Rect(46f, 532f, 296f, 572f), "box" to Rect(104f, 200f, 286f, 262f), "done" to done())
        } }
        one("style") { stage(with(word())) { open("Style"); val r = looks; click(14f + 19f + 46f * 5, r.center.y); wait(400); shot("t-style", "looks" to r, "done" to done()) } }
        one("color") { stage(with(word())) { open("Style"); val y = near("Text") + 38f; ink(9, y); wait(300); check("rang", now.words[0].item.color != "#FFFFFF", now.words[0].item.color)
            shot("t-color", "part" to part("Text"), "colours" to Rect(8f, y - 20f, 384f, y + 20f), "drop" to Rect(12f, y - 20f, 84f, y + 20f), "blend" to Rect(8f, y + 22f, 316f, y + 50f), "case" to place("Uppercase")!!.let { Rect(8f, it.top - 26f, 382f, it.bottom + 8f) }, "done" to done()) } }
        one("border") { stage(with(word())) { open("Style", "Border"); val y = near("Border") + 34f; ink(6, y, true); click(200f, near("Thickness")); wait(300); shot("t-border", "part" to part("Border"), "colours" to Rect(8f, y - 20f, 384f, y + 20f), "thick" to band("Thickness", 15f, 15f), "done" to done()) } }
        one("background") { stage(with(word())) { open("Style", "Background"); val y = near("Background") + 34f; ink(8, y, true); wait(300); check("dabba", now.words[0].item.style.plate != null); shot("t-background", "part" to part("Background"), "colours" to Rect(8f, y - 20f, 384f, y + 20f), "shapes" to Rect(8f, y + 26f, 384f, y + 66f), "sizes" to band("Radius", 15f, 50f), "done" to done()) } }
        one("shadow") { stage(with(word())) { open("Style", "Shadow"); var y = near("Shadow") + 34f; ink(6, y, true); click(230f, near("Distance")); click(110f, near("Blur")); click(150f, near("Angle")); wait(300); y = place("Shadow")!!.center.y + 34f; shot("t-shadow", "part" to part("Shadow"), "colours" to Rect(8f, y - 20f, 384f, y + 20f), "sizes" to Rect(8f, near("Distance") - 16f, 384f, near("Angle") + 16f), "done" to done()) } }
        one("glow") { stage(with(word())) { open("Style", "Glow"); var y = near("Glow") + 34f; click(290f, near("Strength")); wait(300); y = place("Glow")!!.center.y + 34f; shot("t-glow", "part" to part("Glow"), "colours" to Rect(8f, y - 20f, 384f, y + 20f), "sizes" to band("Strength", 15f, 15f), "done" to done()) } }
        one("align") { stage(with(word())) { open("Style", "Align"); click(260f, near("Curve")); wait(300); shot("t-align", "part" to part("Align"), "sides" to Rect(8f, near("Letter gap") - 60f, 384f, near("Letter gap") - 20f), "gaps" to Rect(8f, near("Letter gap") - 16f, 384f, near("Line gap") + 16f), "curve" to band("Curve", 15f, 15f), "done" to done()) } }
        one("position") { stage(with(word())) { open("Style", "Position"); tap("Bottom"); wait(400); near("Left"); val last = near("Left"); shot("t-position", "part" to part("Position"), "places" to Rect(8f, place("Bottom")!!.top - 40f, 384f, last + 14f), "done" to done()) } }
        one("font") { stage(with(word())) { open("Font"); shot("t-font-list", "find" to place("Search fonts")!!.let { Rect(12f, it.top - 12f, 378f, it.bottom + 12f) }); near("Teko"); tap("Teko"); wait(500); shot("t-font", "list" to place("Teko")!!.let { Rect(8f, it.center.y - 20f, 384f, it.center.y + 20f) }, "done" to done()) } }
        one("template") { stage(with(word("Jai Mata Di", 120))) { open("Template"); tile("Trending", 6); wait(2200); println("TPL " + now.words.map { it.item.text }); shot("t-template", "groups" to band("Trending", 18f, 18f), "one" to box("Trending", 6), "find" to Rect(12f, near("Trending") - 16f, 48f, near("Trending") + 16f), "done" to done()) } }
        one("art") { stage(with(word())) { open("Art"); tile("Trending", 4); shot("t-art", "groups" to band("Trending", 18f, 18f), "one" to box("Trending", 4), "done" to done()) } }
        one("animation") { stage(with(word())) { open("Animation"); val when0 = Rect(8f, near("In") - 18f, 160f, near("In") + 18f); tile("In", 5); check("animation", now.words[0].item.style.toString().isNotEmpty(), now.words[0].item); val r = place("Bounce")!!.let { Rect(it.center.x - 44f, it.top - 46f, it.center.x + 44f, it.bottom + 6f) }; shot("t-animation", "when" to when0, "one" to r, "done" to done()) } }
        one("behind") { stage(Timeline(clips = listOf(main), words = listOf(word("DIWALI", 300, TextLook(x = .5, y = .27))), overlays = listOf(Overlay("friend.jpg", 0.0, 5.0, x = .5, y = .5, width = 1.0, chroma = "cut"))), scene = "night") {
            place("DIWALI", last = true)!!.center.let { click(it.x, it.y) }; wait(800); val r = show("Put behind"); shot("t-behind-before", "tool" to r); tool("Put behind"); wait(700); shot("t-behind", "tool" to show("Bring to front"), "stage" to Rect(66f, 70f, 324f, 200f)) } }
        one("captions") { stage(Timeline(clips = listOf(main.copy(source = "a.mp4")))) { tool("Captions"); wait(700)
            shot("t-captions-open", "make" to place("\u2726  Generate captions")!!.let { Rect(14f, it.top - 14f, 376f, it.bottom + 14f) }, "lang" to place("Language")!!.let { Rect(12f, it.top - 8f, 378f, it.bottom + 20f) }, "hand" to place("Manual captions")!!.let { Rect(12f, it.top - 14f, 376f, it.bottom + 28f) })
            click(195f, near("\u2726  Generate captions")); wait(1200); println("CAP " + names().joinToString(" | ").takeLast(500)); shot("t-captions-made", "edit" to place("Active")!!.let { Rect(10f, it.top - 12f, 380f, it.bottom + 88f) }); tap("Done"); wait(500); drag(300f, 530f, 262f, 530f); wait(600); shot("t-captions") } }
        write("text")
    }
}
