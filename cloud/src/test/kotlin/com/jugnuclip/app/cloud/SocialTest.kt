package com.jugnuclip.app.cloud

import com.jugnuclip.app.cloud.social.*
import io.ktor.client.HttpClient
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlinx.serialization.json.*
import java.io.File
import kotlin.test.*

class SocialTest {
    private fun data() = kotlin.io.path.createTempDirectory("cloud").toFile().also { File(it, "tools").mkdirs(); File(it, "tools/doctor.py").writeText("x") }
    private val calls = mutableListOf<String>()
    private val fake: Fetch = { method, url, body ->
        calls += "$method ${url.substringBefore('?')} ${body?.get("grant_type").orEmpty()}"
        200 to when {
            "revoke" in url -> "{}"
            body?.get("grant_type") == "authorization_code" -> """{"access_token":"a","refresh_token":"REFRESH"}"""
            body?.get("grant_type") == "refresh_token" -> if (body["refresh_token"] == "REFRESH") """{"access_token":"SHORT"}""" else "{}"
            "/me/accounts" in url -> """{"data":[{"id":"9","name":"Page","access_token":"PT","instagram_business_account":{"id":"77","username":"me"}},{"id":"8","name":"Other","access_token":"PO"}]}"""
            else -> """{"access_token":"user"}"""
        }
    }
    private val store = MemorySocialStore()
    private fun social(key: String? = "0123456789012345678901234567") =
        Social(listOf(YouTubeProvider("cid", "csecret", fake), MetaProvider("aid", "asecret", fetch = fake)), store, key?.let(::Sealed), "https://jugnu.example")
    private suspend fun HttpClient.key(mail: String): String {
        val body = """{"email":"$mail","password":"correct-horse"}"""
        post("/api/auth/signup") { contentType(ContentType.Application.Json); setBody(body) }
        return Regex("vm_[A-Za-z0-9_-]+").find(post("/api/app/key") { contentType(ContentType.Application.Json); setBody(body) }.bodyAsText())!!.value
    }
    private suspend fun HttpResponse.obj() = Json.parseToJsonElement(bodyAsText()).jsonObject
    private fun JsonObject.s(k: String) = this[k]!!.jsonPrimitive.content

    @Test fun connectUseAndRemove() = testApplication {
        application { cloudModule(data(), "adm", mailer = null, publicUrl = "https://jugnu.example", social = social()) }
        val c = createClient { followRedirects = false }
        val key = c.key("a@example.com"); val other = c.key("b@example.com")
        suspend fun call(m: HttpMethod, path: String, k: String = key) = c.request("/v1/social$path") { method = m; header("X-Api-Key", k) }

        assertEquals("false", call(HttpMethod.Get, "").obj()["youtube"]!!.jsonObject.s("connected"))
        assertEquals("notConnected", call(HttpMethod.Post, "/youtube/token").obj().s("error"))
        val go = call(HttpMethod.Post, "/youtube/start").obj().s("url").removePrefix("https://jugnu.example")
        val page = c.get(go); val html = page.bodyAsText()
        assertTrue("a@example.com" in html && "accounts.google.com" in html); assertFalse("csecret" in html)
        val state = go.substringAfter("state="); val cookie = page.headers["Set-Cookie"]!!.substringBefore(";")
        // doosre browser se (cookie nahi) nahi judta
        assertEquals(HttpStatusCode.Gone, c.get("/social/youtube/callback?code=x&state=$state").status)
        assertEquals(HttpStatusCode.OK, c.get("/social/youtube/callback?code=x&state=$state") { header("Cookie", cookie) }.status)
        // ek link ek hi baar
        assertEquals(HttpStatusCode.Gone, c.get("/social/youtube/callback?code=x&state=$state") { header("Cookie", cookie) }.status)
        assertEquals("true", call(HttpMethod.Get, "").obj()["youtube"]!!.jsonObject.s("connected"))
        assertEquals("false", call(HttpMethod.Get, "", other).obj()["youtube"]!!.jsonObject.s("connected"))
        assertEquals("SHORT", call(HttpMethod.Post, "/youtube/token").obj()["accounts"]!!.jsonArray[0].jsonObject.s("token"))
        call(HttpMethod.Delete, "/youtube")
        assertTrue(calls.any { "revoke" in it })
        assertEquals(HttpStatusCode.NotFound, call(HttpMethod.Post, "/youtube/token").status)
    }

    @Test fun metaGivesPagesAndInstagram() {
        val link = MetaProvider("aid", "asecret", fetch = fake).connect("code", "https://x/callback")
        assertEquals(listOf("facebook:9:PT", "instagram:77:PT", "facebook:8:PO"), link["accounts"]!!.jsonArray.map { it.jsonObject.run { "${s("kind")}:${s("id")}:${s("token")}" } })
    }

    @Test fun storedLinksAreSealed() {
        val s = social(); val p = s.provider("youtube")!!
        s.save("u1", p, buildJsonObject { put("refresh", "REFRESH") })
        val raw = store.get("u1", "youtube")!!
        assertFalse("REFRESH" in raw); assertEquals("REFRESH", s.link("u1", p)!!.s("refresh"))
        store.put("u2", "youtube", raw)   // kisi aur ke naam par nahi khulta
        assertNull(s.link("u2", p))
        assertNull(social("another-key-another-key-another").link("u1", p))
    }

    @Test fun offWithoutKeys() = testApplication {
        application { cloudModule(data(), "adm", mailer = null, publicUrl = "https://jugnu.example", social = social(null)) }
        val key = client.key("a@example.com")
        assertEquals("false", client.get("/v1/social") { header("X-Api-Key", key) }.obj()["youtube"]!!.jsonObject.s("ready"))
        assertEquals(HttpStatusCode.NotFound, client.post("/v1/social/youtube/start") { header("X-Api-Key", key) }.status)
    }
}
