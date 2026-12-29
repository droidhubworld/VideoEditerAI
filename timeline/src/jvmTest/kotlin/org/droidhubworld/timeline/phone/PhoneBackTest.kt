@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.Desk
import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.preview.pressBack
import kotlin.test.Test

/** Phone ka Back: khula popup pehle band ho, pichhli screen par na jaye (user, 29 disambar: Sound aur Sticker par galat tha). */
class PhoneBackTest {
    private val full = Timeline(clips = listOf(Clip("a.mp4", duration = 3.0, motion = "none"), Clip("b.mp4", duration = 5.0, motion = "none")),
        overlays = listOf(Overlay("o.mp4", 0.0, 4.0, .5, .5, .5)), voices = listOf(Voice("dhol.mp3", 0.0, 6.0)))

    /** `names` ke har tool ka popup kholo aur Back dabao: popup band, project jaisa tha, aur Back editor ne hi pakda. */
    private fun Desk.each(names: List<String>, menu: Boolean = false, pick: Desk.() -> Unit) {
        val bad = ArrayList<String>(); val seen = ArrayList<String>()
        for (n in names) {
            pick(); wait(250)
            val was = now
            runCatching { tool(n) }.onFailure { bad += "$n: nahi mila"; while (pressBack()) wait(100); continue }
            wait(350)
            if (popupTop() == null) { bad += "$n: popup nahi khula"; while (pressBack()) wait(100); continue }
            seen += n
            if (!pressBack()) bad += "$n: Back pichhli screen par" else { wait(350)
                if (popupTop() != null) { save("back-" + n.filter(Char::isLetter)); bad += "$n: popup khula raha"; for (k in 0..4) { if (popupTop() == null) break; pressBack(); wait(150) } }
                if (now.copy(words = was.words) != was) bad += "$n: project badal gaya"
                if (menu && (place("Sticker", last = true) == null || place("Delete", last = true) != null)) bad += "$n: main menu wapas nahi" }
            for (k in 0..4) if (pressBack()) wait(120) else break   // chunav bhi hatao
        }
        println("BACK theek: $seen"); check("har popup Back se band", bad.isEmpty(), bad)
    }

    @Test fun mainMenu() = desk(full, w = 390, h = 844) { each(listOf("Sound", "Overlay", "Collage", "Sticker", "Draw", "Captions", "Voiceover", "BG", "Ratio", "Tracks", "Beats", "More tools"), menu = true) {} }

    @Test fun clipTools() = desk(full, w = 390, h = 844) {
        host.makes = true
        each(listOf("Speed", "Volume", "Animation", "Effects", "Filters", "Adjust", "Mask", "Opacity", "Keyframe", "Replace", "Titles", "Reverse", "Rearrange", "Audio cleanup", "Voice effects", "Presets", "Face retouch", "Motion blur", "Color curves", "Markers",
            "Scene cuts", "Reframe", "Video scopes")) { click(232f, mainY) }
    }

    /** Chuna overlay, sticker aur aawaz: unki patti ke popup. */
    @Test fun overlayTools() = desk(full, w = 390, h = 844) {
        each(listOf("Transform", "Speed", "Volume", "Animation", "Mask", "Opacity", "Keyframe", "Effects", "Filters", "Adjust", "Chroma key", "Blend mode", "Arrange layers", "Replace")) { click(232f, mainY - 75f) }
    }
    @Test fun voiceTools() = desk(full, w = 390, h = 844) { each(listOf("Volume", "Fade", "Beats", "Sound", "Voiceover")) { click(232f, mainY - 34f) } }

    /** Fade ka button ab seedhe Fade par khulta hai (Volume wala hi popup). */
    @Test fun fadeOpensOnFade() = desk(full, w = 390, h = 844) {
        click(232f, mainY - 34f); wait(300); tool("Fade"); wait(300); save("back-fade"); ruler(10, one = false); check("fade badla, volume nahi", now.voices[0].fadeIn > 0 && now.voices[0].volume == full.voices[0].volume, now.voices[0])
    }

    @Test fun nothingOpen() = desk(full, w = 390, h = 844) {
        check("kuch khula nahi: Back app ka", !pressBack())
        click(232f, mainY); wait(300); check("chuni clip: Back chunav hataye", pressBack()); wait(200); check("phir app ka", !pressBack())
        tool("Effects"); wait(300); check("mode", pressBack()); wait(200); check("mode band", shows("Sound") && !pressBack())
    }

    @Test fun insidePages() = desk(full, w = 390, h = 844) {
        tool("Sound"); wait(300); save("back-sound"); check("pakda", pressBack()); wait(300); check("sirf popup band", popupTop() == null && shows("Sticker"))
        tool("Text"); wait(200); tool("Add"); wait(300); check("text popup", pressBack()); wait(200); check("text nahi bana, mode me hi", now.words.isEmpty() && shows("Add")); pressBack(); wait(200); check("poori timeline", shows("Sound"))
    }
}
