package com.jugnuclip.app.cloud

import com.jugnuclip.app.cloud.projects.ProjectVault
import com.jugnuclip.app.cloud.projects.VaultException
import io.ktor.client.HttpClient
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlinx.serialization.json.*
import java.io.File
import java.security.MessageDigest
import kotlin.test.*

class ProjectsTest {
    private val dir = kotlin.io.path.createTempDirectory("vault").toFile().also { File(it, "tools").mkdirs(); File(it, "tools/doctor.py").writeText("x") }
    @AfterTest fun saaf() { dir.deleteRecursively() }
    private fun sha(b: ByteArray) = MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }
    private fun doc(name: String, vararg parts: ByteArray, base: Long? = null) = buildJsonObject {
        put("name", name); putJsonObject("reel") { put("format", "9:16") }; base?.let { put("base", it) }
        putJsonArray("files") { addJsonObject { put("rel", "input/raw/a.mp4"); put("size", parts.sumOf { it.size }); putJsonArray("parts") { parts.forEach { p -> addJsonObject { put("sha", sha(p)); put("size", p.size) } } } } }
    }
    private fun code(body: () -> Unit) = assertFailsWith<VaultException> { body() }.code

    @Test fun keepsSharesAndSweepsParts() {
        var now = 1_000_000_000_000L
        val v = ProjectVault(File(dir, "p"), 1000) { now }
        val a = ByteArray(300) { 1 }; val b = ByteArray(300) { 2 }
        assertEquals(setOf(sha(a), sha(b)), v.missing("u", mapOf(sha(a) to 300L, sha(b) to 300L)).toSet())
        assertEquals("partsMissing", code { v.put("u", null, doc("Diwali", a), null) })
        assertEquals("bad", code { v.putPart("u", sha(a), b) })
        v.putPart("u", sha(a), a); v.putPart("u", sha(b), b)
        val one = v.put("u", null, doc("Diwali", a, b), null)["id"]!!.jsonPrimitive.content
        val two = v.put("u", null, doc("Holi", b), null)["id"]!!.jsonPrimitive.content
        assertEquals(600, v.list("u")["used"]!!.jsonPrimitive.long)
        // doosra user na dekh sakta hai na hata sakta hai
        assertNull(v.get("w", one)); assertNull(v.part("w", sha(a))); assertFalse(v.delete("w", one)); assertEquals(0, v.list("w")["items"]!!.jsonArray.size)
        // jagah: 600 + 500 > 1000
        assertEquals("cloudFull", code { v.missing("u", mapOf(sha(ByteArray(500)) to 500L)) })
        assertTrue(v.delete("u", one))
        assertNull(v.part("u", sha(a)), "ab kisi ka nahi"); assertNotNull(v.part("u", sha(b)), "Holi ka hai"); assertNotNull(v.get("u", two))
        // adhoora upload: ek ghante baad saaf
        val c = ByteArray(100) { 3 }; v.putPart("u", sha(c), c); File(dir, "p").walk().first { it.name == sha(c) }.setLastModified(now)
        now += 7_200_000; v.put("u", two, doc("Holi", b), 1)
        assertNull(v.part("u", sha(c)))
        v.deleteOwner("u"); assertEquals(0, v.list("u")["used"]!!.jsonPrimitive.long)
    }

    @Test fun otherDeviceChangeIsNotOverwritten() {
        val v = ProjectVault(File(dir, "p"), 1000); val a = ByteArray(10) { 1 }; v.putPart("u", sha(a), a)
        val id = v.put("u", null, doc("X", a), null)["id"]!!.jsonPrimitive.content
        assertEquals(2, v.put("u", id, doc("X", a), 1)["rev"]!!.jsonPrimitive.long)
        assertEquals("changed", code { v.put("u", id, doc("X", a), 1) })
        assertEquals(3, v.put("u", id, doc("X", a), null)["rev"]!!.jsonPrimitive.long)
        assertEquals("bad", code { v.put("u", "../../x", doc("X", a), null) }); assertEquals("notFound", code { v.put("u", "0123456789ab", doc("X", a), null) })
    }

    private suspend fun HttpClient.key(mail: String): String {
        val body = """{"email":"$mail","password":"correct-horse"}"""
        post("/api/auth/signup") { contentType(ContentType.Application.Json); setBody(body) }
        return Regex("vm_[A-Za-z0-9_-]+").find(post("/api/app/key") { contentType(ContentType.Application.Json); setBody(body) }.bodyAsText())!!.value
    }

    @Test fun overHttpOnlyWithLogin() = testApplication {
        application { cloudModule(dir, "adm", apiKeys = setOf("shared"), mailer = null, publicUrl = null, projectBytes = 10_000_000) }
        val key = client.key("a@example.com")
        suspend fun call(m: HttpMethod, path: String, body: ByteArray? = null, k: String? = key) = client.request("/v1/projects$path") { method = m; k?.let { header("X-Api-Key", it) }; body?.let { setBody(it) } }
        assertEquals(HttpStatusCode.Unauthorized, call(HttpMethod.Get, "", k = null).status)
        assertEquals(HttpStatusCode.Forbidden, call(HttpMethod.Get, "", k = "shared").status)
        val a = ByteArray(5000) { it.toByte() }
        assertTrue(sha(a) in call(HttpMethod.Post, "/missing", """{"parts":{"${sha(a)}":5000}}""".toByteArray()).bodyAsText())
        assertEquals(HttpStatusCode.Created, call(HttpMethod.Put, "/parts/${sha(a)}", a).status)
        assertEquals(HttpStatusCode.BadRequest, call(HttpMethod.Put, "/parts/${sha(a)}", ByteArray(ProjectVault.PART + 1)).status)
        val id = Json.parseToJsonElement(call(HttpMethod.Post, "", doc("Diwali", a).toString().toByteArray()).bodyAsText()).jsonObject["id"]!!.jsonPrimitive.content
        assertTrue("Diwali" in call(HttpMethod.Get, "").bodyAsText())
        assertContentEquals(a, call(HttpMethod.Get, "/parts/${sha(a)}").readRawBytes())
        assertEquals(HttpStatusCode.NotFound, call(HttpMethod.Get, "/$id", k = client.key("b@example.com")).status)
        assertEquals(HttpStatusCode.OK, call(HttpMethod.Delete, "/$id").status); assertEquals(HttpStatusCode.NotFound, call(HttpMethod.Get, "/$id").status)
    }

    @Test fun zeroMeansOff() = testApplication {
        application { cloudModule(dir, "adm", mailer = null, publicUrl = null, projectBytes = 0) }
        val key = client.key("a@example.com")
        assertTrue("notSetUp" in client.get("/v1/projects") { header("X-Api-Key", key) }.bodyAsText())
    }
}
