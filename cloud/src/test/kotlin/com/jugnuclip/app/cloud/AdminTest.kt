package com.jugnuclip.app.cloud

import kotlinx.serialization.json.*
import io.ktor.client.HttpClient
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import com.jugnuclip.app.cloud.admin.AdminAuth
import java.io.File
import kotlin.test.*
import io.ktor.client.plugins.websocket.webSocket
import kotlinx.coroutines.launch
import io.ktor.websocket.readText
import io.ktor.client.statement.readRawBytes

class AdminTest {
    private val admin = AdminAuth("owner@example.com", "owner-pass-12345", "s3cret-session-key-0123456789")
    private fun data() = kotlin.io.path.createTempDirectory("cloud").toFile().also {
        File(it, "tools").mkdirs(); File(it, "tools/doctor.py").writeText("print('hi')")
    }
    private fun cookie(r: HttpResponse, name: String) = r.headers.getAll(HttpHeaders.SetCookie).orEmpty().first { it.startsWith("$name=") }.substringBefore(";")
    private suspend fun HttpClient.json(method: HttpMethod, path: String, body: String? = null, cookie: String? = null, csrf: String? = null) =
        request(path) {
            this.method = method
            if (body != null) { header(HttpHeaders.ContentType, "application/json"); setBody(body) }
            if (cookie != null) header(HttpHeaders.Cookie, cookie)
            if (csrf != null) header("X-CSRF", csrf)
        }

    @Test fun adminLoginIsSeparateAndLockedDown() = testApplication {
        application { cloudModule(data(), null, admin = admin) }
        val c = createClient { followRedirects = false }
        assertEquals(HttpStatusCode.Unauthorized, c.get("/api/admin/stats").status)
        assertEquals(HttpStatusCode.Unauthorized, c.json(HttpMethod.Post, "/api/admin/login", """{"email":"owner@example.com","password":"wrong"}""").status)
        // normal user signup se admin nahi banta
        c.json(HttpMethod.Post, "/api/auth/signup", """{"email":"owner@example.com","password":"correct-horse"}""")
        assertEquals(HttpStatusCode.Unauthorized, c.get("/api/admin/stats").status)
        val ok = c.json(HttpMethod.Post, "/api/admin/login", """{"email":"OWNER@example.com","password":"owner-pass-12345"}""")
        assertEquals(HttpStatusCode.OK, ok.status)
        assertTrue(ok.headers.getAll(HttpHeaders.SetCookie)!!.any { it.contains("HttpOnly") && it.contains("SameSite=Strict") })
        val ck = cookie(ok, "vm_admin")
        assertEquals(HttpStatusCode.OK, c.get("/api/admin/stats") { header(HttpHeaders.Cookie, ck) }.status)
        assertEquals(HttpStatusCode.Unauthorized, c.get("/api/admin/stats") { header(HttpHeaders.Cookie, ck.dropLast(2) + "xx") }.status) // cookie badli
        assertEquals(HttpStatusCode.Unauthorized, c.get("/api/admin/stats") { header(HttpHeaders.Cookie, "vm_admin=9999999999999.abc.def") }.status)
    }

    @Test fun adminDisabledWithoutStrongPassword() = testApplication {
        application { cloudModule(data(), null, admin = AdminAuth("a@b.com", "short", null)) }
        assertEquals(HttpStatusCode.Unauthorized, createClient { followRedirects = false }.json(HttpMethod.Post, "/api/admin/login", """{"email":"a@b.com","password":"short"}""").status)
    }

    @Test fun adminSeesUsersUsageAndSendsNotices() = testApplication {
        application { cloudModule(data(), null, admin = admin) }
        val c = createClient { followRedirects = false }
        // do users, dono apni chaabi banate hain
        suspend fun user(email: String): Pair<String, String> {
            val up = c.json(HttpMethod.Post, "/api/auth/signup", """{"email":"$email","password":"correct-horse"}""")
            val ck = cookie(up, "vm_session")
            val key = Regex("vm_[A-Za-z0-9_-]+").find(c.json(HttpMethod.Post, "/api/app/key", """{"email":"$email","password":"correct-horse"}""").bodyAsText())!!.value
            return key to ck
        }
        val (k1, _) = user("one@example.com"); val (k2, _) = user("two@example.com")

        // ऐप ginti bhejta hai
        suspend fun usage(key: String, install: String, body: String) = c.post("/v1/usage") {
            header("X-Api-Key", key); header(HttpHeaders.ContentType, "application/json"); setBody(body) }
        assertEquals(HttpStatusCode.Created, usage(k1, "install-0001", """{"installId":"install-0001","platform":"macOS","appVersion":"1.0.0","counts":{"job:text2reel":3,"job:makereel":1,"evil key":9,"heartbeat":1}}""").status)
        assertEquals(HttpStatusCode.BadRequest, usage(k1, "x", """{"installId":"x","platform":"macOS","appVersion":"1","counts":{}}""").status) // chhota id
        assertEquals(HttpStatusCode.OK, c.get("/v1/tools/doctor.py") { header("X-Api-Key", k1) }.status) // 11 byte ka download gina jata hai

        val ck = cookie(c.json(HttpMethod.Post, "/api/admin/login", """{"email":"owner@example.com","password":"owner-pass-12345"}"""), "vm_admin")
        val csrf = Regex("\"csrf\":\"([^\"]+)\"").find(c.get("/api/admin/me") { header(HttpHeaders.Cookie, ck) }.bodyAsText())!!.groupValues[1]
        val stats = c.get("/api/admin/stats") { header(HttpHeaders.Cookie, ck) }.bodyAsText()
        assertTrue(stats.contains("\"totalUsers\":2") && stats.contains("\"usersWithKey\":2") && stats.contains("\"active7d\":1") && stats.contains("\"jobs30d\":4"), stats)
        // chart: 30 din, dono aaj jude; jis user ne app chalaya uska platform
        assertTrue(Regex("\"signups\":\\[(0,){29}2]").containsMatchIn(stats) && stats.contains("\"platforms\":{\"macOS\":1}") && stats.contains("\"crashes7d\":") && stats.contains("\"logsOpen\":0"), stats)
        // user ki jaankari: device, kaam kism ke hisaab se, roz ki ginti; bina login ya galat id par kuchh nahi
        val one = Regex("\"id\":\"([^\"]+)\",\"email\":\"one@example.com\"").find(c.get("/api/admin/users") { header(HttpHeaders.Cookie, ck) }.bodyAsText())!!.groupValues[1]
        val info = c.get("/api/admin/users/$one") { header(HttpHeaders.Cookie, ck) }.bodyAsText()
        assertTrue(info.contains("\"platform\":\"macOS\"") && info.contains("\"text2reel\":3") && Regex("\"jobDays\":\\[(0,){29}4]").containsMatchIn(info) && info.contains("\"downloads\":1") && !info.contains("heartbeat"), info)
        assertEquals(HttpStatusCode.Unauthorized, c.get("/api/admin/users/$one").status); assertEquals(HttpStatusCode.NotFound, c.get("/api/admin/users/nahi") { header(HttpHeaders.Cookie, ck) }.status)
        val list = c.get("/api/admin/users") { header(HttpHeaders.Cookie, ck) }.bodyAsText()
        assertTrue(list.contains("one@example.com") && list.contains("two@example.com") && list.contains("\"platform\":\"macOS\"") && list.contains("\"downloadBytes30d\":11"), list)
        assertFalse(list.contains(k1) || list.contains("salt") || list.contains("hash"))
        assertTrue(c.get("/api/admin/users?q=two") { header(HttpHeaders.Cookie, ck) }.bodyAsText().let { it.contains("two@") && !it.contains("one@") })

        // notification: bina CSRF ke nahi; sabko aur ek ko
        assertEquals(HttpStatusCode.Forbidden, c.json(HttpMethod.Post, "/api/admin/notices", """{"title":"t","body":"b"}""", cookie = ck).status)
        assertEquals(HttpStatusCode.BadRequest, c.json(HttpMethod.Post, "/api/admin/notices", """{"title":"","body":"b"}""", cookie = ck, csrf = csrf).status)
        assertEquals(HttpStatusCode.NotFound, c.json(HttpMethod.Post, "/api/admin/notices", """{"title":"t","body":"b","email":"nobody@example.com"}""", cookie = ck, csrf = csrf).status)
        assertEquals(HttpStatusCode.Created, c.json(HttpMethod.Post, "/api/admin/notices", """{"title":"Sabke liye","body":"Naya version aaya"}""", cookie = ck, csrf = csrf).status)
        assertEquals(HttpStatusCode.Created, c.json(HttpMethod.Post, "/api/admin/notices", """{"title":"Sirf ek","body":"Aapki yojana badli","email":"one@example.com"}""", cookie = ck, csrf = csrf).status)
        val n1 = c.get("/v1/notifications?after=0") { header("X-Api-Key", k1) }.bodyAsText()
        val n2 = c.get("/v1/notifications?after=0") { header("X-Api-Key", k2) }.bodyAsText()
        assertTrue(n1.contains("Sabke liye") && n1.contains("Sirf ek"), n1)
        assertTrue(n2.contains("Sabke liye") && !n2.contains("Sirf ek"), n2) // doosre user ko nahi
        assertEquals("""{"items":[]}""", c.get("/v1/notifications?after=2") { header("X-Api-Key", k1) }.bodyAsText()) // cursor ke baad kuch nahi
        assertEquals(HttpStatusCode.Unauthorized, c.get("/v1/notifications").status) // kunji ke bina nahi

        // ek phone, do user, aur dobara install: phone ek hi, dono user alag, maalik ko dikhe
        val phone = "ab".repeat(32); suspend fun beat(key: String, install: String) = usage(key, install, """{"installId":"$install","deviceId":"$phone","platform":"Android","appVersion":"2.0","counts":{"heartbeat":1}}""").status
        for ((k, i) in listOf(k1 to "phone-aaaa", k1 to "phone-bbbb", k2 to "phone-bbbb", k1 to "phone-bbbb")) assertEquals(HttpStatusCode.Created, beat(k, i))
        val listNow = c.get("/api/admin/users") { header(HttpHeaders.Cookie, ck) }.bodyAsText(); assertEquals(2, Regex("\"devices\":1,\"sharedWith\":1").findAll(listNow).count(), listNow)
        val both = c.get("/api/admin/shared-devices") { header(HttpHeaders.Cookie, ck) }.bodyAsText(); assertTrue("one@example.com" in both && "two@example.com" in both && phone !in both, both); assertEquals(HttpStatusCode.Unauthorized, c.get("/api/admin/shared-devices").status)
        assertTrue(c.get("/api/admin/stats") { header(HttpHeaders.Cookie, ck) }.bodyAsText().contains("\"sharedDevices\":1"))
        suspend fun shown(q: String) = Regex("\"email\":\"([^\"]+)\"").findAll(c.get("/api/admin/users?$q") { header(HttpHeaders.Cookie, ck) }.bodyAsText()).map { it.groupValues[1].take(3) }.toList()
        assertEquals(setOf("one", "two"), shown("show=shared").toSet()); assertEquals(emptyList(), shown("show=blocked")); assertEquals(emptyList(), shown("show=never")); assertEquals("one", shown("sort=jobs").first())

        val clock = 1_800_000_000_000L
        fun at(w: String) = com.jugnuclip.app.cloud.platform.LookRules.at(kotlinx.serialization.json.JsonObject(mapOf("when" to kotlinx.serialization.json.Json.parseToJsonElement(w))), clock)
        assertEquals(clock - 5000, at("${clock - 5000}")); for (w in listOf("${clock + 9}", "5", "\"x\"", "null")) assertEquals(clock, at(w))
        // reel log: app bheje, maalik dekhe, nishaan lagaye, band kare
        suspend fun look(body: String) = c.request("/v1/look") { method = HttpMethod.Post; header("X-Api-Key", k1); header(HttpHeaders.ContentType, "application/json"); setBody(body) }
        val note = """{"installId":"phone-aaaa","appVersion":"1.0","ms":900,"seconds":5.5,"made":true,"cuts":5,"onBeat":4,"shots":[{"at":0,"len":1.5,"photo":true,"move":"IN","join":"CUT","person":"CLOSE","ideas":["Slow zoom in"],"path":"/sdcard/x.mp4"}],"steps":[{"name":"3D Scroller","ours":"","have":"NO","at":28},{"name":"x","have":"HAAN"}],"gaps":[{"kind":"unknown","name":"transition","at":2.1},{"kind":"missing","name":"Annular  Rolling\n"},{"kind":"alias","name":"Player 3","ours":"3D wall"},{"kind":"hack","name":"x"}]}"""
        assertEquals(HttpStatusCode.Created, look(note).status); assertEquals(HttpStatusCode.Created, look(note).status); assertEquals(HttpStatusCode.BadRequest, look("""{"gaps":[]}""").status)
        val seen = c.get("/api/admin/looks") { header(HttpHeaders.Cookie, ck) }.bodyAsText(); assertTrue(seen.contains("\"key\":\"missing:annular rolling\"") && seen.contains("\"times\":2") && seen.contains("\"ours\":\"3D wall\"") && seen.contains("\"on\":true"), seen); assertTrue(seen.contains("\"name\":\"3D Scroller\",\"ours\":\"\",\"have\":\"NO\"") && !seen.contains("HAAN")); assertFalse(seen.contains("sdcard") || seen.contains("hack"))
        assertEquals(HttpStatusCode.Unauthorized, c.get("/api/admin/looks").status); assertEquals(HttpStatusCode.Forbidden, c.json(HttpMethod.Put, "/api/admin/looks", """{"on":false}""", cookie = ck).status)
        assertEquals(HttpStatusCode.OK, c.json(HttpMethod.Put, "/api/admin/looks", """{"key":"missing:annular rolling","status":"doing","note":"agle hafte"}""", cookie = ck, csrf = csrf).status); assertEquals(HttpStatusCode.BadRequest, c.json(HttpMethod.Put, "/api/admin/looks", """{"key":"x:y","status":"doing"}""", cookie = ck, csrf = csrf).status)
        assertTrue(c.get("/api/admin/looks") { header(HttpHeaders.Cookie, ck) }.bodyAsText().contains("\"status\":\"doing\",\"note\":\"agle hafte\""))
        assertEquals(HttpStatusCode.OK, c.json(HttpMethod.Put, "/api/admin/looks", """{"on":false}""", cookie = ck, csrf = csrf).status); assertTrue(look(note).bodyAsText().contains("false")); assertTrue(c.get("/v1/plan") { header("X-Api-Key", k1) }.bodyAsText().contains("\"lookLog\":false")); assertTrue(c.get("/api/admin/looks") { header(HttpHeaders.Cookie, ck) }.bodyAsText().contains("\"total\":2"))

        // "Make one like this": pehle kisi ko nahi, phir chune khate ko, phir sabko
        suspend fun menu(key: String) = c.get("/v1/plan") { header("X-Api-Key", key) }.bodyAsText().contains("\"likeThis\":true")
        suspend fun rule(body: String) = c.json(HttpMethod.Put, "/api/admin/looks", body, cookie = ck, csrf = csrf).status
        val me = Regex("\"id\":\"([^\"]+)\",\"email\":\"one@example.com\"").find(list)!!.groupValues[1]
        assertFalse(menu(k1)); assertEquals(HttpStatusCode.BadRequest, rule("""{"user":"nahi-hai","allow":true}""")); assertEquals(HttpStatusCode.Forbidden, c.json(HttpMethod.Put, "/api/admin/looks", """{"forAll":true}""", cookie = ck).status)
        assertEquals(HttpStatusCode.OK, rule("""{"user":"$me","allow":true}""")); assertTrue(menu(k1)); assertFalse(menu(k2))   // chuna hua hi, doosra nahi
        // editor ke test app me: sirf chuna hua khata; sabke liye khulne par bhi baaki ko nahi. Likhi baat bani rahti hai
        suspend fun trial(key: String, body: String? = null, id: String = "hsl") = if (body == null) c.get("/v1/tests") { header("X-Api-Key", key) } else c.request("/v1/tests/$id") { method = HttpMethod.Put; header("X-Api-Key", key); setBody(body) }
        assertEquals(HttpStatusCode.OK, c.json(HttpMethod.Put, "/api/admin/tests/hsl", """{"status":"","note":"meri baat"}""", cookie = ck, csrf = csrf).status)
        assertEquals(HttpStatusCode.NotFound, trial(k2).status); assertEquals(HttpStatusCode.NotFound, trial(k2, """{"status":"ok"}""").status); assertTrue(trial(k1).bodyAsText().contains("\"tl-split\""))
        assertEquals(HttpStatusCode.OK, trial(k1, """{"status":"bad","device":"CPH2467"}""").status); assertEquals(HttpStatusCode.BadRequest, trial(k1, """{"status":"bad"}""", "nahi-hai").status); assertEquals(HttpStatusCode.BadRequest, trial(k1, """{"status":""}""").status); assertEquals(HttpStatusCode.BadRequest, trial(k1, """{"status":"retest"}""").status)
        assertEquals(HttpStatusCode.OK, trial(k1, """{"status":"ok","when":${System.currentTimeMillis() - 3_600_000}}""").status)   // ek ghanta purana, abhi pahuncha: naya wala rahe
        // doosra user: uski suchi aur ginti alag; maalik ka likha hua achhoota
        val you = Json.parseToJsonElement(c.get("/api/admin/looks") { header(HttpHeaders.Cookie, ck) }.bodyAsText()).jsonObject["users"]!!.jsonArray.map { it.jsonObject["id"]!!.jsonPrimitive.content }.first { it != me }
        fun String.has(id: String, st: String) = contains("{\"id\":\"$id\",\"status\":\"$st\"}")
        assertEquals(HttpStatusCode.OK, rule("""{"user":"$you","allow":true}""")); assertFalse(trial(k2).bodyAsText().contains("\"id\":\"hsl\",\"status\"")); assertEquals(HttpStatusCode.OK, trial(k2, """{"status":"ok","device":"Pixel"}""").status); assertTrue(trial(k2).bodyAsText().has("hsl", "ok")); assertTrue(trial(k1).bodyAsText().has("hsl", "bad"))
        val seenAll = Json.parseToJsonElement(c.get("/api/admin/tests") { header(HttpHeaders.Cookie, ck) }.bodyAsText()).jsonObject; val people = seenAll["testers"]!!.jsonArray.associate { t -> t.jsonObject["id"]!!.jsonPrimitive.content to t.jsonObject["marks"]!!.jsonObject["hsl"]!!.jsonObject }
        assertEquals("bad" to "CPH2467", people[me]!!.let { it["status"]!!.jsonPrimitive.content to it["device"]!!.jsonPrimitive.content }); assertEquals("ok", people[you]!!["status"]!!.jsonPrimitive.content); assertTrue(seenAll.toString().contains("meri baat"))
        // maalik "dobara jaanchein" kahe to dono ko phir se dikhe
        Thread.sleep(5); assertEquals(HttpStatusCode.OK, c.json(HttpMethod.Put, "/api/admin/tests/hsl", """{"status":"retest","note":"meri baat"}""", cookie = ck, csrf = csrf).status); assertTrue(trial(k1).bodyAsText().has("hsl", "retest")); assertTrue(trial(k2).bodyAsText().has("hsl", "retest"))
        Thread.sleep(5); assertEquals(HttpStatusCode.OK, trial(k1, """{"status":"ok"}""").status); assertTrue(trial(k1).bodyAsText().has("hsl", "ok")); assertTrue(trial(k2).bodyAsText().has("hsl", "retest")); assertEquals(HttpStatusCode.OK, rule("""{"user":"$you","allow":false}"""))
        assertEquals(HttpStatusCode.OK, rule("""{"user":"$me","allow":false}""")); assertFalse(menu(k1)); assertEquals(HttpStatusCode.OK, rule("""{"forAll":true}""")); assertTrue(menu(k1)); assertEquals(HttpStatusCode.NotFound, trial(k1).status); assertEquals(HttpStatusCode.OK, rule("""{"forAll":false}""")); assertFalse(menu(k1))

        // user ki chaabi radd
        val uid = Regex("\"id\":\"([^\"]+)\",\"email\":\"one@example.com\"").find(list)!!.groupValues[1]
        assertEquals(HttpStatusCode.OK, c.json(HttpMethod.Post, "/api/admin/users/$uid/revoke", cookie = ck, csrf = csrf).status)
        assertEquals(HttpStatusCode.Unauthorized, c.get("/v1/notifications") { header("X-Api-Key", k1) }.status)
    }

    @Test fun crashReportsCollectedCleanedAndShownToAdminOnly() = testApplication {
        application { cloudModule(data(), null, admin = admin) }
        val c = createClient { followRedirects = false }
        c.json(HttpMethod.Post, "/api/auth/signup", """{"email":"u@example.com","password":"correct-horse"}""")
        val key = Regex("vm_[A-Za-z0-9_-]+").find(c.json(HttpMethod.Post, "/api/app/key", """{"email":"u@example.com","password":"correct-horse"}""").bodyAsText())!!.value
        suspend fun send(body: String) = c.post("/v1/crash") { header("X-Api-Key", key); header(HttpHeaders.ContentType, "application/json"); setBody(body) }
        val body = "java.lang.IllegalStateException: boom at /Users/someone/Movies/a.mp4 token=abc123\\n\\tat org.x.Foo.bar(Foo.kt:42)"
        assertEquals(HttpStatusCode.Created, send("""{"installId":"install-0001","platform":"macOS","appVersion":"1.0.0","kind":"crash","title":"uncaught crash","body":"$body"}""").status)
        assertEquals(HttpStatusCode.Created, send("""{"installId":"install-0001","platform":"macOS","appVersion":"1.0.0","kind":"crash","title":"uncaught crash","body":"$body"}""").status)
        assertEquals(HttpStatusCode.BadRequest, send("""{"installId":"x","platform":"macOS","appVersion":"1","kind":"crash","title":"t","body":"b"}""").status)   // chhota id
        assertEquals(HttpStatusCode.BadRequest, send("""{"installId":"install-0001","platform":"macOS","appVersion":"1","kind":"evil","title":"t","body":"b"}""").status)
        assertEquals(HttpStatusCode.Unauthorized, c.post("/v1/crash") { setBody("{}") }.status) // kunji ke bina nahi

        assertEquals(HttpStatusCode.Unauthorized, c.get("/api/admin/crashes").status) // admin ke bina nahi
        val ck = cookie(c.json(HttpMethod.Post, "/api/admin/login", """{"email":"owner@example.com","password":"owner-pass-12345"}"""), "vm_admin")
        val csrf = Regex("\"csrf\":\"([^\"]+)\"").find(c.get("/api/admin/me") { header(HttpHeaders.Cookie, ck) }.bodyAsText())!!.groupValues[1]
        val list = c.get("/api/admin/crashes") { header(HttpHeaders.Cookie, ck) }.bodyAsText()
        assertTrue(list.contains("u@example.com") && list.contains("IllegalStateException") && list.contains("\"kind\":\"crash\""), list)
        val id = Regex("\"id\":(\\d+)").find(list)!!.groupValues[1]
        val one = c.get("/api/admin/crashes/$id") { header(HttpHeaders.Cookie, ck) }.bodyAsText()
        assertTrue(one.contains("/~/Movies") && !one.contains("someone") && !one.contains("abc123"), one)   // ghar ka naam / token chhupe
        // retention: default 7, badla ja sakta hai, galat nahi chalta
        assertTrue(c.get("/api/admin/crash-settings") { header(HttpHeaders.Cookie, ck) }.bodyAsText().contains("\"retentionDays\":7"))
        assertEquals(HttpStatusCode.BadRequest, c.json(HttpMethod.Put, "/api/admin/crash-settings", """{"retentionDays":0}""", cookie = ck, csrf = csrf).status)
        assertEquals(HttpStatusCode.Forbidden, c.json(HttpMethod.Put, "/api/admin/crash-settings", """{"retentionDays":3}""", cookie = ck).status)
        assertEquals(HttpStatusCode.OK, c.json(HttpMethod.Put, "/api/admin/crash-settings", """{"retentionDays":3}""", cookie = ck, csrf = csrf).status)
        assertTrue(c.get("/api/admin/crash-settings") { header(HttpHeaders.Cookie, ck) }.bodyAsText().contains("\"retentionDays\":3"))
        // vigyapan setting: default chaalu + 5s; admin 0 kare to app ko wahi mile; galat maan nahi
        val ads = "/api/admin/ad-settings"
        assertEquals(HttpStatusCode.Unauthorized, c.get(ads).status)
        assertTrue(c.get(ads) { header(HttpHeaders.Cookie, ck) }.bodyAsText().contains("\"waitSec\":5"))
        assertEquals(HttpStatusCode.Forbidden, c.json(HttpMethod.Put, ads, """{"enabled":true,"waitSec":0}""", cookie = ck).status)
        assertEquals(HttpStatusCode.BadRequest, c.json(HttpMethod.Put, ads, """{"enabled":true,"waitSec":99}""", cookie = ck, csrf = csrf).status)
        assertEquals(HttpStatusCode.OK, c.json(HttpMethod.Put, ads, """{"enabled":true,"waitSec":0}""", cookie = ck, csrf = csrf).status)
        assertTrue(c.get("/v1/plan") { header("X-Api-Key", key) }.bodyAsText().contains("\"adWaitSec\":0"))
        assertEquals(HttpStatusCode.Forbidden, c.json(HttpMethod.Delete, "/api/admin/crashes/$id", cookie = ck).status) // bina CSRF nahi
        assertEquals(HttpStatusCode.OK, c.json(HttpMethod.Delete, "/api/admin/crashes/$id", cookie = ck, csrf = csrf).status)
        assertEquals(HttpStatusCode.NotFound, c.get("/api/admin/crashes/$id") { header(HttpHeaders.Cookie, ck) }.status)
    }

    @Test fun editorLogsUploadedAndShownToAdminOnly() = testApplication {
        application { cloudModule(data(), null, admin = admin) }
        val c = createClient { followRedirects = false }
        c.json(HttpMethod.Post, "/api/auth/signup", """{"email":"dev@example.com","password":"correct-horse"}""")
        val key = Regex("vm_[A-Za-z0-9_-]+").find(c.json(HttpMethod.Post, "/api/app/key", """{"email":"dev@example.com","password":"correct-horse"}""").bodyAsText())!!.value
        val log = "JugnuClip editor log\nDevice: OnePlus CPH2467, Android 15\n=== 3. WHAT HAPPENED ===\n+0.005s   REC   recording started\n+9.5s   REC   recording stopped\n=== 5. SUMMARY ===\nedits: 2, undo: 0\nProblems found automatically (x): 1\n"
        val audio = java.util.Base64.getEncoder().encodeToString(ByteArray(2000) { it.toByte() })
        suspend fun send(body: String, k: String? = key) = c.post("/v1/editor-log") { if (k != null) header("X-Api-Key", k); header(HttpHeaders.ContentType, "application/json"); setBody(body) }
        assertEquals(HttpStatusCode.Unauthorized, send("{}", null).status)
        assertEquals(HttpStatusCode.BadRequest, send("""{"text":"koi aur text"}""").status)          // log jaisa nahi
        val ok = send("""{"installId":"install-0001","appVersion":"1.0","text":"${log.replace("\n", "\\n")}","audio":"$audio"}""")
        assertEquals(HttpStatusCode.Created, ok.status)
        val id = Regex("\"id\":\"([a-z0-9]+)\"").find(ok.bodyAsText())!!.groupValues[1]

        assertEquals(HttpStatusCode.Unauthorized, c.get("/api/admin/editor-logs").status)           // admin ke bina nahi
        val ck = cookie(c.json(HttpMethod.Post, "/api/admin/login", """{"email":"owner@example.com","password":"owner-pass-12345"}"""), "vm_admin")
        val csrf = Regex("\"csrf\":\"([^\"]+)\"").find(c.get("/api/admin/me") { header(HttpHeaders.Cookie, ck) }.bodyAsText())!!.groupValues[1]
        val list = c.get("/api/admin/editor-logs") { header(HttpHeaders.Cookie, ck) }.bodyAsText()
        assertTrue(list.contains(id) && list.contains("dev@example.com") && list.contains("\"edits\":2") && list.contains("\"problems\":1") && list.contains("\"seconds\":9") && list.contains("\"hasAudio\":true") && list.contains("\"status\":\"open\""), list)
        assertTrue(c.get("/api/admin/editor-logs/$id") { header(HttpHeaders.Cookie, ck) }.bodyAsText().contains("OnePlus"))
        assertEquals(2000, c.get("/api/admin/editor-logs/$id/audio") { header(HttpHeaders.Cookie, ck) }.readRawBytes().size)
        assertEquals(HttpStatusCode.NotFound, c.get("/api/admin/editor-logs/..%2F..%2Fkeys") { header(HttpHeaders.Cookie, ck) }.status)   // path ghusna nahi
        assertEquals(HttpStatusCode.Forbidden, c.json(HttpMethod.Put, "/api/admin/editor-logs/$id", """{"status":"fixed","note":"x"}""", cookie = ck).status)
        assertEquals(HttpStatusCode.BadRequest, c.json(HttpMethod.Put, "/api/admin/editor-logs/$id", """{"status":"weird","note":"x"}""", cookie = ck, csrf = csrf).status)
        assertEquals(HttpStatusCode.OK, c.json(HttpMethod.Put, "/api/admin/editor-logs/$id", """{"status":"fixed","note":"trim ki ginti theek ki"}""", cookie = ck, csrf = csrf).status)
        assertTrue(c.get("/api/admin/editor-logs") { header(HttpHeaders.Cookie, ck) }.bodyAsText().let { it.contains("\"status\":\"fixed\"") && it.contains("trim ki ginti") })
        assertEquals(HttpStatusCode.OK, c.json(HttpMethod.Delete, "/api/admin/editor-logs/$id", cookie = ck, csrf = csrf).status)
        assertEquals(HttpStatusCode.NotFound, c.get("/api/admin/editor-logs/$id") { header(HttpHeaders.Cookie, ck) }.status)
    }

    @Test fun dailyDownloadLimitAndSecurityHeaders() = testApplication {
        application { cloudModule(data(), "adm", dailyLimit = 20, admin = admin) }
        val c = createClient { followRedirects = false }
        val k = Regex("vm_[A-Za-z0-9_-]+").find(c.json(HttpMethod.Post, "/v1/admin/keys", """{"label":"t"}""").let {
            c.post("/v1/admin/keys") { header("X-Admin-Token", "adm"); setBody("""{"label":"t"}""") }.bodyAsText() })!!.value
        assertEquals(HttpStatusCode.OK, c.get("/v1/tools/doctor.py") { header("X-Api-Key", k) }.status)          // 11 byte
        val second = c.get("/v1/tools/doctor.py") { header("X-Api-Key", k) }                                      // 22 > 20
        assertEquals(HttpStatusCode.TooManyRequests, second.status)
        val h = c.get("/").headers
        assertEquals("nosniff", h["X-Content-Type-Options"]); assertEquals("DENY", h["X-Frame-Options"])
        assertTrue(h["Content-Security-Policy"]!!.contains("frame-ancestors 'none'"))
    }
}

class RangeTest {
    @Test fun partialContentAndHeadWork() = testApplication {
        val d = kotlin.io.path.createTempDirectory("cloud").toFile().also { File(it, "tools").mkdirs(); File(it, "tools/big.bin").writeBytes(ByteArray(1000) { i -> i.toByte() }) }
        application { cloudModule(d, null) }
        val c = createClient { followRedirects = false }
        val part = c.get("/v1/tools/big.bin") { header(HttpHeaders.Range, "bytes=900-") }
        assertEquals(HttpStatusCode.PartialContent, part.status)
        assertEquals(100, part.readRawBytes().size)
        assertEquals(HttpStatusCode.OK, c.head("/v1/tools/big.bin").status)
    }
}

class LiveNoticeTest {
    @Test fun websocketDeliversToAllOrOneUserOnly() = testApplication {
        val d = kotlin.io.path.createTempDirectory("cloud").toFile().also { File(it, "tools").mkdirs() }
        val admin = AdminAuth("owner@example.com", "owner-pass-12345", "s3cret-session-key-0123456789")
        application { cloudModule(d, "adm", admin = admin) }
        val c = createClient { followRedirects = false; install(io.ktor.client.plugins.websocket.WebSockets) }
        suspend fun user(email: String): String {
            c.post("/api/auth/signup") { header(HttpHeaders.ContentType, "application/json"); setBody("""{"email":"$email","password":"correct-horse"}""") }
            return Regex("vm_[A-Za-z0-9_-]+").find(c.post("/api/app/key") { header(HttpHeaders.ContentType, "application/json"); setBody("""{"email":"$email","password":"correct-horse"}""") }.bodyAsText())!!.value
        }
        val k1 = user("one@example.com"); val k2 = user("two@example.com")
        val login = c.post("/api/admin/login") { header(HttpHeaders.ContentType, "application/json"); setBody("""{"email":"owner@example.com","password":"owner-pass-12345"}""") }
        val ack = login.headers.getAll(HttpHeaders.SetCookie)!!.first { it.startsWith("vm_admin=") }.substringBefore(";")
        val csrf = Regex("\"csrf\":\"([^\"]+)\"").find(c.get("/api/admin/me") { header(HttpHeaders.Cookie, ack) }.bodyAsText())!!.groupValues[1]
        suspend fun send(json: String) = c.post("/api/admin/notices") { header(HttpHeaders.Cookie, ack); header("X-CSRF", csrf); header(HttpHeaders.ContentType, "application/json"); setBody(json) }

        // kunji ke bina nahi judta
        assertFails { c.webSocket("/v1/notifications/ws") { } }

        val got1 = kotlinx.coroutines.CompletableDeferred<List<String>>(); val got2 = kotlinx.coroutines.CompletableDeferred<List<String>>()
        kotlinx.coroutines.coroutineScope {
            val ready = java.util.concurrent.CountDownLatch(2)
            launch1(c, k1, ready, got1); launch1(c, k2, ready, got2)
            assertTrue(ready.await(5, java.util.concurrent.TimeUnit.SECONDS))
            Thread.sleep(300)
            send("""{"title":"Sabko","body":"hello"}"""); send("""{"title":"Sirf ek","body":"private","email":"one@example.com"}""")
            val a = kotlinx.coroutines.withTimeout(5000) { got1.await() }; val b = kotlinx.coroutines.withTimeout(5000) { got2.await() }
            assertTrue(a.size == 2 && a[0].contains("Sabko") && a[1].contains("Sirf ek"), a.toString())
            assertEquals(1, b.size); assertTrue(b[0].contains("Sabko"))     // doosre ko private nahi gaya
        }
    }

    private fun kotlinx.coroutines.CoroutineScope.launch1(c: HttpClient, key: String, ready: java.util.concurrent.CountDownLatch, out: kotlinx.coroutines.CompletableDeferred<List<String>>) {
        kotlinx.coroutines.GlobalScope.launch {
            c.webSocket("/v1/notifications/ws", { header("X-Api-Key", key) }) {
                ready.countDown(); val l = mutableListOf<String>()
                kotlinx.coroutines.withTimeoutOrNull(1500) { for (f in incoming) (f as? io.ktor.websocket.Frame.Text)?.let { l.add(it.readText()) } }
                out.complete(l)
            }
        }
    }
}

class CloudEnvModeTest {
    @Test fun cloudPicksModeFile() {
        val d = kotlin.io.path.createTempDirectory("env").toFile()
        File(d, ".env.production").writeText("X=1"); File(d, ".env.local").writeText("X=2")
        assertEquals(".env.production", com.jugnuclip.app.cloud.config.Env.candidates(d, "production", null).first { it.isFile }.name)
        assertEquals(".env.local", com.jugnuclip.app.cloud.config.Env.candidates(d, "local", null).first { it.isFile }.name)
    }
}
