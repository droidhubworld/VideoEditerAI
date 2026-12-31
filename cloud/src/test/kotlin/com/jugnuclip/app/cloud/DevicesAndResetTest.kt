package com.jugnuclip.app.cloud

import io.ktor.client.HttpClient
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import com.jugnuclip.app.cloud.admin.AdminAuth
import com.jugnuclip.app.cloud.mail.*
import java.io.File
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.*

private class CaptureMailer(var fail: Boolean = false) : Mailer {
    override val name = "capture"
    val sent = CopyOnWriteArrayList<Triple<String, String, String>>()
    override fun send(to: String, subject: String, text: String) { if (fail) throw java.io.IOException("smtp down"); sent.add(Triple(to, subject, text)) }
    fun tokenOf(i: Int = sent.size - 1) = Regex("token=([A-Za-z0-9_-]+)").find(sent[i].third)!!.groupValues[1]
}

class DevicesAndResetTest {
    private fun data() = kotlin.io.path.createTempDirectory("cloud").toFile().also { File(it, "tools").mkdirs(); File(it, "tools/doctor.py").writeText("x") }
    private fun cred(e: String, p: String, extra: String = "") = """{"email":"$e","password":"$p"$extra}"""
    private suspend fun HttpClient.js(path: String, body: String? = null, cookie: String? = null, csrf: String? = null, method: HttpMethod = HttpMethod.Post, key: String? = null) =
        request(path) {
            this.method = method
            if (body != null) { header(HttpHeaders.ContentType, "application/json"); setBody(body) }
            if (cookie != null) header(HttpHeaders.Cookie, cookie)
            if (csrf != null) header("X-CSRF", csrf)
            if (key != null) header("X-Api-Key", key)
        }
    private fun cookieOf(r: HttpResponse) = r.headers.getAll(HttpHeaders.SetCookie).orEmpty().first { it.startsWith("vm_session=") }.substringBefore(";")
    private fun csrfOf(b: String) = Regex("\"csrf\":\"([^\"]+)\"").find(b)!!.groupValues[1]
    private fun keyOf(b: String) = Regex("vm_[A-Za-z0-9_-]+").find(b)!!.value

    @Test fun accountCanBeDeletedByItsOwner() = testApplication {
        application { cloudModule(data(), "adm", mailer = null, publicUrl = null) }
        val c = createClient { followRedirects = false }
        val up = c.js("/api/auth/signup", cred("gone@example.com", "correct-horse"))
        val cookie = cookieOf(up); val csrf = csrfOf(up.bodyAsText())
        val key = keyOf(c.js("/api/app/key", cred("gone@example.com", "correct-horse")).bodyAsText())
        suspend fun delete(pw: String, token: String?) = c.js("/api/auth/delete", """{"password":"$pw"}""", cookie = cookie, csrf = token).status
        assertEquals(HttpStatusCode.Forbidden, delete("correct-horse", null))
        assertEquals(HttpStatusCode.Unauthorized, delete("wrong-password", csrf))
        assertEquals(HttpStatusCode.OK, delete("correct-horse", csrf))
        assertEquals(HttpStatusCode.Unauthorized, c.get("/v1/plan") { header("X-Api-Key", key) }.status)
        assertEquals(HttpStatusCode.Unauthorized, c.get("/api/auth/me") { header(HttpHeaders.Cookie, cookie) }.status)
        assertEquals(HttpStatusCode.Unauthorized, c.js("/api/auth/login", cred("gone@example.com", "correct-horse")).status)
        assertEquals(HttpStatusCode.Created, c.js("/api/auth/signup", cred("gone@example.com", "correct-horse")).status)
    }

    @Test fun everyDeviceHasItsOwnKeyAndCanBeRemoved() = testApplication {
        application { cloudModule(data(), "adm", maxDevices = 2, mailer = null, publicUrl = null) }
        val c = createClient { followRedirects = false }
        val up = c.js("/api/auth/signup", cred("a@example.com", "correct-horse"))
        val cookie = cookieOf(up); val csrf = csrfOf(up.bodyAsText())
        suspend fun login(dev: String) = keyOf(c.js("/api/app/key", cred("a@example.com", "correct-horse", ""","device":"$dev"""")).bodyAsText())
        val mac = login("macOS"); val phone = login("Android")
        assertNotEquals(mac, phone)
        // App ko plan batana: naya khata "free" hai (isi par app me vigyapan chalte hain); bina chaabi ke nahi
        assertEquals("""{"plan":"free","ads":true,"adWaitSec":5,"lookLog":true,"likeThis":false,"tests":false}""", c.get("/v1/plan") { header("X-Api-Key", phone) }.bodyAsText())
        assertEquals(HttpStatusCode.Unauthorized, c.get("/v1/plan").status)
        assertEquals(HttpStatusCode.OK, c.get("/v1/manifest") { header("X-Api-Key", mac) }.status)
        assertEquals(HttpStatusCode.OK, c.get("/v1/manifest") { header("X-Api-Key", phone) }.status)

        // Web par devices ki suchi (naam), chaabi nahi
        val list = c.get("/api/devices") { header(HttpHeaders.Cookie, cookie) }.bodyAsText()
        assertTrue(list.contains("macOS") && list.contains("Android") && !list.contains("vm_"), list)
        // Teesra device: sabse purana (macOS) hat jata hai (limit 2)
        val third = login("Windows")
        assertEquals(HttpStatusCode.Unauthorized, c.get("/v1/manifest") { header("X-Api-Key", mac) }.status)
        assertEquals(HttpStatusCode.OK, c.get("/v1/manifest") { header("X-Api-Key", third) }.status)

        // User apna device hataye: bina CSRF ke nahi; doosre ka nahi; hataya to wo chaabi bekaar
        val devs = c.get("/api/devices") { header(HttpHeaders.Cookie, cookie) }.bodyAsText()
        val phoneId = Regex("\"id\":\"([^\"]+)\",\"label\":\"Android\"").find(devs)!!.groupValues[1]
        assertEquals(HttpStatusCode.Forbidden, c.js("/api/devices/$phoneId", cookie = cookie, method = HttpMethod.Delete).status)
        assertEquals(HttpStatusCode.NotFound, c.js("/api/devices/nope", cookie = cookie, csrf = csrf, method = HttpMethod.Delete).status)
        assertEquals(HttpStatusCode.OK, c.js("/api/devices/$phoneId", cookie = cookie, csrf = csrf, method = HttpMethod.Delete).status)
        assertEquals(HttpStatusCode.Unauthorized, c.get("/v1/manifest") { header("X-Api-Key", phone) }.status)

        // ऐप logout: apni chaabi cloud se bhi hat jati hai; browser (Origin) se nahi
        assertEquals(HttpStatusCode.Forbidden, c.request("/api/app/key") { method = HttpMethod.Delete; header("X-Api-Key", third); header(HttpHeaders.Origin, "http://evil.example") }.status)
        assertEquals(HttpStatusCode.OK, c.js("/api/app/key", method = HttpMethod.Delete, key = third).status)
        assertEquals(HttpStatusCode.Unauthorized, c.get("/v1/manifest") { header("X-Api-Key", third) }.status)
        assertEquals(HttpStatusCode.Unauthorized, c.js("/api/app/key", method = HttpMethod.Delete, key = "vm_nope").status)
        // Dusre user ke device ko ye user nahi hata sakta
        val b = c.js("/api/auth/signup", cred("b@example.com", "correct-horse"))
        val bKey = keyOf(c.js("/api/app/key", cred("b@example.com", "correct-horse")).bodyAsText())
        val bId = Regex("\"id\":\"([^\"]+)\"").find(c.get("/api/devices") { header(HttpHeaders.Cookie, cookieOf(b)) }.bodyAsText())!!.groupValues[1]
        assertEquals(HttpStatusCode.NotFound, c.js("/api/devices/$bId", cookie = cookie, csrf = csrf, method = HttpMethod.Delete).status)
        assertEquals(HttpStatusCode.OK, c.get("/v1/manifest") { header("X-Api-Key", bKey) }.status)
    }

    @Test fun changingPasswordKillsAllDeviceKeysAndOtherLogins() = testApplication {
        application { cloudModule(data(), "adm", mailer = null, publicUrl = null) }
        val c = createClient { followRedirects = false }
        val up = c.js("/api/auth/signup", cred("a@example.com", "correct-horse"))
        val cookie = cookieOf(up); val csrf = csrfOf(up.bodyAsText())
        val other = cookieOf(c.js("/api/auth/login", cred("a@example.com", "correct-horse")))   // doosra browser
        val key = keyOf(c.js("/api/app/key", cred("a@example.com", "correct-horse")).bodyAsText())
        fun body(cur: String, new: String) = """{"current":"$cur","password":"$new"}"""
        assertEquals(HttpStatusCode.Forbidden, c.js("/api/auth/password", body("correct-horse", "new-pass-1234"), cookie).status)            // CSRF
        assertEquals(HttpStatusCode.Unauthorized, c.js("/api/auth/password", body("wrong-pass-1", "new-pass-1234"), cookie, csrf).status)
        assertEquals(HttpStatusCode.BadRequest, c.js("/api/auth/password", body("correct-horse", "short"), cookie, csrf).status)
        val ok = c.js("/api/auth/password", body("correct-horse", "new-pass-1234"), cookie, csrf); assertEquals(HttpStatusCode.OK, ok.status)
        assertEquals(HttpStatusCode.Unauthorized, c.get("/v1/manifest") { header("X-Api-Key", key) }.status)                    // chori chaabi bekaar
        assertEquals(HttpStatusCode.Unauthorized, c.get("/api/auth/me") { header(HttpHeaders.Cookie, other) }.status)           // doosra login bhi
        assertEquals(HttpStatusCode.OK, c.get("/api/auth/me") { header(HttpHeaders.Cookie, cookieOf(ok)) }.status)              // is browser ka naya login chalta hai
        assertEquals(HttpStatusCode.Unauthorized, c.js("/api/auth/login", cred("a@example.com", "correct-horse")).status)
        assertEquals(HttpStatusCode.OK, c.js("/api/auth/login", cred("a@example.com", "new-pass-1234")).status)
    }

    @Test fun adminBlockSurvivesPasswordChangeAndReset() = testApplication {
        val mail = CaptureMailer(); val admin = AdminAuth("owner@example.com", "owner-pass-12345", "s3cret-session-key-0123456789")
        application { cloudModule(data(), "adm", admin = admin, mailer = mail, publicUrl = "https://cloud.example.test") }
        val c = createClient { followRedirects = false }
        val up = c.js("/api/auth/signup", cred("a@example.com", "correct-horse")); val cookie = cookieOf(up); val csrf = csrfOf(up.bodyAsText())
        c.js("/api/app/key", cred("a@example.com", "correct-horse"))
        val ac = c.js("/api/admin/login", """{"email":"owner@example.com","password":"owner-pass-12345"}""").headers.getAll(HttpHeaders.SetCookie)!!.first { it.startsWith("vm_admin=") }.substringBefore(";")
        val acsrf = csrfOf(c.get("/api/admin/me") { header(HttpHeaders.Cookie, ac) }.bodyAsText())
        val uid = Regex("\"id\":\"([^\"]+)\",\"email\":\"a@example.com\"").find(c.get("/api/admin/users") { header(HttpHeaders.Cookie, ac) }.bodyAsText())!!.groupValues[1]
        assertEquals(HttpStatusCode.OK, c.js("/api/admin/users/$uid/revoke", cookie = ac, csrf = acsrf).status)
        assertEquals(HttpStatusCode.Forbidden, c.js("/api/app/key", cred("a@example.com", "correct-horse")).status)
        // password badalne se band user khulta nahi
        c.js("/api/auth/password", """{"current":"correct-horse","password":"new-pass-1234"}""", cookie, csrf)
        assertEquals(HttpStatusCode.Forbidden, c.js("/api/app/key", cred("a@example.com", "new-pass-1234")).status)
        // Admin unblock kare to user dobara login kar sakta hai
        assertEquals(HttpStatusCode.OK, c.js("/api/admin/users/$uid/unblock", cookie = ac, csrf = acsrf).status)
        assertEquals(HttpStatusCode.Created, c.js("/api/app/key", cred("a@example.com", "new-pass-1234")).status)
        c.js("/api/admin/users/$uid/revoke", cookie = ac, csrf = acsrf)
        // band user ko reset email nahi jata
        c.js("/api/auth/forgot", """{"email":"a@example.com"}""")
        Thread.sleep(300); assertEquals(0, mail.sent.size)
    }

    @Test fun forgotAndResetFlow() = testApplication {
        val mail = CaptureMailer()
        application { cloudModule(data(), "adm", mailer = mail, publicUrl = "https://cloud.example.test") }
        val c = createClient { followRedirects = false }
        assertTrue(c.get("/api/auth/features").bodyAsText().contains("\"passwordReset\":true"))
        val up = c.js("/api/auth/signup", cred("a@example.com", "correct-horse")); val oldCookie = cookieOf(up)
        val devKey = keyOf(c.js("/api/app/key", cred("a@example.com", "correct-horse")).bodyAsText())

        // Registered ya nahi, jawab ek jaisa; email sirf registered ko
        val r1 = c.js("/api/auth/forgot", """{"email":"A@example.com"}"""); val r2 = c.js("/api/auth/forgot", """{"email":"nobody@example.com"}""")
        assertEquals(HttpStatusCode.OK, r1.status); assertEquals(r1.bodyAsText(), r2.bodyAsText())
        for (i in 1..40) { if (mail.sent.isNotEmpty()) break; Thread.sleep(50) }
        assertEquals(1, mail.sent.size); assertEquals("a@example.com", mail.sent[0].first)
        assertTrue(mail.sent[0].third.contains("https://cloud.example.test/reset?token=") && mail.sent[0].third.contains("पासवर्ड"))
        assertEquals(HttpStatusCode.BadRequest, c.js("/api/auth/forgot", "not json").status)

        val t = mail.tokenOf()
        assertEquals(HttpStatusCode.BadRequest, c.js("/api/auth/reset", """{"token":"galat","password":"brand-new-pass"}""").status)
        assertEquals(HttpStatusCode.BadRequest, c.js("/api/auth/reset", """{"token":"$t","password":"short"}""").status)  // chhota password: token kharch nahi hota
        assertEquals(HttpStatusCode.OK, c.js("/api/auth/reset", """{"token":"$t","password":"brand-new-pass"}""").status)
        assertEquals(HttpStatusCode.BadRequest, c.js("/api/auth/reset", """{"token":"$t","password":"another-pass-12"}""").status)   // ek hi baar
        assertEquals(HttpStatusCode.Unauthorized, c.js("/api/auth/login", cred("a@example.com", "correct-horse")).status)
        assertEquals(HttpStatusCode.OK, c.js("/api/auth/login", cred("a@example.com", "brand-new-pass")).status)
        assertEquals(HttpStatusCode.Unauthorized, c.get("/api/auth/me") { header(HttpHeaders.Cookie, oldCookie) }.status)   // purana login gaya
        assertEquals(HttpStatusCode.Unauthorized, c.get("/v1/manifest") { header("X-Api-Key", devKey) }.status)             // purani device-chaabi gayi

        // Naya token purane ko hata deta hai; cross-site (Origin) se nahi
        c.js("/api/auth/forgot", """{"email":"a@example.com"}"""); for (i in 1..40) { if (mail.sent.size > 1) break; Thread.sleep(50) }
        c.js("/api/auth/forgot", """{"email":"a@example.com"}"""); for (i in 1..40) { if (mail.sent.size > 2) break; Thread.sleep(50) }
        assertEquals(HttpStatusCode.BadRequest, c.js("/api/auth/reset", """{"token":"${mail.tokenOf(1)}","password":"brand-new-pass"}""").status)
        assertEquals(HttpStatusCode.Forbidden, c.request("/api/auth/reset") { method = HttpMethod.Post; header(HttpHeaders.ContentType, "application/json"); header(HttpHeaders.Origin, "http://evil.example"); setBody("""{"token":"${mail.tokenOf(2)}","password":"brand-new-pass"}""") }.status)
        assertEquals(HttpStatusCode.OK, c.js("/api/auth/reset", """{"token":"${mail.tokenOf(2)}","password":"third-new-pass"}""").status)
    }

    @Test fun forgotIsRateLimitedEvenWhenEmailFails() = testApplication {
        val mail = CaptureMailer(fail = true)
        application { cloudModule(data(), "adm", mailer = mail, publicUrl = "https://cloud.example.test") }
        val c = createClient { followRedirects = false }
        c.js("/api/auth/signup", cred("a@example.com", "correct-horse"))
        val codes = (1..4).map { c.js("/api/auth/forgot", """{"email":"a@example.com"}""").status }       // email fail ho to bhi jawab wahi
        assertEquals(listOf(HttpStatusCode.OK, HttpStatusCode.OK, HttpStatusCode.OK, HttpStatusCode.TooManyRequests), codes)
    }

    @Test fun forgotHiddenWhenMailOff() = testApplication {
        application { cloudModule(data(), "adm", mailer = null, publicUrl = null) }
        val c = createClient { followRedirects = false }
        assertTrue(c.get("/api/auth/features").bodyAsText().contains("\"passwordReset\":false"))
        assertEquals(HttpStatusCode.ServiceUnavailable, c.js("/api/auth/forgot", """{"email":"a@example.com"}""").status)
    }
}

class MailerTest {
    private fun env(vararg p: Pair<String, String>): (String) -> String? = p.toMap().let { m -> { k: String -> m[k] } }

    @Test fun configSelectsProvidersAndRejectsMistakes() {
        assertNull(MailFactory.fromEnv(env()))
        assertEquals("log", MailFactory.fromEnv(env("MAIL_PROVIDER" to "log"))!!.name)
        val g = MailFactory.fromEnv(env("MAIL_PROVIDER" to "gmail", "MAIL_FROM" to "me@gmail.com", "MAIL_SMTP_USER" to "me@gmail.com", "MAIL_SMTP_PASSWORD" to "app-pass"))
        assertEquals("gmail", g!!.name)
        assertFailsWith<MailConfigException> { MailFactory.fromEnv(env("MAIL_PROVIDER" to "nope", "MAIL_FROM" to "a@b.com")) }
        assertFailsWith<MailConfigException> { MailFactory.fromEnv(env("MAIL_PROVIDER" to "smtp", "MAIL_FROM" to "a@b.com")) }                       // host nahi
        assertFailsWith<MailConfigException> { MailFactory.fromEnv(env("MAIL_PROVIDER" to "gmail")) }                                                // from nahi
        assertFailsWith<MailConfigException> { MailFactory.fromEnv(env("MAIL_PROVIDER" to "gmail", "MAIL_FROM" to "a@b.com", "MAIL_SMTP_USER" to "u")) } // sirf user
        assertFailsWith<MailConfigException> { MailFactory.fromEnv(env("MAIL_PROVIDER" to "gmail", "MAIL_FROM" to "a\r\nBcc: x@y.com")) }            // header injection
        assertFailsWith<MailConfigException> { MailFactory.fromEnv(env("MAIL_PROVIDER" to "webhook", "MAIL_FROM" to "a@b.com", "MAIL_WEBHOOK_URL" to "http://evil.example/x")) }
        assertFailsWith<MailConfigException> { MailFactory.fromEnv(env("MAIL_PROVIDER" to "smtp", "MAIL_FROM" to "a@b.com", "MAIL_SMTP_HOST" to "mail.example.com", "MAIL_SMTP_SECURITY" to "none", "MAIL_SMTP_USER" to "u", "MAIL_SMTP_PASSWORD" to "p")) }
    }

    /** Asli SMTP baat-cheet ek chhote nakli server se: AUTH, MAIL/RCPT/DATA, Hindi subject/body ka encoding, header injection roka hua. */
    @Test fun smtpSpeaksProtocolToFakeServer() {
        val srv = ServerSocket(0, 1, java.net.InetAddress.getByName("127.0.0.1")); val lines = CopyOnWriteArrayList<String>(); val data = StringBuilder()
        val t = Thread {
            srv.accept().use { s ->
                val rd = s.getInputStream().bufferedReader(); val out = s.getOutputStream()
                fun say(x: String) { out.write((x + "\r\n").toByteArray()); out.flush() }
                say("220 fake ESMTP"); var inData = false
                while (true) {
                    val l = rd.readLine() ?: break
                    if (inData) { if (l == ".") { inData = false; say("250 queued") } else data.append(l).append('\n'); continue }
                    lines.add(l)
                    when {
                        l.startsWith("EHLO") -> { out.write("250-fake\r\n250-AUTH PLAIN LOGIN\r\n250 8BITMIME\r\n".toByteArray()); out.flush() }
                        l.startsWith("AUTH PLAIN") -> say("235 ok")
                        l.startsWith("MAIL") || l.startsWith("RCPT") -> say("250 ok")
                        l == "DATA" -> { inData = true; say("354 go") }
                        l == "QUIT" -> { say("221 bye"); break }
                        else -> say("500 ?")
                    }
                }
            }
        }.apply { start() }
        val m = SmtpMailer("smtp", "127.0.0.1", srv.localPort, "none", "user", "pw", "noreply@example.com", "JugnuClip")
        m.send("rahul@example.com", "पासवर्ड रीसेट", "नमस्ते\nhttps://x.test/reset?token=abc")
        t.join(3000)
        assertTrue(lines.any { it == "AUTH PLAIN " + java.util.Base64.getEncoder().encodeToString("\u0000user\u0000pw".toByteArray()) })
        assertTrue("MAIL FROM:<noreply@example.com>" in lines && "RCPT TO:<rahul@example.com>" in lines)
        val msg = data.toString()
        assertTrue(msg.contains("To: <rahul@example.com>") && msg.contains("Content-Transfer-Encoding: base64"))
        val subj = Regex("Subject: =\\?UTF-8\\?B\\?(.+?)\\?=").find(msg)!!.groupValues[1]
        assertEquals("पासवर्ड रीसेट", String(java.util.Base64.getDecoder().decode(subj), Charsets.UTF_8))
        val body = String(java.util.Base64.getMimeDecoder().decode(msg.substringAfter("\n\n")), Charsets.UTF_8)
        assertEquals("नमस्ते\nhttps://x.test/reset?token=abc", body.trim())
        // header injection: rok diya
        assertFailsWith<IllegalArgumentException> { m.send("a@b.com\r\nBcc: x@y.com", "s", "t") }
        assertEquals("Hi Bcc: x", Smtp.headerText("Hi\r\nBcc: x"))
        srv.close()
    }

    @Test fun smtpServerErrorGivesClearReason() {
        val srv = ServerSocket(0, 1, java.net.InetAddress.getByName("127.0.0.1"))
        Thread { srv.accept().use { s -> s.getOutputStream().write("554 no service\r\n".toByteArray()) } }.start()
        val e = assertFailsWith<java.io.IOException> { SmtpMailer("smtp", "127.0.0.1", srv.localPort, "none", null, null, "a@b.com", "V").send("x@y.com", "s", "t") }
        assertTrue(e.message!!.contains("554"), e.message); srv.close()
    }
}
