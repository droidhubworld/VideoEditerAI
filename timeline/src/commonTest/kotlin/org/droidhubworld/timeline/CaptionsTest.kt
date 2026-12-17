package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.test.*

class CaptionsTest {
    private val line = Caption(0.0, 4.0, "one two three four five six seven")

    @Test fun splitsLongLinesAndKeepsTheTime() {
        val parts = Captions.split(line)
        assertEquals(2, parts.size)
        assertEquals("one two three four five six", parts[0].text)
        assertEquals(0.0, parts[0].start); assertEquals(4.0, parts[1].end, 1e-9)
    }

    @Test fun wordModeShowsTheSpokenWord() {
        val f = Captions.frame(listOf(Caption(1.0, 3.0, "hi there")), Captions.style("plain"), 2.5)!!
        assertEquals(listOf("there"), f.words)
        assertNull(Captions.frame(listOf(line), Captions.style("plain"), 4.0))
    }

    @Test fun joinedAudioGoesBackToItsParts() {
        val parts = listOf(SpeechPart("a", 0.0, 2.0), SpeechPart("b", 10.0, 4.0))
        val out = Captions.unjoin(listOf(Caption(0.0, 1.0, "hi"), Caption(2.0, 5.0, "aaa bbb")), parts)
        assertEquals("hi", out[0].single().text)
        assertEquals(Caption(10.0, 12.0, "aaa bbb"), out[1].single())
    }

    @Test fun clipCutAndSpeedMoveTheTimes() {
        val r = Timeline(clips = listOf(Clip("a", duration = 2.0), Clip("b", start = 10.0, speed = 2.0, duration = 3.0)))
        val out = Captions.fromClips(r, mapOf(1 to listOf(Caption(9.0, 12.0, "hello"), Caption(30.0, 31.0, "gone"), Caption(12.0, 13.0, "[music]"))))
        assertEquals(listOf(Caption(2.0, 3.0, "hello")), out)
    }
}
