@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
package org.droidhubworld.timeline.testkit

import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Runnable
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import java.lang.reflect.InvocationTargetException
import java.util.concurrent.ConcurrentLinkedQueue
import javax.swing.SwingUtilities
import kotlin.coroutines.CoroutineContext
import kotlin.test.assertEquals

/** Tests ka saanjha saaman: :timeline aur :app:shared dono ke jvmTest isi folder ko padhte hain (build.gradle.kts). */

/** App ki tarah ek hi UI thread: peeche ke kaam lautkar agle frame me chalte hain (ImageComposeScene ka apna tareeqa unhe kisi bhi thread par chala deta hai). */
internal class FrameThread : CoroutineDispatcher() {
    private val waiting = ConcurrentLinkedQueue<Runnable>()
    override fun dispatch(context: CoroutineContext, block: Runnable) { waiting += block }
    fun run() { repeat(waiting.size) { waiting.poll()?.run() } }
}

/**
 * Poora test AWT ke UI thread par. Compose state badalne ki khabar usi thread par bhejta hai; test doosre thread par ho to
 * dono ek saath layout chhute hain aur "LayoutNode not found in RectList" aata hai. App me dono hamesha ek hi thread hain.
 */
internal fun <T> onUi(body: () -> T): T {
    if (SwingUtilities.isEventDispatchThread()) return body()
    var out: Result<T>? = null
    try { SwingUtilities.invokeAndWait { out = runCatching(body) } } catch (e: InvocationTargetException) { throw e.targetException }
    return out!!.getOrThrow()
}

/** build/shots/<naam>.png */
internal fun shot(scene: ImageComposeScene, ns: Long, name: String) =
    File("build/shots").apply { mkdirs() }.resolve("$name.png").writeBytes(scene.render(ns).encodeToData(EncodedImageFormat.PNG)!!.bytes)

/** Bina window ki screen: dabao, khiskao, tasveer lo. `onUi { }` ke andar banao aur chalao. */
internal class TestScene(w: Int, h: Int, density: Float = 1f, content: @Composable () -> Unit) {
    private val ui = FrameThread()
    val scene = ImageComposeScene(w, h, Density(density), coroutineContext = ui) { content() }
    private var ns = 0L
    private fun frame() { ui.run(); scene.render(ns) }
    fun settle(n: Int = 15) = repeat(n) { frame(); ns += 60_000_000L; Thread.sleep(4) }
    fun move(x: Float, y: Float) { scene.sendPointerEvent(PointerEventType.Move, Offset(x, y)); settle() }
    fun press(k: Key, ctrl: Boolean = false, shift: Boolean = false) {
        for (t in listOf(KeyEventType.KeyDown, KeyEventType.KeyUp)) scene.sendKeyEvent(KeyEvent(k, t, codePoint = 0, isCtrlPressed = ctrl, isShiftPressed = shift))
        settle()
    }
    fun click(x: Float, y: Float) {
        for (t in listOf(PointerEventType.Move, PointerEventType.Press, PointerEventType.Release)) { scene.sendPointerEvent(t, Offset(x, y)); ns += 30_000_000L; frame() }
        settle()
    }
    fun wheel(x: Float, y: Float, dx: Float) {
        scene.sendPointerEvent(PointerEventType.Move, Offset(x, y)); scene.sendPointerEvent(PointerEventType.Scroll, Offset(x, y), scrollDelta = Offset(dx, 0f))
        ns += 30_000_000L; settle()
    }
    fun save(name: String) = shot(scene, ns, name)
    fun close() = scene.close()
}

/** Popup ka gol ✕ (x, y) par dabao: theek ek baar band ho. Tasveer popup-<naam>.png */
internal fun closes(name: String, w: Int, h: Int, x: Float, y: Float, body: @Composable (() -> Unit) -> Unit) = onUi {
    var closed = 0
    val scene = TestScene(w, h) { body { closed++ } }
    try {
        scene.settle(20); scene.save("popup-$name"); scene.click(x, y)
        assertEquals(1, closed, name)
    } finally { scene.close() }
}
