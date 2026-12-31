package com.jugnuclip.app.cloud

import com.jugnuclip.app.cloud.admin.AdminAuth
import com.jugnuclip.app.cloud.platform.RoadmapStore
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlinx.serialization.json.*
import java.io.File
import kotlin.test.*

/** "Aage ka kaam": suchi poori, haal bacha rahe, apna kaam jude aur hate, sab sirf maalik ke liye. */
class RoadmapTest {
    private val admin = AdminAuth("owner@example.com", "owner-pass-12345", "s3cret-session-key-0123456789")
    private val data = kotlin.io.path.createTempDirectory("cloud").toFile().also { File(it, "tools").mkdirs() }
    @AfterTest fun clean() { data.deleteRecursively() }
    private fun JsonObject.s(k: String) = getValue(k).jsonPrimitive.content

    @Test fun trackAndAdd() = testApplication {
        application { cloudModule(data, null, admin = admin) }
        val c = createClient { followRedirects = false }; val url = "/api/admin/roadmap"
        assertEquals(HttpStatusCode.Unauthorized, c.get(url).status)
        val ck = c.post("/api/admin/login") { setBody("""{"email":"owner@example.com","password":"owner-pass-12345"}""") }.headers.getAll(HttpHeaders.SetCookie)!!.first { it.startsWith("vm_admin=") }.substringBefore(";")
        suspend fun ask(path: String, how: HttpMethod = HttpMethod.Get, token: String? = null, body: String? = null) = c.request(path) { method = how; header(HttpHeaders.Cookie, ck); token?.let { header("X-CSRF", it) }; body?.let { setBody(it) } }
        suspend fun all() = Json.parseToJsonElement(ask(url).bodyAsText()).jsonObject
        suspend fun one(id: String) = all()["items"]!!.jsonArray.map { it.jsonObject }.firstOrNull { it.s("id") == id }
        val csrf = Json.parseToJsonElement(ask("/api/admin/me").bodyAsText()).jsonObject.s("csrf")

        val first = all(); val areas = first["areas"]!!.jsonArray.map { it.jsonObject.s("id") }; val items = first["items"]!!.jsonArray.map { it.jsonObject }
        assertEquals(items.size, items.map { it.s("id") }.toSet().size)
        for (x in items) { assertTrue(x.s("area") in areas && x.s("status") in RoadmapStore.STATUSES && x.s("first").toInt() in 1..3, x.s("id")); for (k in listOf("name", "about")) for (l in listOf("hi", "en")) assertTrue(x[k]!!.jsonObject.s(l).isNotBlank(), x.s("id")) }

        assertEquals(HttpStatusCode.Forbidden, ask("$url/cap-sync", HttpMethod.Put, null, """{"status":"doing","first":1}""").status)
        assertEquals(HttpStatusCode.OK, ask("$url/cap-sync", HttpMethod.Put, csrf, """{"status":"doing","first":2,"note":"पहले यह"}""").status)
        one("cap-sync")!!.let { assertEquals("doing", it.s("status")); assertEquals("2", it.s("first")); assertEquals("पहले यह", it.s("note")) }
        for ((id, b) in listOf("cap-sync" to """{"status":"kuchh","first":1}""", "cap-sync" to """{"status":"done","first":9}""", "nahi-hai" to """{"status":"done","first":1}""", "cap-sync" to "kachra")) assertEquals(HttpStatusCode.BadRequest, ask("$url/$id", HttpMethod.Put, csrf, b).status)

        assertEquals(HttpStatusCode.BadRequest, ask(url, HttpMethod.Post, csrf, """{"name":" ","area":"edit","first":1}""").status); assertEquals(HttpStatusCode.BadRequest, ask(url, HttpMethod.Post, csrf, """{"name":"x","area":"kahin","first":1}""").status)
        val id = Json.parseToJsonElement(ask(url, HttpMethod.Post, csrf, """{"name":"नया काम","about":"छोटा विवरण","area":"edit","first":1}""").bodyAsText()).jsonObject.s("id")
        assertEquals("next", one(id)!!.s("status")); assertEquals("true", one(id)!!.s("own")); assertEquals("doing", one("cap-sync")!!.s("status"))
        assertEquals(HttpStatusCode.OK, ask("$url/$id", HttpMethod.Put, csrf, """{"status":"done","first":1}""").status); assertEquals("done", one(id)!!.s("status"))
        assertEquals(HttpStatusCode.NotFound, ask("$url/cap-sync", HttpMethod.Delete, csrf).status, "suchi ka kaam nahi hatta"); assertEquals(HttpStatusCode.OK, ask("$url/$id", HttpMethod.Delete, csrf).status); assertNull(one(id))
    }

    @Test fun newBuildWins() {
        val f = File(data, "roadmap.json")
        f.writeText("""{"marks":{"cap-sync":{"status":"no","first":3,"note":"baat","base":"kabhi-ka","at":5}},"own":[]}""")
        RoadmapStore(f).items().first { it.s("id") == "cap-sync" }.let { assertNotEquals("no", it.s("status")); assertEquals("baat", it.s("note")) }
    }
}
