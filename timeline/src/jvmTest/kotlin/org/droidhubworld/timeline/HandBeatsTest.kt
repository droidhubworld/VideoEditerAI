package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.test.*

class HandBeatsTest {
    private val found = listOf(1.0, 2.0, 3.0)

    @Test fun addAndRemove() {
        var h = HandBeats().add(1.5); assertEquals(listOf(1.0, 1.5, 2.0, 3.0), h.of(found))
        h = h.remove(2.0); assertEquals(listOf(1.0, 1.5, 3.0), h.of(found))
        assertEquals(h, HandBeats.parse(h.write()))
        assertEquals(listOf(1.0, 1.5, 2.0, 3.0), h.add(2.02).of(found), "hataya hua wapas")
        assertEquals("", h.add(2.0).remove(1.5).write(), "sab wapas = khali")
        assertEquals(listOf(1.5), h.copy(auto = false).of(found), "auto band: sirf haath wale")
        assertEquals(h.copy(auto = false, sense = .8f), HandBeats.parse(h.copy(auto = false, sense = .8f).write()))
    }

    @Test fun followTheSong() {
        val v = Voice("a.mp3", 2.0, 4.0, from = 1.0, total = 10.0, beats = "+3,-2")
        val t = Timeline(clips = listOf(Clip("v.mp4", duration = 20.0)), voices = listOf(v))
        val cut = Voices.split(t, 0, 4.0)
        assertTrue(cut.voices.all { it.beats == v.beats }, "${cut.voices}")
        assertEquals("+1.5,-1", Voices.retime(t, 0, 1.0, 2.0, "b.mp3", "a.mp3", "tempo:2.0").voices[0].beats.replace("1.0", "1"))
    }
}
