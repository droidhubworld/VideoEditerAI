@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
package com.jugnuclip.app.desk

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import com.jugnuclip.app.*
import com.jugnuclip.app.engine.HttpEngine
import com.jugnuclip.app.i18n.*
import com.jugnuclip.app.ui.screens.TimelineScreen
import com.jugnuclip.app.ui.state.*
import com.sun.net.httpserver.HttpServer
import org.droidhubworld.timeline.host.*
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import java.net.*
import java.util.concurrent.ConcurrentHashMap
import kotlin.test.*

/** Asli TimelineScreen + asli HttpEngine, server nakli: Save, Open recent, Quit. */
class FileMenuTest {
    private val reel = """{"format":"16:9","raw":"/v","music":null,"topic":"x","scenes":[{"video":"/v/a.mp4","duration":4,"lines":[]}]}"""
    private val files = ConcurrentHashMap(mapOf("/p/a/reel.json" to reel, "/p/b/reel.json" to reel))
    @Volatile private var broken = false
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
        executor = java.util.concurrent.Executors.newCachedThreadPool()
        createContext("/") { x ->
            val body = x.requestBody.readBytes().decodeToString()
            val path = x.requestURI.rawQuery.orEmpty().split('&').firstOrNull { it.startsWith("path=") }?.drop(5)?.let { URLDecoder.decode(it, "UTF-8") }.orEmpty()
            val (code, out) = when {
                x.requestURI.path == "/file" && x.requestMethod == "PUT" -> if (broken) 500 to "{\"error\":\"disk full\"}" else { files[path] = body; 200 to "{}" }
                x.requestURI.path == "/file" -> files[path]?.let { 200 to it } ?: (404 to "{\"error\":\"nahi\"}")
                x.requestURI.path == "/my-projects" -> 200 to "[]"
                x.requestURI.path == "/files" -> 200 to """{"path":"/v","parent":null,"items":[{"name":"a.mp4","path":"/v/a.mp4","kind":"video","size":1}]}"""
                x.requestURI.path == "/allow-folder" -> 200 to "{}"
                else -> 404 to "{\"error\":\"nahi\"}"
            }
            val b = out.toByteArray(); x.sendResponseHeaders(code, b.size.toLong()); x.responseBody.use { it.write(b) }
        }
        start()
    }
    private var opened by mutableStateOf("/p/a")
    private var exits = 0
    private var ns = 0L
    private lateinit var scene: ImageComposeScene
    private fun settle(n: Int = 25) = repeat(n) { scene.render(ns); ns += 60_000_000L; Thread.sleep(8) }
    private fun press(k: Key, ctrl: Boolean = false, shift: Boolean = false) { for (t in listOf(KeyEventType.KeyDown, KeyEventType.KeyUp)) scene.sendKeyEvent(KeyEvent(k, t, codePoint = 0, isCtrlPressed = ctrl, isShiftPressed = shift)); settle() }
    private fun click(x: Float, y: Float) { for (t in listOf(PointerEventType.Move, PointerEventType.Press, PointerEventType.Release)) { scene.sendPointerEvent(t, Offset(x, y)); ns += 30_000_000L; scene.render(ns) }; settle() }
    private fun save(n: String) = File("build/shots").apply { mkdirs() }.resolve("$n.png").writeBytes(scene.render(ns).encodeToData(EncodedImageFormat.PNG)!!.bytes)
    private fun check(name: String, ok: Boolean, seen: Any?) { println("RESULT ${if (ok) "ok  " else "FAIL"} $name :: $seen"); if (!ok) fails += "$name :: $seen" }
    private val fails = mutableListOf<String>()

    @Test fun flow() {
        DeskSystem.os = DeskOs.LINUX
        FormMemory.map["editor.autosave"] = "off"; FormMemory.map["desktop.recent"] = "/p/gone\n/p/b"
        QuitGuard.exit = { exits++ }
        val engine = HttpEngine("http://127.0.0.1:${server.address.port}")
        scene = ImageComposeScene(1280, 800, Density(1f)) {
            ProvideStrings(remember { LanguageState() }) { MaterialTheme { Box { TimelineScreen(engine, opened, onBack = {}, onOpenProject = { opened = it }); DesktopToastHost() } } }
        }
        settle(60); save("p2-app")
        press(Key.M)
        check("autosave off: not written", "markers" !in files["/p/a/reel.json"]!!, "")
        QuitGuard.quit(); settle(); check("quit asks", exits == 0, exits); save("p2-quit")
        broken = true; click(740f, 505f); save("p2-quit-broken"); check("save failed: stays open", exits == 0, exits)
        broken = false; click(740f, 505f); check("save and quit", exits == 1 && "markers" in files["/p/a/reel.json"]!!, "$exits ${files["/p/a/reel.json"]}")
        press(Key.S, ctrl = true); save("p2-saved"); check("save says saved", DesktopToast.toString().isNotEmpty(), "")
        press(Key.S, ctrl = true, shift = true); save("p2-saveas"); press(Key.Escape); click(20f, 780f)
        // haal ka project jo ab nahi hai: sandesh, soochi se hata
        click(27f, 18f); scene.sendPointerEvent(PointerEventType.Move, Offset(80f, 104f)); settle(); save("p2-recents"); click(240f, 110f); save("p2-gone")
        check("missing project dropped", "/p/gone" !in FormMemory.map["desktop.recent"]!! && opened == "/p/a", FormMemory.map["desktop.recent"])
        click(27f, 18f); scene.sendPointerEvent(PointerEventType.Move, Offset(80f, 104f)); settle(); click(240f, 110f)
        check("recent opens", opened == "/p/b", opened); settle(); save("p2-opened")
        check("recent order", FormMemory.map["desktop.recent"] == "/p/b\n/p/a", FormMemory.map["desktop.recent"])
        // auto save chalu: bina poochhe save ho kar band
        FormMemory.map["editor.autosave"] = "on"
        scene.close(); server.stop(0)
        assertTrue(fails.isEmpty(), fails.joinToString("\n"))
    }
}
