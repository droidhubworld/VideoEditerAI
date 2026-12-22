package org.droidhubworld.timeline.desk

import org.droidhubworld.timeline.testkit.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.TimelineEditor
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test

private class Plain : TimelineHost {
    override fun resolve(timeline: Timeline, source: String): String? = null
    override suspend fun frame(path: String, seconds: Double) = ByteArray(0)
    override suspend fun previewFrames(path: String, from: Double, seconds: Double, speed: Double, onFrame: suspend (ByteArray) -> Unit) {}
    @Composable override fun Picker(kind: MediaKind, timeline: Timeline, onPick: (String) -> Unit, onClose: () -> Unit) {}
}

/** Phone, tablet aur desktop ki seedhi tasveeren: desktop badalne se phone na badle. */
class ScreensTest {
    @Test fun shots() = onUi {
        val out = File("build/shots").apply { mkdirs() }
        val t = Timeline(format = "16:9", clips = listOf(Clip(source = "Vlog_Street_Walk_01.mp4", duration = 4.0), Clip(source = "B_Roll_Market_02.mp4", duration = 3.0, texts = listOf(TextItem("Namaste")))),
            overlays = listOf(Overlay("logo.png", start = 1.0, duration = 3.0)), voices = listOf(Voice("song.mp3", 0.0, 6.0, total = 6.0)))
        for ((name, w, h) in listOf(Triple("desktop", 1100, 740), Triple("wide", 1600, 900), Triple("phone", 400, 860), Triple("tablet", 800, 700))) {
            val ui = FrameThread()
            val scene = ImageComposeScene(w, h, Density(1f), coroutineContext = ui) { TimelineEditor(History(t), {}, Plain(), {}, project = if (w >= 900) DesktopProject("Vlog_Street_Walk", {}, autoSave = true, onAutoSave = {}) else null) }
            var ns = 0L
            repeat(30) { ui.run(); scene.render(ns); ns += 100_000_000L; Thread.sleep(10) }
            fun save(n: String) = File(out, "$n.png").writeBytes(scene.render(ns).encodeToData(EncodedImageFormat.PNG)!!.bytes)
            save(name)
            fun tap(x: Float, y: Float) {
                scene.sendPointerEvent(PointerEventType.Move, Offset(x, y))
                scene.sendPointerEvent(PointerEventType.Press, Offset(x, y)); ns += 50_000_000L; scene.render(ns)
                scene.sendPointerEvent(PointerEventType.Release, Offset(x, y))
                repeat(30) { ui.run(); scene.render(ns); ns += 100_000_000L; Thread.sleep(10) }
            }
            if (name == "desktop") {
                tap(330f, 590f); save("clip")
                tap(900f, 134f); save("sheet")
            }
            if (name == "phone") { tap(230f, 755f); save("phoneclip") }
            scene.close()
        }
    }
}
