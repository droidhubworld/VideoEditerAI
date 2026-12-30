package org.droidhubworld.timeline

import androidx.compose.ui.geometry.Rect
import org.droidhubworld.timeline.desk.*
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Guide ka "Overlay aur Layers" hissa: har option ka `o-<id>-before`, `o-<id>` aur beech ki screens. Tasveerein `scripts/guide_art.py` se. */
internal class GuideLayers : GuideBase() {
    private fun art(n: String) = GuideLayers::class.java.getResourceAsStream("/guide/$n")!!.readBytes()
    private val main = Clip("a.jpg", duration = 6.0, motion = "none")
    private val friend = Overlay("friend.jpg", 0.0, 5.0, x = .5, y = .34, width = .5)
    private val lantern = Overlay("lantern.jpg", 0.0, 5.0, x = .3, y = .26, width = .5)
    private val fire = Overlay("fire.jpg", 0.0, 5.0, x = .5, y = .12, width = .95)
    private fun over(vararg o: Overlay) = Timeline(clips = listOf(main), overlays = o.toList())
    private fun stage(t: Timeline, film: ((Double) -> ByteArray)? = null, scene: String = "temple", body: Desk.() -> Unit) = desk(t.copy(clips = t.clips.map { if (it.source == "a.jpg") it.copy(source = "$scene.jpg") else it }), w = 390, h = 844, big = 2f, photo = pic("$scene.jpg"), setup = {
        for (n in listOf("lantern.jpg", "fire.jpg")) photos[n] = art(n); photos["friend.jpg"] = pic("visit.jpg", "friend.jpg"); photos["friend2.jpg"] = pic("night.jpg", "friend.jpg"); mattes["friend2"] = pic("night-mask.png", "friend-mask.png"); person = true; makes = true; film?.let { movie = "a.mp4" to it }
        fromPhone = listOf(Clip("friend.jpg", duration = 5.0, motion = "none"))
    }) { wait(300); place("Pinch the timeline to zoom in and out")?.let { click(it.right + 12f, it.center.y) }; wait(300); body() }
    private fun Desk.pick(name: String) { place(name)!!.center.let { click(it.x, it.y) }; wait(400) }
    /** Patti ka tool: pehle saamne lao (tasveer me dikhe), phir jagah do. */
    private fun Desk.show(name: String): Rect { var at = place(name, last = true)!!; repeat(5) { if (at.center.x !in 60f..340f) { wheel(200f, at.center.y, (at.center.x - 220f) / 10f); at = place(name, last = true)!! } }; return at.icon() }
    private fun Desk.done(name: String) { tap("Done"); wait(700); shot(name) }
    /** Popup ke dabbe: tasveer + naam. */
    private fun Rect.card(up: Float = 56f, side: Float = 30f) = Rect(center.x - side, top - up, center.x + side, bottom + 4f)

    private fun one(id: String, body: () -> Unit) { val only = System.getenv("GUIDE_ONLY")?.split(','); if (only == null || id in only) runCatching(body).onFailure { println("GALTI $id ${it.message}"); if (only == null) throw it } }

    @Test fun layers() {
        if (System.getenv("GUIDE") == null) return
        one("add") { stage(Timeline(clips = listOf(main))) {
            shot("o-add-before", "row" to place("Add overlay")!!.let { Rect(it.left - 22f, it.top - 8f, 384f, it.bottom + 8f) }); tap("Add overlay"); wait(700); shot("o-add-pick", "phone" to place("\uff0b  From phone")!!.grow(12f)); tap("\uff0b  From phone"); wait(1200)
            println("ADD ${now.overlays} ${names()}"); shot("o-add", "strip" to place("friend \u00b7 3.0s")!!.grow(10f), "stage" to Rect(64f, 0f, 326f, 464f))
        } }
        one("swap") { stage(Timeline(clips = listOf(Clip("friend.jpg", duration = 4.0, motion = "none"), main))) {
            click(250f, mainY); wait(400); val r = show("To overlay"); shot("o-swap-before", "tool" to r); tool("To overlay"); wait(700); shot("o-swap-over", "tool" to show("To main track"))
            repeat(6) { wheel(200f, place("To main track", last = true)!!.center.y, -20f) }; tool("Transform"); wait(500); val y = place("Size")!!.bottom + 34f; repeat(2) { click(195f - 22 * 7f, y) }; wait(300); done("o-swap")
        } }
        one("transform") { stage(over(friend)) {
            pick("friend"); shot("o-transform-before", "tool" to show("Transform")); tool("Transform"); wait(500); val y = place("Size")!!.bottom + 34f
            click(195f + 3 * 7f, y); tap("Rotation"); wait(200); click(195f + 12 * 7f, y); wait(300); shot("o-transform", "part" to place("Size")!!.let { Rect(12f, it.top - 8f, 330f, it.bottom + 8f) }, "ruler" to Rect(20f, y - 26f, 370f, y + 16f), "quick" to place("Fit")!!.let { Rect(14f, it.top - 8f, 380f, it.bottom + 8f) }, "done" to done())
        } }
        one("opacity") { stage(over(friend)) {
            pick("friend"); shot("o-opacity-before", "tool" to show("Opacity")); tool("Opacity"); wait(500); tap("50%"); wait(300); shot("o-opacity", "level" to place("0%")!!.let { Rect(14f, it.top - 10f, 378f, it.bottom + 10f) }, "ruler" to place("0%")!!.let { Rect(20f, it.top - 66f, 370f, it.top - 14f) }, "done" to done())
        } }
        one("arrange") { stage(over(friend.copy(x = .6, y = .4), lantern.copy(x = .36, y = .28, lane = 1))) {
            pick("friend"); shot("o-arrange-before", "tool" to show("Arrange layers")); tool("Arrange layers"); wait(600); tap("To front"); wait(500)
            shot("o-arrange", "row" to place("friend.jpg")!!.let { Rect(60f, it.top - 80f, 330f, it.bottom + 6f) }, "front" to place("To front")!!.card(48f), "step" to place("Forward")!!.let { f -> Rect(14f, f.top - 10f, 376f, f.bottom + 10f) }, "done" to done())
        } }
        one("mask") { stage(over(friend)) {
            pick("friend"); shot("o-mask-before", "tool" to show("Mask")); tool("Mask"); wait(500); tap("Circle"); wait(400); drag(195f, 158f, 185f, 100f); wait(400); println("MASK ${names()}")
            shot("o-mask", "shape" to place("None")!!.let { Rect(10f, it.top - 52f, 384f, it.bottom + 6f) }, "invert" to place("Invert")!!.let { Rect(it.left - 6f, it.top - 10f, it.right + 48f, it.bottom + 10f) }, "done" to done())
        } }
        one("blend") { stage(over(fire), scene = "night") {
            pick("fire"); shot("o-blend-before", "tool" to show("Blend mode")); tool("Blend mode"); wait(500); tap("Screen"); wait(500); shot("o-blend", "mode" to place("Screen")!!.card(74f, 36f), "done" to done())
        } }
        one("cutout") { stage(over(friend.copy(source = "friend2.jpg", y = .5, width = .85)), scene = "trees") {
            pick("friend2"); shot("o-cutout-before", "tool" to show("Remove background")); tool("Remove background"); wait(700); tap("Cutout"); wait(1800); println("CUT ${names()}"); shot("o-cutout-pick", "cut" to place("Cutout")!!.card(48f, 42f), "custom" to place("Custom")!!.card(48f, 42f), "stroke" to place("Solid")!!.let { Rect(100f, it.top - 44f, 384f, it.bottom + 10f) }, "done" to done()); done("o-cutout")
        } }
        one("chroma") { stage(over(lantern.copy(x = .36, y = .3, width = .62))) {
            pick("lantern"); shot("o-chroma-before", "tool" to show("Chroma key")); tool("Chroma key"); wait(500); val y = place("Pick a colour")!!.bottom + 24f; click(116f, y); wait(900); check("hara hata", now.overlays[0].chroma.isNotEmpty(), now.overlays[0].chroma)
            shot("o-chroma", "colour" to (place("Pick a colour")!!.bottom + 24f).let { Rect(10f, it - 22f, 260f, it + 22f) }, "auto" to place("Auto remove background")!!.let { Rect(14f, it.top - 12f, 376f, it.bottom + 26f) }, "done" to done())
        } }
        one("crop") { stage(over(friend)) {
            pick("friend"); shot("o-crop-before", "tool" to show("Crop")); tool("Crop"); wait(700); tap("4:5"); wait(400); println("CROP ${names()}"); shot("o-crop-pick", "ratio" to place("Original")!!.let { Rect(10f, it.top - 44f, 384f, it.bottom + 10f) }, "frame" to Rect(16f, 95f, 374f, 540f), "done" to done()); done("o-crop")
        } }
        one("replace") { stage(over(friend, lantern.copy(start = 5.0))) {
            pick("friend"); shot("o-replace-before", "tool" to show("Replace")); tool("Replace"); wait(500); println("REPL ${names()}"); shot("o-replace-pick", "project" to place("Current")!!.let { Rect(12f, it.top - 48f, 384f, it.bottom + 6f) }, "phone" to place("\uff0b  Choose from phone")!!.grow(12f)); tap("lantern.jpg"); wait(600); val y = place("Replace with: lantern.jpg")!!.center.y; shot("o-replace-set", "go" to Rect(284f, y - 18f, 372f, y + 18f)); click(314f, y); wait(700); check("badli", now.overlays[0].source == "lantern.jpg", now.overlays[0].source); shot("o-replace", "done" to done())
        } }
        // camera daayin or ghoomta hai, sota kutta baayin or jata hai; bina track sticker wahin reh jata hai
        one("track") {
            val shots = System.getenv("GUIDE_MEDIA")?.let { java.io.File(it, "dog").listFiles { f -> f.extension == "jpg" }?.sorted()?.map { f -> f.readBytes() } }?.takeIf { it.isNotEmpty() } ?: return@one println("TRACK: dog nahi")
            fun at(t: Double) = shots[(t / 3 * (shots.size - 1) * .72).toInt().coerceIn(0, shots.size - 1)]
            val x = .77; val y = .735
            fun ring(x: Double, y: Double) = Rect(64f + 262f * x.toFloat() - 40f, 464f * y.toFloat() - 36f, 64f + 262f * x.toFloat() + 40f, 464f * y.toFloat() + 36f)
            for (on in listOf(false, true)) stage(Timeline(clips = listOf(main.copy(source = "a.mp4")), overlays = listOf(Overlay("sticker:sleep", 0.0, 5.0, x = x, y = y, width = .2))), ::at) {
                click(64f + 262f * x.toFloat(), 464f * y.toFloat()); wait(500); val r = show("Motion tracking")
                if (on) { tool("Motion tracking"); wait(5000); println("TRACK ${now.overlays[0].keys}"); check("saath chala", now.overlays[0].keys.isNotEmpty()) } else shot("o-track-start", "tool" to r, "face" to ring(x, y))
                drag(340f, 530f, 340f - 200f, 530f); wait(700); val k = Keys.value(Keys.parse(now.overlays[0].keys), 2.8)
                if (on) shot("o-track", "moved" to ring(x + k.x, y + k.y), "path" to Rect(200f, 588f, 386f, 622f)) else shot("o-track-before")
            }
        }
        write("layers")
    }
}
