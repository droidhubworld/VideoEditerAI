package org.droidhubworld.videomaker

import org.droidhubworld.videomaker.config.*
import org.droidhubworld.videomaker.jobs.*
import org.droidhubworld.videomaker.cloudclient.*
import org.droidhubworld.videomaker.setup.*

import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlin.test.*

class ApplicationTest {

    @Test
    fun testHealth() = testApplication {
        application { module() }
        val response = client.get("/health")
        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.bodyAsText().contains("\"ok\":true"))
    }

    @Test
    fun unknownScriptRejected() = testApplication {
        application { module() }
        val response = client.post("/jobs") {
            contentType(ContentType.Application.Json)
            setBody("""{"script":"rm","args":[]}""")
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
    }

    @Test
    fun onlyReelJsonCanBeSaved() = testApplication {
        application { module() }
        val r = client.put("/file?path=${Config.root.path}/Tools/doctor.py") { setBody("x") }
        assertEquals(HttpStatusCode.Forbidden, r.status)
        val r2 = client.put("/file?path=/etc/reel.json") { setBody("{}") }
        assertEquals(HttpStatusCode.Forbidden, r2.status)
    }

    @Test
    fun toolsFolderIsInvisibleAndUnreadable() = testApplication {
        application { module() }
        val tools = Config.tools.path
        assertEquals(HttpStatusCode.NotFound, client.get("/file?path=$tools/doctor.py").status)
        assertEquals(HttpStatusCode.NotFound, client.get("/thumb?path=$tools/doctor.py").status)
        assertEquals(HttpStatusCode.BadRequest, client.get("/files?path=$tools").status)
        val listing = client.get("/files").bodyAsText()
        assertFalse(listing.contains("\"path\":\"$tools\""), listing)
        // scripts ke bahar ki koi script bhi nahi chal sakti
        val r = client.post("/jobs") { contentType(ContentType.Application.Json); setBody("""{"script":"doctor","args":[]}""") }
        assertEquals(HttpStatusCode.BadRequest, r.status)
    }

    @Test
    fun filesOutsideRootRejected() = testApplication {
        application { module() }
        assertEquals(HttpStatusCode.BadRequest, client.get("/files?path=/etc").status)
        assertEquals(HttpStatusCode.NotFound, client.get("/file?path=/etc/hosts").status)
    }

    @Test
    fun keywordsAddListRemove() = testApplication {
        application { module() }
        java.io.File(Config.tools, "user_keywords.json").delete()
        assertEquals(HttpStatusCode.BadRequest, client.post("/keywords") { setBody("""{"words":[]}""") }.status)
        val r = client.post("/keywords") { setBody("""{"words":["चाय","tea"],"bg":"चाय का कप","en":"a cup of tea","speed":0.8,"motion":"in"}""") }
        assertEquals(HttpStatusCode.Created, r.status)
        assertTrue(r.bodyAsText().contains("\"shared\":false")) // ijazat nahi di, cloud nahi gaya
        assertTrue(client.get("/keywords").bodyAsText().contains("चाय का कप"))
        assertEquals(HttpStatusCode.OK, client.delete("/keywords/0").status)
        assertFalse(client.get("/keywords").bodyAsText().contains("चाय का कप"))
        assertEquals(HttpStatusCode.NotFound, client.delete("/keywords/5").status)
    }

    @Test
    fun settingsNeverReturnApiKey() = testApplication {
        org.droidhubworld.videomaker.config.AppSettings.bakedOverride = "" // DMG-build ka bandha pata test na bigade
        application { module() }
        val r = client.put("/settings") { setBody("""{"cloudUrl":"https://example.test/","apiKey":"SECRET-123","shareKeywords":true}""") }
        val body = r.bodyAsText()
        assertTrue(body.contains("\"apiKeySet\":true") && body.contains("https://example.test"), body)
        assertFalse(body.contains("SECRET-123"))
        assertFalse(client.get("/settings").bodyAsText().contains("SECRET-123"))
        // asurakshit (http, dusri site) pata settings me jaa hi nahi sakta
        assertEquals(HttpStatusCode.BadRequest, client.put("/settings") { setBody("""{"cloudUrl":"http://evil.example"}""") }.status)
        assertFalse(client.get("/settings").bodyAsText().contains("evil.example"))
        client.put("/settings") { setBody("""{"cloudUrl":"","apiKey":"","shareKeywords":null}""") }
    }

    @Test
    fun tokenOriginAndHostAreEnforced() = testApplication {
        application { module() }
        val old = Config.token; Config.token = "secret-token-1"
        try {
            assertEquals(HttpStatusCode.Unauthorized, client.get("/health").status)                       // token ke bina kuch nahi
            assertEquals(HttpStatusCode.Unauthorized, client.get("/health?token=secret-token-1").status)   // ?token= sirf media ke liye
            assertEquals(HttpStatusCode.Unauthorized, client.get("/health") { header("X-Token", "wrong") }.status)
            assertEquals(HttpStatusCode.OK, client.get("/health") { header("X-Token", "secret-token-1") }.status)
            // browser wali dusri site: token pata bhi ho to Origin se roka jata hai
            assertEquals(HttpStatusCode.Forbidden, client.get("/health") { header("X-Token", "secret-token-1"); header("Origin", "https://evil.example") }.status)
            // settings badalne ki koshish bina token ke
            assertEquals(HttpStatusCode.Unauthorized, client.put("/settings") { setBody("""{"cloudUrl":"https://evil.example"}""") }.status)
            // /file par ?token= chalta hai (video preview), par galat token nahi
            assertNotEquals(HttpStatusCode.Unauthorized, client.get("/file?path=/nope&token=secret-token-1").status)
            assertEquals(HttpStatusCode.Unauthorized, client.get("/file?path=/nope&token=bad").status)
        } finally { Config.token = old }
    }

    @Test
    fun loopbackServerRejectsForeignHostName() = testApplication {
        application { module() }
        val old = Config.host; Config.host = "127.0.0.1"
        try {
            assertEquals(HttpStatusCode.OK, client.get("/health") { header(HttpHeaders.Host, "127.0.0.1:8080") }.status)
            assertEquals(HttpStatusCode.OK, client.get("/health") { header(HttpHeaders.Host, "localhost:8080") }.status)
            assertEquals(HttpStatusCode.Forbidden, client.get("/health") { header(HttpHeaders.Host, "attacker.example:8080") }.status) // DNS rebinding
        } finally { Config.host = old }
    }

    @Test
    fun openRejectsPrivateAppAndMissing() = testApplication {
        application { module() }
        assertEquals(HttpStatusCode.Forbidden, client.post("/open?path=${Config.tools.path}").status.takeIf { Config.tools.isDirectory } ?: HttpStatusCode.Forbidden)
        assertEquals(HttpStatusCode.Forbidden, client.post("/open?path=${Config.appHome.path}").status.takeIf { Config.appHome.isDirectory } ?: HttpStatusCode.Forbidden)
        assertEquals(HttpStatusCode.NotFound, client.post("/open?path=/nonexistent-folder-xyz").status)
        assertEquals(HttpStatusCode.NotFound, client.post("/open?path=relative/dir").status)
        assertEquals(HttpStatusCode.Forbidden, client.post("/open?path=/System/Applications/Calculator.app").status.takeIf { java.io.File("/System/Applications/Calculator.app").isDirectory } ?: HttpStatusCode.Forbidden)
    }
}

class AllowFolderTest {
    @Test
    fun userPickedFolderOutsideWorkspaceBecomesReadable() = testApplication {
        application { module() }
        val d = kotlin.io.path.createTempDirectory("picked").toFile().canonicalFile
        java.io.File(d, "reel.json").writeText("""{"scenes":[]}""")
        assertEquals(HttpStatusCode.NotFound, client.get("/file?path=${d.path}/reel.json").status)           // pehle bahar
        assertEquals(HttpStatusCode.OK, client.post("/allow-folder?path=${d.path}").status)
        assertEquals(HttpStatusCode.OK, client.get("/file?path=${d.path}/reel.json").status)                   // ab padh sakte
        assertEquals(HttpStatusCode.NotFound, client.get("/file?path=${d.parentFile.path}/other.txt").status) // bagal wale nahi
        assertEquals(HttpStatusCode.BadRequest, client.post("/allow-folder?path=/").status)
        assertEquals(HttpStatusCode.BadRequest, client.post("/allow-folder?path=${System.getProperty("user.home")}").status)
        assertEquals(HttpStatusCode.BadRequest, client.post("/allow-folder?path=${Config.appHome.path}").status)
        assertEquals(HttpStatusCode.BadRequest, client.post("/allow-folder?path=relative").status)
    }
}
