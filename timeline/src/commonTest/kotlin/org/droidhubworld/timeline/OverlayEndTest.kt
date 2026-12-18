package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OverlayEndTest {
    private val base = Timeline(clips = List(5) { Clip("c$it.mp4", duration = 3.0) })   // 15 second

    @Test fun overlayNeverPassesTheMainTrack() {
        val t = base.copy(overlays = listOf(Overlay("a.png", start = 5.0, duration = 3.0)))
        val longer = TimelineModel.placeOverlay(t, 0, t.overlays[0].copy(duration = 30.0))
        assertEquals(15.0, longer.overlays[0].start + longer.overlays[0].duration)
        val later = TimelineModel.placeOverlay(t, 0, t.overlays[0].copy(start = 40.0))
        assertTrue(later.overlays[0].start + later.overlays[0].duration <= 15.0 + 1e-6)
    }

    @Test fun trimmingToTheEndKeepsTheLane() {
        val t = base.copy(overlays = listOf(Overlay("a.png", start = 5.0, duration = 12.0)))
        val done = TimelineModel.placeOverlay(t, 0, t.overlays[0].copy(duration = 10.0))
        assertEquals(0, done.overlays[0].lane)
        assertEquals(10.0, done.overlays[0].duration)
    }

    @Test fun oldCustomCurveStillWorks() {
        val old = "c:1.0,3.0,0.4,3.0,1.0"
        assertTrue(SpeedCurve.exists(old))
        assertEquals(SpeedCurve.PARTS, SpeedCurve.speeds(old).size)
        assertTrue(!SpeedCurve.exists("c:garbage"))
    }
}
