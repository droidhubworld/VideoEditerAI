package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.Beats
import org.droidhubworld.timeline.model.Voice
import kotlin.math.abs
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BeatsTest {
    @Test fun findsKicksHalfASecondApart() {
        val rate = 8000
        val meter = Beats.Meter(rate)
        // har 0.5 s par 80 ms ka 60 Hz ka dhamaka
        val pcm = FloatArray(rate * 4) { val t = it % (rate / 2); if (t < rate * 8 / 100) sin(t * 2 * 3.14159f * 60 / rate) else 0f }
        meter.feed(pcm, pcm.size)
        val beats = Beats.find(meter.levels)
        assertTrue(beats.size in 7..8, "$beats")
        beats.forEach { assertTrue(abs(it - kotlin.math.round(it * 2) / 2) < 0.05, "$beats") }
    }

    @Test fun silenceHasNoBeats() = assertEquals(emptyList(), Beats.find(List(500) { 0f }))

    @Test fun snapsOnlyWhenClose() {
        val beats = Beats.onTimeline(Voice("a.mp3", start = 10.0, duration = 3.0, from = 1.0), listOf(0.5, 1.5, 2.5, 9.0))
        assertEquals(listOf(10.5, 11.5), beats)
        assertEquals(10.5, Beats.snap(10.58, beats))
        assertEquals(11.0, Beats.snap(11.0, beats))
    }
}
