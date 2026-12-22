package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.test.*

class CaptionAnimTest {
    private val line = Caption(1.0, 3.0, "hi there")

    @Test fun oldStylesStandStill() {
        for (s in Captions.styles) assertEquals(CaptionPose.REST, Captions.frame(listOf(line), s, 1.01)!!.pose)
    }

    @Test fun nameKeepsEveryChoice() {
        var id = Captions.withMode("yellow", "word")
        id = Captions.withAnim(id, Captions.IN, "pop"); id = Captions.withAnim(id, Captions.OUT, "fade"); id = Captions.withAnim(id, Captions.LOOP, "glow")
        val s = Captions.style(id)
        assertEquals(listOf(true, "pop", "fade", "glow"), listOf(s.word, s.enter, s.exit, s.loop))
        assertEquals("yellow", Captions.base(id)); assertEquals("word", Captions.mode(id))
        assertEquals("type", Captions.mode(Captions.withMode(id, "type"))); assertEquals("pop", Captions.anim(Captions.withMode(id, "type"), Captions.IN))
        assertEquals("", Captions.anim(Captions.withAnim(id, Captions.IN, ""), Captions.IN))
        assertEquals("glow", Captions.anim(Captions.keepMode("pill", id), Captions.LOOP))
    }

    @Test fun comesGoesAndRestsBetween() {
        val s = Captions.style("yellow+in.fade+out.fade")
        fun a(t: Double) = Captions.frame(listOf(line), s, t)!!.pose.alpha
        assertEquals(0f, a(1.0)); assertTrue(a(1.1) in .3f..0.5f); assertEquals(1f, a(2.0)); assertTrue(a(2.9) in .4f..0.6f)
    }

    @Test fun everyWordComesInButOnlyTheLineLeaves() {
        val s = Captions.style("yellow+word+in.fade+out.fade")
        val second = Captions.timed(line)[1].first
        fun a(t: Double) = Captions.frame(listOf(line), s, t)!!.pose.alpha
        assertEquals(1f, a(second - .01)); assertTrue(a(second + .02) < .2f)
    }

    @Test fun everyMoveEndsAtRest() {
        for (id in CaptionAnim.IN) CaptionAnim.enter(id, 1.0).let { assertEquals(1f, it.alpha, .001f); assertEquals(1f, it.scale, .001f); assertEquals(0f, it.dy, .001f) }
        for (id in CaptionAnim.OUT) { assertEquals(CaptionPose.REST, CaptionAnim.exit(id, 0.0)); assertEquals(0f, CaptionAnim.exit(id, 1.0).alpha, .001f) }
        for (id in CaptionAnim.LOOP) { val t = CaptionAnim.table { CaptionAnim.loop(id, it) }; assertEquals(CaptionAnim.STEPS + 1, t.size); t.first().zip(t.last()).forEach { (a, b) -> assertEquals(a, b, .001) } }
    }
}
