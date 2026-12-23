package com.jugnuclip.app.social

import com.jugnuclip.app.engine.HttpEngine
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import io.ktor.client.HttpClient
import io.ktor.client.plugins.*
import io.ktor.http.*
import kotlinx.coroutines.runBlocking
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.InetSocketAddress
import kotlin.random.Random
import kotlin.test.*

/** YouTube, Instagram, Facebook ki jagah apna chhota server: bheje hue bytes wahi hain ya nahi. */
class SocialUploadTest {
    private val file = File.createTempFile("upload", ".mp4").apply { writeBytes(Random(1).nextBytes(9_000_000)); deleteOnExit() }
    private val got = ByteArrayOutputStream()
    private val seen = mutableListOf<String>()
    private var broken = false

    private fun HttpExchange.say(code: Int, body: String = "{}", vararg h: Pair<String, String>) {
        h.forEach { responseHeaders.add(it.first, it.second) }; val b = body.toByteArray(); sendResponseHeaders(code, b.size.toLong().takeIf { it > 0 } ?: -1); responseBody.use { it.write(b) }
    }
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
        createContext("/") { x ->
            val path = x.requestURI.toString(); val body = x.requestBody.readBytes(); val port = address.port
            seen += "${x.requestMethod} ${path.substringBefore('?')}"
            when {
                path.startsWith("/social/youtube/token") -> x.say(200, """{"accounts":[{"kind":"youtube","id":"","name":"YouTube","token":"T"}]}""")
                path.startsWith("/social/meta/token") -> x.say(200, """{"version":"v27.0","accounts":[{"kind":"facebook","id":"9","name":"Page","token":"P"},{"kind":"instagram","id":"77","name":"@me","token":"P"}]}""")
                "uploadType=resumable" in path -> { assertEquals("Bearer T", x.requestHeaders.getFirst("Authorization")); assertTrue("\"privacyStatus\":\"unlisted\"" in String(body)); x.say(200, "", "Location" to "http://127.0.0.1:$port/session") }
                path == "/session" -> {
                    val range = x.requestHeaders.getFirst("Content-Range")
                    if (range.startsWith("bytes */")) x.say(308, "", *(if (got.size() == 0) emptyArray() else arrayOf("Range" to "bytes=0-${got.size() - 1}")))
                    else if (!broken && got.size() > 0) { broken = true; got.write(body, 0, 100_000); x.say(503) }   // beech me tootna: kuch hi pahuncha
                    else { assertEquals(got.size().toLong(), range.removePrefix("bytes ").substringBefore('-').toLong()); got.write(body); if (got.size() == 9_000_000) x.say(200, """{"id":"abc"}""") else x.say(308, "", "Range" to "bytes=0-${got.size() - 1}") }
                }
                path.startsWith("/v27.0/77/media_publish") -> x.say(200, """{"id":"555"}""")
                path.startsWith("/v27.0/77/media") -> { assertTrue("media_type=REELS" in String(body)); x.say(200, """{"id":"box"}""") }
                path.startsWith("/ig-api-upload") || path.startsWith("/video-upload") -> { assertEquals("9000000", x.requestHeaders.getFirst("file_size")); assertEquals("OAuth P", x.requestHeaders.getFirst("Authorization")); got.write(body); x.say(200, """{"success":true}""") }
                path.startsWith("/v27.0/box") -> x.say(200, """{"status_code":"FINISHED"}""")
                path.startsWith("/v27.0/555") -> x.say(200, """{"permalink":"https://www.instagram.com/reel/x"}""")
                path.startsWith("/v27.0/9/video_reels") -> x.say(200, """{"video_id":"42"}""")
                path.startsWith("/v27.0/9/videos") -> { assertTrue(body.size > 9_000_000); x.say(200, """{"id":"43"}""") }
                else -> x.say(400, """{"error":{"message":"bad $path"}}""")
            }
        }
        start()
    }
    private val here = "http://127.0.0.1:${server.address.port}"
    private val upload = SocialUpload(HttpEngine(here), HttpClient { followRedirects = false }.also { c ->
        c.plugin(HttpSend).intercept { r -> r.url.protocol = URLProtocol.HTTP; r.url.host = "127.0.0.1"; r.url.port = server.address.port; execute(r) } })
    @AfterTest fun stop() { server.stop(0); file.delete() }
    private fun same() = assertContentEquals(file.readBytes(), got.toByteArray())

    @Test fun youtubeResumesAfterABreak() = runBlocking {
        val to = upload.accounts(Place.YOUTUBE).single(); var last = 0f
        assertEquals("https://youtu.be/abc", upload.send(file.path, to, Post("T", "d", "unlisted"), 10.0, true) { last = it ?: 0f })
        assertTrue(broken); assertEquals(1f, last); same()
    }

    @Test fun instagramReel() = runBlocking {
        val to = upload.accounts(Place.INSTAGRAM).single(); assertEquals("@me", to.name)
        assertEquals("https://www.instagram.com/reel/x", upload.send(file.path, to, Post("", "caption"), 10.0, true) {}); same()
    }

    @Test fun facebookReelOrVideo() = runBlocking {
        val to = upload.accounts(Place.FACEBOOK).single()
        assertEquals("https://www.facebook.com/reel/42", upload.send(file.path, to, Post("T", "d"), 10.0, true) {}); same()
        assertEquals("https://www.facebook.com/9/videos/43", upload.send(file.path, to, Post("T", "d"), 300.0, true) {})
    }

    @Test fun companyMessageReachesTheUser() = runBlocking {
        val to = SocialAccount(Place.INSTAGRAM, "00", "x", "P", "v27.0")
        assertTrue("bad" in assertFailsWith<SocialError> { upload.send(file.path, to, Post("", ""), 1.0, true) {} }.message!!)
    }
}
