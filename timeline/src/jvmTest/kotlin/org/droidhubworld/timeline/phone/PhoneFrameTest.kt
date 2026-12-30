package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.*
import org.droidhubworld.timeline.model.*
import kotlin.test.*

/** ⋮ → Save frame as photo: playhead wala asli frame gallery me, project waisa hi. */
class PhoneFrameTest {
    private val two = Timeline(clips = listOf(Clip("a.mp4", start = 2.0, speed = 2.0, duration = 6.0, motion = "none"), Clip("broken.mp4", duration = 4.0, motion = "none")),
        overlays = listOf(Overlay("o.mp4", 1.0, 3.0, from = 5.0, total = 20.0), Overlay("p.jpg", 4.5, 1.0), Overlay("sticker:1", 1.0, 3.0)))

    @Test fun which() {
        assertEquals("a.mp4" to 8.0, Freeze.photo(two, -1, 3.0))
        assertEquals("broken.mp4" to 1.0, Freeze.photo(two, -1, 7.0))
        assertEquals("o.mp4" to 6.0, Freeze.photo(two, 0, 2.0))
        assertEquals("p.jpg" to 0.0, Freeze.photo(two, 1, 5.0))
        assertEquals("a.mp4", Freeze.photo(two, 0, 5.0)?.first, "overlay playhead par nahi")
        if (Stickers.isSticker(two.overlays[2].source)) assertEquals("a.mp4", Freeze.photo(two, 2, 2.0)?.first)
        assertNull(Freeze.photo(Timeline(), -1, 0.0))
    }
    private fun Desk.menu() { val e = place("Export")!!; click(e.right + 34f, e.center.y); wait(400) }
    @Test fun saves() = desk(two.copy(overlays = emptyList()), w = 390, h = 844) {
        host.makes = true; val before = now; menu(); save("frame-menu"); tap("Save frame as photo"); wait(500)
        check("ek hi photo", host.made.count { it.startsWith("photo ") } == 1, host.made); check("sahi file", host.made.any { it.contains("a.mp4 2.0") }, host.made); check("project waisa hi", now == before)
    }
    @Test fun hidden() = desk(two, w = 390, h = 844) { menu(); check("jahan ho nahi sakta wahan option nahi", !shows("Save frame as photo") && shows("Project media")) }
}
