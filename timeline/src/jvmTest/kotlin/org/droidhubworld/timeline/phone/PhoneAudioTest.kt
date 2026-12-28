package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.Desk
import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.host.PhoneSong
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Phone M6: Sound aur Voiceover sheet, 390 x 844 (tasveer build/shots/m6-*.png). */
class PhoneAudioTest {
    private val one = Timeline(clips = listOf(Clip("a.mp4", duration = 6.0, motion = "none")))

    private fun Desk.voiceover() { tool("Voiceover"); wait(200) }
    private fun Desk.sound(picked: Boolean = false) { if (picked) tool("Sound") else click(74f, 808f); wait(500) }
    private fun Desk.voTab(i: Int) { click(floatArrayOf(33f, 97f, 162f, 227f, 293f, 357f)[i], popupBottom()!! - 30f); wait(100) }
    private fun Desk.soundTab(name: String) { tap(name); wait(300) }
    private fun Desk.done() = click(347f, near("Done", -1f))
    private fun Desk.cross() = click(26f, near("Voiceover · Delete", -1f))
    /** Bina ulti ginti ke ek record. */
    private fun Desk.take() {
        click(321f, near("↺  Undo", -5f)); click(321f, near("↺  Undo", -5f))   // 3s -> 5s -> band
        click(195f, near("Countdown: Off", -4f)); wait(900); save("m6-vo-recording"); click(195f, near("Countdown: Off", -4f)); wait(400)
    }

    @Test fun record() = desk(one, w = 390, h = 844) {
        voiceover(); save("m6-vo-record")
        take()
        check("record laga", now.voices.size == 1 && now.voices[0].source == "/v/voice-300.wav", now.voices)
        voTab(2); save("m6-vo-volume")
        click(353f, near("Add a point, move the playhead, then change the volume there. The sound rises and falls smoothly between points.", -3f)); save("m6-vo-volume-after")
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
        click(335f, near("Off", -5f)); wait(200); save("m6-vo-prompter")
    }

    @Test fun effects() = desk(one, w = 390, h = 844) {
        sound(); save("m6-sound")
        soundTab("Sound effects"); save("m6-sfx")
        soundTab("From video"); save("m6-extract")
        soundTab("Record"); save("m6-sound-record")
    }

    @Test fun volumeAndFade() = desk(one, w = 390, h = 844) {
        voiceover(); take()
        voTab(2); tap("200%"); check("200%", now.voices[0].volume == 2.0, now.voices[0].volume)
        click(335f, near("Off")); check("music nahi = duck nahi", now.voices.size == 1 && host.said.isNotEmpty(), host.said)
        voTab(4); wait(200); click(195f + 10 * 7, near("Fade In", 48f)); check("fade in", now.voices[0].fadeIn == 1.0, now.voices[0])
        done(); check("ek undo", history.past.size == 1, history.past.size)
    }

    @Test fun addEffect() = desk(one, w = 390, h = 844) {
        sound(); soundTab("Sound effects")
        click(338f, near("Add  ＋", 5f)); wait(400)
        check("sfx juda", now.voices.size == 1 && now.shelf[now.voices[0].source] == "sfx", "${now.voices} ${now.shelf}")
        check("popup band, wahi aawaz chuni", popupTop() == null && shows("Voice Effects") || shows("Fade"), ""); save("m6-added")
        sound(true); soundTab("Sound effects"); click(338f, near("Soft Click", 11f)); wait(400); check("doosra, alag patti", now.voices.size == 2 && now.voices[1].lane != now.voices[0].lane, now.voices)
    }

    /** Phone ke gaane: ijazat, soochi, khoj, sunna (sirf cache), jodna (project me copy). */
    @Test fun yourMusic() = desk(one, w = 390, h = 844) {
        host.songs = null; host.allowed = List(40) { PhoneSong("song/$it", if (it == 3) "Chhath Puja.mp3" else "Gaana $it.mp3", 200.0 + it) }; host.folder = emptyList()
        sound(); save("v11-sound-ask"); tap("Show my songs"); wait(300); check("soochi", shows("Gaana 0.mp3") && shows("3:20"), ""); save("v11-sound-list")
        tap("Search"); type("chhath"); wait(300); check("khoj", shows("Chhath Puja.mp3") && !shows("Gaana 0.mp3"), ""); save("v11-sound-search")
        tap("Chhath Puja.mp3"); wait(200); check("sirf suna", host.taken == listOf("Chhath Puja.mp3 false") && now.voices.isEmpty(), host.taken)
        click(338f, near("Chhath Puja.mp3", 11f)); wait(400)
        check("juda", now.voices.singleOrNull()?.source == "/p/input/music/Chhath Puja.mp3" && now.shelf.values.toList() == listOf("music") && now.voices[0].total == 203.0, "${now.voices} ${now.shelf}")
        check("ek undo", history.past.size == 1, history.past.size)
    }

    @Test fun enhanceAndSpeed() = desk(one, w = 390, h = 844) {
        host.makes = true
        voiceover(); take()
        val was = now.voices[0].duration
        voTab(1); click(105f, near("Warm", -1f)); wait(400)
        check("warm laga", "eq:3:2:0:-2:-3" in now.voices[0].effects && "enhance" in now.voices[0].effects, now.voices[0])
        voTab(3); tap("1.5x"); wait(1200)
        check("1.5x", "tempo:1.5" in now.voices[0].effects && now.voices[0].duration < was * .8, "${now.voices[0]} $was")
        check("asli file yaad", now.voices[0].original == "/v/voice-300.wav" && now.voices[0].effects.contains("eq:"), now.voices[0])
        done(); check("ek undo", history.past.size == 1, history.past.size)
    }

    @Test fun myRecording() = desk(one, w = 390, h = 844) {
        sound(); click(338f, near("Add  ＋", 5f)); wait(400)
        check("purani recording judi", now.voices.singleOrNull()?.source == "/v/voice-100.wav" && now.shelf["/v/voice-100.wav"] == "audio", "${now.voices} ${now.shelf}")
        check("ek undo", history.past.size == 1, history.past.size)
    }
}
