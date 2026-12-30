package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.math.abs
import kotlin.test.*

/** Apna template: cheezein badlein, samay, jagah aur roop wahi. */
class MoldsTest {
    private val t = Timeline(clips = listOf(Clip("/p/a.mp4", start = 4.0, duration = 2.0, speed = 2.0, original = "x", transition = "fade"), Clip("/p/b.jpg", duration = 3.0, crop = CropRect(.25, 0.0, .5, 1.0)), Clip("/p/a.mp4", start = 10.0, duration = 2.0)),
        overlays = listOf(Overlay("/p/man.jpg", 1.0, 3.0, width = .5, chroma = "cut:c12345678", animIn = "zoom"), Overlay("sticker:1", 0.0, 2.0), Overlay("/p/wall.jpg", 2.0, 2.0, width = .6, lane = 1, mask = Mask("circle", .5, .5, .4, .4).write())),
        fx = listOf(Fx("vhs", 0.0, 3.0, level = 1)), voices = listOf(Voice("/p/a.mp4", 0.0, 2.0), Voice("/p/song.mp3", 0.0, 5.0)), music = "/p/m.mp3", shelf = mapOf("/p/z.jpg" to "media"), cover = Cover("/p/c.jpg"))
    private fun near(a: Double, b: Double, why: String = "") = assertTrue(abs(a - b) < 1e-3, "$why $a != $b")

    @Test fun lists() { assertEquals(listOf("/p/a.mp4", "/p/man.jpg", "/p/b.jpg", "/p/wall.jpg"), Molds.media(t)); near(8.0, Molds.seconds(t, "/p/a.mp4")) }
    @Test fun strips() {
        val a = Molds.strip(t, true); assertNull(a.cover); assertEquals("/p/m.mp3", a.music); assertTrue(a.shelf.isEmpty()); val b = Molds.strip(t, false); assertNull(b.music); assertTrue(b.voices.isEmpty())
        assertEquals(listOf("/p/song.mp3"), Molds.rename(a, mapOf("/p/a.mp4" to "slot:0.mp4")).voices.map { it.source }, "badalne wali video ki aawaz nahi")
    }
    private val slots = listOf(Molds.Slot("slot:0.mp4", 8.0, 16.0 / 9, true), Molds.Slot("slot:1.jpg", 3.0, .75, false), Molds.Slot("slot:2.jpg", 3.0, 1.0, false))
    private val named = Molds.rename(Molds.strip(t, true), mapOf("/p/a.mp4" to "slot:0.mp4", "/p/man.jpg" to "slot:1.jpg", "/p/b.jpg" to "slot:2.jpg"))
    private fun fill(length: Double) = Molds.fill(named, slots, mapOf("slot:0.mp4" to Molds.Piece("/n/v.mp4", length, 9.0 / 16), "slot:1.jpg" to Molds.Piece("/n/me.jpg", 0.0, 1.5), "slot:2.jpg" to Molds.Piece("/n/b.mp4", 20.0, 2.0)))

    @Test fun fills() {
        val n = fill(30.0)
        assertEquals(listOf("/n/v.mp4", "/n/b.mp4", "/n/v.mp4"), n.clips.map { it.source }); assertEquals(t.clips.map { it.duration }, n.clips.map { it.duration }); assertEquals("fade", n.clips[0].transition); assertEquals("", n.clips[0].original)
        near(0.0, n.clips[0].start); near(6.0, n.clips[2].start, "tukdon ka faasla"); near(2.0, n.clips[0].speed); assertEquals(t.fx, n.fx)
        val c = n.clips[1].crop!!; near(.5, 2.0 * c.w / c.h, "pehle wala aakar"); near(.5, c.x + c.w / 2)
        val o = n.overlays[0]; assertEquals("/n/me.jpg", o.source); assertEquals("cut", o.chroma); assertNull(o.crop); near(1.0, o.width, "unchai wahi: chaudi photo chaudi"); assertEquals("zoom", o.animIn)
        assertEquals(t.overlays.drop(1), n.overlays.drop(1), "sticker aur rukne wali wahi")
    }
    @Test fun shortVideo() { val n = fill(4.0); near(1.0, n.clips[0].speed); near(3.0, n.clips[2].start); near(.5, n.clips[2].speed); n.clips.filter { it.source == "/n/v.mp4" }.forEach { assertTrue(it.start + it.duration * it.speed <= 4.001) } }
    @Test fun photoForVideo() { val n = Molds.fill(named, slots, mapOf("slot:0.mp4" to Molds.Piece("/n/x.jpg", 0.0, 1.0))); near(1.0, n.clips[0].speed); near(0.0, n.clips[2].start); assertEquals("slot:2.jpg", n.clips[1].source, "na di hui wahi") }
    /** Mask dikhte hisse me wahi jagah aur wahi naap (tasveer ke pixel me gol hi). */
    @Test fun maskStays() {
        val s = listOf(Molds.Slot("slot:0.jpg", 2.0, 1.0, false)); val one = Timeline(clips = listOf(Clip("m.mp4", duration = 4.0)), overlays = listOf(Overlay("slot:0.jpg", 0.0, 2.0, mask = Mask("circle", .25, .5, .4, .4).write())))
        val o = Molds.fill(one, s, mapOf("slot:0.jpg" to Molds.Piece("w.jpg", 0.0, 2.0))).overlays[0]; val m = Mask.parse(o.mask)!!; near(.5, o.crop!!.w); near(.25 + .25 * .5, m.x); near(.5, m.y); near(.4, m.w)
    }
    @Test fun people() = assertEquals(listOf("/n/me.jpg"), Molds.people(fill(30.0)).map { it.source })
}
