@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
package com.jugnuclip.app.desk

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import com.jugnuclip.app.engine.HttpEngine
import com.jugnuclip.app.i18n.*
import com.jugnuclip.app.ui.screens.HomeScreen
import com.jugnuclip.app.ui.screens.TimelineScreen
import com.sun.net.httpserver.HttpServer
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import java.net.InetSocketAddress
import kotlin.test.*

/** Phase 9: desktop Home (Project Hub) aur "file nahi mili" dialog, nakli server ke saath. */
class HubTest {
    private val reel = """{"format":"16:9","raw":"/v","music":null,"topic":"x","scenes":[{"video":"/v/gone.mp4","duration":4,"lines":[]}]}"""
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
        executor = java.util.concurrent.Executors.newCachedThreadPool()
        createContext("/") { x ->
            val (code, out) = when (x.requestURI.path) {
                "/file" -> 200 to reel
                "/my-projects" -> 200 to """[{"id":"1","name":"Diwali Vlog","path":"/p/a","raw":"","createdAt":1,"updatedAt":1760000000000},{"id":"2","name":"Holi Shorts","path":"/p/b","raw":"","createdAt":1,"updatedAt":1750000000000}]"""
                "/files" -> 200 to """{"path":"/v","parent":null,"items":[]}"""
                "/allow-folder" -> 200 to "{}"
                else -> 404 to "{\"error\":\"nahi\"}"
            }
            val b = out.toByteArray(); x.sendResponseHeaders(code, b.size.toLong()); x.responseBody.use { it.write(b) }
        }
        start()
    }

    private fun shot(name: String, content: @androidx.compose.runtime.Composable (HttpEngine) -> Unit) {
        val engine = HttpEngine("http://127.0.0.1:${server.address.port}", null)
        var ns = 0L
        val scene = ImageComposeScene(1400, 900, Density(1f)) { ProvideStrings(LanguageState().apply { lang = Lang.EN }) { MaterialTheme { content(engine) } } }
        repeat(60) { scene.render(ns); ns += 60_000_000L; Thread.sleep(20) }
        File("build/shots").apply { mkdirs() }.resolve("$name.png").writeBytes(scene.render(ns).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        scene.close(); server.stop(0)
    }

    @Test fun hub() = shot("p9-hub") { HomeScreen(it, onSetup = {}, onOpenProject = {}) }
    @Test fun missing() = shot("p9-missing") { TimelineScreen(it, "/p/a") }
}
