package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.test.*

class AudioFxTest {
    @Test fun cleanAndVoiceStayIndependent() {
        val both = AudioFx.Fx(clean = AudioFx.STRENGTH, voice = "deep").write()
        assertEquals("clean,deep", both)
        assertTrue(AudioFx.clean("a.mp4", both))
        assertEquals("deep", AudioFx.voice("a.mp4", both))
        assertEquals("", AudioFx.Fx().write())
        assertTrue(AudioFx.clean("a.mp4", ""))   // purana data
    }

    @Test fun likhnaPadhna() {
        val full = AudioFx.Fx(40, "deep", -3, 60, true, true, true, listOf(2, 0, 4, 5, 3), 1.5)
        assertEquals(full, AudioFx.parse("a.wav", full.write()))
        assertEquals("", AudioFx.Fx().write())
        assertEquals("clean,robot", AudioFx.Fx(clean = AudioFx.STRENGTH, voice = "robot").write())
        // purana data: sirf cleanup
        assertEquals(65, AudioFx.parse("a.wav", "").clean); assertNull(AudioFx.parse("", "").clean)
    }

    @Test fun raftaarBadalnePar() {
        val t = Timeline(clips = listOf(Clip(duration = 20.0)), voices = listOf(Voice("/a.wav", start = 1.0, duration = 4.0, from = 2.0, total = 10.0), Voice("/b.wav", start = 6.0, duration = 3.0)))
        val fast = Voices.retime(t, 0, 1.0, 2.0, "/a_t.m4a", "/a.wav", "tempo:2.0")
        fast.voices[0].let { assertEquals(listOf(1.0, 2.0, 1.0, 5.0), listOf(it.start, it.duration, it.from, it.total)) }
        val slow = Voices.retime(t, 0, 1.0, 0.5, "/a_s.m4a", "/a.wav", "tempo:0.5")
        assertEquals(8.0, slow.voices[0].duration); assertNotEquals(slow.voices[0].lane, slow.voices[1].lane)
        assertEquals(t.voices[0].from, Voices.retime(fast, 0, 2.0, 1.0, "/a.wav", "", "").voices[0].from)
    }

    @Test fun nikaliAwaazApniPatti() {
        assertEquals(Sound.AUDIO, Locks.sound(Voice("/v/clip_tempo_1.5.m4a", original = "/v/clip.mp4")))
    }
}
