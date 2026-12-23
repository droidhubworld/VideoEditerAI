package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.math.abs
import kotlin.math.sin
import kotlin.test.*

class FillersTest {
    private fun near(want: Double, got: Double, by: Double = .02) = assertTrue(abs(want - got) <= by, "chahiye $want, mila $got")

    @Test fun knowsFillersButNotRealWords() {
        for (w in listOf("um", "Ummm,", "uhh", "hmm...", "Hmmmm", "erm", "अम्म", "उम्म,", "हम्म", "अं")) assertTrue(Fillers.isFiller(w), w)
        for (w in listOf("umbrella", "hum", "हम", "aam", "आम", "मम्मी", "उमर", "her", "", "...", "ओम", "अमन", "है")) assertFalse(Fillers.isFiller(w), w)
    }

    @Test fun findsAndJoinsNeighbours() {
        val hits = Fillers.find(listOf(Caption(1.0, 3.0, "umm uhh aaj hum hmm chalenge"), Caption(4.0, 5.0, "theek hai")))
        assertEquals(listOf("umm uhh", "hmm"), hits.map { it.word })
        near(1.0, hits[0].from); assertTrue(hits[0].to < hits[1].from)
    }

    @Test fun edgesMoveToSilence() {
        // 1.10 se 1.50 tak "umm"; dono taraf khamoshi. andaaza 1.2 .. 1.6 tha
        val loud = FloatArray(200) { val t = it * .01; if (t < .95 || t in 1.1..1.5 || t > 1.65) .4f else 0f }
        val h = Fillers.settle(Fillers.Hit(1.2, 1.6, "umm"), loud, .01, 0.0)
        assertTrue(h.from in .94..1.11 && h.to in 1.49..1.66, "${h.from} ${h.to}")
    }

    @Test fun loudnessReadsPcm() {
        val pcm = ByteArray(1600 * 2).also { b -> for (i in 0 until 800) { val v = (sin(i * .3) * 16000).toInt(); b[i * 2] = v.toByte(); b[i * 2 + 1] = (v shr 8).toByte() } }
        val l = Fillers.loudness(pcm, 80)
        assertEquals(20, l.size); near(.345, l[3].toDouble(), .03); assertEquals(0f, l[15])
    }

    private val t = Timeline(format = "9:16", captionStyle = "box", clips = listOf(Clip(source = "a.mp4", duration = 6.0, motion = "none"), Clip(source = "b.mp4", duration = 4.0, motion = "none")),
        captions = listOf(Caption(1.0, 3.0, "aaj umm chalenge"), Caption(7.0, 8.0, "theek hai")), markers = listOf(1.7, 5.0),
        voices = listOf(Voice("v.wav", 0.0, 9.0), Voice("gaana.mp3", 0.0, 10.0)), shelf = mapOf("gaana.mp3" to "music"))

    @Test fun cutTakesTheMomentOutOfEverything() {
        val (n, done) = Fillers.cut(t, listOf(Fillers.Hit(1.6, 1.85, "umm")))
        assertEquals(1, done)
        near(9.75, n.totalSeconds); assertEquals(3, n.clips.size)
        near(1.85, n.clips[1].start); near(1.6, n.clips[0].duration)
        assertEquals(listOf("aaj chalenge", "theek hai"), n.captions.map { it.text }); near(6.75, n.captions[1].start)
        assertEquals(1, n.markers.size); near(4.75, n.markers[0])
        val speech = n.voices.filter { it.source == "v.wav" }.sortedBy { it.start }
        assertEquals(2, speech.size); near(1.6, speech[1].start); near(1.85, speech[1].from); near(8.75, speech.sumOf { it.duration })
        assertEquals(10.0, n.voices.single { it.source == "gaana.mp3" }.duration)
    }

    @Test fun severalCutsStayInPlaceAndImpossibleOnesAreSkipped() {
        val (n, done) = Fillers.cut(t, listOf(Fillers.Hit(1.0, 1.2, "um"), Fillers.Hit(4.0, 4.3, "um"), Fillers.Hit(5.9, 6.2, "um")))
        assertEquals(2, done); near(9.5, n.totalSeconds)
    }

    @Test fun snipAtTheEdgeAndWithSpeed() {
        val fast = t.copy(clips = listOf(t.clips[0].copy(speed = 2.0)))
        val n = TimelineModel.snip(fast, 2.0, 2.5)!!
        near(5.0, n.clips[1].start); near(5.5, n.totalSeconds)
        val head = TimelineModel.snip(t, 6.0, 6.3)!!
        assertEquals(2, head.clips.size); near(.3, head.clips[1].start); near(3.7, head.clips[1].duration)
        assertNull(TimelineModel.snip(t, 5.8, 6.4))
    }
}
