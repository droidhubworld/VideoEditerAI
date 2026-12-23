@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
package com.jugnuclip.app.desk

import org.droidhubworld.timeline.testkit.*
import androidx.compose.runtime.*
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import com.jugnuclip.app.i18n.*
import com.jugnuclip.app.timeline.editorLabels
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.TimelineEditor
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test

/** Phone ki clip-tool sheets Hindi aur Hinglish me: shabd kate to nahi. Tasveer: app/shared/build/shots/phone-<bhasha>-<n>.png */
class PhoneLanguageLookTest {
    private class Plain : TimelineHost {
        override fun resolve(timeline: Timeline, source: String): String? = source
        override val canMakeFiles get() = true
        override fun canRemake(how: String) = true
        override suspend fun processAudio(path: String, effects: String, onProgress: (Int) -> Unit): String? = "made.m4a"
        override suspend fun remake(path: String, start: Double, seconds: Double, how: String, onProgress: (Int) -> Unit): String? = "back.mp4"
        override suspend fun frame(path: String, seconds: Double) = ByteArray(0)
        override suspend fun previewFrames(path: String, from: Double, seconds: Double, speed: Double, onFrame: suspend (ByteArray) -> Unit) {}
        @Composable override fun Picker(kind: MediaKind, timeline: Timeline, onPick: (String) -> Unit, onClose: () -> Unit) {}
    }

    @Test fun hindi() = look(Lang.HI)
    @Test fun hinglish() = look(Lang.HINGLISH)

    /** Har sheet naye screen par: neeche ki patti `scroll` khiskakar `x` par dabao. */
    private fun look(lang: Lang) {
        shot(lang, "1-filters", 0f, 225f)
        shot(lang, "2-effects", 0f, 294f)
        shot(lang, "3-opacity", 23.5f, 200f)
        shot(lang, "4-background", 23.5f, 270f)
        shot(lang, "5-transitions", 23.5f, 342f)
        shot(lang, "6-rotate", 89.5f, 198f)
        shot(lang, "7-crop", 125.5f, 175f)
        shot(lang, "8-mask", 125.5f, 242f)
        shot(lang, "9-volume", 40f, 262f)
        shot(lang, "10-cleanup", 40f, 332f)
        shot(lang, "11-voice", 60f, 202f)
        shot(lang, "12-extract", 60f, 272f)
        shot(lang, "13-speed", 60f, 350f)
        shot(lang, "14-reverse", 89.5f, 129f)
        shot(lang, "15-replace", 89.5f, 270f)
        shot(lang, "16-order", 89.5f, 336f)
        shot(lang, "17-add-text", 0f, 24f, pick = false)
        shot(lang, "18-titles", 130f, 298f)
        // Voiceover ke chhe tab, phir Sound ke paanch
        for (i in 0..5) sheet(lang, "19-voiceover-$i", 269f, 30f + 60f * i to 751f)
        sheet(lang, "20-sound-0", 74f)
        for ((i, x) in listOf(95f, 200f, 290f, 345f).withIndex()) sheet(lang, "20-sound-${i + 1}", 74f, x to 0f)
        layers(lang)
        pro(lang)
    }

    /** Captions, Background, Ratio, Tracks, Beats, Keyframe. */
    private fun pro(lang: Lang) {
        val clips = listOf(Clip(source = "a.mp4", duration = 6.0, keys = "0,0,0,1,0,1,;3,0.1,0,1,0,1,"))
        val lines = Timeline(clips = clips, captions = listOf(Caption(0.0, 2.0, "नमस्ते दोस्तों"), Caption(2.0, 4.0, "आज घूमने चलते हैं")), captionStyle = "yellow")
        for (i in 0..5) sheet(lang, "23-captions-$i", 220f, 30f + 60f * i to 751f, start = lines)
        sheet(lang, "23-captions-empty", 220f, 210f to 751f)
        for (i in 0..4) sheet(lang, "24-back-$i", 292f, 36f + 72f * i to 751f, start = Timeline(clips = clips.map { it.copy(keys = "") }, canvas = "#FFFFFF"))
        shot(lang, "25-ratio", 100f, 195f, pick = false)
        shot(lang, "26-tracks", 100f, 240f, pick = false)
        shot(lang, "27-beats", 100f, 285f, pick = false)
        sheet(lang, "28-keys-bar", 0f, start = Timeline(clips = clips), scroll = 145f, pick = true)
    }

    /** Overlay (i < 6) aur Sticker ki sheet ke har tool ki tasveer. */
    private fun layers(lang: Lang) {
        val clips = listOf(Clip(source = "a.mp4", duration = 6.0))
        val video = Timeline(clips = clips, overlays = listOf(org.droidhubworld.timeline.model.Overlay("b.mp4", 0.0, 4.0)))
        val sticker = Timeline(clips = clips, overlays = listOf(org.droidhubworld.timeline.model.Overlay("sticker:fire", 0.0, 4.0)))
        sheet(lang, "21-overlay-0", 122f, start = video)
        for (i in 0..5) sheet(lang, "21-overlay-${i + 1}", 122f, 30f + 60f * i to 751f, start = video)
        sheet(lang, "22-sticker-0", 171f, start = sticker)
        for (i in 1..5) sheet(lang, "22-sticker-$i", 171f, 30f + 60f * i to 751f, start = sticker)
    }

    /** Clip chunkar (`pick`) patti `scroll` khiskao aur `x` wala tool dabao. */
    private fun shot(lang: Lang, name: String, scroll: Float, x: Float, pick: Boolean = true) =
        sheet(lang, name, x, start = Timeline(clips = listOf(Clip(source = "a.mp4", duration = 1.0), Clip(source = "b.mp4", duration = 5.0))), scroll = scroll, pick = pick)

    /** Neeche ki patti ke `x` se sheet kholo, phir `taps` (y = 0: upar ke tab ki line). */
    private fun sheet(lang: Lang, name: String, x: Float, vararg taps: Pair<Float, Float>, start: Timeline? = null, scroll: Float = 0f, pick: Boolean = false) = onUi {
        var reel by mutableStateOf(History(start ?: Timeline(clips = listOf(Clip(source = "a.mp4", duration = 6.0)), voices = listOf(Voice("v/voice-1.wav", 0.0, 3.0)))))
        val scene = TestScene(360, 780) {
            ProvideStrings(remember { LanguageState(lang) }) {
                CompositionLocalProvider(LocalEditorLabels provides editorLabels(LocalStrings.current)) { TimelineEditor(reel, { reel = it }, Plain(), {}) }
            }
        }
        scene.settle(25)
        if (pick) scene.click(305f, 680f)
        if (scroll > 0f) scene.wheel(200f, 744f, scroll)
        if (x > 0f) scene.click(x, 744f)
        for ((tx, ty) in taps) scene.click(tx, if (ty == 0f) 405f else ty)
        scene.save("phone-${lang.name.lowercase()}-$name")
        scene.close()
    }
}
