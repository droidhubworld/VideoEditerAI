package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.*
import org.droidhubworld.timeline.model.*
import kotlin.math.abs
import kotlin.test.*

/** Arrange layers me effect aur text: effect overlay ke neeche, preview me bhi waisa hi. */
class PhoneStackTest {
    private val t = Timeline(clips = listOf(Clip("a.mp4", duration = 6.0, motion = "none")), fx = listOf(Fx("bwclassic", 0.0, 6.0)),
        overlays = listOf(Overlay("wall.jpg", 0.0, 6.0, width = .9, y = .3, lane = 0), Overlay("man.jpg", 0.0, 6.0, width = .9, y = .7, lane = 1)))
    /** Us jagah kitna rang hai (0 = kaala-safed). */
    private fun Desk.colour(y: Int): Int { val b = org.jetbrains.skia.Bitmap.makeFromImage(scene.render(ns)); return (150..240 step 6).maxOf { x -> b.getColor(x, y).let { c -> maxOf(abs((c shr 16 and 255) - (c shr 8 and 255)), abs((c shr 8 and 255) - (c and 255))) } } }
    private fun Desk.wall() = colour(139); private fun Desk.man() = colour(325)

    @Test fun effectUnderMan() { for ((w, h) in listOf(390 to 844, 360 to 640)) desk(t, w = w, h = h) {
        val small = w == 360; if (!small) check("shuru: overlay rangeen", wall() > 40 && man() > 40, wall() to man())
        if (small) { tap("Effects", last = true); wait(500); save("stack-mode-$w") }   // chhoti screen: Effects mode me patti saamne aati hai
        place("Main")!!.center.let { click(it.x + 30, it.y) }; wait(400); save("stack-pick-$w"); tool("Arrange layers"); wait(500); save("stack-open-$w")
        check("effect dikhta hai", shows("B&W classic") && shows("wall.jpg") && shows("man.jpg"))
        tap("Forward"); wait(400); save("stack-between-$w"); check("deewar ke upar", now.fx[0].level == 1 && !now.fx[0].all, now.fx)
        if (!small) check("deewar kaali-safed, aadmi rangeen", wall() < 12 && man() > 40, wall() to man())
        tap("Forward"); wait(400); check("sab par", now.fx[0].all); if (!small) check("dono kaale-safed", wall() < 12 && man() < 12, wall() to man())
        tap("Backward"); wait(300); check("wapas beech me", now.fx[0].level == 1, now.fx); tap("Done"); wait(400); save("stack-done-$w"); check("patti par nishan", shows("Layers")); check("ek hi Undo", history.past.size == 1, history.past.size)
    } }
    @Test fun manBelowEffect() = desk(t.copy(fx = listOf(Fx("bwclassic", 0.0, 6.0, level = 1)), words = listOf(TextBlock(TextItem("NAAM", look = TextLook(x = .5, y = .1).write()), 0.0, 6.0))), w = 390, h = 844) {
        place("man")!!.center.let { click(it.x, it.y) }; wait(300); tool("Arrange layers"); wait(500); check("text bhi", place("NAAM") != null)
        tap("Backward"); wait(400); check("aadmi effect ke neeche", now.fx[0].level == 2 && man() < 12, now.fx to man()); tap("Forward"); wait(400); check("wapas", now.fx[0].level == 1 && man() > 40, now.fx to man())
        tap("NAAM", last = true); wait(200); tap("To back"); wait(300); save("stack-text"); check("text sabke neeche", now.words[0].item.style.under); tap("To front"); wait(300); check("text aage", !now.words[0].item.style.under)
    }
    /** Chalte-chalte ya effect ke khatm hone par main video ki parat nahi badalti. */
    @Test fun aim() = desk(t.copy(fx = listOf(Fx("bwclassic", 0.0, 6.0, level = 1))), w = 390, h = 844) {
        place("Layers")!!.center.let { click(it.x + 34, it.y) }; wait(400); tool("Applies to: Layers"); wait(400); save("stack-aim"); tap("Main", last = true); wait(300); check("sirf main", now.fx[0].let { !it.all && it.level == 0 }, now.fx)
    }
}
