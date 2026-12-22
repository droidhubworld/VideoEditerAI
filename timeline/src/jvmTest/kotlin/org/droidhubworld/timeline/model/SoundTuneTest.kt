package org.droidhubworld.timeline.model

import kotlin.math.abs
import kotlin.test.*

/** Volume ke bindu, baayan-daayan aur sur: likhna-padhna aur kaatne / kheenchne par sahi jagah. */
class SoundTuneTest {
    private val sound = "v=0:1,2:0.4,6:1.6;p=-30;t=1"
    private fun near(a: Double, b: Double) = assertTrue(abs(a - b) < 0.02, "$a != $b")

    @Test fun roundTrip() {
        val t = SoundTune.parse(sound)
        assertEquals(t, SoundTune.parse(t.write())); assertEquals("", SoundTune().write()); assertEquals(SoundTune(), SoundTune.parse("kachra;;v=a:b"))
        near(t.level(1.0), 0.7); near(t.level(4.0), 1.0); near(t.level(99.0), 1.6)
        near(t.left, 1.0); near(t.right, 0.7)
    }

    @Test fun pointAtPlayhead() {
        var t = SoundTune().toggle(1.0); assertEquals(1, t.points.size); near(t.level(1.0), 1.0)
        t = t.set(3.0, 0.2); assertEquals(2, t.points.size); near(t.level(2.0), 0.6)
        t = t.set(3.0, 0.5); assertEquals(2, t.points.size)
        assertEquals(1, t.toggle(3.0).points.size)
    }

    /** Kaatne par dono tukdo ki awaaz har pal wahi rahe jo pehle thi. */
    @Test fun splitKeepsLevels() {
        val before = Timeline(clips = listOf(Clip("a.mp4", duration = 8.0, sound = sound)))
        val after = TimelineModel.split(before, 3.0)
        assertEquals(2, after.clips.size)
        val whole = SoundTune.parse(sound); val (a, b) = after.clips.map { SoundTune.parse(it.sound) }
        for (t in listOf(0.0, 1.0, 2.5)) near(a.level(t), whole.level(t))
        for (t in listOf(0.0, 2.0, 4.0)) near(b.level(t), whole.level(3.0 + t))
        assertEquals(-30, b.pan); assertTrue(b.tape)
    }

    /** Speed badle to bindu usi awaaz par rahe. */
    @Test fun speedMovesPoints() {
        val fast = TimelineModel.withSpeed(Clip("a.mp4", duration = 8.0, sound = sound), 2.0)
        near(SoundTune.parse(fast.sound).level(1.0), 0.4)
    }

    @Test fun mixer() {
        val t = Timeline(clips = listOf(Clip("a.mp4", duration = 8.0, sound = "v=0:0.5,8:0.5")), voices = listOf(Voice("dhol.mp3", 0.0, 8.0)), shelf = mapOf("dhol.mp3" to "music"))
        val moved = Mix.setPan(t, Mix.Track.entries.first { Mix.used(t, it) }, 100)
        val p = Mix.Track.entries.flatMap { Mix.playing(moved, it, 2.0) }
        assertEquals(2, p.size); assertTrue(p.any { it.left < 0.01 && it.right > 0.4 }, "${p.map { it.left to it.right }}")
        assertTrue(Mix.Track.entries.flatMap { Mix.playing(moved, it, 20.0) }.isEmpty())
    }
}
