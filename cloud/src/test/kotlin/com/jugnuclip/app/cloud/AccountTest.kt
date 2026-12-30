package com.jugnuclip.app.cloud

import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import java.io.File
import kotlin.test.*

class AccountTest {
    private fun data() = kotlin.io.path.createTempDirectory("cloud").toFile()

    private fun json(e: String, p: String) = """{"email":"$e","password":"$p"}"""

    private fun cookieOf(r: HttpResponse) = r.headers.getAll(HttpHeaders.SetCookie).orEmpty()
        .first { it.startsWith("vm_session=") }.substringBefore(";")

    private suspend fun io.ktor.client.HttpClient.postJson(path: String, body: String? = null, cookie: String? = null, csrf: String? = null) =
        post(path) {
            if (body != null) { header(HttpHeaders.ContentType, "application/json"); setBody(body) }
            if (cookie != null) header(HttpHeaders.Cookie, cookie)
            if (csrf != null) header("X-CSRF", csrf)
        }

    /** Naam marzi ka: na ho to khali, lamba ho to kata hua, par khata hamesha banta hai. */
    @Test fun nameIsOptional() = testApplication {
        application { cloudModule(data(), "adm") }
        val none = client.postJson("/api/auth/signup", json("a@b.com", "correct-horse")); assertEquals(HttpStatusCode.Created, none.status); assertTrue(none.bodyAsText().contains("\"name\":\"\""))
        val long = client.postJson("/api/auth/signup", """{"email":"n@b.com","password":"correct-horse","name":"${"न".repeat(90)}"}""")
        assertEquals(HttpStatusCode.Created, long.status); assertTrue(long.bodyAsText().contains("\"name\":\"${"न".repeat(60)}\""))
    }

    @Test fun signupLoginKeysAndAdminBlock() = testApplication {
        application { cloudModule(data(), "adm") }
        val c = createClient { followRedirects = false }
        assertEquals(HttpStatusCode.BadRequest, c.postJson("/api/auth/signup", json("bad", "longenough1")).status)
        assertEquals(HttpStatusCode.BadRequest, c.postJson("/api/auth/signup", json("a@b.com", "short")).status)
        assertEquals(HttpStatusCode.BadRequest, c.postJson("/api/auth/signup", "email=a@b.com").status) // JSON nahi

        val up = c.postJson("/api/auth/signup", json("Ravi@Example.com", "correct-horse"))
        assertEquals(HttpStatusCode.Created, up.status)
        assertFalse(up.bodyAsText().contains("vm_"))                                   // signup chaabi nahi dikhata
        assertEquals(HttpStatusCode.Conflict, c.postJson("/api/auth/signup", json("ravi@example.com", "another-pass1")).status)
        assertTrue(up.headers.getAll(HttpHeaders.SetCookie)!!.any { it.contains("HttpOnly") })
        val cookie = cookieOf(up)
        val csrf = Regex("\"csrf\":\"([^\"]+)\"").find(up.bodyAsText())!!.groupValues[1]

        // Signup par chaabi nahi banti (har device login par apni chaabi leta hai); web par kabhi nahi dikhti
        val me = c.get("/api/auth/me") { header(HttpHeaders.Cookie, cookie) }.bodyAsText()
        assertTrue(me.contains("ravi@example.com") && me.contains("\"devices\":0") && !me.contains("vm_"), me)
        assertEquals(HttpStatusCode.Unauthorized, c.get("/api/auth/me").status)
        assertEquals(HttpStatusCode.NotFound, c.postJson("/api/key", cookie = cookie, csrf = csrf).status) // web se chaabi banane ka raasta nahi

        // ऐप login se apne device ki chaabi leta hai
        suspend fun appKey(pw: String = "correct-horse") = c.post("/api/app/key") { header(HttpHeaders.ContentType, "application/json"); setBody(json("RAVI@example.com", pw)) }
        assertEquals(HttpStatusCode.Unauthorized, appKey("wrong-pass-1").status)
        val k1 = Regex("vm_[A-Za-z0-9_-]+").find(appKey().bodyAsText())!!.value
        assertFalse(c.get("/api/auth/me") { header(HttpHeaders.Cookie, cookie) }.bodyAsText().contains(k1))

        // Chaabi se Tools milte hain (bina chaabi ke band)
        assertEquals(HttpStatusCode.Unauthorized, c.get("/v1/manifest").status)
        assertEquals(HttpStatusCode.OK, c.get("/v1/manifest") { header("X-Api-Key", k1) }.status)

        // Admin chaabi radd kare to ऐप ko 403 aur chaabi band
        val id = Regex("\"id\":\"([^\"]+)\"").find(c.get("/v1/admin/keys") { header("X-Admin-Token", "adm") }.bodyAsText())!!.groupValues[1]
        assertEquals(HttpStatusCode.OK, c.delete("/v1/admin/keys/$id") { header("X-Admin-Token", "adm") }.status)
        assertEquals(HttpStatusCode.Forbidden, appKey().status)
        assertEquals(HttpStatusCode.Unauthorized, c.get("/v1/manifest") { header("X-Api-Key", k1) }.status)

        assertEquals(HttpStatusCode.Unauthorized, c.postJson("/api/auth/login", json("ravi@example.com", "wrong-pass-1")).status)
        assertEquals(HttpStatusCode.OK, c.postJson("/api/auth/login", json("ravi@example.com", "correct-horse")).status)
        // logout ke baad session bekaar
        assertEquals(HttpStatusCode.OK, c.postJson("/api/auth/logout", cookie = cookie, csrf = csrf).status)
        assertEquals(HttpStatusCode.Unauthorized, c.get("/api/auth/me") { header(HttpHeaders.Cookie, cookie) }.status)
    }

    @Test fun crossSiteRequestsRejected() = testApplication {
        application { cloudModule(data(), "adm") }
        val c = createClient { followRedirects = false }
        val cross = c.post("/api/auth/signup") {
            header(HttpHeaders.ContentType, "application/json"); header(HttpHeaders.Origin, "https://evil.example")
            setBody(json("x@y.com", "longenough1"))
        }
        assertEquals(HttpStatusCode.Forbidden, cross.status)
    }

    @Test fun loginIsRateLimitedAndPasswordsAreHashed() = testApplication {
        val dir = data()
        application { cloudModule(dir, "adm") }
        val c = createClient { followRedirects = false }
        c.postJson("/api/auth/signup", json("a@b.com", "secret-pass-1"))
        assertFalse(File(dir, "users.json").readText().contains("secret-pass-1"))
        var last = HttpStatusCode.OK
        repeat(12) { last = c.postJson("/api/auth/login", json("a@b.com", "nope-nope-1")).status }
        assertEquals(HttpStatusCode.TooManyRequests, last)
    }

    @Test fun envFileParsing() {
        val m = com.jugnuclip.app.cloud.config.Env.parse("""
            # tippani
            DATABASE_USER=vm
            export DATABASE_PASSWORD="p@ss # word"
            PORT = 9000   # port
            SINGLE='x y'
            bad line
            1BAD=no
        """.trimIndent())
        assertEquals("vm", m["DATABASE_USER"]); assertEquals("p@ss # word", m["DATABASE_PASSWORD"])
        assertEquals("9000", m["PORT"]); assertEquals("x y", m["SINGLE"]); assertNull(m["1BAD"]); assertEquals(4, m.size)
    }
}
