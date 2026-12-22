package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.test.*

class FreezeTest {
    private val t = Timeline(clips = listOf(Clip("a.mp4", start = 1.0, speed = 2.0, duration = 4.0, motion = "in", animIn = "fade", fadeIn = .5), Clip("b.mp4", duration = 3.0)),
        overlays = listOf(Overlay("o.mp4", start = 1.0, duration = 3.0, from = 2.0, total = 9.0, blend = "screen")), voices = listOf(Voice("s.mp3", 5.0, 1.0, total = 6.0)))

    @Test fun momentIsTheSecondInsideTheFile() {
        assertEquals("a.mp4" to 5.0, Freeze.moment(t, 0 to 0, 2.0))
        assertEquals("o.mp4" to 3.0, Freeze.moment(t, 1 to 0, 2.0))
        assertNull(Freeze.moment(t.copy(overlays = listOf(Overlay("p.png"))), 1 to 0, 1.0))
    }

    @Test fun pictureSitsBetweenTheTwoHalves() {
        val (r, i) = Freeze.put(t, 0 to 0, 2.0, "s.jpg")!!
        assertEquals(1, i)
        assertEquals(listOf("a.mp4", "s.jpg", "a.mp4", "b.mp4"), r.clips.map { it.source })
        assertEquals(10.0, r.totalSeconds)
        r.clips[1].let { assertEquals(listOf<Any>(Freeze.SECONDS, 1.0, "none", "", 0.0), listOf(it.duration, it.speed, it.motion, it.animIn, it.fadeIn)); assertEquals(1.10, it.zoom, 1e-6) }
        assertEquals(5.0, r.clips[2].start)   // wahin se aage
        assertEquals(8.0, r.voices[0].start)   // baad ki awaaz saath khiski
    }

    @Test fun atTheEdgesNothingIsCut() {
        assertEquals(listOf("s.jpg", "a.mp4", "b.mp4"), Freeze.put(t, 0 to 0, 0.1, "s.jpg")!!.first.clips.map { it.source })
        assertEquals(listOf("a.mp4", "s.jpg", "b.mp4"), Freeze.put(t, 0 to 0, 3.8, "s.jpg")!!.first.clips.map { it.source })
    }

    @Test fun overlayWaitsThenGoesOn() {
        val (r, i) = Freeze.put(t, 1 to 0, 2.0, "s.jpg")!!
        assertEquals(listOf("o.mp4" to 1.0, "s.jpg" to 2.0, "o.mp4" to 5.0), r.overlays.map { it.source to it.start })
        assertEquals(1, i); assertEquals(3.0, r.overlays[1].duration); assertEquals(3.0, r.overlays[2].from); assertEquals("screen", r.overlays[1].blend)
        assertEquals(1, TimelineModel.overlayLanes(r.overlays).distinct().size)
        // jagah kam: tasveer chhoti, kuch kata nahi
        val late = t.copy(overlays = listOf(t.overlays[0].copy(start = 3.5)))
        Freeze.put(late, 1 to 0, 4.5, "s.jpg")!!.first.overlays.let { assertEquals(.5, it[1].duration); assertEquals(2.0, it[2].duration) }
    }

    @Test fun keyframesStayAsTheyWere() {
        val k = t.copy(clips = listOf(t.clips[0].copy(keys = "0,0,0,1,0,1,;4,0,0,2,0,1,")))
        assertEquals(1.5, Keys.value(Keys.parse(Freeze.put(k, 0 to 0, 2.0, "s.jpg")!!.first.clips[1].keys), 1.0).scale, 1e-6)
    }
}
