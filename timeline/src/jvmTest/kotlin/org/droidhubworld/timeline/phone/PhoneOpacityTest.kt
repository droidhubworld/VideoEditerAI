package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import kotlin.math.abs
import kotlin.test.*

/** 28 disambar ke phone log se: keyframe wali clip ki opacity 1.2% par atki thi, aur main / overlay ke popup alag the. */
class PhoneOpacityTest {
    private val fade = Keys.write(listOf(Key(0.0, alpha = 0.0), Key(1.5), Key(3.0, alpha = 0.0)))
    private fun seen(c: Clip, t: Double) = c.opacity * Keys.value(Keys.parse(c.keys), t).alpha

    @Test fun lowBaseCanComeBack() {
        val t = Timeline(clips = listOf(Clip("a.jpg", duration = 3.0, motion = "none", opacity = .012, keys = fade)))
        val up = t.withOpacity(0 to 0, 1.0, 1.5).clips[0]; assertEquals(1.0, seen(up, 1.5), 1e-6); assertEquals(1.0, up.opacity)
        // baaki pal jaise dikhte the waise hi
        val half = t.copy(clips = listOf(t.clips[0].copy(opacity = .5))).let { h -> h.withOpacity(0 to 0, .8, 0.0).clips[0] }; assertEquals(.8, seen(half, 0.0), 1e-6); assertEquals(.5, seen(half, 1.5), 1e-3)
        val o = Timeline(overlays = listOf(Overlay("o.png", 0.0, 3.0, opacity = .012, keys = fade))).withOpacity(1 to 0, 1.0, 1.5).overlays[0]
        assertEquals(1.0, o.opacity * Keys.value(Keys.parse(o.keys), 1.5).alpha, 1e-6)
    }

    /** Main aur overlay: wahi ruler, wahi 0 / 25 / 50 / 75 / 100. */
    @Test fun samePopup() {
        val t = Timeline(clips = listOf(Clip("a.jpg", duration = 4.0, motion = "none")), overlays = listOf(Overlay("pic.png", 0.0, 4.0, width = .4)))
        val chips = listOf("0%", "25%", "50%", "75%", "100%")
        desk(t, w = 390, h = 844) {
            click(320f, mainY); tool("Opacity"); wait(300); save("opacity-main"); check("main par chips", chips.all { shows(it) }); check("sab par wala nahi", !shows("Apply to all"))
            tap("50%"); check("main 50", abs(now.clips[0].opacity - .5) < 1e-6, now.clips[0].opacity); tap("Done"); wait(200); check("ek undo", history.past.size == 1, history.past.size)
        }
        desk(t, w = 390, h = 844) {
            val at = place("pic")!!.center; click(at.x, at.y); wait(200); tool("Opacity"); wait(300); save("opacity-overlay"); check("overlay par chips", chips.all { shows(it) })
            tap("50%"); check("overlay 50", abs(now.overlays[0].opacity - .5) < 1e-6, now.overlays[0].opacity)
            click(219f, 498f); wait(200); check("◆ overlay par bhi", Keys.parse(now.overlays[0].keys).size == 1, now.overlays[0].keys); tap("100%"); check("◆ ke saath 100", abs(now.overlays[0].opacity * Keys.parse(now.overlays[0].keys)[0].alpha - 1) < 1e-6, now.overlays[0]); save("opacity-overlay-key")
            click(26f, near("Done")); wait(200); check("✕ se sab wapas", now.overlays[0] == t.overlays[0], now.overlays[0])
        }
    }

    /** Ruler poore 100% par aur aage kheencho: maan wahi, isliye Undo me kuchh na jude. */
    @Test fun quietRuler() = desk(Timeline(clips = listOf(Clip("a.jpg", duration = 4.0, motion = "none"))), w = 390, h = 844) {
        click(320f, mainY); tool("Opacity"); wait(300); val was = edits; ruler(30, one = true); check("khali edit nahi", edits == was && now.clips[0].opacity == 1.0, edits - was)
        ruler(-20, one = true); check("asli badlav hota hai", now.clips[0].opacity < .95, now.clips[0].opacity)
    }
}
