package org.droidhubworld.timeline.desk

import androidx.compose.ui.input.key.Key
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.preview.AudioOut
import org.droidhubworld.timeline.preview.PreviewSound
import org.droidhubworld.timeline.ui.desktop.DeskLayout
import org.droidhubworld.timeline.ui.desktop.Dock
import kotlin.test.Test

/** Teen clip aur ek gaana. */
internal val REEL = Timeline(format = "16:9", clips = listOf(Clip(source = "a.mp4", duration = 5.0), Clip(source = "b.mp4", duration = 4.0), Clip(source = "a2.mp4", duration = 3.0)),
    voices = listOf(Voice("/v/1700000000000-Puja Geet.mp3", 0.0, 6.0, total = 9.0)))

/** Phase 3: Audio, Voiceover aur Captions tab. */
class SoundLibraryTest {
    @Test fun record() = desk(REEL) {
        host.memory["script"] = "नमस्कार दोस्तों! आज हम आ चुके हैं दिल्ली के इस व्यस्त बाज़ार में। यहाँ की वाइब और स्ट्रीट फ़ूड वाकई लाजवाब है। आज इस व्लॉग में हम घूमेंगे यहाँ की कुछ सबसे पुरानी और मशहूर दुकानें।"
        press(Key.R); settle(20)
        check("R opens voiceover tab", DeskLayout.dock == Dock.VOICE, DeskLayout.dock)
        click(862f, 611f); click(530f, 611f); save("p3-record-mics"); press(Key.Escape)
        click(530f, 611f); click(480f, 695f)
        save("p3-record0"); check("mic is not open before recording", !host.mic.going, host.mic.going)
        click(640f, 683f); check("countdown first", !host.mic.going, host.mic.going); save("p3-countdown"); wait(3500); check("then records", host.mic.going, host.mic.going)
        wait(700); save("p3-recording")
        click(765f, 747f); check("cancel throws the take away", host.mic.thrown == 1 && now.voices.size == 1 && !host.mic.going, "${host.mic.thrown} ${now.voices.size}")
        save("p3-record-closed")
        press(Key.R); settle(10); save("p3-record-again"); click(652f, 611f); click(640f, 683f); check("no countdown", host.mic.going && host.memory["countdown"] == "0", host.memory["countdown"])
        wait(900); click(640f, 683f); check("stop keeps the take, music stays", now.voices.size == 2 && now.voices[0].duration == 6.0 && now.voices[1].lane != now.voices[0].lane && now.voices.last().source == "/v/voice-300.wav" && now.voices.last().duration in .5..2.5, now.voices)
        press(Key.Escape); settle(); press(Key.M); check("Esc closed the popup, keys work again", now.markers.size == 1, now.markers)
    }

    @Test fun audio() = desk(REEL) {
        val made = mutableListOf<Int>()
        PreviewSound.create = { object : AudioOut { override suspend fun feed(pcm: ByteArray) { made += pcm.size }; override fun start() {}; override fun stop() { made += -1 } } }
        open(Dock.AUDIO, 2)
        click(153f, 217f); check("play a sound without adding it", host.auditioned.singleOrNull()?.single()?.source == "/app/sounds/Fast Whoosh.wav" && made.isNotEmpty() && now.voices.size == 1, "$made ${host.auditioned}")
        wait(900); check("it stops by itself", made.last() == -1, made)
        click(370f, 217f); check("+ adds at the playhead", now.voices.size == 2 && now.voices[1].let { it.source.endsWith("Fast Whoosh.wav") && it.start == 0.0 && it.lane != now.voices[0].lane }, now.voices.lastOrNull())
        drag(230f, 263f, 620f, 640f, "p3-drag-sound"); check("drag to a time", now.voices.size == 3 && now.voices[2].start in 5.7..6.1, now.voices.lastOrNull()?.start)
        click(230f, 309f, right = true); move(250f, 350f); settle(); save("p3-sound-menu"); press(Key.Escape); press(Key.Escape)
        open(Dock.AUDIO, 1); click(260f, 252f); save("p3-music-imported"); check("import to music", now.shelf == mapOf("/v/dhol.mp3" to "music") && now.voices.size == 3, now.shelf)
        open(Dock.AUDIO, 0); check("not in my audio", true, ""); save("p3-myaudio")
        press(Key.Z, ctrl = true); check("undo import", now.shelf.isEmpty(), now.shelf)
        PreviewSound.create = null
    }

    @Test fun captions() = desk(REEL) {
        click(174f, 18f); save("p3-tools-menu"); click(200f, 158f); check("Tools > Captions", DeskLayout.dock == Dock.TEXT && DeskLayout.tab(Dock.TEXT) == 1, "${DeskLayout.dock} ${DeskLayout.tab(Dock.TEXT)}")
        open(Dock.TEXT, 1)
        click(655f - 395, 591f - 405 + 75); check("import srt", now.captions.map { it.text } == listOf("नमस्ते दोस्तों, स्वागत है", "आज हम चलेंगे बिहार"), now.captions); save("p3-captions-srt")
        click(148f, 297f); click(148f, 319f); click(260f, 219f); settle(20)
        check("generate, tidy", now.captions.size == 6 && now.captions[0].text == "Namaste doston" && now.captions[0].end == now.captions[1].start, now.captions)
        save("p3-captions-made")
    }
}
