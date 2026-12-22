package org.droidhubworld.timeline.desk

import org.droidhubworld.timeline.testkit.*
import androidx.compose.runtime.*
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.scene.ComposeScenePointer
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.*
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.preview.*
import org.droidhubworld.timeline.ui.TimelineEditor
import org.jetbrains.skia.*
import java.io.File
import kotlin.test.*

private open class Reel1 : TimelineHost {
    override fun resolve(timeline: Timeline, source: String): String? = source
    override suspend fun frame(path: String, seconds: Double): ByteArray {
        val s = Surface.makeRasterN32Premul(160, 90)
        s.canvas.clear(Color.makeRGB((seconds / 4).toInt() % 200 + 30, 90, 160)); s.canvas.drawCircle(80f, 45f, 20f, Paint().apply { color = Color.WHITE })
        return s.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG)!!.bytes
    }
    override suspend fun audioLength(path: String) = 3700.0
    override suspend fun previewFrames(path: String, from: Double, seconds: Double, speed: Double, onFrame: suspend (ByteArray) -> Unit) {}
    @Composable override fun Picker(kind: MediaKind, timeline: Timeline, onPick: (String) -> Unit, onClose: () -> Unit) {}
}

@OptIn(InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
class LongClipTest {
    private val out = File("build/shots").apply { mkdirs() }
    private val hour = Timeline(format = "16:9", clips = listOf(Clip(source = "film.mp4", duration = 3600.0, texts = listOf(TextItem("Namaste"))), Clip(source = "b.mp4", duration = 5.0)),
        overlays = listOf(Overlay("logo.png", start = 0.0, duration = 3600.0)), voices = listOf(Voice("song.mp3", 0.0, 3600.0, total = 3600.0)))

    @Test fun phone() = onUi {
        var h by mutableStateOf(History(hour)); val d = 3f
        val ui = FrameThread()
        val scene = ImageComposeScene(1200, 2580, Density(d), coroutineContext = ui) { TimelineEditor(h, { h = it }, Reel1(), {}) }
        var ns = 0L
        fun settle(n: Int = 12) = repeat(n) { ui.run(); scene.render(ns); ns += 100_000_000L; Thread.sleep(8) }
        fun save(n: String) = File(out, "$n.png").writeBytes(scene.render(ns).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        fun two(type: PointerEventType, half: Float, down: Boolean) = scene.sendPointerEvent(type, listOf(
            ComposeScenePointer(PointerId(1), Offset((200 - half) * d, 597 * d), down, PointerType.Touch), ComposeScenePointer(PointerId(2), Offset((200 + half) * d, 597 * d), down, PointerType.Touch)))
        fun pinch(a: Float, b: Float) { two(PointerEventType.Press, a, true); for (k in 1..12) { two(PointerEventType.Move, a + (b - a) * k / 12, true); ns += 16_000_000L; scene.render(ns) }; two(PointerEventType.Release, b, false); settle() }
        fun swipe(dx: Float) { fun one(t: PointerEventType, x: Float, down: Boolean) = scene.sendPointerEvent(t, listOf(ComposeScenePointer(PointerId(3), Offset(x * d, 597 * d), down, PointerType.Touch)))
            one(PointerEventType.Press, 200f, true); for (k in 1..10) { one(PointerEventType.Move, 200 + dx * k / 10, true); ns += 16_000_000L; scene.render(ns) }; one(PointerEventType.Release, 200 + dx, false); settle(20) }
        settle(40); save("lc-open")
        repeat(3) { pinch(120f, 25f) }; save("lc-out")
        repeat(3) { swipe(-110f) }; save("lc-out-moved")
        pinch(40f, 150f); save("lc-mid")
        repeat(4) { pinch(40f, 150f) }; save("lc-in")
        repeat(3) { swipe(-110f) }; save("lc-in-moved")
        repeat(5) { pinch(120f, 25f) }; save("lc-back")
        scene.close(); println("RESULT phone hour ok")
    }

    @Test fun desktop() = onUi {
        var h by mutableStateOf(History(hour)); val d = 2f
        val ui = FrameThread()
        val scene = ImageComposeScene(2940, 1790, Density(d), coroutineContext = ui) { TimelineEditor(h, { h = it }, Reel1(), {}, project = DesktopProject("t", {}, autoSave = true, onAutoSave = {})) }
        var ns = 0L
        fun settle(n: Int = 10) = repeat(n) { ui.run(); scene.render(ns); ns += 100_000_000L; Thread.sleep(8) }
        fun save(n: String) = File(out, "$n.png").writeBytes(scene.render(ns).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        fun tap(x: Float, y: Float) { val o = Offset(x * d, y * d); scene.sendPointerEvent(PointerEventType.Move, o); scene.sendPointerEvent(PointerEventType.Press, o); settle(1); scene.sendPointerEvent(PointerEventType.Release, o); settle(3) }
        settle(50); save("lc-desk")
        repeat(34) { tap(1412f, 548f) }; settle(20); save("lc-desk-in")
        repeat(300) { scene.sendPointerEvent(PointerEventType.Scroll, Offset(1600f, 1400f), scrollDelta = Offset(40f, 0f)) }; settle(20); save("lc-desk-moved")
        scene.close(); println("RESULT desktop hour ok")
    }

    /** Aawaz tukdon me: jagah bharte hi rukti hai, chalna turant shuru, rokne par band. */
    @Test fun sound() = runBlocking {
        var given = 0L; var began = 0L; val t0 = System.nanoTime()
        class Line : AudioOut {   // 2 second ki jagah, asli samay se khaali
            var on = 0L; var fed = 0L; var closed = false
            override suspend fun feed(pcm: ByteArray) { while (fed + pcm.size > 352_800 + (if (on == 0L) 0L else (System.nanoTime() - on) * 176_400 / 1_000_000_000)) delay(5); fed += pcm.size }
            override fun start() { on = System.nanoTime(); began = (on - t0) / 1_000_000 }
            override fun stop() { closed = true }
        }
        val line = Line(); PreviewSound.create = { line }
        val host = object : Reel1() {
            override suspend fun previewAudio(clips: List<PreviewClip>, music: String?, from: Double, voices: List<Voice>, limiter: Boolean, onSound: suspend (ByteArray) -> Unit) { while (true) { onSound(ByteArray(32768)); given += 32768; yield() } }
        }
        val play = Class.forName("org.droidhubworld.timeline.preview.PreviewPlayerKt").declaredMethods.first { it.name == "playReel" }
        var last = 0.0
        val job = launch { val cb: (Double, androidx.compose.ui.graphics.ImageBitmap?) -> Unit = { t, _ -> last = t }
            suspendCancellableCoroutineBridge(play, host, hour, cb) }
        delay(1500); job.cancelAndJoin(); PreviewSound.create = null
        val seconds = given / 176_400.0
        println("RESULT sound start after ${began}ms, played to ${(last * 10).toInt() / 10.0}s, buffered ${(seconds * 10).toInt() / 10.0}s, closed=${line.closed}")
        assertTrue(line.closed && began < 800 && seconds in 2.0..4.5 && last in 0.8..2.0)
    }

    private suspend fun suspendCancellableCoroutineBridge(m: java.lang.reflect.Method, host: TimelineHost, t: Timeline, cb: (Double, androidx.compose.ui.graphics.ImageBitmap?) -> Unit) {
        m.isAccessible = true
        kotlin.coroutines.intrinsics.suspendCoroutineUninterceptedOrReturn<Any?> { c -> m.invoke(null, host, t, 0.0, false, cb, c) }
    }
}
