package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.model.Layers.Kind.*
import org.droidhubworld.timeline.model.Layers.Spot
import org.droidhubworld.timeline.model.Layers.Way.*
import kotlin.test.*

/** Arrange layers: overlay, effect aur text ek hi kram me. */
class StackTest {
    private val clip = Clip("a.mp4", duration = 10.0)
    private fun o(n: String, lane: Int) = Overlay(n, 0.0, 5.0, lane = lane)
    private val base = Timeline(clips = listOf(clip), overlays = listOf(o("wall", 0), o("man", 1)), fx = listOf(Fx("vhs", 0.0, 5.0)))
    private fun see(t: Timeline) = Layers.stack(t).joinToString(" ") { s -> when (s.kind) { OVERLAY -> t.overlays[s.index].source; FX -> t.fx[s.index].id; TEXT -> t.words[s.index].item.text } }
    private val fx = Spot(FX, 0)

    @Test fun effectBetween() {
        assertEquals("man wall vhs", see(base))
        val one = Layers.arrange(base, fx, FORWARD); assertEquals("man vhs wall", see(one)); assertEquals(1, one.fx[0].level)
        val two = Layers.arrange(one, fx, FORWARD); assertEquals("vhs man wall", see(two)); assertTrue(two.fx[0].all)
        assertSame(two, Layers.arrange(two, fx, FORWARD)); assertSame(two, Layers.arrange(two, fx, FRONT))
        assertEquals(one, Layers.arrange(two, fx, BACKWARD)); assertEquals(base, Layers.arrange(one, fx, BACKWARD)); assertSame(base, Layers.arrange(base, fx, BACK))
    }
    @Test fun overlayAroundEffect() {
        val one = Layers.arrange(base, fx, FORWARD)
        val both = Layers.arrange(one, Spot(OVERLAY, 1), BACKWARD); assertEquals("vhs man wall", see(both)); assertEquals(2, both.fx[0].level)
        assertEquals("man vhs wall", see(Layers.arrange(both, Spot(OVERLAY, 1), FORWARD)))
        assertEquals("man wall vhs", see(Layers.arrange(one, Spot(OVERLAY, 0), FORWARD)))
        assertEquals("wall man vhs", see(Layers.arrange(one, Spot(OVERLAY, 0), FRONT)))
        assertEquals("vhs wall man", see(Layers.arrange(one, Spot(OVERLAY, 1), BACK)))
    }
    @Test fun text() {
        val t = base.copy(words = listOf(TextBlock(TextItem("naam", look = TextLook(x = .5, y = .5).write()), 0.0, 5.0))); val w = Spot(TEXT, 0)
        assertEquals("naam man wall vhs", see(t)); val low = Layers.arrange(t, w, BACK); assertEquals("man wall naam vhs", see(low)); assertEquals("naam man wall vhs", see(Layers.arrange(low, w, FRONT)))
        // aage text ho to effect pehle uske neeche rukta hai, phir sab par
        var n = t; val seen = List(3) { n = Layers.arrange(n, fx, FORWARD); see(n) }; assertEquals(listOf("naam man vhs wall", "naam vhs man wall", "vhs naam man wall"), seen)
    }
    /** Overlay hataane, jodne ya patti badalne par effect apne neeche wali par hi rahe. */
    @Test fun lanesMove() {
        val t = Timeline(clips = listOf(clip), overlays = listOf(o("a", 0), o("b", 1), o("c", 2)), fx = listOf(Fx("vhs", 0.0, 5.0, level = 2))); assertEquals("c vhs b a", see(t))
        val gone = TimelineModel.deleteOverlay(t, 0); assertEquals("c vhs b", see(gone))
        val tidy = TimelineModel.setOverlay(gone, 0, gone.overlays[0].copy(x = .2)); assertEquals("c vhs b", see(tidy)); assertEquals(1, tidy.fx[0].level)
        assertEquals("d c vhs b a", see(TimelineModel.addOverlay(t, "d", 1.0)))
    }
    @Test fun live() {
        val l = listOf(Fx("vhs", 0.0, 5.0), Fx("vhs", 0.0, 5.0, level = 2), Fx("vhs", 0.0, 5.0, all = true), Fx("strobe", 7.0, 1.0, level = 1))
        assertEquals(1, FxTrack.live(l, 1.0, false).size); assertEquals(1, FxTrack.live(l, 1.0, false, 2).size); assertEquals(1, FxTrack.live(l, 1.0, true).size); assertEquals(listOf(1, 2), FxTrack.levels(l))
    }
}
