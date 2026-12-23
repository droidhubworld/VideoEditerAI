@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
package com.jugnuclip.app.desk

import org.droidhubworld.timeline.testkit.*
import org.droidhubworld.timeline.ui.StartPanel
import androidx.compose.runtime.CompositionLocalProvider
import com.jugnuclip.app.ui.components.AppTheme
import com.jugnuclip.app.ui.state.*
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
    @Volatile private var written = ""
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
        executor = java.util.concurrent.Executors.newCachedThreadPool()
        createContext("/") { x ->
            val (code, out) = when (x.requestURI.path) {
                "/file" -> 200 to if (x.requestMethod == "PUT") "{}".also { written = x.requestBody.readBytes().decodeToString() } else reel
                "/my-projects" -> 200 to if (x.requestMethod == "POST") """{"id":"9","name":"Video 1","path":"/p/new","raw":"","createdAt":1,"updatedAt":1}""" else """[{"id":"1","name":"Diwali Vlog","path":"/p/a","raw":"","createdAt":1,"updatedAt":1760000000000},{"id":"2","name":"Holi Shorts","path":"/p/b","raw":"","createdAt":1,"updatedAt":1750000000000}]"""
                "/files" -> 200 to """{"path":"/v","parent":null,"items":[]}"""
                "/cloud-projects" -> 200 to """{"used":734003200,"quota":1073741824,"items":[{"id":"a1","name":"Diwali Vlog","size":524288000,"updatedAt":1760000000000,"rev":2},{"id":"a2","name":"Puja reel","size":209715200,"updatedAt":1750000000000,"rev":1}]}"""
                "/allow-folder" -> 200 to "{}"
                else -> 404 to "{\"error\":\"nahi\"}"
            }
            val b = out.toByteArray(); x.sendResponseHeaders(code, b.size.toLong()); x.responseBody.use { it.write(b) }
        }
        start()
    }

    private fun shot(name: String, act: (TestScene) -> Unit = {}, content: @androidx.compose.runtime.Composable (HttpEngine) -> Unit) = onUi {
        val engine = HttpEngine("http://127.0.0.1:${server.address.port}", null)
        val scene = TestScene(1400, 900) { ProvideStrings(LanguageState().apply { lang = Lang.EN }) { CompositionLocalProvider(LocalSession provides SessionState().apply { loggedIn = true }) { AppTheme { content(engine) } } } }
        repeat(4) { scene.settle(); Thread.sleep(200) }
        act(scene); scene.save(name)
        scene.close(); server.stop(0)
    }

    @Test fun hub() = shot("p9-hub") { HomeScreen(it, onSetup = {}, onOpenProject = {}) }
    @Test fun clouds() = shot("p9-cloud", { it.click(1117f, 70f); repeat(4) { _ -> it.settle(); Thread.sleep(200) } }) { HomeScreen(it, onSetup = {}, onOpenProject = {}) }
    /** Template card: video chuno, project us roop ke saath bane aur editor se sahi panel maanga jaye. */
    @Test fun template() {
        com.jugnuclip.app.timeline.MultiPick.handler = { _, _ -> listOf("/v/a.mp4") }
        var opened = ""
        try {
            shot("p9-template", { it.click(247f, 460f); repeat(10) { _ -> it.settle(); Thread.sleep(200) } }) { HomeScreen(it, onSetup = {}, onQuickEdit = { p -> opened = p }, onOpenProject = {}) }
        } finally { com.jugnuclip.app.timeline.MultiPick.handler = null }
        assertEquals("/p/new", opened)
        assertContains(written, "yellow")
        assertEquals(StartPanel.CAPTIONS, StartPanel.take())
    }

    @Test fun missing() = shot("p9-missing") { TimelineScreen(it, "/p/a") }
}
