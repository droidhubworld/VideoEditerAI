package com.jugnuclip.app

import com.jugnuclip.app.config.*
import com.jugnuclip.app.jobs.*
import com.jugnuclip.app.cloudclient.*
import com.jugnuclip.app.setup.*

import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlinx.serialization.json.*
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
            // Preview quality: maangi chaudai (pehli JPEG ki); na maango to 360
            fun width(jpeg: ByteArray) = javax.imageio.ImageIO.read(jpeg.inputStream()).width
            assertEquals(360, width(b))
            assertEquals(720, width(client.get("/preview-frames?path=${clip.path}&t=0.5&seconds=0.2&width=720").readRawBytes()))
            assertEquals(240, width(client.get("/thumb?path=${clip.path}&t=1&w=240").readRawBytes()))
            assertEquals(360, width(client.get("/thumb?path=${clip.path}&t=1").readRawBytes()))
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
    fun previewAudioFromTheMiddleOfLongVideo() = testApplication {
        application { module() }
        val dir = java.nio.file.Files.createTempDirectory("preview-long").toFile()
        try {
            // 5 minute: pehle 200s khamosh, phir aawaz
            val f = java.io.File(dir, "l.mp4")
            assertEquals(0, ProcessBuilder(Config.ffmpegCmd(), "-v", "error", "-f", "lavfi", "-i", "color=s=64x64:r=5:d=300", "-f", "lavfi", "-i", "sine=duration=300",
                "-af", "volume=0:enable='lt(t,200)'", "-shortest", f.path).inheritIO().start().waitFor())
            val music = java.io.File(dir, "m.wav")
            assertEquals(0, ProcessBuilder(Config.ffmpegCmd(), "-v", "error", "-f", "lavfi", "-i", "sine=frequency=300:duration=7", music.path).inheritIO().start().waitFor())
            client.post("/allow-folder?path=${dir.path}")
            suspend fun sound(from: Int, extra: String = "") = client.post("/preview-audio") {
                setBody("""{"from":$from,$extra"clips":[{"path":"${f.path}","start":0,"speed":1,"duration":300}]}""") }.readRawBytes()
            fun loud(b: ByteArray, second: Double): Int { val i = (second * 44100).toInt() * 4; return (i until i + 8000 step 2).maxOf { kotlin.math.abs((b[it + 1].toInt() shl 8) or (b[it].toInt() and 0xFF)) } }
            val b = sound(195)
            assertTrue(kotlin.math.abs(b.size - 105 * 44100 * 4) < 44100, "size=${b.size}")
            assertTrue(loud(b, 4.0) < 100, "pehle khamoshi: ${loud(b, 4.0)}")
            assertTrue(loud(b, 6.0) > 1000, "phir aawaz: ${loud(b, 6.0)}")
            // gaana ghoom kar aur 290s se bolna shuru: dono sahi jagah
            val m = sound(280, """"music":"${music.path}","voices":[{"path":"${music.path}","start":100,"duration":190,"from":0}],""")
            assertTrue(kotlin.math.abs(m.size - 20 * 44100 * 4) < 44100, "size=${m.size}")
        } finally { dir.deleteRecursively() }
    }

    @Test
    fun skippingKeepsTheRightPartOfEachClip() {
        fun part(start: Double, duration: Double, speed: Double = 1.0) = com.jugnuclip.app.routes.AudioPart(null, start, speed, duration, fadeIn = 1.0, fadeOut = 1.0)
        val left = com.jugnuclip.app.routes.dropBefore(listOf(part(0.0, 10.0), part(5.0, 20.0, 2.0), part(0.0, 3.0)), 14.0)
        assertEquals(listOf(13.0 to 16.0, 0.0 to 3.0), left.map { it.start to it.duration })   // 4s aage, dugni speed = 8s
        assertEquals(listOf(0.0, 1.0), left.map { it.fadeIn })
    }

    @Test
    fun lightCopyKeepsTheSameMoments() = testApplication {
        application { module() }
        val dir = java.nio.file.Files.createTempDirectory("light").toFile()
        val home = java.io.File(Config.appHome, "light")
        try {
            // har second ka alag rang, taaki galat pal pakda jaye
            fun make(name: String, size: String) = java.io.File(dir, name).also { out ->
                assertEquals(0, ProcessBuilder(Config.ffmpegCmd(), "-v", "error", "-f", "lavfi", "-i", "color=c=black:s=$size:r=30:d=4,geq=lum='floor(T)*60+20':cb=128:cr=128", "-c:v", "libx264", "-preset", "ultrafast", "-g", "250", out.path).inheritIO().start().waitFor())
            }
            val big = make("big.mp4", "1080x1920"); val small = make("small.mp4", "320x240")
            client.post("/allow-folder?path=${dir.path}")
            suspend fun copy(f: java.io.File) = client.post("/light-copy") { contentType(ContentType.Application.Json); setBody("""{"path":"${f.path}"}""") }.bodyAsText().trim().lines().last()
            suspend fun grey(t: Double): Int { val b = client.get("/preview-frames?path=${big.path}&t=$t&seconds=0.1").readRawBytes(); val im = javax.imageio.ImageIO.read(b.inputStream()); return im.getRGB(im.width / 2, im.height / 2) and 255 }
            val before = listOf(0.5, 1.5, 3.5).map { grey(it) }
            assertEquals("ok", copy(small)); assertEquals(0, home.listFiles().orEmpty().size, "chhoti video ki copy nahi chahiye")
            assertEquals("ok", copy(big)); val made = home.listFiles().orEmpty().single(); assertTrue(made.length() in 1..big.length() * 3)
            listOf(0.5, 1.5, 3.5).map { grey(it) }.zip(before).forEach { (now, was) -> assertTrue(kotlin.math.abs(now - was) < 12, "$now $was") }
            client.delete("/light-copy"); assertEquals(0, home.listFiles().orEmpty().size)
        } finally { dir.deleteRecursively() }
    }

    @Test
    fun pcmGivesRealSoundForVideoAndSong() = testApplication {
        application { module() }
        val dir = java.nio.file.Files.createTempDirectory("pcm").toFile()
        try {
            fun make(name: String, vararg input: String) = java.io.File(dir, name).also { out ->
                assertEquals(0, ProcessBuilder(listOf(Config.ffmpegCmd(), "-v", "error") + input + out.path).inheritIO().start().waitFor())
            }
            val song = make("m.wav", "-f", "lavfi", "-i", "sine=frequency=300:duration=4")
            val video = make("a.mp4", "-f", "lavfi", "-i", "testsrc=duration=3:size=160x120:rate=30", "-f", "lavfi", "-i", "sine=duration=3", "-shortest")
            val silent = make("b.mp4", "-f", "lavfi", "-i", "testsrc=duration=1:size=160x120:rate=30")
            assertEquals(HttpStatusCode.NotFound, client.get("/pcm?path=${song.path}").status)   // folder ki ijazat se pehle nahi
            client.post("/allow-folder?path=${dir.path}")
            val b = client.get("/pcm?path=${song.path}&from=1&seconds=60").readRawBytes()
            assertTrue(kotlin.math.abs(b.size - 3 * 8000 * 2) < 800, "size=${b.size}")
            assertTrue((0 until b.size / 2).maxOf { kotlin.math.abs((b[it * 2 + 1].toInt() shl 8) or (b[it * 2].toInt() and 0xFF)) } > 1000)
            assertTrue(client.get("/pcm?path=${video.path}&from=0&seconds=2").readRawBytes().size > 2 * 8000)
            assertEquals(0, client.get("/pcm?path=${silent.path}").readRawBytes().size)
            assertTrue(client.get("/duration?path=${song.path}").bodyAsText().contains("\"seconds\":4.0"))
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
        com.jugnuclip.app.config.AppSettings.bakedOverride = "" // DMG-build ka bandha pata test na bigade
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

    @Test
    fun stillIsThatMomentInFullSize() = testApplication {
        application { module() }
        val dir = java.nio.file.Files.createTempDirectory("still-t").toFile()
        try {
            val f = java.io.File(dir, "a.mp4")   // 0-1s laal, phir neela
            assertEquals(0, ProcessBuilder(Config.ffmpegCmd(), "-v", "error", "-f", "lavfi", "-i", "color=red:s=640x360:r=25:d=1", "-f", "lavfi", "-i", "color=blue:s=640x360:r=25:d=1",
                "-filter_complex", "[0][1]concat=n=2", "-pix_fmt", "yuv420p", f.path).inheritIO().start().waitFor())
            client.post("/allow-folder?path=${dir.path}")
            suspend fun still(at: Double) = javax.imageio.ImageIO.read(java.io.File(client.post("/still") { setBody("""{"path":"${f.path}","seconds":$at,"dest":"${dir.path}/input/raw"}""") }.bodyAsText().trim()))
            still(0.5).let { assertEquals(640 to 360, it.width to it.height); assertTrue(java.awt.Color(it.getRGB(300, 200)).red > 200) }
            assertTrue(java.awt.Color(still(2.0).getRGB(300, 200)).blue > 200)   // bilkul ant par bhi
            assertEquals(HttpStatusCode.NotFound, client.post("/still") { setBody("""{"path":"${f.path}","seconds":1,"dest":"/etc"}""") }.status)
        } finally { dir.deleteRecursively() }
    }

    @Test
    fun reverseMakesTheLastPictureFirst() = testApplication {
        application { module() }
        val dir = java.nio.file.Files.createTempDirectory("reverse-t").toFile()
        try {
            val f = java.io.File(dir, "a.mp4")   // 0-1.5s laal, phir neela
            assertEquals(0, ProcessBuilder(Config.ffmpegCmd(), "-v", "error", "-f", "lavfi", "-i", "color=red:s=160x120:r=25:d=1.5", "-f", "lavfi", "-i", "color=blue:s=160x120:r=25:d=1.5",
                "-f", "lavfi", "-i", "sine=duration=3", "-filter_complex", "[0][1]concat=n=2[v]", "-map", "[v]", "-map", "2:a", "-pix_fmt", "yuv420p", f.path).inheritIO().start().waitFor())
            client.post("/allow-folder?path=${dir.path}")
            val lines = client.post("/remake") { setBody("""{"path":"${f.path}","start":0.5,"seconds":2.5,"dest":"${dir.path}/input/raw"}""") }.bodyAsText().trim().lines()
            assertEquals("100", lines[lines.size - 2])
            val made = java.io.File(lines.last())
            assertTrue(made.isFile && made.parentFile.path.endsWith("input/raw") && made.parentFile.list()!!.size == 1, lines.toString())
            assertTrue(kotlin.math.abs(com.jugnuclip.app.routes.durationSeconds(made)!! - 2.5) < 0.15 && com.jugnuclip.app.routes.hasAudio(made))
            fun pixel(at: Double) = ProcessBuilder(Config.ffmpegCmd(), "-v", "error", "-ss", "$at", "-i", made.path, "-frames:v", "1", "-vf", "scale=1:1", "-f", "rawvideo", "-pix_fmt", "rgb24", "pipe:1")
                .start().inputStream.readBytes().map { it.toInt() and 255 }
            assertTrue(pixel(0.2)[2] > 150 && pixel(0.2)[0] < 80, "shuru neela: ${pixel(0.2)}")
            assertTrue(pixel(2.2)[0] > 150 && pixel(2.2)[2] < 80, "ant laal: ${pixel(2.2)}")
            assertEquals(HttpStatusCode.NotFound, client.post("/remake") { setBody("""{"path":"/etc/hosts","seconds":1,"dest":"${dir.path}"}""") }.status)
            assertEquals(HttpStatusCode.NotFound, client.post("/remake") { setBody("""{"path":"${f.path}","seconds":1,"dest":"/etc"}""") }.status)
        } finally { dir.deleteRecursively() }
    }

    @Test
    fun revealOnlyKnownFiles() = testApplication {
        application { module() }
        assertEquals(HttpStatusCode.NotFound, client.post("/reveal?path=/nonexistent-xyz.mp4").status)
        assertEquals(HttpStatusCode.NotFound, client.post("/reveal?path=${Config.root.path}").status)   // folder, file nahi
        assertEquals(HttpStatusCode.NotFound, client.post("/reveal?path=/etc/hosts").status)            // kaam ke folder ke bahar
    }

    @Test
    fun ownSoundsCanBePlayedButNothingElseInThePrivateFolder() = testApplication {
        application { module() }
        val list = Json.parseToJsonElement(client.get("/sounds").bodyAsText()).jsonArray.map { it.jsonObject }
        assertTrue(list.size >= 10)
        assertTrue(list.all { it["kind"]!!.jsonPrimitive.content in setOf("whoosh", "click", "transition", "pop", "impact") })
        val path = list.first()["path"]!!.jsonPrimitive.content
        assertEquals(HttpStatusCode.OK, client.get("/file") { parameter("path", path) }.status)
        val outside = java.io.File(Config.appHome, "config.json").path
        assertEquals(HttpStatusCode.NotFound, client.get("/file") { parameter("path", outside) }.status)
        assertEquals(HttpStatusCode.NotFound, client.get("/file") { parameter("path", java.io.File(path).parent + "/../config.json") }.status)
    }

    @Test
    fun folderCommandPerSystem() {
        val f = java.io.File("/v/a b.mp4")
        assertEquals(listOf("open", "-R", "/v/a b.mp4"), com.jugnuclip.app.routes.folderCommand(f, true, "Mac OS X"))
        assertEquals(listOf("explorer.exe", "/select,/v/a b.mp4"), com.jugnuclip.app.routes.folderCommand(f, true, "Windows 11"))
        assertEquals(listOf("xdg-open", "/v"), com.jugnuclip.app.routes.folderCommand(f, true, "Linux"))
    }
}
