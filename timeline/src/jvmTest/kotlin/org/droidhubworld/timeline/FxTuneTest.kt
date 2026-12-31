package org.droidhubworld.timeline

import org.droidhubworld.timeline.host.prop
import org.droidhubworld.timeline.model.*
import kotlin.test.*

/** Patti ke effect ke apne slider, effect / filter / Adjust ke keyframe, Hard light, chamak wala Stroke, overlay par bareeki. */
class FxTuneTest {
    @Test fun keysMoveTheAmount() {
        val f = FxKeys.put(FxKeys.put(Fx("sparklegrain", 2.0, 4.0, strength = .5), 1.0, 0.0), 3.0, 1.0)
        assertEquals(listOf(0.0, 0.0, .5, 1.0, 1.0), listOf(0.0, 1.0, 2.0, 3.0, 4.0).map { FxKeys.at(f, it) }); assertEquals(1.0, FxKeys.at(Fx("blur"), 1.0))
        assertNull(FxPass.of(f, 2.5), "0 par effect nahi"); assertEquals(.25f, FxPass.of(f, 4.0)!!.mix, 1e-4f)
        assertEquals(2, FxKeys.parse(FxKeys.put(f, 3.04, .2).keys).size, "paas wala hi badle"); assertEquals("1.0,0.0", FxKeys.drop(f, 3.0).keys)
        // do tukde: jod par wahi maan, aage wahi chaal
        val t = FxTrack.split(Timeline(clips = listOf(Clip("a.mp4", duration = 9.0)), fx = listOf(f)), 0, 4.0); val (a, b) = t.fx
        for (at in listOf(4.0, 4.5, 5.5)) assertEquals(FxKeys.at(f, at - 2), FxKeys.at(b, at - b.start), 1e-6, "$at"); assertEquals(f.keys, a.keys)
        val cut = FxTrack.trim(Timeline(clips = listOf(Clip("a.mp4", duration = 9.0)), fx = listOf(f)), 0, true, 4.0).fx[0]; assertEquals(.5, FxKeys.at(cut, 0.0), 1e-6)
    }
    @Test fun lookFadesToThePlainPicture() {
        val f = Fx("look:golden", 0.0, 4.0, keys = "0.0,0.0;4.0,1.0"); assertNull(FxPass.of(f, 0.0)); val half = FxPass.of(f, 2.0)!!.more; val full = FxTrack.look(f)!!
        for (i in 0..11) assertEquals(((if (i < 9 && i % 4 == 0) 1f else 0f) + full[i]) / 2, half[i], 1e-4f)
    }
    @Test fun slidersReachTheShader() {
        assertEquals(FxTune.KEYS, FxTune.of("wall3d")); assertEquals(listOf(FxTune.SPEED), FxTune.of("astral")); assertTrue(FxTune.of("look:golden").isEmpty())
        val f = Fx("wall3d", 0.0, 4.0, adjust = mapOf(FxTune.SPEED to .5, FxTune.GLOW to .8, FxTune.SIZE to 1.0)); val p = FxPass.of(f, 1.5)!!; assertEquals(3f, p.seconds, 1e-4f); assertEquals(listOf(.8f, 0f, 1f), p.more.take(3))
        assertTrue(FxPass.of(Fx("wall3d"), 1.0)!!.more.all { it == 0f })
    }
    @Test fun glowFadesOutward() { val w = 200; val h = 200; val a = IntArray(w * h) { if (it % w < 100) 255 else 0 }; val l = CutStroke("glow", size = 60).line(a, w, h); val row = List(w) { l[100 * w + it] }
        assertTrue(row[101] > 200 && row[104] in 60..240 && row[104] < row[102] && row[150] == 0, "${row.subList(98, 125)}"); assertTrue(row.subList(101, 150).zipWithNext().all { (x, y) -> y <= x + 1 }); assertEquals("glow", CutStroke.parse("glow,35e6ff,40,90")?.kind) }
    @Test fun overlayKeepsOnlySharpDetails() { assertEquals(setOf("clarity", "shadows", "highlights"), Adjust.overDetail(mapOf("brilliance" to .5, "grain" to 1.0)).keys); assertTrue(listOf("sharpen", "clarity", "brilliance").all { it in Adjust.OVER } && "grain" !in Adjust.OVER) }
    @Test fun blendNamesMatch() { for (l in listOf(org.droidhubworld.timeline.host.EditorLabels())) assertEquals(Blend.IDS.size, l.prop(org.droidhubworld.timeline.host.Prop.LY_BLENDS).split(',').size) }
}
