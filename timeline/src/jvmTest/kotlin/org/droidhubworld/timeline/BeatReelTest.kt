package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.math.abs
import kotlin.test.*

class BeatReelTest {
    /** 120 BPM: har .5 s par dhamak, har chauthi zor ki; 20 s ke baad gaana dheema. */
    private val levels = List(4000) { i -> val t = i * Beats.HOP; val n = (t / .5).toInt(); val into = t - n * .5; val loud = if (t < 20) 1f else .35f
        (if (into < .06) (if (n % 4 == 0) .5f else .3f) else .02f) * loud + if (t < 20) .03f else .005f }
    private fun reel(style: BeatReel.Style, seed: Int = 0, from: Double = 4.0, to: Double = 19.0): Pair<List<BeatReel.Piece>, Timeline> { val f = BeatReel.beats(levels, from, to); val p = BeatReel.pieces(f, from, to, style)
        return p to BeatReel.build(p, p.map { Casting.Pick("a.mp4", it.at, 1.0, false) }, f, from, style, seed, "9:16", "song.mp3" to 40.0) }

    @Test fun cutsSitOnTheBeat() {
        for (s in BeatReel.Style.entries) { val (p, t) = reel(s); assertEquals(15.0, t.totalSeconds, .02, "$s"); assertEquals(0.0, p[0].at)
            assertTrue(p.drop(1).all { abs((it.at / .5) - kotlin.math.round(it.at / .5)) < .1 }, "$s ${p.map { it.at }}"); assertTrue(p.all { it.seconds >= .39 }, "$s") }
        assertTrue(reel(BeatReel.Style.FAST).first.size > 2 * reel(BeatReel.Style.CINEMATIC).first.size)
    }
    @Test fun strongBeatsGetTheDecoration() {
        val f = BeatReel.beats(levels, 0.0, 16.0); assertTrue(f.clear); val strong = f.beats.filter { it.power > .68 }; assertTrue(strong.isNotEmpty() && strong.all { abs(it.t / 2 - kotlin.math.round(it.t / 2)) < .05 }, "${strong.map { it.t }}")
        for (s in BeatReel.Style.entries) for (seed in 0..3) { val (_, t) = reel(s, seed); val used = t.clips.map { it.transition }.filter { it.isNotEmpty() }; assertTrue(used.zipWithNext().all { (a, b) -> a != b || s == BeatReel.Style.PLAIN }, "$s $used"); assertEquals(1, t.clips.map { it.filter to it.adjust }.distinct().size)
            t.clips.zipWithNext { a, b -> if (b.transition.isNotEmpty()) assertTrue(b.transitionSeconds <= minOf(a.duration, b.duration) + 1e-6) }; assertTrue(t.fx.all { it.start >= 0 && it.start + it.duration <= t.totalSeconds + .5 }) }
        assertNotEquals(reel(BeatReel.Style.FAST, 0).second.clips.map { it.transition }, reel(BeatReel.Style.FAST, 1).second.clips.map { it.transition }, "phir se banao: doosra mel")
        assertTrue(reel(BeatReel.Style.PLAIN).second.fx.isEmpty())
    }
    @Test fun everyNameExists() { for (s in BeatReel.Style.entries) { val (looks, joins, fx) = BeatReel.ids(s); looks.forEach { assertTrue(it in Filters.ALL, "$s $it") }; joins.forEach { assertTrue(it in Transitions.ALL, "$s $it") }; fx.forEach { assertTrue(FxTrack.known(it), "$s $it") } } }
    @Test fun songPart() {
        val (a, b) = BeatReel.loudest(levels, 40.0); assertTrue(a < 6 && abs(b - a - 15) < 1.0, "$a $b"); assertEquals(0.0 to 12.0, BeatReel.loudest(levels.take(1200), 12.0))
        val v = reel(BeatReel.Style.TRAVEL).second.voices.single(); assertEquals(4.0, v.from); assertEquals(15.0, v.duration, .02); assertEquals(40.0, v.total)
        val quiet = BeatReel.beats(List(3000) { .01f }, 0.0, 15.0); assertFalse(quiet.clear); assertEquals(15.0, BeatReel.pieces(quiet, 0.0, 15.0, BeatReel.Style.TRAVEL).sumOf { it.seconds }, .02)
        assertEquals(BeatReel.Style.FAST, BeatReel.suggest(BeatReel.beats(levels, 0.0, 15.0)))
    }
    @Test fun photosAreSharedOut() { val p = reel(BeatReel.Style.TRAVEL).first; assertTrue(BeatReel.needs(p, 0, 3).all { it.photo }); assertEquals(0, BeatReel.needs(p, 2, 0).count { it.photo }); assertEquals(2, BeatReel.needs(p, 2, 2).count { it.photo }) }
    @Test fun samePhotoNotTwiceInARow() { fun p(n: String): Casting.Pick { return Casting.Pick(n, 0.0, 1.0, !n.endsWith("mp4")) }; val r = BeatReel.apart(listOf("v.mp4", "a.jpg", "a.jpg", "v.mp4", "b.jpg", "v.mp4").map(::p)).map { it.source }
        assertTrue(r.zipWithNext().none { (a, b) -> a == b && a.endsWith("jpg") }, "$r"); assertEquals(2, r.count { it == "a.jpg" }); assertEquals(2, BeatReel.apart(listOf(p("a.jpg"), p("a.jpg"))).size) }
    /** Asli gaane me zor thoda-thoda alag: tab bhi tez reel me kam se kam ek tihai kataav saje. */
    @Test fun livelyOnARealSong() { val r = kotlin.random.Random(5); val song = List(3000) { i -> val t = i * Beats.HOP; val n = (t / .45).toInt(); if (t - n * .45 < .06) .12f + .3f * kotlin.random.Random(n).nextFloat().let { it * it * it } else .02f + r.nextFloat() * .004f }
        val f = BeatReel.beats(song, 0.0, 15.0); val p = BeatReel.pieces(f, 0.0, 15.0, BeatReel.Style.FAST); val t = BeatReel.build(p, p.map { Casting.Pick("a.mp4", it.at, 1.0, false) }, f, 0.0, BeatReel.Style.FAST, 0, "9:16", "s.mp3" to 30.0)
        val cuts = p.drop(1).map { it.at }; val dressed = cuts.withIndex().count { (i, at) -> t.clips[i + 1].transition.isNotEmpty() || t.fx.any { abs(it.start - at) < .02 } }; assertTrue(dressed * 3 >= cuts.size, "$dressed / ${cuts.size}") }
    /** Replace: clip ki lambai, transition, rang wahi (beat na khisake); chhoti video dheemi; purani file se judi cheezein nahi. */
    @Test fun swapKeepsTheBeat() {
        val t = Timeline(clips = listOf(Clip("a.mp4", start = 2.0, duration = 1.5, motion = "none"), Clip("a.mp4", start = 6.0, duration = 2.0, motion = "none", transition = "whippan", filter = "glam", chroma = Cutout.custom("c12345678"), original = "x.wav"), Clip("p.jpg", duration = 1.0, motion = "left")))
        val same = Swap.put(t, 1, "a.mp4", 9.0, 20.0).clips[1]; assertEquals(9.0, same.start); assertEquals(t.clips[1].copy(start = 9.0), same)
        val other = Swap.put(t, 1, "b.mp4", 30.0, 10.0).clips[1]; assertEquals(8.0, other.start, "aakhri jagah tak hi"); assertEquals(2.0, other.duration); assertEquals("whippan" to "glam", other.transition to other.filter); assertEquals("" to "", other.chroma to other.original)
        val short = Swap.put(t, 1, "c.mp4", 0.0, 1.0).clips[1]; assertEquals(2.0, short.duration); assertEquals(.5, short.speed); assertEquals("in", Swap.put(t, 1, "q.jpg", 0.0, 0.0).clips[1].motion); assertEquals("none", Swap.put(t, 2, "b.mp4", 1.0, 9.0).clips[2].motion)
        assertEquals(t.totalSeconds, Swap.put(t, 1, "b.mp4", 1.0, 9.0).totalSeconds, 1e-6); assertEquals(listOf(2.0..3.5), Swap.used(t, "a.mp4", 1))
    }
    @Test fun goodMomentsDoNotRepeat() {
        fun frame(t: Double): Blueprint.Frame { return Blueprint.Frame(t, IntArray(Blueprint.W * Blueprint.H) { if ((it % Blueprint.W + (t * 2).toInt()) / 3 % 2 == 0) 0x909090 else 0x505050 }) }
        val m = Casting.Media("a.mp4", 20.0, List(40) { frame(it * .5) })
        val b = Casting.best(m, 2.0, taken = listOf(4.0..6.0)); assertTrue(b.size in 4..8, "$b"); assertTrue(b.none { it < 5.7 && it + 2 > 4.3 }, "$b"); for (i in b.indices) for (k in 0 until i) assertTrue(abs(b[i] - b[k]) > 1.6, "$b"); assertTrue(b.all { it >= 0 && it + 2 <= 20.01 })
        assertTrue(Casting.best(Casting.Media("p.jpg", 0.0, listOf(frame(0.0))), 2.0).isEmpty())
    }
}
