package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.test.*

class VoicesTest {
    private val t = Timeline(clips = listOf(Clip(duration = 10.0)), voices = listOf(Voice("a.m4a", 1.0, 4.0)))

    @Test fun splitKeepsTheSameSound() {
        val (a, b) = Voices.split(t, 0, 2.5).voices
        assertEquals(1.5, a.duration); assertEquals(0.0, a.from)
        assertEquals(2.5, b.start); assertEquals(1.5, b.from); assertEquals(2.5, b.duration); assertEquals(4.0, b.total)
        assertEquals(t, Voices.split(t, 0, 1.1))
    }

    @Test fun trimmedEdgeCanBeRestoredButNotStretched() {
        val short = t.copy(voices = listOf(Voices.trimEnd(t, 0, -3.0)!!))
        assertEquals(1.0, short.voices[0].duration)
        assertEquals(4.0, Voices.trimEnd(short, 0, 20.0)!!.duration)
        assertEquals(0.0, Voices.trimStart(t, 0, -2.0)!!.from)
    }

    @Test fun duplicateGoesIntoFreeSpace() {
        val two = Voices.duplicate(t, 0)!!
        assertEquals(5.0, two.voices[1].start); assertEquals(4.0, two.voices[1].duration)
        assertEquals(1.0, Voices.duplicate(two, 0)!!.voices[2].duration)
        assertEquals(1, Voices.duplicate(Voices.duplicate(two, 0)!!, 0)!!.voices[3].lane)   // patti bhari: nayi patti
    }
}
