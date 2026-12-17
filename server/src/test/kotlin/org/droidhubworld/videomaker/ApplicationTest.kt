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
    fun pastedTextGoesToProjectInputAsOneFile() = testApplication {
        application { module() }
        val proj = java.nio.file.Files.createTempDirectory("t2r-proj").toFile()
        try {
            // user ne ye project folder chuna: ab server use likh sakta hai
            assertEquals(HttpStatusCode.OK, client.post("/allow-folder?path=${proj.path}").status)
            fun body(txt: String) = """{"content":"$txt","project":"${proj.path}"}"""
            val r1 = client.post("/text") { setBody(body("pehla")) }
            assertEquals(HttpStatusCode.Created, r1.status)
            val r2 = client.post("/text") { setBody(body("doosra")) }
            assertEquals(HttpStatusCode.Created, r2.status)
            // ek hi file `input/text.txt`, naya text purana badal deta hai
            assertEquals(listOf("text.txt"), java.io.File(proj, "input").list()!!.toList())
            assertEquals("doosra", java.io.File(proj, "input/text.txt").readText())
            // workspace ke bahar ka project folder nahi chalta: private inputs me jata hai
            val r3 = client.post("/text") { setBody("""{"content":"x","project":"/etc"}""") }
            assertTrue(r3.bodyAsText().contains("/inputs/"), r3.bodyAsText())
        } finally { proj.deleteRecursively() }
    }

    @Test
    fun previewFramesStreamsClipPart() = testApplication {
        application { module() }
        val dir = java.nio.file.Files.createTempDirectory("preview").toFile()
        try {
            val clip = java.io.File(dir, "a.mp4")
            val made = ProcessBuilder(Config.ffmpegCmd(), "-v", "error", "-f", "lavfi", "-i", "testsrc=duration=3:size=320x240:rate=30", clip.path)
                .inheritIO().start().waitFor()
            assertEquals(0, made)
            client.post("/allow-folder?path=${dir.path}")
            assertTrue(client.get("/duration?path=${clip.path}").bodyAsText().contains("\"seconds\":3.0"))
            val r = client.get("/preview-frames?path=${clip.path}&t=0.5&seconds=1&speed=2")
            assertEquals(HttpStatusCode.OK, r.status)
            val b = r.readRawBytes()
            val frames = (1 until b.size).count { b[it] == 0xD9.toByte() && b[it - 1] == 0xFF.toByte() }
            assertTrue(frames in 23..25, "frames=$frames")
        } finally { dir.deleteRecursively() }
    }

    @Test
    fun previewAudioMixesClipsAndMusic() = testApplication {
        application { module() }
        val dir = java.nio.file.Files.createTempDirectory("preview-a").toFile()
        try {
            fun make(name: String, vararg input: String) = java.io.File(dir, name).also { out ->
                assertEquals(0, ProcessBuilder(listOf(Config.ffmpegCmd(), "-v", "error") + input + out.path).inheritIO().start().waitFor())
            }
            val loud = make("a.mp4", "-f", "lavfi", "-i", "testsrc=duration=3:size=160x120:rate=30", "-f", "lavfi", "-i", "sine=duration=3", "-shortest")
            val silent = make("b.mp4", "-f", "lavfi", "-i", "testsrc=duration=3:size=160x120:rate=30")
            val music = make("m.wav", "-f", "lavfi", "-i", "sine=frequency=300:duration=1")
            client.post("/allow-folder?path=${dir.path}")
            val r = client.post("/preview-audio") {
                setBody("""{"from":1,"music":"${music.path}","clips":[{"path":"${loud.path}","start":0,"speed":2,"duration":1.5},{"path":"${silent.path}","start":0,"speed":1,"duration":1.5},{"path":"","start":0,"speed":1,"duration":1}]}""")
            }
            assertEquals(HttpStatusCode.OK, r.status)
            // 4s reel, 1s se: 3s x 44100 x 4 byte
            val size = r.readRawBytes().size
            assertTrue(kotlin.math.abs(size - 3 * 44100 * 4) < 44100, "size=$size")
        } finally { dir.deleteRecursively() }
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

class FormMemoryRouteTest {
    @Test
    fun formsSurviveAndRejectNonStrings() = testApplication {
        application { module() }
        val put = client.put("/forms") { setBody("""{"t2r.text.-":"नमस्ते दुनिया","x":5}""") }
        assertEquals(HttpStatusCode.OK, put.status)
        val got = client.get("/forms").bodyAsText()
        assertTrue("नमस्ते दुनिया" in got && "\"x\"" !in got)   // string rakhi, number nahi
        client.put("/forms") { setBody("{}") }                    // saaf karke chhodo
    }
}
