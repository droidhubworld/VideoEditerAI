package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.test.*

class ProToolsTest {
    private val clips = listOf(Clip("a.mp4", duration = 10.0))
    private val music = Timeline(clips = clips, voices = listOf(Voice("m.mp3", 0.0, 10.0), Voice("rec.wav", 3.0, 2.0, lane = 1)), shelf = mapOf("m.mp3" to "music"))

    @Test fun duckingLowersMusicOnlyWhileSomeoneSpeaks() {
        val out = Ducking.apply(music, 0.25)
        val parts = out.voices.filter { it.source == "m.mp3" }
        assertEquals(listOf(0.0, 3.0, 5.0), parts.map { it.start })
        assertEquals(listOf(1.0, 0.25, 1.0), parts.map { it.volume })
        assertEquals(3.0, parts[1].from)
        // dobara lagane par aur dheema nahi hota, hatane par pehle jaisa
        assertEquals(out, Ducking.apply(out, 0.25))
        assertEquals(10.0, Ducking.restore(out).voices.single { it.source == "m.mp3" }.duration)
        assertEquals(music.copy(voices = music.voices.take(1)), Ducking.apply(music.copy(voices = music.voices.take(1)), 0.25))
    }

    @Test fun rippleCutShortensEverything() {
        val t = Timeline(clips = clips, captions = listOf(Caption(1.0, 2.0, "a"), Caption(4.0, 5.0, "b"), Caption(8.0, 9.0, "c")), markers = listOf(4.5, 9.0))
        val out = Ripple.cut(t, 4.0, 5.0)
        assertEquals(9.0, out.totalSeconds)
        assertEquals(listOf("a", "c"), out.captions.map { it.text })
        assertEquals(7.0, out.captions[1].start)
        assertEquals(listOf(8.0), out.markers)
        assertEquals(t, Ripple.cut(t, 0.0, 10.0))
    }

    @Test fun chapters() {
        val t = Timeline(clips = clips, markers = listOf(4.0), markerNames = mapOf(Chapters.key(4.0) to "Market"))
        assertEquals("0:00 Part 1\n0:04 Market", Chapters.text(t) { "Part $it" })
        assertEquals("1:01:05", Chapters.clock(3665.0))
        assertEquals(listOf(1.0, 3.0, 4.0), Chapters.onBeats(t, listOf(1.0, 2.0, 3.0, 4.05), 2).markers.let { it })
    }

    @Test fun sceneDifference() {
        val black = SceneCuts.histogram(IntArray(100) { 0xFF000000.toInt() })
        val white = SceneCuts.histogram(IntArray(100) { -1 })
        assertEquals(0f, SceneCuts.difference(black, black))
        assertTrue(SceneCuts.difference(black, white) > SceneCuts.threshold(0.5f))
    }

    @Test fun mixerKeepsBalance() {
        val t = Timeline(voices = listOf(Voice("a", volume = 1.0), Voice("b", volume = 0.5)))
        assertEquals(listOf(0.4, 0.2), Mix.set(t, Mix.Track.VOICE, 0.4).voices.map { it.volume })
    }
}
