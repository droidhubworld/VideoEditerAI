package org.droidhubworld.videomaker.cloud

import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.*

class CloudAppTest {
    private fun data(): File = createTempDirectory("cloud").toFile().also {
        File(it, "tools/textanim").mkdirs()
        File(it, "tools/doctor.py").writeText("print('hi')")
        File(it, "tools/textanim/card.html").writeText("<html/>")
        File(it, "tools/bg_keywords.json").writeText("""{"rules":[],"roles":{}}""")
        File(it, "secret.txt").writeText("no")
    }

    private val good = """{"installId":"abcd-1234-efgh","rule":{"words":["मंदिर","temple"],"bg":"मंदिर का शॉट","en":"a temple","speed":0.8,"motion":"in"}}"""

    @Test fun manifestListsFilesWithHashAndStableVersion() = testApplication {
        val d = data(); application { cloudModule(d, null) }
        val a = client.get("/v1/manifest").bodyAsText(); val b = client.get("/v1/manifest").bodyAsText()
        assertEquals(a, b)
        assertTrue(a.contains("textanim/card.html") && a.contains("doctor.py") && a.contains("sha256"))
        File(d, "tools/doctor.py").writeText("print('v2')")
        assertNotEquals(a, client.get("/v1/manifest").bodyAsText())
    }

    @Test fun downloadsFileButNotOutsideTools() = testApplication {
        application { cloudModule(data(), null) }
        assertEquals("print('hi')", client.get("/v1/tools/doctor.py").bodyAsText())
        assertEquals("<html/>", client.get("/v1/tools/textanim/card.html").bodyAsText())
        assertEquals(HttpStatusCode.NotFound, client.get("/v1/tools/../secret.txt").status)
        assertEquals(HttpStatusCode.NotFound, client.get("/v1/tools/%2e%2e/secret.txt").status)
    }

    @Test fun archOverlayAndModels() = testApplication {
        val d = data()
        File(d, "tools-arm64").mkdirs(); File(d, "tools-arm64/doctor.py").writeText("arm")
        File(d, "tools-arm64/text2reel.py").writeText("stub")
        File(d, "models/whisper").mkdirs(); File(d, "models/whisper/small.pt").writeText("W")
        File(d, "models/clip/m").mkdirs(); File(d, "models/clip/m/w.bin").writeText("C")
        application { cloudModule(d, null) }
        val plain = client.get("/v1/manifest").bodyAsText()
        assertFalse(plain.contains("text2reel.py")) // arch na do to compile wali files nahi
        val arm = client.get("/v1/manifest?arch=arm64").bodyAsText()
        assertTrue(arm.contains("text2reel.py") && arm.contains("models/whisper/small.pt"))
        assertTrue(arm.contains("\"group\":\"clip\"") && arm.contains("\"group\":\"models\""))
        assertEquals("arm", client.get("/v1/tools/doctor.py?arch=arm64").bodyAsText()) // arch wali file jeetti hai
        assertEquals("print('hi')", client.get("/v1/tools/doctor.py").bodyAsText())
        assertEquals("W", client.get("/v1/tools/models/whisper/small.pt").bodyAsText())
        assertEquals(HttpStatusCode.NotFound, client.get("/v1/tools/models/../secret.txt").status)
        assertFalse(client.get("/v1/manifest?arch=../x").bodyAsText().contains("text2reel.py")) // galat arch chhoda jata hai
    }

    @Test fun mirrorKeepsBackupAndManifestShowsUpstream() {
        val d = data()
        val body = "weights"; val sha = java.security.MessageDigest.getInstance("SHA-256").digest(body.toByteArray()).joinToString("") { "%02x".format(it) }
        File(d, "models/whisper").mkdirs(); File(d, "models/whisper/small.pt").writeText(body)
        File(d, "models.json").writeText("""{"models":[{"path":"models/whisper/small.pt","url":"https://example.invalid/small.pt","sha256":"$sha"},
          {"path":"models/../../escape.bin","url":"https://example.invalid/x","sha256":"00"}]}""")
        val m = org.droidhubworld.videomaker.cloud.mirror.Mirror(d)
        val r = m.sync()
        assertEquals("theek", r["models/whisper/small.pt"])           // sahi copy ko chheda nahi
        assertEquals("galat path", r["models/../../escape.bin"])       // data folder ke bahar kuch nahi likhta
        File(d, "models/whisper/small.pt").writeText("corrupt")
        assertTrue(m.sync()["models/whisper/small.pt"]!!.startsWith("fail")) // kharab copy -> utarne ki koshish (yahan source nahi, isliye fail)
        assertFalse(File(d, "../escape.bin").exists())
    }

    @Test fun manifestCarriesUpstreamUrl() = testApplication {
        val d = data(); File(d, "models/whisper").mkdirs(); File(d, "models/whisper/small.pt").writeText("w")
        File(d, "models.json").writeText("""{"models":[{"path":"models/whisper/small.pt","url":"https://example.invalid/small.pt","sha256":"x"}]}""")
        application { cloudModule(d, null) }
        assertTrue(client.get("/v1/manifest").bodyAsText().contains("\"upstream\":\"https://example.invalid/small.pt\""))
    }

    @Test fun manifestAndKeywordsAreSignedAndTamperProof() = testApplication {
        val kp = java.security.KeyPairGenerator.getInstance("Ed25519").generateKeyPair()
        val signer = org.droidhubworld.videomaker.cloud.signing.Signer(kp.private)
        application { cloudModule(data(), null, signer = signer) }
        fun ok(body: String, sig: String?) = sig != null && java.security.Signature.getInstance("Ed25519").run {
            initVerify(kp.public); update(body.toByteArray()); verify(java.util.Base64.getDecoder().decode(sig)) }
        val r = client.get("/v1/manifest?arch=arm64"); val body = r.bodyAsText()
        assertTrue(ok(body, r.headers["X-Signature"]))
        assertFalse(ok(body.replace("doctor.py", "evil.py"), r.headers["X-Signature"])) // badla hua manifest pakda jata hai
        assertTrue(body.contains("\"issuedAt\""))
        assertEquals(body, client.get("/v1/manifest?arch=arm64").bodyAsText()) // bina badlaav ke issuedAt wahi
        val k = client.get("/v1/keywords"); assertTrue(ok(k.bodyAsText(), k.headers["X-Signature"]))
    }

    @Test fun keywordsEtag() = testApplication {
        application { cloudModule(data(), null) }
        val r = client.get("/v1/keywords"); assertEquals(HttpStatusCode.OK, r.status)
        val etag = r.headers[HttpHeaders.ETag]!!
        assertEquals(HttpStatusCode.NotModified, client.get("/v1/keywords") { header(HttpHeaders.IfNoneMatch, etag) }.status)
    }

    @Test fun suggestRecordedAndAggregatedForAdminOnly() = testApplication {
        application { cloudModule(data(), "adm") }
        val r = client.post("/v1/keywords/suggest") { setBody(good) }
        assertEquals(HttpStatusCode.Created, r.status)
        client.post("/v1/keywords/suggest") { setBody(good.replace("abcd-1234-efgh", "zzzz-9999-yyyy")) }
        assertEquals(HttpStatusCode.Unauthorized, client.get("/v1/keywords/suggestions").status)
        val agg = client.get("/v1/keywords/suggestions") { header("X-Admin-Token", "adm") }.bodyAsText()
        assertTrue(agg.contains("\"word\":\"temple\"") && agg.contains("\"installs\":2"), agg)
    }

    @Test fun badSuggestionsRejected() = testApplication {
        application { cloudModule(data(), null) }
        suspend fun code(b: String) = client.post("/v1/keywords/suggest") { setBody(b) }.status
        assertEquals(HttpStatusCode.BadRequest, code("nope"))
        assertEquals(HttpStatusCode.BadRequest, code(good.replace("abcd-1234-efgh", "x")))
        assertEquals(HttpStatusCode.BadRequest, code(good.replace("\"motion\":\"in\"", "\"motion\":\"spin\"")))
        assertEquals(HttpStatusCode.BadRequest, code(good.replace("\"words\":[\"मंदिर\",\"temple\"]", "\"words\":[]")))
        assertEquals(HttpStatusCode.BadRequest, code(good.replace("0.8", "9")))
    }

    @Test fun apiKeyRequiredWhenConfigured() = testApplication {
        application { cloudModule(data(), "adm", apiKeys = setOf("key-1")) }
        assertEquals(HttpStatusCode.OK, client.get("/v1/health").status)
        assertEquals(HttpStatusCode.Unauthorized, client.get("/v1/manifest").status)
        assertEquals(HttpStatusCode.Unauthorized, client.get("/v1/tools/doctor.py") { header("X-Api-Key", "bad") }.status)
        assertEquals(HttpStatusCode.OK, client.get("/v1/manifest") { header("X-Api-Key", "key-1") }.status)
        assertEquals(HttpStatusCode.Unauthorized, client.post("/v1/keywords/suggest") { setBody(good) }.status)
    }

    @Test fun adminIssuesAndRevokesKeys() = testApplication {
        application { cloudModule(data(), "adm") }
        assertEquals(HttpStatusCode.OK, client.get("/v1/manifest").status) // abhi koi chaabi nahi: khula (dev)
        assertEquals(HttpStatusCode.Unauthorized, client.post("/v1/admin/keys") { setBody("{\"label\":\"a\"}") }.status)
        assertEquals(HttpStatusCode.BadRequest, client.post("/v1/admin/keys") { header("X-Admin-Token", "adm"); setBody("{}") }.status)
        val made = client.post("/v1/admin/keys") { header("X-Admin-Token", "adm"); setBody("{\"label\":\"Ravi\"}") }
        assertEquals(HttpStatusCode.Created, made.status)
        val body = made.bodyAsText()
        val key = Regex("\"key\":\"(vm_[^\"]+)\"").find(body)!!.groupValues[1]
        val id = Regex("\"id\":\"([^\"]+)\"").find(body)!!.groupValues[1]
        assertEquals(HttpStatusCode.Unauthorized, client.get("/v1/manifest").status) // ab band
        assertEquals(HttpStatusCode.OK, client.get("/v1/manifest") { header("X-Api-Key", key) }.status)
        val list = client.get("/v1/admin/keys") { header("X-Admin-Token", "adm") }.bodyAsText()
        assertTrue(list.contains("Ravi") && !list.contains(key), list) // asli chaabi list me nahi
        assertEquals(HttpStatusCode.OK, client.delete("/v1/admin/keys/$id") { header("X-Admin-Token", "adm") }.status)
        assertEquals(HttpStatusCode.Unauthorized, client.get("/v1/manifest") { header("X-Api-Key", key) }.status)
        assertEquals(HttpStatusCode.NotFound, client.delete("/v1/admin/keys/nope") { header("X-Admin-Token", "adm") }.status)
    }

    @Test fun rateLimited() = testApplication {
        application { cloudModule(data(), null, suggestionsPerDay = 2) }
        repeat(2) { assertEquals(HttpStatusCode.Created, client.post("/v1/keywords/suggest") { setBody(good) }.status) }
        assertEquals(HttpStatusCode.TooManyRequests, client.post("/v1/keywords/suggest") { setBody(good) }.status)
    }
}
