package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.math.abs
import kotlin.test.*

/** Mask ke keyframe (docs/demo-options-list.md 2.3). */
class MaskKeysTest {
    private val rest = Mask.start("mirror").copy(feather = .25)
    private fun near(a: Double, b: Double) = assertTrue(abs(a - b) < 1e-3, "$a $b")
    /** 0 s par band, 2 s par poora: khulne wala mask. */
    private val open = MaskKeys.toggle(rest.copy(h = 0.0).write(), 0.0).let { MaskKeys.put(it, 2.0, rest.copy(h = 2.0).write()) }

    @Test fun plainMaskStaysTheSameText() {
        val plain = rest.write()
        assertEquals(plain, MaskKeys.now(plain, 1.0)); assertFalse(MaskKeys.moving(plain))
        assertEquals(rest.copy(x = .3).write(), MaskKeys.put(plain, 1.0, rest.copy(x = .3).write()))   // keyframe nahi: poora mask badla
        assertEquals("", MaskKeys.put(open, 1.0, ""))
        for (f in listOf(MaskKeys.slice(plain, .5, 1.0), MaskKeys.stretch(plain, 2.0), MaskKeys.shift(plain, .5))) assertEquals(plain, f)
    }
    @Test fun opensOverTime() {
        assertEquals(listOf(0.0, 2.0), MaskKeys.times(open))
        near(0.0, MaskKeys.at(open, 0.0)!!.h); near(1.0, MaskKeys.at(open, 1.0)!!.h); near(2.0, MaskKeys.at(open, 5.0)!!.h)
        assertEquals("mirror", Mask.parse(open)!!.shape)   // purana padhne wala bhi samjhe
        val soft = MaskKeys.ease(open, 0, "cubein"); near(.25, MaskKeys.at(soft, 1.0)!!.h); assertEquals("cubein", MaskKeys.easeAt(soft, 0))
        for (id in Ease.IDS + Ease.MORE) for (k in 0..20) assertTrue(MaskKeys.at(MaskKeys.ease(open, 0, id), k / 10.0)!!.let { it.h >= 0 && it.feather in 0.0..1.0 }, id)
    }
    @Test fun editsGoToTheKeyUnderThePlayhead() {
        val moved = MaskKeys.put(open, 1.95, MaskKeys.at(open, 1.95)!!.copy(x = .8).write())   // 2 s wale ke paas
        assertEquals(2, MaskKeys.times(moved).size); near(.5, MaskKeys.at(moved, 0.0)!!.x); near(.8, MaskKeys.at(moved, 2.0)!!.x)
        assertEquals(listOf(0.0, 1.0, 2.0), MaskKeys.times(MaskKeys.put(open, 1.0, rest.copy(x = .1).write())))
        val star = MaskKeys.put(open, 1.0, MaskKeys.at(open, 1.0)!!.to("star").write())
        assertEquals(2, MaskKeys.times(star).size); assertEquals("star", MaskKeys.at(star, 2.0)!!.shape)
        val back = MaskKeys.put(open, 1.0, MaskKeys.at(open, 1.0)!!.copy(reverse = true).write())
        assertTrue(MaskKeys.at(back, 0.0)!!.reverse && MaskKeys.at(back, 2.0)!!.reverse); near(0.0, MaskKeys.at(back, 0.0)!!.h)
        val one = MaskKeys.toggle(open, 0.0); assertEquals(listOf(2.0), MaskKeys.times(one)); assertFalse(MaskKeys.moving(MaskKeys.toggle(one, 2.0)))
    }
    @Test fun splitTrimAndSpeedCarryIt() {
        val t = Timeline(clips = listOf(Clip("a.mp4", duration = 4.0, mask = open)))
        val (a, b) = TimelineModel.split(t, 1.0).clips
        near(1.0, MaskKeys.at(a.mask, 1.0)!!.h); near(1.0, MaskKeys.at(b.mask, 0.0)!!.h); near(2.0, MaskKeys.at(b.mask, 1.0)!!.h)
        near(1.0, MaskKeys.at(TimelineModel.withSpeed(t.clips[0], 2.0).mask, .5)!!.h)
        near(1.0, MaskKeys.at(TimelineModel.trimStart(t, 0, .5).clips[0].mask, .5)!!.h)
        val o = Timeline(clips = t.clips, overlays = listOf(Overlay("p.png", 0.0, 4.0, mask = open)))
        near(1.0, MaskKeys.at(TimelineModel.splitOverlay(o, 0, 1.0).overlays[1].mask, 0.0)!!.h)
    }
    @Test fun trackIsCloseToTheRealThing() {
        val soft = MaskKeys.ease(open, 0, "flow1"); val steps = MaskKeys.track(soft, 4.0)
        assertEquals(0.0, steps.first().first); assertEquals(4.0, steps.last().first)
        for (k in 0..40) { val t = k / 10.0; val i = steps.indexOfLast { it.first <= t }.coerceAtMost(steps.lastIndex - 1); val (ta, a) = steps[i]; val (tb, b) = steps[i + 1]
            assertTrue(abs(a.h + (b.h - a.h) * (t - ta) / (tb - ta) - MaskKeys.at(soft, t)!!.h) < .06, "$t") }
    }
}
