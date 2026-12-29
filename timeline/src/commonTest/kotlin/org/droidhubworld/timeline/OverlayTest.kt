package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.test.*

class OverlayTest {
    private val t = Timeline(clips = listOf(Clip("a", duration = 4.0), Clip("b", duration = 4.0)))

    @Test fun addKeepsItInsideTheVideo() {
        val o = TimelineModel.addOverlay(t, "logo.png", 8.0).overlays.single()
        assertEquals(7.0, o.start); assertEquals(1.0, o.duration)
        assertTrue(o.shows(7.5)); assertFalse(o.shows(8.0))
    }

    /** Trim ke baad playhead 15.38 jaisi jagah hota hai: 15.4 par bani cheez jodte hi nahi dikhti thi. */
    @Test fun addedOneShowsAtThePlayhead() {
        for (at in listOf(1.38, 1.96, 2.0, 2.04, 0.0)) assertTrue(TimelineModel.addOverlay(t, "logo.png", at).overlays.single().shows(at), "$at")
    }

    @Test fun overlappingOnesGetTheirOwnLane() {
        val list = listOf(Overlay("a", 0.0, 3.0), Overlay("b", 0.0, 1.0), Overlay("c", 3.0, 1.0), Overlay("d", 0.5, 1.0))
        assertEquals(listOf(0, 1, 0, 2), TimelineModel.overlayLanes(list))
    }

    @Test fun draggingBetweenLanes() {
        val two = t.copy(overlays = listOf(Overlay("a", 0.0, 2.0), Overlay("b", 3.0, 2.0, lane = 1)))
        // khaali jagah: usi patti me aa jati hai, khaali patti hat jati hai
        assertEquals(listOf(0, 0), TimelineModel.placeOverlay(two, 1, two.overlays[1].copy(lane = 0)).overlays.map { it.lane })
        // takraye to adla-badli
        assertEquals(listOf(1, 0), TimelineModel.placeOverlay(two, 1, two.overlays[1].copy(lane = 0, start = 1.0)).overlays.map { it.lane })
        // usi patti me takraye to khud upar
        val row = t.copy(overlays = listOf(Overlay("a", 0.0, 2.0), Overlay("b", 3.0, 2.0)))
        assertEquals(listOf(0, 1), TimelineModel.placeOverlay(row, 1, row.overlays[1].copy(start = 1.0)).overlays.map { it.lane })
    }

    @Test fun hideAndReorderLanes() {
        val two = t.copy(overlays = listOf(Overlay("a", 0.0, 2.0), Overlay("b", 0.0, 2.0, lane = 1)))
        assertEquals(listOf(false, true), TimelineModel.setLaneHidden(two, 1, true).overlays.map { it.hidden })
        assertEquals(listOf(1, 0), TimelineModel.moveLane(two, 1, 0).overlays.map { it.lane })
        // band patti me nayi tasveer nahi jaati
        assertEquals(1, TimelineModel.addOverlay(TimelineModel.setLaneHidden(t.copy(overlays = listOf(Overlay("a", 0.0, 1.0))), 0, true), "n", 5.0).overlays.last().lane)
    }

    /** Nayi cheez hamesha us samay ki sabse upar: neeche ki patti khali ho tab bhi. */
    @Test fun newOneGoesOnTop() {
        val holes = t.copy(overlays = listOf(Overlay("a.png", 5.0, 2.0), Overlay("photo.png", 0.0, 4.0, lane = 1)))
        assertEquals(2, TimelineModel.addOverlay(holes, "new.mp4", 0.5, length = 2.0).overlays.last().lane)
        assertEquals(1, TimelineModel.addOverlay(holes, "new.mp4", 5.0, length = 2.0).overlays.last().lane)
    }

    @Test fun newClipHasNoEffect() = assertEquals("none", Clip("a.mp4").motion)

    @Test fun splitDuplicateDelete() {
        val one = TimelineModel.addOverlay(t, "logo.png", 1.0)
        val two = TimelineModel.splitOverlay(one, 0, 2.0)
        assertEquals(listOf(1.0 to 1.0, 2.0 to 2.0), two.overlays.map { it.start to it.duration })
        val moved = two.copy(overlays = two.overlays.mapIndexed { i, o -> if (i == 0) o.copy(x = .3, y = .7, keys = "0.0,0.1,0.2,1.0,0.0,1.0,") else o })
        TimelineModel.duplicateOverlay(moved, 0).overlays.let { l -> assertEquals(3, l.size); assertEquals(l[0].copy(lane = 0), l[2].copy(lane = 0)); assertTrue(l[2].lane != l[0].lane) }   // usi jagah, apni patti
        assertEquals(1, TimelineModel.deleteOverlay(two, 0).overlays.size)
    }
}
