package com.jugnuclip.app.cloud

import com.jugnuclip.app.cloud.admin.AdminAuth
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlinx.serialization.json.*
import java.io.File
import kotlin.test.*

/** Editor ke test: guide ka har option maujood, har screen aur nishaan sach me; nateeja, likhi baat aur tasveer sirf maalik ke liye. */
class EditorTestsTest {
    private val admin = AdminAuth("owner@example.com", "owner-pass-12345", "s3cret-session-key-0123456789")
    private val data = kotlin.io.path.createTempDirectory("cloud").toFile().also { File(it, "tools").mkdirs() }
    @AfterTest fun clean() { data.deleteRecursively() }
    private val jpg = byteArrayOf(-1, -40, -1, -32) + ByteArray(50)

    @Test fun resultsAndPictures() = testApplication {
        application { cloudModule(data, null, admin = admin) }
        val c = createClient { followRedirects = false }
        for (p in listOf("/api/admin/tests", "/api/admin/tests/pics/hsl.0123abcd.jpg")) assertEquals(HttpStatusCode.Unauthorized, c.get(p).status, p)
        val ck = c.post("/api/admin/login") { setBody("""{"email":"owner@example.com","password":"owner-pass-12345"}""") }.headers.getAll(HttpHeaders.SetCookie)!!.first { it.startsWith("vm_admin=") }.substringBefore(";")
        suspend fun ask(path: String, how: HttpMethod = HttpMethod.Get, more: HttpRequestBuilder.() -> Unit = {}) = c.request(path) { method = how; header(HttpHeaders.Cookie, ck); more() }
        suspend fun all() = Json.parseToJsonElement(ask("/api/admin/tests").bodyAsText()).jsonObject
        fun JsonObject.s(k: String) = getValue(k).jsonPrimitive.content

        val t = all(); val cases = t["groups"]!!.jsonArray.flatMap { it.jsonObject["cases"]!!.jsonArray }.map { it.jsonObject }; val ids = cases.map { it.s("id") }; assertEquals(ids.size, ids.toSet().size)
        val guide = Json.parseToJsonElement(ask("/api/admin/guide").bodyAsText()).jsonObject["sections"]!!.jsonArray.flatMap { it.jsonObject["items"]!!.jsonArray }.map { it.jsonObject.s("id") }
        assertEquals(emptySet(), guide.toSet() - ids.toSet(), "guide ka option jiska test nahi: python3 scripts/editor_tests.py"); val marks = t["marks"]!!.jsonObject; val shots = mutableSetOf<String>()
        for (x in cases) {
            fun two(e: JsonElement) = listOf("hi", "en").forEach { assertTrue(e.jsonObject.s(it).isNotBlank(), x.s("id")) }
            listOf("name", "where", "expect").forEach { two(x[it]!!) }; val steps = x["steps"]!!.jsonArray.map { it.jsonObject }; assertTrue(steps.isNotEmpty())
            for (s in steps) { two(s["text"]!!); s["shot"]?.let { shots += it.jsonPrimitive.content }; s["mark"]?.let { m -> assertNotNull(marks[s.s("shot")]!!.jsonObject[m.jsonPrimitive.content], x.s("id")) } }
        }
        for (n in shots) assertEquals(HttpStatusCode.OK, ask("/api/admin/guide/shot/$n").status, n)

        val csrf = Json.parseToJsonElement(ask("/api/admin/me").bodyAsText()).jsonObject.s("csrf")
        suspend fun save(id: String, body: String) = ask("/api/admin/tests/$id", HttpMethod.Put) { header("X-CSRF", csrf); setBody(body) }.status
        assertEquals(HttpStatusCode.Forbidden, ask("/api/admin/tests/hsl", HttpMethod.Put) { setBody("{}") }.status)
        assertEquals(HttpStatusCode.OK, save("hsl", """{"status":"bad","note":"रंग नहीं बदला","device":"CPH2467"}"""))
        assertEquals(HttpStatusCode.BadRequest, save("hsl", """{"status":"kuchh"}""")); assertEquals(HttpStatusCode.BadRequest, save("nahi-hai", """{"status":"ok"}""")); assertEquals(HttpStatusCode.BadRequest, save("hsl", "kachra"))
        suspend fun pic(id: String, b: ByteArray) = ask("/api/admin/tests/$id/pics", HttpMethod.Post) { header("X-CSRF", csrf); setBody(b) }
        val first = pic("hsl", jpg); assertEquals(HttpStatusCode.OK, first.status); val name = Json.parseToJsonElement(first.bodyAsText()).jsonObject.s("name")
        assertEquals(HttpStatusCode.UnsupportedMediaType, pic("hsl", "<script>".toByteArray() + ByteArray(90)).status); assertEquals(HttpStatusCode.UnsupportedMediaType, pic("nahi-hai", jpg).status); assertEquals(HttpStatusCode.OK, pic("hsl", jpg).status)
        val r = all()["results"]!!.jsonArray.single().jsonObject; assertEquals("bad", r.s("status")); assertEquals("रंग नहीं बदला", r.s("note")); assertEquals(2, r["pics"]!!.jsonArray.size)
        ask("/api/admin/tests/pics/$name").let { assertEquals(HttpStatusCode.OK, it.status); assertEquals("image/jpeg", it.headers[HttpHeaders.ContentType]) }; assertEquals(HttpStatusCode.Unauthorized, c.get("/api/admin/tests/pics/$name").status)
        assertEquals(HttpStatusCode.NotFound, ask("/api/admin/tests/pics/..%2Fhsl.json").status); assertEquals(HttpStatusCode.Forbidden, ask("/api/admin/tests/pics/$name", HttpMethod.Delete).status)
        assertEquals(HttpStatusCode.OK, ask("/api/admin/tests/pics/$name", HttpMethod.Delete) { header("X-CSRF", csrf) }.status); assertEquals(HttpStatusCode.NotFound, ask("/api/admin/tests/pics/$name").status)
        repeat(11) { pic("hsl", jpg) }; assertEquals(HttpStatusCode.Conflict, pic("hsl", jpg).status, "ek test par 12 tasveerein")

        // kisi test se alag bug / sujhaav
        val url = "/api/admin/tests/reports"; suspend fun report(path: String, how: HttpMethod, body: String?) = ask(path, how) { header("X-CSRF", csrf); body?.let { setBody(it) } }
        assertEquals(HttpStatusCode.Forbidden, ask(url, HttpMethod.Post) { setBody("""{"kind":"bug","name":"x"}""") }.status)
        for (b in listOf("""{"kind":"bug","name":" "}""", """{"kind":"kuchh","name":"x"}""", """{"kind":"bug","name":"x","group":"kahin"}""", """{"kind":"bug","name":"x","status":"bad"}""", "kachra")) assertEquals(HttpStatusCode.BadRequest, report(url, HttpMethod.Post, b).status, b)
        val id = Json.parseToJsonElement(report(url, HttpMethod.Post, """{"kind":"bug","name":"Play अटकता है","note":"दूसरी clip पर","group":"timeline"}""").bodyAsText()).jsonObject.s("id")
        assertEquals(HttpStatusCode.OK, pic(id, jpg).status); assertEquals(HttpStatusCode.OK, report("$url/$id", HttpMethod.Put, """{"kind":"idea","name":"Play","status":"retest"}""").status)
        val mine = all().let { assertEquals(1, it["results"]!!.jsonArray.size); it["reports"]!!.jsonArray.single().jsonObject }; assertEquals("idea", mine.s("kind")); assertEquals("retest", mine.s("status")); val own = mine["pics"]!!.jsonArray.single().jsonPrimitive.content
        assertEquals(HttpStatusCode.BadRequest, report("$url/my-00000000", HttpMethod.Put, """{"kind":"bug","name":"x"}""").status); assertEquals(HttpStatusCode.NotFound, report("$url/hsl", HttpMethod.Delete, null).status)
        assertEquals(HttpStatusCode.OK, report("$url/$id", HttpMethod.Delete, null).status); assertEquals(HttpStatusCode.NotFound, ask("/api/admin/tests/pics/$own").status); assertEquals(0, all()["reports"]!!.jsonArray.size); assertEquals(1, all()["results"]!!.jsonArray.size)
    }
}
