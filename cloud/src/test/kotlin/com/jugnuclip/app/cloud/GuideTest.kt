package com.jugnuclip.app.cloud

import com.jugnuclip.app.cloud.admin.AdminAuth
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlinx.serialization.json.*
import java.io.File
import kotlin.test.*

/** App guide: bina maalik ke login kuchh nahi; har screen aur har nishaan sach me maujood; apna video / photo. */
class GuideTest {
    private val admin = AdminAuth("owner@example.com", "owner-pass-12345", "s3cret-session-key-0123456789")
    private val data = kotlin.io.path.createTempDirectory("cloud").toFile().also { File(it, "tools").mkdirs() }
    @AfterTest fun clean() { data.deleteRecursively() }
    private val mp4 = byteArrayOf(0, 0, 0, 24) + "ftypisom".toByteArray() + ByteArray(2000) { it.toByte() }; private val jpg = byteArrayOf(-1, -40, -1, -32) + ByteArray(50)

    @Test fun lockedAndComplete() = testApplication {
        application { cloudModule(data, null, admin = admin) }
        val c = createClient { followRedirects = false }
        for (p in listOf("/api/admin/scripts", "/api/admin/guide", "/api/admin/guide/shot/base", "/api/admin/guide/media/hsl/video")) assertEquals(HttpStatusCode.Unauthorized, c.get(p).status, p)
        for (p in listOf("/guide/guide.json", "/guide/shots/base.webp", "/shots/base.webp")) assertFalse("Vibrance" in c.get(p).bodyAsText() || c.get(p).headers["Content-Type"]?.startsWith("image") == true, p)
        val ck = c.post("/api/admin/login") { setBody("""{"email":"owner@example.com","password":"owner-pass-12345"}""") }.headers.getAll(HttpHeaders.SetCookie)!!.first { it.startsWith("vm_admin=") }.substringBefore(";")
        suspend fun ask(path: String, how: HttpMethod = HttpMethod.Get, more: HttpRequestBuilder.() -> Unit = {}) = c.request(path) { method = how; header(HttpHeaders.Cookie, ck); more() }
        // naye build ke baad purani file: 404 (pehle index.html milta tha aur logout par page khali)
        val js = Regex("/assets/([A-Za-z0-9_-]+\\.js)").find(c.get("/").bodyAsText())!!.groupValues[1]; c.get("/assets/$js").let { assertEquals(HttpStatusCode.OK, it.status); assertTrue(it.headers[HttpHeaders.ContentType]!!.contains("javascript")) }
        assertEquals(HttpStatusCode.NotFound, c.get("/assets/AdminLogin-purani.js").status); assertEquals(HttpStatusCode.OK, c.get("/admin/login").status)
        val sc = Json.parseToJsonElement(ask("/api/admin/scripts").bodyAsText()).jsonObject; assertTrue(sc["scripts"]!!.jsonArray.size > 30); assertFalse("scripts.json" in c.get("/guide/scripts.json").bodyAsText() || "makereel.py" in c.get("/guide/scripts.json").bodyAsText())
        val g = Json.parseToJsonElement(ask("/api/admin/guide").bodyAsText()).jsonObject; val items = g["sections"]!!.jsonArray.flatMap { it.jsonObject["items"]!!.jsonArray }.map { it.jsonObject }
        assertTrue(items.size >= 27); assertEquals(items.size, items.map { it["id"] }.toSet().size); val marks = g["marks"]!!.jsonObject
        fun three(e: JsonElement) = listOf("hi", "hl", "en").forEach { assertTrue(e.jsonObject[it]!!.jsonPrimitive.content.isNotBlank()) }
        for (i in items) {
            three(i["about"]!!); three(i["use"]!!); three(i["on"]!!); val own = i["shot"]!!.jsonPrimitive.content
            val was = i["before"]!!.takeIf { it !is JsonNull }?.jsonPrimitive?.content; val id = i["id"]!!.jsonPrimitive.content; if (id.startsWith("snd-")) assertNull(was, id) else if (!id.startsWith("tl-")) assertNotNull(was, "$id: pehle ki tasveer")
            for (n in listOfNotNull(own, was)) assertEquals(HttpStatusCode.OK, ask("/api/admin/guide/shot/$n").status, n)
            for (s in i["steps"]!!.jsonArray.map { it.jsonObject }) { three(s["text"]!!); val shot = s["shot"]?.jsonPrimitive?.content ?: own; s["mark"]?.let { m -> assertNotNull(marks[shot]!!.jsonObject[m.jsonPrimitive.content], "$own $shot $m") } }
        }
        assertEquals(HttpStatusCode.NotFound, ask("/api/admin/guide/shot/..%2Fguide").status)

        val csrf = Json.parseToJsonElement(ask("/api/admin/me").bodyAsText()).jsonObject["csrf"]!!.jsonPrimitive.content
        assertEquals(HttpStatusCode.Forbidden, ask("/api/admin/guide/media/hsl/video", HttpMethod.Put) { setBody(mp4) }.status, "CSRF bina nahi")
        suspend fun put(path: String, b: ByteArray) = ask("/api/admin/guide/media/$path", HttpMethod.Put) { header("X-CSRF", csrf); setBody(b) }.status
        assertEquals(HttpStatusCode.OK, put("hsl/video", mp4)); assertEquals(HttpStatusCode.OK, put("hsl/photo", jpg)); assertEquals(HttpStatusCode.UnsupportedMediaType, put("hsl/video", "<script>".toByteArray() + ByteArray(90))); assertEquals(HttpStatusCode.UnsupportedMediaType, put("..%2Fx/video", mp4))
        val part = ask("/api/admin/guide/media/hsl/video") { header(HttpHeaders.Range, "bytes=0-99") }; assertEquals(HttpStatusCode.PartialContent, part.status); assertEquals("video/mp4", part.headers[HttpHeaders.ContentType])
        assertEquals(2, Json.parseToJsonElement(ask("/api/admin/guide").bodyAsText()).jsonObject["media"]!!.jsonArray.size); assertEquals(HttpStatusCode.Unauthorized, c.get("/api/admin/guide/media/hsl/video").status)
        assertEquals(HttpStatusCode.OK, ask("/api/admin/guide/media/hsl/video", HttpMethod.Delete) { header("X-CSRF", csrf) }.status); assertEquals(HttpStatusCode.NotFound, ask("/api/admin/guide/media/hsl/video").status)
    }
}
