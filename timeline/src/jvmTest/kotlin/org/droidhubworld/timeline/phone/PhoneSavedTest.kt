package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.*
import org.droidhubworld.timeline.model.*
import kotlin.test.*

/** Pasandida (🔖) aur keyframe graph ka Edit (user ka video 21.19.52). */
class PhoneSavedTest {
    private val clip = Clip("a.mp4", duration = 6.0, motion = "none")
    private val two = Timeline(clips = listOf(clip.copy(keys = Keys.write(listOf(Key(0.0, scale = 1.0), Key(4.0, scale = 2.0))))))

    private fun Desk.mark() = click(63f, near("Done", 42f))
    @Test fun saved() = desk(Timeline(clips = listOf(clip)), w = 390, h = 844) {
        click(320f, mainY); wait(300); tool("Animation"); wait(500); mark(); wait(300); save("s1-empty"); check("khali ka likha", shows("Touch and hold any tile to save it here"))
        mark(); wait(300); val t = place("Fade")!!.center; hold(t.x, t.y - 34f); wait(300); save("s1-held"); check("dabane se lagi nahi", now.clips[0].animIn.isEmpty(), now.clips[0].animIn)
        mark(); wait(300); save("s1-list"); check("soochi me", shows("Fade") && !shows("Zoom")); check("yaad", host.recall("saved.looks") == "anim:fade", host.recall("saved.looks"))
        val f = place("Fade")!!.center; click(f.x, f.y - 34f); wait(300); check("yahan se lagi", now.clips[0].animIn == "fade", now.clips[0].animIn)
        hold(f.x, f.y - 34f); wait(300); check("hati", host.recall("saved.looks") == "", host.recall("saved.looks"))
    }
    @Test fun graph() = desk(two, w = 390, h = 844) {
        click(320f, mainY); wait(300); tool("Keyframe"); wait(500); tap("Graphs"); wait(400); save("s2-graphs"); val small = popupTop()!!
        fun ease() = Keys.parse(now.clips[0].keys)[0].ease
        tap("Custom"); wait(500); save("s2-own"); check("apni curve", ease().startsWith("b:"), ease()); check("popup bada", popupTop()!! < small - 60f, popupTop()); val was = ease()
        // doosra haindal khincho
        val y0 = near("Custom", last = true) + 25f; val pad = 180f - 12f; val h = Ease.handles(was)!!
        fun x(v: Double) = 28f + (390f - 56f) * v.toFloat()
        fun y(v: Double) = y0 + 14f + (pad - 28f) * (.8f - .6f * v.toFloat())
        drag(x(h[2]), y(h[3]), x(h[2]) - 90f, y(h[3]) + 40f); wait(300); save("s2-moved"); check("badli", ease() != was, "$was ${ease()}")
        tap("Edit"); wait(400); check("band", popupTop()!! > small - 10f, popupTop()); tap("Done"); wait(300); check("ek undo", history.past.size == 1, history.past.size)
        // likha hua wapas wahi
        assertEquals(now.clips[0].keys, Keys.write(Keys.parse(now.clips[0].keys)))
    }
}
