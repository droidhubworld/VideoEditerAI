package com.jugnuclip.app.desk

import com.jugnuclip.app.engine.HttpEngine
import com.jugnuclip.app.timeline.AppTimelineHost
import com.jugnuclip.app.timeline.missingMedia
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import org.droidhubworld.timeline.model.Clip
import org.droidhubworld.timeline.model.Timeline
import java.net.InetSocketAddress
import kotlin.test.*

/** App ke apne sound (private folder) ko "khoya hua" nahi batana; sach me gayab file batani hai. */
class MissingMediaTest {
    @Test fun appSoundIsNotMissing() = runBlocking {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/") { x ->
                val private = x.requestURI.query.orEmpty().contains("sounds")
                val (code, out) = when (x.requestURI.path) {
                    "/sounds" -> 200 to """[{"path":"/app/sounds/Boom.wav","kind":"impact","seconds":1.0}]"""
                    "/allow-folder" -> (if (private) 400 else 200) to "{}"
                    "/files" -> if (private) 400 to """{"error":"bahar"}""" else 200 to """{"path":"/v","parent":null,"items":[]}"""
                    else -> 404 to "{}"
                }
                val b = out.toByteArray(); x.sendResponseHeaders(code, b.size.toLong()); x.responseBody.use { it.write(b) }
            }
            start()
        }
        try {
            val engine = HttpEngine("http://127.0.0.1:${server.address.port}", null)
            val t = Timeline(clips = listOf(Clip("/app/sounds/Boom.wav"), Clip("/v/gone.mp4")))
            assertEquals(listOf("/v/gone.mp4"), missingMedia(engine, AppTimelineHost(engine, "/p"), t))
        } finally { server.stop(0) }
    }
}
