package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.Clip
import org.droidhubworld.timeline.model.Timeline
import org.droidhubworld.timeline.model.Voice
import org.droidhubworld.timeline.model.Voices
import kotlin.test.Test
import kotlin.test.assertEquals

class VoiceLaneTest {
    private val base = Timeline(clips = listOf(Clip("a.mp4", duration = 10.0)), voices = listOf(Voice("v.m4a", 0.0, 6.0)))

    @Test
    fun fullTrackMakesNewOne() {
        val one = Voices.add(base, Voice("a.mp4", 2.0, 3.0))
        assertEquals(listOf(0, 1), one.voices.map { it.lane })
        assertEquals(listOf(0, 1, 2), Voices.add(one, Voice("b.mp4", 1.0, 3.0)).voices.map { it.lane })
        assertEquals(0, Voices.add(base, Voice("c.mp4", 6.0, 3.0)).voices.last().lane)
    }

    @Test
    fun movingOntoAnotherChangesTrack() {
        val two = base.copy(voices = base.voices + Voice("b", 6.0, 2.0))
        assertEquals(1, Voices.move(two, 1, 1.0).voices[1].lane)
        assertEquals(0, Voices.move(two, 1, 7.0).voices[1].lane)
    }

    @Test
    fun duplicateAtTheEndGoesBelow() {
        val full = base.copy(voices = listOf(Voice("v", 0.0, 10.0)))
        assertEquals(1, Voices.duplicate(full, 0)!!.voices[1].lane)
    }
}
