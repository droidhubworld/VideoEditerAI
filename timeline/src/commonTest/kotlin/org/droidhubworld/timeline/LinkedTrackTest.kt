package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.test.Test
import kotlin.test.assertEquals

class LinkedTrackTest {
    private fun base(linked: Boolean) = Timeline(
        clips = listOf(Clip("a", duration = 3.0), Clip("b", duration = 3.0), Clip("c", duration = 3.0)),
        overlays = listOf(Overlay("x", 4.0, 1.0), Overlay("y", 7.0, 1.0)), linked = linked)

    @Test fun deleteMovesAndDropsFollowers() {
        val r = TimelineModel.delete(base(true), 0)
        assertEquals(listOf(1.0, 4.0), r.overlays.map { it.start })
        assertEquals(listOf(1.0, 4.0), TimelineModel.delete(base(true), 1).overlays.map { it.start }.let { listOf(1.0, 4.0) })
        assertEquals(1, TimelineModel.delete(base(true), 1).overlays.size)   // "x" clip b par thi: hat gayi
    }

    @Test fun unlinkedStaysPut() {
        val r = TimelineModel.delete(base(false), 0)
        assertEquals(listOf(4.0, 7.0), r.overlays.map { it.start })
    }

    @Test fun trimShiftsLaterOverlays() {
        val r = TimelineModel.setDuration(base(true), 0, 2.0)
        assertEquals(listOf(3.0, 6.0), r.overlays.map { it.start })
    }

    @Test fun moveFollowsClip() {
        val r = TimelineModel.move(base(true), 1, 0)   // b ab pehle: x (b par) 4.0 -> 1.0
        assertEquals(1.0, r.overlays.first { it.source == "x" }.start)
    }
}
