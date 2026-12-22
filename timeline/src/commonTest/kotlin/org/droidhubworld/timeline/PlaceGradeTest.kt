package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.math.abs
import kotlin.test.*

/** Inspector ka model: jagah, curves / wheels, keyframe ki apni chaal, ON / OFF. */
class PlaceGradeTest {
    @Test fun placeWritesAndReads() {
        assertEquals("", Place().write()); assertEquals("", Place(x = 0.00001).write())
        val p = Place(.25, -.1, 30.0, flipX = true)
        assertEquals(p, Place.parse(p.write())); assertEquals(Place(), Place.parse("kharab"))
        assertEquals(-90.0, Place.wrap(270.0)); assertEquals(180.0, Place.wrap(-180.0)); assertEquals(120.0, Place().copy(turn = 30.0).spin(90)); assertEquals(-60.0, p.spin(90))
    }

    @Test fun plainGradeChangesNothing() {
        assertEquals("", Grade().write())
        Grade().table(256).forEach { t -> t.forEachIndexed { i, v -> assertTrue(abs(v - i / 255f) < 1e-4) } }
    }

    @Test fun curveAndWheelsWork() {
        val g = Grade().withCurve(1, listOf(Dot(0.0, 0.2), Dot(1.0, 1.0))).withWheel(2, Wheel(0.0, -1.0, 0.0))
        assertEquals(g, Grade.parse(g.write()))
        val (r, gr, b) = Grade().withCurve(1, listOf(Dot(0.0, 0.2), Dot(1.0, 1.0))).table(11)
        assertTrue(abs(r[0] - .2f) < 1e-3 && gr[0] == 0f && b[0] == 0f)
        // upar = laal: ujle hisse me laal badhe, hara neela ghate
        val (r2, g2, b2) = Grade().withWheel(2, Wheel(0.0, -1.0)).table(11)
        assertTrue(r2[8] > .85f && g2[8] < .8f && b2[8] < .8f)
        // rekha kabhi ulti nahi mudti
        Grade.Line(listOf(Dot(0.0, 0.0), Dot(.1, .8), Dot(.2, .82), Dot(1.0, 1.0))).let { l -> var last = -1.0; for (i in 0..100) { val v = l.at(i / 100.0); assertTrue(v >= last - 1e-9); last = v } }
    }

    @Test fun ownKeyframeCurve() {
        val id = Ease.custom(listOf(.4, 0.0, .6, 1.0))
        assertEquals(listOf(.4, 0.0, .6, 1.0), Ease.handles(id)); assertNull(Ease.handles("bounce"))
        assertEquals(0.0, Ease.at(id, 0.0), 1e-3); assertEquals(1.0, Ease.at(id, 1.0), 1e-3); assertEquals(.5, Ease.at(id, .5), .01); assertTrue(Ease.at(id, .2) < .1)
        val keys = Keys.write(listOf(Key(0.0, ease = id), Key(2.0, scale = 2.0)))
        assertEquals(id, Keys.parse(keys)[0].ease); assertTrue(Keys.track(keys, 3.0).size > 6)
    }

    @Test fun offShowsTheClipAsAdded() {
        val c = Clip("a.mp4", duration = 4.0, zoom = 2.0, place = "0.1,0,0,0,0", grade = "x", adjust = mapOf("tint" to 1.0), speed = 2.0, volume = .5, off = true)
        val t = Timeline(clips = listOf(c, c.copy(off = false)))
        val s = t.shown().clips
        assertEquals(1.0, s[0].zoom); assertEquals("", s[0].place); assertEquals("", s[0].grade); assertTrue(s[0].adjust.isEmpty())
        assertEquals(2.0, s[0].speed); assertEquals(.5, s[0].volume); assertEquals(4.0, s[0].duration); assertEquals(2.0, s[1].zoom)
        val same = Timeline(clips = listOf(Clip("a.mp4"))); assertSame(same, same.shown())
    }

    @Test fun autoBrightensADarkPicture() {
        val dark = FloatArray(300) { .1f + it % 7 * .02f }
        val a = Adjust.auto(dark, mapOf("vignette" to .3)); assertTrue(a.getValue("brightness") > .1); assertEquals(.3, a["vignette"])
        assertTrue(Adjust.auto(FloatArray(300) { (it / 3) / 100f }, emptyMap()).values.all { abs(it) < .35 })
    }

    @Test fun spotFollowsTheClip() {
        val s = Framing.spot(Clip("a.mp4", zoom = .5, place = "0.25,0,90,0,0"), 16f / 9, 1080f, 1920f)
        assertEquals(810f, s.cx, .5f); assertEquals(960f, s.cy, .5f); assertEquals(90f, s.turn)
        val (u, v) = s.inverse(s.point(.2, .7).first, s.point(.2, .7).second); assertEquals(.2, u, 1e-3); assertEquals(.7, v, 1e-3)
        // kata hissa beech me aata hai
        val c = Framing.spot(Clip("a.mp4", crop = CropRect(0.0, 0.0, .5, 1.0)), 16f / 9, 1080f, 1920f); val (x, y) = c.point(.25, .5); assertEquals(540f, x, .5f); assertEquals(960f, y, .5f)
    }
}
