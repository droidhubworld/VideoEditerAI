package org.droidhubworld.videomaker

import com.sun.net.httpserver.HttpServer
import org.droidhubworld.videomaker.cloudclient.CloudClient
import org.droidhubworld.videomaker.cloudclient.CloudException
import org.droidhubworld.videomaker.config.LocalEnv
import java.net.InetSocketAddress
import kotlin.test.*

class LocalEnvTest {
    @Test fun parsesEnvFileFormat() {
        val m = LocalEnv.parse("""
            # tippani
            VIDEOMAKER_TOKEN="abc def"
            export VIDEOMAKER_HOST=0.0.0.0   # sabke liye
            VIDEOMAKER_ALLOWED_ORIGINS=https://a.example, https://b.example
            bad line
            1BAD=x
        """.trimIndent())
        assertEquals("abc def", m["VIDEOMAKER_TOKEN"]); assertEquals("0.0.0.0", m["VIDEOMAKER_HOST"])
        assertEquals("https://a.example, https://b.example", m["VIDEOMAKER_ALLOWED_ORIGINS"])
        assertEquals(3, m.size)
    }

    @Test fun appLoginMapsStatusCodes() {
        var code = 201
        val srv = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/api/app/key") { ex ->
                val b = if (code == 201) """{"key":"vm_abc"}""" else "{}"
                ex.sendResponseHeaders(code, b.length.toLong()); ex.responseBody.use { it.write(b.toByteArray()) }
            }; start()
        }
        try {
            val c = CloudClient("http://127.0.0.1:${srv.address.port}", null)
            assertEquals("vm_abc", c.appLogin("a@b.c", "pw"))
            code = 401; assertEquals("badLogin", assertFailsWith<CloudException> { c.appLogin("a@b.c", "x") }.code)
            code = 403; assertEquals("keyRevoked", assertFailsWith<CloudException> { c.appLogin("a@b.c", "x") }.code)
            code = 429; assertEquals("tooMany", assertFailsWith<CloudException> { c.appLogin("a@b.c", "x") }.code)
        } finally { srv.stop(0) }
    }
}

class EnvModeTest {
    @Test fun modeFilesComeBeforeOldEnvAndExplicitFileWins() {
        val d = kotlin.io.path.createTempDirectory("env").toFile()
        java.io.File(d, ".env.local").writeText("A=local"); java.io.File(d, ".env.production").writeText("A=prod"); java.io.File(d, ".env").writeText("A=old")
        val names = { mode: String, explicit: String? -> LocalEnv.candidates(d, mode, explicit).first { it.isFile }.name }
        assertEquals(".env.local", names("local", null))
        assertEquals(".env.production", names("production", null))
        val x = java.io.File(d, "custom.env").apply { writeText("A=x") }
        assertEquals("custom.env", names("production", x.path))
        java.io.File(d, ".env.production").delete()
        assertEquals(".env", names("production", null)) // mode wali file na ho to purani .env
    }
}
