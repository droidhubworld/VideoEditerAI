package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Phone: body effect aur chehre ke saath frame, 390 x 844. */
class PhonePersonTest {
    private val two = Timeline(clips = listOf(Clip("a.mp4", duration = 1.0, motion = "none"), Clip("b.mp4", duration = 5.0, motion = "none")))

    @Test fun body() = desk(two, w = 390, h = 844) {
        host.person = true
        click(320f, 744f); tool("Look", "Effects"); tap("Body Effects"); wait(300); save("m13-body")
        tap("Fairy Sparkles"); wait(600); save("m13-body-on")
        check("laga", now.clips.map { it.motion } == listOf("none", "b_spark"), now.clips.map { it.motion })
        check("sirf chuni clip ka mask", host.cuts.size == 1 && host.cuts[0].startsWith("b.mp4"), host.cuts)
    }

    @Test fun follow() = desk(two, w = 390, h = 844) {
        host.person = true
        click(24.4f + 48.75f * 7, 808f); wait(400); save("m13-ratio")
        tap("Follow the face"); wait(1200); save("m13-follow")
        check("raasta", now.clips.any { Follow.of(it).isNotEmpty() }, now.clips.map { it.follow })
    }
}
