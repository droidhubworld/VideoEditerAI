package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.model.Layers.Way
import kotlin.math.abs
import kotlin.test.*

/** Main <-> overlay aur layer ka kram (docs/demo-options-list.md 3.1, 3.2). */
class LayersTest {
    private val W = 1080f; private val H = 1920f
    private fun near(a: Float, b: Float, what: String) = assertTrue(abs(a - b) < 3f, "$what: $a $b")
    private fun same(a: Framing.Spot, b: Framing.Spot, what: String) { near(a.cx, b.cx, "$what x"); near(a.cy, b.cy, "$what y"); near(a.w, b.w, "$what w"); near(a.h, b.h, "$what h")
        assertTrue(abs(Place.wrap((a.turn - b.turn).toDouble())) < .1, "$what turn ${a.turn} ${b.turn}"); assertTrue(a.flipX == b.flipX && a.flipY == b.flipY, what) }
    private val keys = Keys.write(listOf(Key(0.0, x = -.2, scale = 1.0), Key(2.0, x = .2, y = .1, scale = 1.5, turn = 20.0, ease = "cubein")))
    private val looks = mapOf("seedhi" to Clip("a.mp4", duration = 4.0), "zoom" to Clip("a.mp4", duration = 4.0, zoom = 1.4, panX = .3), "jagah" to Clip("a.mp4", duration = 4.0, zoom = .6, place = "0.1,-0.2,30.0,1,0"),
        "rotate" to Clip("a.mp4", duration = 4.0, rotate = 90, zoom = .7), "crop" to Clip("a.mp4", duration = 4.0, crop = CropRect(.1, .2, .5, .4), zoom = 1.2, place = "0.1,0.1,0.0,0,0"))

    /** Dikhna bilkul wahi: main -> overlay -> main, har shape aur keyframe par. */
    @Test fun looksTheSame() {
        for (shape in listOf(9 / 16f, 1f)) for ((name, look) in looks) for (k in listOf("", keys)) {
            val c = look.copy(keys = k, mask = "circle:0.5,0.5,0.6,0.6,0.0,0.0,0", speed = 2.0, start = 1.0, volume = .5, filter = "warm")
            val t = Timeline(clips = listOf(Clip("z.mp4", duration = 4.0), c, Clip("y.mp4", duration = 5.0)))
            val (lifted, i) = Layers.toOverlay(t, 1, shape, 20.0)!!; val o = lifted.overlays[i]
            assertEquals(listOf(4.0, 4.0, 1.0, 2.0, 20.0, .5), listOf(o.start, o.duration, o.from, o.speed, o.total, o.volume)); assertEquals(2, lifted.clips.size); assertEquals(c.mask, o.mask)
            val times = listOf(0.0, 2.0, 3.0)
            for (s in times) same(Framing.spot(c, shape, W, H, Keys.value(Keys.parse(c.keys), s)), Framing.spot(o, shape, W, H, Keys.value(Keys.parse(o.keys), s)), "$name $shape $s overlay")
            val (back, n) = Layers.toMain(lifted, i, shape)!!
            assertEquals(1, n); assertEquals(3, back.clips.size); assertTrue(back.overlays.isEmpty()); val m = back.clips[1]
            assertEquals(listOf(1.0, 2.0, 4.0, .5), listOf(m.start, m.speed, m.duration, m.volume)); assertEquals("none", m.motion)
            for (s in times) same(Framing.spot(c, shape, W, H, Keys.value(Keys.parse(c.keys), s)), Framing.spot(m, shape, W, H, Keys.value(Keys.parse(m.keys), s)), "$name $shape $s wapas")
        }
    }
    @Test fun mainTrackClosesUp() {
        val t = Timeline(clips = listOf(Clip("a.mp4", duration = 3.0), Clip("b.mp4", duration = 5.0, texts = listOf(TextItem("Hi"))), Clip("c.mp4", duration = 2.0)),
            overlays = listOf(Overlay("p.png", 9.0, 1.0), Overlay("q.png", 4.0, 1.0)))
        val (r, i) = Layers.toOverlay(t, 1, 9 / 16f)!!
        assertEquals(5.0, r.totalSeconds); val o = r.overlays[i]
        assertEquals(0.0 to 5.0, o.start to o.duration)   // 3 s par 5 s ki jagah nahi: andar rakha
        assertEquals(4.0, r.overlays[0].start); assertEquals(3, r.overlays.size)   // clip c ke saath 9 -> 4; uske upar wali bhi bachi
        assertTrue(o.lane > r.overlays[0].lane); assertTrue(r.clips.any { c -> c.texts.any { it.text == "Hi" } })
        assertNull(Layers.toOverlay(Timeline(clips = listOf(Clip("a.mp4"))), 0, 1f))
        assertNull(Layers.toMain(Timeline(clips = t.clips, overlays = listOf(Overlay("sticker:like"))), 0, 1f))
    }
    @Test fun arrangeOrder() {
        val t = Timeline(clips = listOf(Clip("a.mp4", duration = 9.0)), overlays = listOf(Overlay("0", 0.0, 3.0, lane = 0), Overlay("1", 0.0, 3.0, lane = 1), Overlay("2", 0.0, 3.0, lane = 2), Overlay("far", 5.0, 2.0, lane = 0)))
        fun order(way: Way, i: Int) = Layers.arrange(t, i, way).let { r -> assertEquals(t.overlays.map { it.start to it.duration }, r.overlays.map { it.start to it.duration }); assertEquals(r.overlays.map { it.lane }, TimelineModel.overlayLanes(r.overlays)); Layers.shown(r, 1.0) }
        assertEquals(listOf(2, 1, 0), Layers.shown(t, 1.0))
        assertEquals(listOf(0, 2, 1), order(Way.FRONT, 0)); assertEquals(listOf(2, 0, 1), order(Way.FORWARD, 0))
        assertEquals(listOf(1, 0, 2), order(Way.BACK, 2)); assertEquals(listOf(1, 2, 0), order(Way.BACKWARD, 2))
        assertEquals(t, Layers.arrange(t, 2, Way.FRONT)); assertEquals(t, Layers.arrange(t, 0, Way.BACK)); Layers.arrange(t, 3, Way.FRONT).let { r -> assertEquals(3, Layers.all(r).first()); assertEquals(4, Layers.all(r).size); assertEquals(listOf(2, 1, 0), Layers.shown(r, 1.0)) }   // doosre samay wali bhi aage ja sakti hai
    }
}
