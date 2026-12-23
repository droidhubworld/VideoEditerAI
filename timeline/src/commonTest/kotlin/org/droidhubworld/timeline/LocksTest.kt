package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class LocksTest {
    private val t = Timeline(clips = listOf(Clip("a.mp4", duration = 4.0), Clip("b.mp4", duration = 3.0)),
        overlays = listOf(Overlay("p.png", start = 1.0, locked = true), Overlay("q.png", start = 1.0, lane = 1)), voices = listOf(Voice("s.mp3", 0.0, 2.0, locked = true)))

    @Test fun lockedThingsStayOthersMove() {
        val moved = t.copy(overlays = listOf(t.overlays[0].copy(start = 2.0), t.overlays[1]))
        assertEquals(t, Locks.keep(t, moved))
        val free = t.copy(overlays = listOf(t.overlays[0], t.overlays[1].copy(start = 2.0)))
        assertSame(free, Locks.keep(t, free).takeIf { it == free }?.let { free })
        assertEquals(t.voices, Locks.keep(t, t.copy(voices = emptyList())).voices)
        val lane = t.copy(overlays = listOf(t.overlays[0].copy(lane = 2), t.overlays[1]))
        assertEquals(lane, Locks.keep(t, lane))   // sirf patti ka number badla
    }

    @Test fun lockedVideoRejectsTheWholeEdit() {
        val on = t.copy(videoLocked = true)
        assertSame(on, Locks.keep(on, TimelineModel.delete(on, 0)))
        assertEquals(1, Locks.keep(t, TimelineModel.delete(t, 0)).clips.size)
    }

    @Test fun markersToggle() {
        val one = Markers.toggle(t, 2.0, 0.05)
        assertEquals(listOf(1.0, 2.0), Markers.toggle(one, 1.0, 0.05).markers)
        assertEquals(emptyList(), Markers.toggle(one, 2.03, 0.05).markers)
    }

    @Test fun pulledSoundStaysExtracted() = assertEquals(listOf(Sound.AUDIO, Sound.AUDIO, Sound.MUSIC, Sound.MUSIC),
        listOf("x/camA_audio_1798006279288.mp3", "x/camA_audio-mp3_1798006279288.mp3", "x/my_audio_mix.mp3", "x/1798006279288-song.mp3").map { Locks.sound(Voice(it)) })
    @Test fun soundsFindTheirTrack() = assertEquals(listOf(Sound.VOICE, Sound.AUDIO, Sound.MUSIC), listOf("x/voice-1.wav", "x/a.MP4", "x/voice.mp3").map { Locks.sound(Voice(it)) })
}
