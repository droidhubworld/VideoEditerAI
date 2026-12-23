package org.droidhubworld.timeline.desk

import org.droidhubworld.timeline.testkit.*
import androidx.compose.runtime.*
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.TimelineEditor
import org.jetbrains.skia.*
import java.io.File
import kotlin.test.Test

/** Naqli video: har frame par uska second likha (portrait / landscape naam se). */
private class Film : TimelineHost {
    override fun resolve(timeline: Timeline, source: String): String? = source
    override suspend fun frame(path: String, seconds: Double): ByteArray {
        val (w, h) = if ("tall" in path) 90 to 160 else 160 to 90
        val s = Surface.makeRasterN32Premul(w, h)
        s.canvas.clear(Color.makeRGB((seconds * 9).toInt() % 200 + 30, 90, if ("tall" in path) 60 else 160))
        s.canvas.drawCircle(w / 2f, h / 2f, 20f, Paint().apply { color = Color.WHITE })
        s.canvas.drawRect(Rect.makeXYWH(2f, 2f, w - 4f, h - 4f), Paint().apply { color = Color.WHITE; mode = PaintMode.STROKE; strokeWidth = 3f })
        return s.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG)!!.bytes
    }
    override suspend fun audioLength(path: String) = if ("song" in path) 120.0 else 69.0
    override suspend fun beatLevels(path: String) = levelsOf(List(40) { 1.0 + it * 3 })
    override suspend fun pcm(path: String, from: Double, seconds: Double) = ByteArray((seconds * 8000).toInt() * 2).also { b ->
        for (i in 0 until b.size / 2) { val t = from + i / 8000.0; val v = (Math.sin(i * 0.3) * 32000 * Math.abs(Math.sin(t * 0.9)) * (if ((t / 7).toInt() % 3 == 2) 0.0 else 0.7)).toInt(); b[i * 2] = v.toByte(); b[i * 2 + 1] = (v shr 8).toByte() }
    }
    override suspend fun previewFrames(path: String, from: Double, seconds: Double, speed: Double, onFrame: suspend (ByteArray) -> Unit) {}
    @Composable override fun Picker(kind: MediaKind, timeline: Timeline, onPick: (String) -> Unit, onClose: () -> Unit) {}
}

class LongTest {
    private val out = File("build/shots").apply { mkdirs() }
    private fun run(name: String, t: Timeline, body: (ImageComposeScene, (Int) -> Unit, (String) -> Unit, (Float, Float, Float) -> Unit, () -> History) -> Unit) = onUi {
        var history by mutableStateOf(History(t))
        val d = 2f
        val ui = FrameThread()
        val scene = ImageComposeScene(2940, 1790, Density(d), coroutineContext = ui) { TimelineEditor(history, { history = it }, Film(), {}, project = DesktopProject("test", {}, autoSave = true, onAutoSave = {})) }
        var ns = 0L
        fun settle(n: Int) = repeat(n) { ui.run(); scene.render(ns); ns += 100_000_000L; Thread.sleep(12) }
        fun save(n: String) = File(out, "$name-$n.png").writeBytes(scene.render(ns).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        fun drag(x: Float, y: Float, by: Float) {
            scene.sendPointerEvent(PointerEventType.Move, Offset(x * d, y * d))
            scene.sendPointerEvent(PointerEventType.Press, Offset(x * d, y * d)); ns += 30_000_000L; scene.render(ns)
            if (by != 0f) for (k in 1..10) { scene.sendPointerEvent(PointerEventType.Move, Offset((x + by * k / 10) * d, y * d)); ns += 30_000_000L; scene.render(ns) }
            scene.sendPointerEvent(PointerEventType.Release, Offset((x + by) * d, y * d)); settle(10)
        }
        settle(60)
        body(scene, ::settle, ::save, ::drag) { history }
        scene.close()
    }

    @Test fun two() = run("two", Timeline(format = "9:16", clips = listOf(Clip(source = "tall.mp4", duration = 60.0), Clip(source = "wide.mp4", duration = 42.0)),
        voices = listOf(Voice("song.mp3", 0.0, 90.0, total = 120.0)))) { scene, settle, save, _, _ ->
        save("open")
        repeat(20) { scene.sendPointerEvent(PointerEventType.Scroll, Offset(1600f, 1400f), scrollDelta = Offset(10f, 0f)); settle(1) }
        settle(40); save("scrolled")
    }

    @Test fun hour() = run("hour", Timeline(format = "16:9", clips = List(120) { Clip(source = if (it % 2 == 0) "wide.mp4" else "tall.mp4", duration = 60.0) },
        overlays = listOf(Overlay("logo.png", start = 1.0, duration = 7000.0)), voices = listOf(Voice("song.mp3", 0.0, 7000.0, total = 7200.0)))) { scene, settle, save, drag, history ->
        save("open")
        println("RESULT hour start total=" + history().present.totalSeconds)
        repeat(27) { drag(1412f, 548f, 0f) }   // 0.164 * 1.25^27 = 68 px / second
        save("zoomed")
        // aakhri kinara: bilkul ant tak sarkao, phir doosri clip chuno aur 70dp chhota karo
        repeat(3000) { scene.sendPointerEvent(PointerEventType.Scroll, Offset(1600f, 1400f), scrollDelta = Offset(40f, 0f)) }
        settle(40); save("end")
        drag(1200f, 687f, 0f); save("click")
        drag(1388f, 687f, -68f)                  // daayan kinara 1 second andar
        println("RESULT hour end trim -1s last=" + history().present.clips.last().duration + " total=" + history().present.totalSeconds + " undo=" + history().past.size)
        drag(1441f, 548f, 0f); settle(40); save("fit")
    }
}
