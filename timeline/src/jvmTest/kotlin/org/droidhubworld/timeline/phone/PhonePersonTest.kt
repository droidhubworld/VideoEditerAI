package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Phone: body effect aur chehre ke saath frame, 390 x 844. */
class PhonePersonTest {
    private val two = Timeline(clips = listOf(Clip("a.mp4", duration = 1.0, motion = "none"), Clip("b.mp4", duration = 5.0, motion = "none")))

    @Test fun body() = desk(two, w = 390, h = 844) {
        host.person = true
        click(320f, mainY); tool("Effects"); tap("Body Effects"); wait(300); save("m13-body")
        tap("Fairy Sparkles"); wait(600); save("m13-body-on")
        check("laga", now.clips.map { it.motion } == listOf("none", "b_spark"), now.clips.map { it.motion })
        check("sirf chuni clip ka mask", host.cuts.size == 1 && host.cuts[0].startsWith("b.mp4"), host.cuts)
    }

    @Test fun follow() = desk(two, w = 390, h = 844) {
        host.person = true
        tool("Ratio"); wait(200); save("m13-ratio")
        tap("Follow the face"); wait(1200); save("m13-follow")
        check("raasta", now.clips.any { Follow.of(it).isNotEmpty() }, now.clips.map { it.follow })
    }

    private val cutClip = Timeline(clips = listOf(Clip("x.mp4", duration = 6.0)), overlays = listOf(Overlay("p.mp4", 0.0, 6.0, chroma = "cut", total = 9.0)))
    /** Dheema phone: ek mask padhne me 200 ms (mask har 125 ms badalta hai). Pehle chalte waqt naya mask kabhi aata hi nahi tha. */
    @Test fun matteKeepsUpWhilePlaying() = desk(cutClip, w = 390, h = 844) {
        host.person = true; host.matteDelay = 200; wait(600); click(25f, 498f); wait(2500)
        val sec = (0..9).firstOrNull { shows("0:0$it / 0:06") } ?: -1
        check("chal raha hai", sec >= 1, sec); check("is pal ka mask maujood", (0..4).any { org.droidhubworld.timeline.ui.MatteStore.near("p.mp4", sec + it / 4.0) != null }, sec)
    }
    /** Remove background: kati jagah me peechhe ki clip dikhe, chaukor khane nahi. */
    @Test fun seesWhatIsBehind() = desk(cutClip.copy(overlays = cutClip.overlays.map { it.copy(chroma = "") }), w = 390, h = 844) {
        host.person = true; place("p")!!.center.let { click(it.x, it.y) }; wait(300); tool("Remove background"); wait(400); save("v11-behind-none")
        tap("Cutout"); wait(1500); save("v11-behind-cut")
    }
}
