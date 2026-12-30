package com.jugnuclip.app.cloud

import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import com.jugnuclip.app.cloud.accounts.UserStore
import com.jugnuclip.app.cloud.db.*
import org.junit.Assume.assumeTrue
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import javax.sql.DataSource
import kotlin.test.*

/** Asli PostgreSQL par. Chalane ke liye: TEST_DATABASE_URL (+ TEST_DATABASE_USER / TEST_DATABASE_PASSWORD) set karo, warna chhoot jaata hai. */
class PgTest {
    private fun ds(): DataSource {
        val url = System.getenv("TEST_DATABASE_URL"); assumeTrue("TEST_DATABASE_URL set nahi", url != null)
        val d = Database.connect(url!!, System.getenv("TEST_DATABASE_USER"), System.getenv("TEST_DATABASE_PASSWORD"))
        d.connection.use { c -> c.createStatement().use { it.execute("TRUNCATE sessions, api_keys, users, devices, usage_daily, notices, settings, look_logs CASCADE") } }
        return d
    }

    @Test fun usersSignupLoginAndUniqueEmail() {
        val u = PgUserStore(ds())
        assertIs<UserStore.Signup.Invalid>(u.signup("bad", "longenough1"))
        assertIs<UserStore.Signup.Invalid>(u.signup("a@b.com", "short"))
        val ok = assertIs<UserStore.Signup.Ok>(u.signup("Ravi@Example.com", "correct-horse"))
        assertEquals("ravi@example.com", ok.user.email); assertEquals("", u.get(ok.user.id)!!.name)
        val named = assertIs<UserStore.Signup.Ok>(u.signup("m@example.com", "correct-horse", name = "  मीना\n \u202E देवी ")).user; assertEquals("मीना देवी", u.get(named.id)!!.name)
        assertIs<UserStore.Signup.EmailTaken>(u.signup("ravi@example.com", "other-pass-1"))
        assertNotNull(u.authenticate("RAVI@example.com", "correct-horse"))
        assertNull(u.authenticate("ravi@example.com", "wrong-pass-1"))
        assertNull(u.authenticate("nobody@example.com", "whatever-1"))
        assertEquals(ok.user.id, u.get(ok.user.id)!!.id)
    }

    @Test fun deviceKeysAreSeparateAndOldestIsEvictedOnPostgres() {
        val d = ds(); val u = PgUserStore(d); val k = PgKeyStore(d)
        val user = (u.signup("a@b.com", "secret-pass-1") as UserStore.Signup.Ok).user
        val keys = (1..4).map { k.addDevice(user.id, "dev$it", 3, now = 1000L + it).second }
        assertFalse(k.isValid(keys[0]), "sabse purani hat jani chahiye")
        assertTrue(keys.drop(1).all { k.isValid(it) })
        assertEquals(3, k.listForUser(user.id).size)
        assertTrue(k.list().none { it.hash.startsWith("vm_") }) // asli chaabi nahi, hash
        // user ka apna hataya hua device vs admin ki radd ki hui pankti
        val e = k.listForUser(user.id)
        assertTrue(k.delete(e[0].id)); assertFalse(k.isValid(keys[1]))
        k.revoke(e[1].id)
        assertEquals(1, k.deleteActiveForUser(user.id))              // sirf chalu wali hati
        assertTrue(k.listForUser(user.id).single().revoked)           // radd wali rehti hai: user band hi rahta hai
    }

    @Test fun resetTokensAreSingleUseAndExpireOnPostgres() {
        val d = ds(); val user = (PgUserStore(d).signup("a@b.com", "secret-pass-1") as UserStore.Signup.Ok).user
        val r = PgResetStore(d)
        val t1 = r.create(user.id, now = 1000, ttlMs = 5000); val t2 = r.create(user.id, now = 2000, ttlMs = 5000)
        assertNull(r.consume(t1, now = 2500), "naya token purane ko hata deta hai")
        assertEquals(user.id, r.consume(t2, now = 2500)); assertNull(r.consume(t2, now = 2501), "ek hi baar")
        val t3 = r.create(user.id, now = 10_000, ttlMs = 1000); assertNull(r.consume(t3, now = 12_000), "meyaad poori")
        assertNull(r.consume("galat", 0)); assertNull(r.consume(null, 0))
        // password badalna
        val us = PgUserStore(d)
        assertEquals("password", us.setPassword(user.id, "short")); assertNull(us.setPassword(user.id, "brand-new-pass"))
        assertNull(us.authenticate("a@b.com", "secret-pass-1")); assertNotNull(us.authenticate("a@b.com", "brand-new-pass"))
        val ss = PgSessionStore(d); val (tok, _) = ss.create(user.id); ss.destroyAll(user.id); assertNull(ss.get(tok))
    }

    @Test fun keysValidateAndRevoke() {
        val k = PgKeyStore(ds())
        assertFalse(k.any())
        val (id, key) = k.create("Ravi")
        assertTrue(k.any() && k.isValid(key)); assertFalse(k.isValid("vm_nope")); assertFalse(k.isValid(null))
        assertTrue(k.revoke(id)); assertFalse(k.isValid(key)); assertFalse(k.revoke("nope"))
    }

    @Test fun sessionsSurviveRestartAndExpire() {
        val d = ds(); val user = (PgUserStore(d).signup("a@b.com", "secret-pass-1") as UserStore.Signup.Ok).user
        val s1 = PgSessionStore(d, ttlMs = 1000)
        val (tok, sess) = s1.create(user.id, now = 10_000)
        val s2 = PgSessionStore(d, ttlMs = 1000) // "server dobara chala"
        assertEquals(sess.csrf, s2.get(tok, now = 10_500)!!.csrf)
        assertNull(s2.get(tok, now = 12_000)) // meyaad poori
        assertNull(s2.get("galat", now = 10_500))
        val (t2, _) = s2.create(user.id, now = 20_000); s2.destroy(t2); assertNull(s2.get(t2, now = 20_001))
    }

    @Test fun fullFlowOverHttpOnPostgres() = testApplication {
        val d = ds()
        application { cloudModule(kotlin.io.path.createTempDirectory("c").toFile(), "adm", dataSource = d) }
        val c = createClient { followRedirects = false }
        val up = c.post("/api/auth/signup") { header(HttpHeaders.ContentType, "application/json"); setBody("""{"email":"r@x.com","password":"correct-horse"}""") }
        assertEquals(HttpStatusCode.Created, up.status)
        val cookie = up.headers.getAll(HttpHeaders.SetCookie)!!.first { it.startsWith("vm_session=") }.substringBefore(";")
        val csrf = Regex("\"csrf\":\"([^\"]+)\"").find(up.bodyAsText())!!.groupValues[1]
        suspend fun appKey() = c.post("/api/app/key") { header(HttpHeaders.ContentType, "application/json"); setBody("""{"email":"r@x.com","password":"correct-horse","device":"Mac"}""") }
        val made = appKey(); assertEquals(HttpStatusCode.Created, made.status)
        val key = Regex("vm_[A-Za-z0-9_-]+").find(made.bodyAsText())!!.value
        assertNotEquals(key, Regex("vm_[A-Za-z0-9_-]+").find(appKey().bodyAsText())!!.value)   // har device ki apni chaabi
        assertEquals(HttpStatusCode.Unauthorized, c.get("/v1/manifest").status)
        assertEquals(HttpStatusCode.OK, c.get("/v1/manifest") { header("X-Api-Key", key) }.status)
        assertEquals(HttpStatusCode.OK, c.get("/api/auth/me") { header(HttpHeaders.Cookie, cookie) }.status)
    }

    @Test fun platformUsageAndNoticesOnPostgres() {
        val p = PgPlatformStore(ds()); val t0 = 10 * com.jugnuclip.app.cloud.platform.DAY_MS
        p.recordUsage("u1", com.jugnuclip.app.cloud.platform.UsageReport("install-0001", "macOS", "1.0", mapOf("job:text2reel" to 2, "heartbeat" to 1)), t0)
        p.recordUsage("u1", com.jugnuclip.app.cloud.platform.UsageReport("install-0001", "macOS", "1.1", mapOf("job:text2reel" to 3)), t0 + 1000)
        p.recordUsage("u1", com.jugnuclip.app.cloud.platform.UsageReport("install-0002", "Android", "1.1", mapOf("job:makereel" to 1)), t0 + 2000)
        p.addDownloadBytes("u1", 500, t0); p.addDownloadBytes("u1", 700, t0 + 5)
        assertEquals(1200, p.downloadedToday("u1", t0 + 10)); assertEquals(0, p.downloadedToday("u1", t0 + com.jugnuclip.app.cloud.platform.DAY_MS))
        val u = p.usageByOwner(t0 + 5000)["u1"]!!
        assertEquals(2, u.devices); assertEquals(6, u.jobs30d); assertEquals(1200, u.downloadBytes30d); assertEquals("Android", u.platform)
        assertNull(p.usageByOwner(t0 + 40 * com.jugnuclip.app.cloud.platform.DAY_MS)["u1"]?.takeIf { it.jobs30d > 0 }) // 30 din se purana ginti me nahi
        val all = p.addNotice("A", "sab", null); val one = p.addNotice("B", "ek", "u1"); p.addNotice("C", "kisi aur ka", "u2")
        assertEquals(listOf("A", "B"), p.noticesFor("u1", 0).map { it.title })
        assertEquals(listOf("B"), p.noticesFor("u1", all.id).map { it.title })
        assertEquals(listOf("A"), p.noticesFor("u3", 0).map { it.title })
        assertEquals(3, p.recentNotices(10).size); assertTrue(one.id > all.id)
    }

    /** Dobara install = wahi phone; doosra user = apni alag pankti, pehle wala bana rahe; purani bina-pehchaan wali install usi me mil jaye. Dono store ek jaise. */
    @Test fun oneDeviceManyInstallsAndUsers() {
        for (p in listOf(PgPlatformStore(ds()), com.jugnuclip.app.cloud.platform.MemoryPlatformStore())) {
            val phone = "cd".repeat(32); fun beat(owner: String, install: String, device: String, at: Long) = p.recordUsage(owner, com.jugnuclip.app.cloud.platform.UsageReport(install, "Android", "1", mapOf("heartbeat" to 1), device), at)
            beat("a", "install-old", "", 100); beat("a", "install-older", "", 50); assertEquals(2, p.usageByOwner(1000)["a"]!!.devices)
            beat("a", "install-old", phone, 200); assertEquals(1, p.usageByOwner(1000)["a"]!!.devices); assertEquals(100, p.deviceRows("a").first { it.known }.first)
            beat("a", "install-new", phone, 300); beat("b", "install-new", phone, 400); beat("a", "install-new", phone, 500)
            assertEquals(1, p.usageByOwner(1000)["a"]!!.devices); assertEquals(1, p.usageByOwner(1000)["b"]!!.devices)
            assertEquals(listOf("a" to 500L, "b" to 400L), p.deviceRows().filter { it.known }.map { it.owner to it.last })
            p.deleteOwner("a"); assertEquals(listOf("b"), p.deviceRows().map { it.owner })
        }
    }

    @Test fun looksAndSettingsOnPostgres() {
        val s = PgPlatformStore(ds()); assertNull(s.setting("look_log")); s.setSetting("look_log", "off"); s.setSetting("look_log", "on"); assertEquals("on", s.setting("look_log"))
        repeat(3) { s.addLook("u$it", "{\"n\":$it}") }; assertEquals(listOf("u2", "u1", "u0"), s.looks().map { it.owner }); s.addLook("old", "{}", 5L); s.addLook("u1", "{}"); assertTrue(s.looks().none { it.owner == "old" }); s.deleteOwner("u1"); assertEquals(listOf("u2", "u0"), s.looks().map { it.owner }); assertEquals(2, s.clearLooks())
    }
}
