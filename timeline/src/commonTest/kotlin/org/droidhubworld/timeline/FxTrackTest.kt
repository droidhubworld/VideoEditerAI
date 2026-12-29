package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.test.*

/** Effects ki apni patti (docs/demo-options-list.md 5.0). */
class FxTrackTest {
    private val t = Timeline(clips = listOf(Clip("a.mp4", duration = 4.0), Clip("b.mp4", duration = 4.0)))

    @Test fun addKeepsInside() {
        val a = FxTrack.add(t, "vhs", 2.0); assertEquals(Fx("vhs", 2.0, 3.0), a.fx.single())
        assertEquals(8.0, FxTrack.add(t, "vhs", 7.9).fx.single().let { it.start + it.duration }); assertTrue(FxTrack.add(t, "vhs", 1.38).fx.single().shows(1.38))
        assertTrue(FxTrack.add(Timeline(), "vhs", 0.0).fx.isEmpty())
    }
    @Test fun rowsAndOrder() {
        val list = listOf(Fx("vhs", 0.0, 3.0), Fx("blur", 1.0, 3.0), Fx("night", 3.0, 1.0), Fx("flash", 0.0, 4.0, all = true))
        assertEquals(listOf(0, 1, 0, 2), FxTrack.rows(list))
        assertEquals(listOf("vhs", "blur"), FxTrack.live(list, 1.5, false).map { it.id }); assertEquals(listOf("flash"), FxTrack.live(list, 1.5, true).map { it.id })
    }
    @Test fun editing() {
        val one = t.copy(fx = listOf(Fx("vhs", 1.0, 3.0)))
        assertEquals(5.0, FxTrack.move(one, 0, 7.0).fx[0].start); assertEquals(0.0, FxTrack.move(one, 0, -2.0).fx[0].start)
        assertEquals(2.0 to 2.0, FxTrack.trim(one, 0, true, 2.0).fx[0].let { it.start to it.duration }); assertEquals(7.0, FxTrack.trim(one, 0, false, 99.0).fx[0].duration)
        assertEquals(listOf(1.0 to 1.0, 2.0 to 2.0), FxTrack.split(one, 0, 2.0).fx.map { it.start to it.duration })
        assertEquals(1, FxTrack.rows(FxTrack.duplicate(one, 0).fx).max()); assertTrue(FxTrack.remove(one, 0).fx.isEmpty())
    }
    /** Main clip hati / badli to uske upar ka effect saath. */
    @Test fun followsTheMainTrack() {
        val two = t.copy(fx = listOf(Fx("vhs", 0.5, 1.0), Fx("blur", 5.0, 1.0)))
        assertEquals(listOf(Fx("blur", 1.0, 1.0)), TimelineModel.delete(two, 0).fx); assertEquals(two.fx, TimelineModel.delete(two.copy(linked = false), 0).fx)
    }
    @Test fun everyEffectHasAPass() {
        for (id in FxTrack.IDS) assertNotNull((0..30).firstNotNullOfOrNull { FxPass.of(Fx(id, 1.0, 3.0), 1.0 + it / 10.0) }, id)
        assertNull(FxPass.of(Fx("flash", 0.0, 3.0), .6)); assertEquals(FxPass.CAMERA, FxPass.of(Fx("in"), 1.0)!!.kind)
    }

    /** Rang ki patti: apni qataar, gehrai, aur wahi rang jo clip par lagane se. */
    @Test fun rangWaliPatti() {
        val t = Timeline(clips = listOf(Clip("a", duration = 2.0), Clip("b", duration = 7.0))); val a = FxTrack.addLook(t, "golden", 2.5, adjust = mapOf("contrast" to .2))
        assertEquals(Fx("look:golden", 2.5, 6.5, adjust = mapOf("contrast" to .2)), a.fx.single()); assertTrue(a.fx[0].isLook && FxTrack.known("look:") && FxTrack.known("look:f_clear") && !FxTrack.known("look:kuchh") && !FxTrack.known("kuchh"))
        assertEquals(listOf(1, 0, 2, 1), FxTrack.rows(listOf(Fx("look:warm", 0.0, 3.0), Fx("vhs", 0.0, 3.0), Fx("look:", 1.0, 3.0), Fx("look:cool", 4.0, 1.0))))
        val pass = FxPass.of(a.fx[0], 3.0)!!; assertEquals(FxPass.COLOR, pass.kind); assertTrue(pass.more.toList() == Filters.look("golden", mapOf("contrast" to .2, Filters.MIX to 0.0))!!.toList())
        assertNull(FxPass.of(Fx("look:", 0.0, 3.0), 1.0)); assertEquals(1, FxTrack.live(a.fx, 3.0, false).size)
    }
}
