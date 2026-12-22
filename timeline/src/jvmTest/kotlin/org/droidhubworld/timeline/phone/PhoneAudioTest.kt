package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.Desk
import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Phone M6: Sound aur Voiceover sheet, 390 x 844 (tasveer build/shots/m6-*.png). */
class PhoneAudioTest {
    private val one = Timeline(clips = listOf(Clip("a.mp4", duration = 6.0, motion = "none")))

    private fun Desk.voiceover() { click(269f, 808f); wait(400) }
    private fun Desk.sound() { click(74f, 808f); wait(400) }
    private fun Desk.voTab(i: Int) { click(floatArrayOf(33f, 97f, 162f, 227f, 293f, 357f)[i], 815f); wait(100) }
    private fun Desk.soundTab(i: Int) { click(floatArrayOf(33f, 108f, 218f, 310f, 370f)[i], 427f); wait(200) }
    private fun Desk.done() = click(347f, 386f)
    private fun Desk.cross() = click(26f, 386f)
    /** Bina ulti ginti ke ek record. */
    private fun Desk.take() {
        click(321f, 585f); click(321f, 585f)   // 3s -> 5s -> band
        click(195f, 585f); wait(900); save("m6-vo-recording"); click(195f, 585f); wait(400)
    }

    @Test fun record() = desk(one, w = 390, h = 844) {
        voiceover(); save("m6-vo-record")
        take()
        check("record laga", now.voices.size == 1 && now.voices[0].source == "/v/voice-300.wav", now.voices)
        voTab(2); save("m6-vo-volume")
        click(353f, 659f); save("m6-vo-volume-after")
        voTab(4); save("m6-vo-fade")
        voTab(3); save("m6-vo-speed")
        voTab(1); save("m6-vo-enhance")
        done(); wait(200)
        check("rakha, ek undo", now.voices.size == 1 && history.past.size == 1, "${now.voices.size} ${history.past.size}")
    }

    @Test fun deleteAndCross() = desk(one, w = 390, h = 844) {
        voiceover(); take()
        voTab(5); save("m6-vo-deleted")
        check("hata", now.voices.isEmpty(), now.voices)
        cross(); wait(200)
        check("cross = kuch nahi", now == one && history.past.isEmpty(), now)
    }

    @Test fun prompter() = desk(one, w = 390, h = 844) {
        voiceover()
        click(335f, 441f); wait(200); save("m6-vo-prompter")
    }

    @Test fun effects() = desk(one, w = 390, h = 844) {
        sound(); save("m6-sound")
        soundTab(1); save("m6-sfx")
        soundTab(2); save("m6-extract")
        soundTab(3); save("m6-files")
        soundTab(4); save("m6-sound-record")
    }

    @Test fun volumeAndFade() = desk(one, w = 390, h = 844) {
        voiceover(); take()
        voTab(2); click(357f, 462f); check("200%", now.voices[0].volume == 2.0, now.voices[0].volume)
        click(335f, 711f); check("music nahi = duck nahi", now.voices.size == 1 && host.said.isNotEmpty(), host.said)
        voTab(4); drag(17f, 528f, 100f, 528f); check("fade in", now.voices[0].fadeIn > 0.5, now.voices[0])
        done(); check("ek undo", history.past.size == 1, history.past.size)
    }

    @Test fun addEffect() = desk(one, w = 390, h = 844) {
        sound(); soundTab(1)
        click(338f, 560f); wait(300)
        check("sfx juda", now.voices.size == 1 && now.shelf[now.voices[0].source] == "sfx", "${now.voices} ${now.shelf}")
        click(338f, 606f); wait(300); check("doosra, alag patti", now.voices.size == 2 && now.voices[1].lane != now.voices[0].lane, now.voices)
        soundTab(0); save("m6-music")
        click(49f, 815f); wait(400); save("m6-to-volume")
        check("do aawaz bani rahi", now.voices.size == 2, now.voices)
    }

    @Test fun enhanceAndSpeed() = desk(one, w = 390, h = 844) {
        host.makes = true
        voiceover(); take()
        val was = now.voices[0].duration
        voTab(1); click(105f, 667f); wait(400)
        check("warm laga", "eq:3:2:0:-2:-3" in now.voices[0].effects && "enhance" in now.voices[0].effects, now.voices[0])
        voTab(3); click(197f, 580f); wait(1200)
        check("1.5x", "tempo:1.5" in now.voices[0].effects && now.voices[0].duration < was * .8, "${now.voices[0]} $was")
        check("asli file yaad", now.voices[0].original == "/v/voice-300.wav" && now.voices[0].effects.contains("eq:"), now.voices[0])
        done(); check("ek undo", history.past.size == 1, history.past.size)
    }

    @Test fun beatsAndMyFiles() = desk(one, w = 390, h = 844) {
        host.found = listOf(.5, 1.5, 2.5)
        sound(); soundTab(3); click(338f, 590f); wait(300)
        check("purani recording judi", now.voices.singleOrNull()?.source == "/v/voice-100.wav" && now.shelf["/v/voice-100.wav"] == "audio", "${now.voices} ${now.shelf}")
        click(243f, 815f); wait(300)
        check("beat nishaan", now.markers == listOf(.5, 1.5, 2.5), now.markers)
        done(); check("ek undo", history.past.size == 1, history.past.size)
    }
}
