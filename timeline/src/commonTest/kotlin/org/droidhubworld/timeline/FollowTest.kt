package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.math.abs
import kotlin.test.*

class FollowTest {
    private fun near(want: Double, got: Double, by: Double = .01) = assertTrue(abs(want - got) <= by, "chahiye $want, mila $got")
    private val clip = Clip(source = "/v/raam.mp4", start = 2.0, duration = 4.0, motion = "none")

    @Test fun textRoundTripAndOnlyForItsFile() {
        val text = Follow.write("/v/raam.mp4", listOf(Follow.Point(2.0, .2, .3), Follow.Point(6.0, .8, .3)))
        assertEquals("raam.mp4|2.0,0.2,0.3;6.0,0.8,0.3", text)
        assertEquals(2, Follow.read(text, "/kahin/aur/raam.mp4").size)
        assertEquals(0, Follow.read(text, "/v/raam_rev.mp4").size)
        assertEquals(0, Follow.read("raam.mp4|kachra;1,2", "raam.mp4").size)
        assertEquals("", Follow.write("a.mp4", emptyList()))
    }

    @Test fun panKeepsThePersonInTheMiddle() {
        // 16:9 video, 9:16 frame: x beech me ho to .5, kinare par ruk jaye
        val (x, _) = Follow.pan(Follow.Point(0.0, .5, .4), 16f / 9, 1080f, 1920f, 1.0); near(.5, x)
        near(0.0, Follow.pan(Follow.Point(0.0, .02, .4), 16f / 9, 1080f, 1920f, 1.0).first)
        near(1.0, Follow.pan(Follow.Point(0.0, .99, .4), 16f / 9, 1080f, 1920f, 1.0).first)
        near(.5, Follow.pan(Follow.Point(0.0, .1, .1), 9f / 16, 1080f, 1920f, 1.0).first)   // jagah hi nahi bachi
    }

    @Test fun pannedFollowsTheSourceSecond() {
        val c = clip.copy(follow = Follow.write(clip.source, listOf(Follow.Point(2.0, .3, .4), Follow.Point(6.0, .7, .4))))
        val a = Follow.panned(c, 0.0, 16f / 9, 1080f, 1920f); val b = Follow.panned(c, 4.0, 16f / 9, 1080f, 1920f)
        assertTrue(a.panX < .3 && b.panX > .7, "${a.panX} ${b.panX}")
        val fast = Follow.panned(c.copy(speed = 2.0, duration = 2.0), 1.0, 16f / 9, 1080f, 1920f); near(.5, fast.panX)
        assertSame(c, Follow.panned(c, 1.0, null, 1f, 1f))
        val turned = c.copy(rotate = 90); assertSame(turned, Follow.panned(turned, 1.0, 1f, 1f, 1f))
    }

    @Test fun headIsTheTopOfThePerson() {
        val w = 100; val h = 60
        val mask = IntArray(w * h) { i -> val x = i % w; val y = i / w; if (y in 10..20 && x in 60..70 || y > 20 && x in 40..90) 255 else 0 }
        val (x, y) = Follow.head(mask, w, h)!!
        near(.65, x, .03); assertTrue(y in .16..(.4), "$y")
        assertNull(Follow.head(IntArray(w * h), w, h))
    }

    @Test fun smoothDropsJitterAndOddMoments() {
        val raw = List(80) { Follow.Point(it / 8.0, .3 + .4 * it / 79 + (if (it % 2 == 0) .01 else -.01) + (if (it == 40) .3 else 0.0), .4) }
        val s = Follow.smooth(raw)
        assertTrue(s.size in 2..12, "${s.size}")
        for (p in raw.filter { it.t in 1.0..9.0 }) near(.3 + .4 * p.t * 8 / 79, Follow.at(s, p.t).x, .035)
    }

    @Test fun offAndPlainClipsDoNotFollow() {
        val c = clip.copy(follow = "raam.mp4|2,0.1,0.1")
        assertEquals(1, Follow.of(c).size)
        assertEquals(0, Follow.of(c.copy(zoom = .8)).size)
        assertEquals(0, Follow.of(c.copy(crop = CropRect(.1, .1, .5, .5))).size)
    }
}
