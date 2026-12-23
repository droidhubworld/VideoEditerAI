package org.droidhubworld.timeline.model

import kotlin.math.*
import kotlin.random.Random
import kotlin.test.*

/** Motion tracking, compound clip, multi-cam, FCPXML ke hisaab. */
class ProModelsTest {
    private fun scene(cx: Double, cy: Double, k: Double = 1.0, light: Double = 0.0): Track.Gray {
        val w = 320; val h = 180
        return Track.Gray(FloatArray(w * h) { i ->
            val x = i % w; val y = i / w; val u = (x - cx) / k; val v = (y - cy) / k
            val back = .3 + .1 * sin(x / 23.0) * cos(y / 17.0)
            val box = if (abs(u) < 22 && abs(v) < 22) .5 + .4 * sin(u / 4.0) * cos(v / 5.0 + u / 9) else back
            (box + light).toFloat()
        }, w, h)
    }

    @Test fun followsAMovingThing() {
        val f = Track.Follower(scene(80.0, 60.0), 80 / 320.0, 60 / 180.0)
        assertTrue(f.clear)
        for (i in 1..30) assertTrue(f.next(scene(80.0 + i * 5, 60 + 20 * sin(i / 6.0), 1 + i * .01, i * .004)), "$i")
        assertEquals(230.0, f.x * 320, 4.0); assertEquals(60 + 20 * sin(5.0), f.y * 180, 4.0); assertEquals(1.3, f.scale, .12)
    }

    @Test fun lostWhenItLeaves() {
        val f = Track.Follower(scene(80.0, 60.0), 80 / 320.0, 60 / 180.0)
        assertFalse(f.next(scene(1000.0, 1000.0)))
        assertFalse(Track.Follower(Track.Gray(FloatArray(320 * 180) { .4f }, 320, 180), .5, .5).clear)
    }

    @Test fun trackKeysStartWhereItIs() {
        val o = Overlay("a.png", 2.0, 5.0)
        val made = Track.keys(o, (0..20).map { Track.Spot(it * .1, .5 + it * .01, .5, 1 + it * .02) }, true)
        val k = Keys.parse(made.keys)
        assertEquals(2, k.size)   // seedhi chaal: do hi keyframe
        assertEquals(0.0, k[0].x, 1e-3); assertEquals(.2, k[1].x, 1e-3); assertEquals(1.4, k[1].scale, 1e-3)
    }

    private val clips = Timeline("9:16", null, listOf(Clip("a.mp4", duration = 2.0), Clip("b.mp4", duration = 3.0, transition = "fade"), Clip("c.mp4", duration = 1.0)),
        overlays = listOf(Overlay("s.png", 2.5, 1.0), Overlay("long.png", 1.0, 5.0)), voices = listOf(Voice("v.m4a", 5.0, 1.0)))

    @Test fun compoundAndBack() {
        val inner = Compound.inner(clips, 1..1)
        assertEquals(listOf("b.mp4"), inner.clips.map { it.source }); assertEquals("", inner.clips[0].transition)
        assertEquals(.5, inner.overlays.single().start, 1e-9); assertTrue(inner.voices.isEmpty())
        val one = Compound.fold(clips, 1..1, "/p/compound/c1/final.mp4")
        assertTrue(Compound.isOne(one.clips[1].source)); assertEquals(clips.totalSeconds, one.totalSeconds, 1e-9)
        assertEquals("fade", one.clips[1].transition); assertEquals(listOf("long.png"), one.overlays.map { it.source })
        val back = Compound.unfold(one, 1, inner)
        assertEquals(clips.clips.map { it.source }, back.clips.map { it.source }); assertEquals("fade", back.clips[1].transition)
        assertEquals(2.5, back.overlays.first { it.source == "s.png" }.start, 1e-9); assertEquals(5.0, back.voices[0].start, 1e-9)
    }

    /** Boli jaisi: khamoshi ke beech tez-dheeme tukde. */
    private fun talk(seconds: Double, from: Double, gain: Double): ByteArray {
        val r = Random(7); val loud = FloatArray(2000) { if (r.nextInt(3) == 0) r.nextFloat() else 0f }; val noise = Random((from * 100).toInt())
        val out = ByteArray((seconds * 8000).toInt() * 2)
        for (i in 0 until out.size / 2) {
            val t = from + i / 8000.0; val v = (loud[(t * 7).toInt()] * sin(2 * PI * 300 * t) * 9000 * gain + noise.nextInt(-60, 60)).toInt()
            out[i * 2] = v.toByte(); out[i * 2 + 1] = (v shr 8).toByte()
        }
        return out
    }

    @Test fun soundGivesTheOffset() {
        assertEquals(3.21, assertNotNull(Multicam.offset(talk(40.0, 10.0, 1.0), talk(40.0, 6.79, .4))), .02)
        assertEquals(-2.5, assertNotNull(Multicam.offset(talk(40.0, 10.0, 1.0), talk(30.0, 12.5, .7))), .02)
        assertNull(Multicam.offset(talk(30.0, 10.0, 1.0), ByteArray(8000 * 2 * 30)))
    }

    @Test fun cameraCuts() {
        val t = Multicam.build(Timeline("16:9", null, listOf(Clip("a.mp4", start = 1.0, duration = 10.0), Clip("b.mp4", duration = 9.0))), mapOf("a.mp4" to 0.0, "b.mp4" to 2.0), "voice.m4a")
        assertEquals(1, t.clips.size); assertEquals(0.0, t.clips[0].volume); assertEquals("voice.m4a", t.voices.single().source)
        val cut = Multicam.cut(t, 4.0, "b.mp4")
        assertEquals(listOf("a.mp4", "b.mp4"), cut.clips.map { it.source })
        assertEquals(7.0, cut.clips[1].start, 1e-6); assertEquals(10.0, cut.totalSeconds, 1e-6)
        val again = Multicam.cut(cut, 7.0, "a.mp4")
        assertEquals(listOf("a.mp4", "b.mp4", "a.mp4"), again.clips.map { it.source }); assertEquals(8.0, again.clips[2].start, 1e-6)
        assertEquals(t, Multicam.cut(t, 4.0, "a.mp4"))
    }

    @Test fun xmlHasEveryPiece() {
        val x = Fcpxml.write(clips.copy(clips = clips.clips.mapIndexed { i, c -> if (i == 1) c.copy(speed = 2.0, start = 1.0) else c }), "A & B") { "/films/मेरी फ़िल्म/$it" }
        assertEquals(6, Regex("<asset-clip ").findAll(x).count()); assertEquals(6, Regex("<asset ").findAll(x).count())
        assertTrue("A &amp; B" in x); assertTrue("file:///films/%E0" in x); assertTrue("timeMap" in x)
        assertEquals(Regex("<asset-clip ").findAll(x).count(), Regex("</asset-clip>").findAll(x).count())
    }
}
