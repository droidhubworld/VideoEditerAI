@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
package com.jugnuclip.app.desk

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

/** Desktop ke baayen panel ka har tab Hindi aur Hinglish me: shabd kate to nahi. Tasveer: app/shared/build/shots/lang-<bhasha>-<n>.png */
class LanguageLookTest {
    private class Plain : TimelineHost {
        override fun resolve(timeline: Timeline, source: String): String? = null
        override suspend fun frame(path: String, seconds: Double) = ByteArray(0)
        override suspend fun previewFrames(path: String, from: Double, seconds: Double, speed: Double, onFrame: suspend (ByteArray) -> Unit) {}
        override suspend fun recordings() = listOf("/v/voice-100.wav")
        override suspend fun sounds() = listOf(LibrarySound("/s/Fast Whoosh.wav", "whoosh", .4), LibrarySound("/s/Soft Click.wav", "click", .1))
        @Composable override fun Picker(kind: MediaKind, timeline: Timeline, onPick: (String) -> Unit, onClose: () -> Unit) {}
    }

    @Test fun hindi() = look(Lang.HI)
    @Test fun hinglish() = look(Lang.HINGLISH)

    @Test fun inspectorHindi() = inspector(Lang.HI)
    @Test fun inspectorHinglish() = inspector(Lang.HINGLISH)

    /** Video Inspector ke paanch tab, lambi khidki me poore. */
    private fun inspector(lang: Lang) = run(lang, 1500) {
        click(300f, 1254f)
        repeat(5) { k -> click(917f + 36f + 71f * k, 137f); save("clip$k") }
        click(1090f, 137f); click(1080f, 177f); save("clip2b")
    }

    @Test fun partsHindi() = parts(Lang.HI)
    @Test fun partsHinglish() = parts(Lang.HINGLISH)

    /** Text (teen tab), sticker, effect, transition, preset ke Inspector. */
    private fun parts(lang: Lang) = run(lang, 1300) {
        click(68f, 239f); click(190f, 242f); save("text0"); click(1075f, 137f); save("text1"); click(1205f, 137f); save("text2")
        click(68f, 271f); click(320f, 240f); save("sticker"); click(68f, 303f); click(320f, 225f); save("effect")
        click(68f, 335f); click(320f, 225f); save("transition"); click(68f, 367f); click(222f, 100f); click(190f, 245f); save("preset")
    }

    @Test fun soundHindi() = sound(Lang.HI)
    @Test fun soundHinglish() = sound(Lang.HINGLISH)

    /** Audio Inspector ke chaar tab. */
    private fun sound(lang: Lang) = run(lang, 1000, listOf(Voice("dhol.mp3", 0.0, 8.0))) {
        click(300f, 862f); repeat(4) { k -> click(961f + 89f * k, 137f); save("sound$k") }
    }

    private fun look(lang: Lang) = run(lang, 800) { repeat(8) { k -> click(68f, 143f + 32f * k); save("$k") } }

    private class Screen(val click: (Float, Float) -> Unit, val save: (String) -> Unit)

    private fun run(lang: Lang, height: Int, voices: List<Voice> = emptyList(), body: Screen.() -> Unit) {
        DeskSystem.os = DeskOs.MAC
        var reel by mutableStateOf(History(Timeline(format = "16:9", clips = listOf(Clip(source = "a.mp4", duration = 5.0), Clip(source = "b.mp4", duration = 4.0)), voices = voices)))
        val scene = ImageComposeScene(1280, height, Density(1f)) {
            ProvideStrings(remember { LanguageState(lang) }) {
                CompositionLocalProvider(LocalEditorLabels provides editorLabels(LocalStrings.current)) { TimelineEditor(reel, { reel = it }, Plain(), {}, project = DesktopProject("Diwali", {})) }
            }
        }
        var ns = 0L
        fun settle(n: Int = 15) = repeat(n) { scene.render(ns); ns += 60_000_000L; Thread.sleep(4) }
        fun click(x: Float, y: Float) { for (t in listOf(PointerEventType.Move, PointerEventType.Press, PointerEventType.Release)) { scene.sendPointerEvent(t, Offset(x, y)); ns += 30_000_000L; scene.render(ns) }; settle() }
        fun save(n: String) = File("build/shots").apply { mkdirs() }.resolve("lang-${lang.name.lowercase()}-$n.png").writeBytes(scene.render(ns).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        settle(25)
        Screen(::click, ::save).body()
        scene.close()
    }
}
