package com.jugnuclip.app

import com.jugnuclip.app.engine.HttpEngine
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import org.droidhubworld.timeline.host.PreviewClip
import java.net.InetSocketAddress
import kotlin.test.*

/** Lambi clip ka preview aam request ki seema (yahan 400 ms) se zyada chalta hai: beech me tootna nahi chahiye. */
class LongPreviewTest {
    @Test fun soundAndFramesOutliveTheRequestLimit() = runBlocking {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.executor = java.util.concurrent.Executors.newCachedThreadPool()
        val jpeg = byteArrayOf(-1, -40, 1, 2, 3, -1, -39)
        for ((path, body) in listOf("/preview-audio" to ByteArray(4000) { 7 }, "/preview-frames" to jpeg)) server.createContext(path) { x ->
            x.requestBody.readBytes(); x.sendResponseHeaders(200, 0)
            x.responseBody.use { o -> repeat(12) { o.write(body); o.flush(); Thread.sleep(100) } }
        }
        server.start()
        try {
            val engine = HttpEngine("http://127.0.0.1:${server.address.port}", patience = 400)
            var bytes = 0; var parts = 0; var frames = 0
            engine.previewAudio(listOf(PreviewClip("a.mp4", 0.0, 1.0, 600.0, 1.0, 0.0, 0.0)), null, 0.0, emptyList()) { bytes += it.size; parts++ }
            engine.previewFrames("a.mp4", 0.0, 600.0, 1.0) { frames++ }
            assertEquals(48000, bytes); assertTrue(parts > 3, "tukdon me aaye: $parts"); assertEquals(12, frames)
        } finally { server.stop(0) }
    }
}
