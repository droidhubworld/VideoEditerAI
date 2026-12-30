package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.*
import org.droidhubworld.timeline.model.*
import kotlin.test.*

/** ⋮ → Make template. */
class PhoneTemplateTest {
    private val t = Timeline(clips = listOf(Clip("a.mp4", duration = 4.0, motion = "none"), Clip("b.mp4", duration = 2.0, motion = "none")), overlays = listOf(Overlay("logo.jpg", 0.0, 3.0)), music = "m.mp3")
    @Test fun make() { for ((w, h) in listOf(390 to 844, 360 to 640)) desk(t, w = w, h = h) {
        host.makes = true; val before = now; wait(200); val e = place("Export")!!; click(e.right + 34f, e.center.y); wait(400); tap("Make template"); wait(600); save("tpl-make-$w")
        check("teeno badalne wali", (1..3).all { shows("$it") }); check("button neeche", place("Save template")!!.let { it.bottom < h && it.top > h * .85f }, place("Save template"))
        tap("Stays".takeIf { shows(it) } ?: "Changes", last = true); wait(300); save("tpl-pick-$w"); check("ek rukegi", shows("Stays"))
        tap("Save template"); wait(600); val (name, made, slots) = host.templates.single()
        check("do badalne wali", slots.size == 2 && slots.all { it.shape > 0 && it.seconds > 0 }, slots); check("gaana saath", made.music == "m.mp3"); check("band hua", !shows("Save template")); check("project waisa hi", now == before); check("naam khali chalega", name == "")
    } }
    @Test fun noneChanges() = desk(t.copy(clips = t.clips.take(1), overlays = emptyList()), w = 390, h = 844) {
        host.makes = true; wait(200); val e = place("Export")!!; click(e.right + 34f, e.center.y); wait(400); tap("Make template"); wait(500); tap("Changes"); wait(200); tap("Save template"); wait(300)
        check("batao", host.templates.isEmpty() && host.said.isNotEmpty(), host.said); tap("Cancel"); wait(300); check("band", !shows("Save template"))
    }
}
