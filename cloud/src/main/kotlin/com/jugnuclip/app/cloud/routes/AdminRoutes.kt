package com.jugnuclip.app.cloud.routes

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.json.*
import com.jugnuclip.app.cloud.accounts.RateLimiter
import com.jugnuclip.app.cloud.accounts.UserStore
import com.jugnuclip.app.cloud.admin.AdminAuth
import com.jugnuclip.app.cloud.keys.KeyStore
import com.jugnuclip.app.cloud.platform.*

private const val ADMIN_COOKIE = "vm_admin"

/**
 * Platform ke maalik ke liye: /api/admin/... (login alag, .env wale email/password se).
 * Gintiyan, users ki suchi aur har user ka chhota upyog-saar, aur notification bhejna.
 */
fun Route.adminRoutes(
    admin: AdminAuth, users: UserStore, keys: KeyStore, platform: PlatformStore, hub: NoticeHub,
    secureCookie: Boolean, trustProxy: Boolean = false, mailer: com.jugnuclip.app.cloud.mail.Mailer? = null, publicUrl: String? = null,
    editorLogs: EditorLogStore? = null,
) {
    val loginLimit = RateLimiter(5, 10 * 60_000L)
    val mailLimit = RateLimiter(10, 10 * 60_000L)

    fun ApplicationCall.sameOrigin(): Boolean {
        val o = request.headers[HttpHeaders.Origin] ?: request.headers[HttpHeaders.Referrer] ?: return true
        val host = request.headers[HttpHeaders.Host] ?: return false
        return runCatching { java.net.URI(o).authority == host }.getOrDefault(false)
    }
    fun ApplicationCall.cookie() = request.cookies[ADMIN_COOKIE]
    suspend fun ApplicationCall.noStore() { response.headers.append(HttpHeaders.CacheControl, "no-store") }

    /** Admin session ho (aur badlaav wale call me CSRF theek ho). */
    suspend fun ApplicationCall.requireAdmin(mutating: Boolean = false): Boolean {
        noStore()
        if (!admin.valid(cookie())) { error(HttpStatusCode.Unauthorized, "loginRequired"); return false }
        if (mutating && (!sameOrigin() || !admin.csrfOk(cookie(), request.headers["X-CSRF"]))) { error(HttpStatusCode.Forbidden, "badRequest"); return false }
        return true
    }

    post("/api/admin/login") {
        call.noStore()
        if (!call.sameOrigin()) return@post call.error(HttpStatusCode.Forbidden, "badRequest")
        if (!loginLimit.allow(call.clientIp(trustProxy))) return@post call.error(HttpStatusCode.TooManyRequests, "tooMany")
        val b = runCatching { Json.parseToJsonElement(call.receiveText()).jsonObject }.getOrNull() ?: return@post call.error(HttpStatusCode.BadRequest, "badRequest")
        if (!admin.credentialsOk(b["email"]?.jsonPrimitive?.contentOrNull.orEmpty(), b["password"]?.jsonPrimitive?.contentOrNull.orEmpty()))
            return@post call.error(HttpStatusCode.Unauthorized, "badLogin")
        call.response.cookies.append(Cookie(ADMIN_COOKIE, admin.issue(), path = "/", httpOnly = true, secure = secureCookie, maxAge = 8 * 3600,
            extensions = mapOf("SameSite" to "Strict")))
        call.json(buildJsonObject { put("ok", true) })
    }

    post("/api/admin/logout") {
        if (!call.sameOrigin()) return@post call.error(HttpStatusCode.Forbidden, "badRequest")
        call.response.cookies.append(Cookie(ADMIN_COOKIE, "", path = "/", maxAge = 0, httpOnly = true))
        call.json(buildJsonObject { put("ok", true) })
    }

    get("/api/admin/me") {
        if (!call.requireAdmin()) return@get
        call.json(buildJsonObject { put("csrf", admin.csrf(call.cookie()!!)) })
    }

    get("/api/admin/stats") {
        if (!call.requireAdmin()) return@get
        val now = System.currentTimeMillis(); val usage = platform.usageByOwner(now); val all = users.list(); val ks = keys.list()
        val keyUsers = ks.mapNotNull { it.userId }.toSet()
        call.json(buildJsonObject {
            put("totalUsers", all.size)
            put("usersWithKey", all.count { it.id in keyUsers })
            put("newUsers7d", all.count { now - it.createdAt <= 7 * DAY_MS })
            put("active7d", usage.values.count { (it.lastSeen ?: 0) >= now - 7 * DAY_MS })
            put("active30d", usage.values.count { (it.lastSeen ?: 0) >= now - 30 * DAY_MS })
            put("installs", usage.values.sumOf { it.devices })
            put("jobs30d", usage.values.sumOf { it.jobs30d })
            put("downloadBytes30d", usage.values.sumOf { it.downloadBytes30d })
        })
    }

    get("/api/admin/users") {
        if (!call.requireAdmin()) return@get
        val q = call.request.queryParameters["q"]?.trim()?.lowercase().orEmpty()
        val page = (call.request.queryParameters["page"]?.toIntOrNull() ?: 0).coerceAtLeast(0)
        val size = (call.request.queryParameters["size"]?.toIntOrNull() ?: 25).coerceIn(1, 100)
        val now = System.currentTimeMillis(); val usage = platform.usageByOwner(now); val ks = keys.list()
        val rows = users.list().filter { q.isEmpty() || it.email.contains(q) }.map { u ->
            val mine = ks.filter { it.userId == u.id }; val use = usage[u.id]
            buildJsonObject {
                put("id", u.id); put("email", u.email); put("plan", u.plan); put("createdAt", u.createdAt)
                put("key", if (mine.any { it.revoked }) "revoked" else if (mine.isNotEmpty()) "active" else "none"); put("keyCount", mine.count { !it.revoked })
                put("lastSeen", use?.lastSeen); put("platform", use?.platform); put("appVersion", use?.appVersion)
                put("devices", use?.devices ?: 0); put("jobs30d", use?.jobs30d ?: 0); put("downloadBytes30d", use?.downloadBytes30d ?: 0)
            }
        }.sortedByDescending { it["createdAt"]!!.jsonPrimitive.long }
        call.json(buildJsonObject {
            put("total", rows.size); put("page", page); put("size", size)
            put("items", JsonArray(rows.drop(page * size).take(size)))
        })
    }

    /** User ko band karo: sabhi chaabiyan radd; chaabi na ho to ek radd pankti banti hai, taaki wo nayi na le sake. */
    post("/api/admin/users/{id}/revoke") {
        if (!call.requireAdmin(mutating = true)) return@post
        val u = users.get(call.parameters["id"].orEmpty()) ?: return@post call.error(HttpStatusCode.NotFound, "userMissing")
        val mine = keys.listForUser(u.id)
        if (mine.isEmpty()) keys.revoke(keys.create(u.email, u.id).first) else mine.forEach { keys.revoke(it.id) }
        call.json(buildJsonObject { put("revoked", true) })
    }

    /** Band user ko wapas kholo (galti se band ho gaya ho to). Uske purane device-kunji nahi lautte; ऐप me dobara login karna hoga. */
    post("/api/admin/users/{id}/unblock") {
        if (!call.requireAdmin(mutating = true)) return@post
        val u = users.get(call.parameters["id"].orEmpty()) ?: return@post call.error(HttpStatusCode.NotFound, "userMissing")
        keys.deleteRevokedForUser(u.id)
        call.json(buildJsonObject { put("unblocked", true) })
    }

    get("/api/admin/mail") {
        if (!call.requireAdmin()) return@get
        call.json(buildJsonObject { put("configured", mailer != null); put("provider", mailer?.name); put("publicUrl", publicUrl); put("resetEnabled", mailer != null && publicUrl != null) })
    }

    /** Jaanch: ek test email bhejo; fail ho to wajah (sirf admin ko dikhti hai). */
    post("/api/admin/mail-test") {
        if (!call.requireAdmin(mutating = true)) return@post
        val m = mailer ?: return@post call.error(HttpStatusCode.ServiceUnavailable, "mailOff")
        val b = runCatching { Json.parseToJsonElement(call.receiveText()).jsonObject }.getOrNull() ?: return@post call.error(HttpStatusCode.BadRequest, "badRequest")
        val to = b["to"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (!mailLimit.allow("mail")) return@post call.error(HttpStatusCode.TooManyRequests, "tooMany")
        runCatching { kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { m.send(to, "JugnuClip test email", "Email setup is working. / ईमेल सेटअप चल रहा है।") } }
            .onSuccess { call.json(buildJsonObject { put("ok", true) }) }
            .onFailure { call.json(buildJsonObject { put("error", "mailFailed"); put("detail", (it.message ?: it.javaClass.simpleName).take(300)) }, HttpStatusCode.BadGateway) }
    }

    post("/api/admin/keys/{id}/revoke") {
        if (!call.requireAdmin(mutating = true)) return@post
        if (keys.revoke(call.parameters["id"].orEmpty())) call.json(buildJsonObject { put("revoked", true) }) else call.error(HttpStatusCode.NotFound, "keyMissing")
    }

    /** Notification: `email` do to sirf us user ko, na do to sabko. */
    post("/api/admin/notices") {
        if (!call.requireAdmin(mutating = true)) return@post
        val b = runCatching { Json.parseToJsonElement(call.receiveText()).jsonObject }.getOrNull() ?: return@post call.error(HttpStatusCode.BadRequest, "badRequest")
        val title = b["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(); val body = b["body"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (title.isEmpty() || title.length > 80 || body.isEmpty() || body.length > 500) return@post call.error(HttpStatusCode.BadRequest, "noticeLength")
        val email = b["email"]?.jsonPrimitive?.contentOrNull?.trim()?.lowercase().orEmpty()
        val target: String? = if (email.isEmpty()) null else (users.list().firstOrNull { it.email == email }?.id ?: return@post call.error(HttpStatusCode.NotFound, "userMissing"))
        val n = platform.addNotice(title, body, target)
        hub.publish(n) // jude hue ऐप ko turant; baaki ko agli baar jodte hi (catch-up)
        call.json(buildJsonObject { put("id", n.id); put("target", if (target == null) "all" else email) }, HttpStatusCode.Created)
    }

    get("/api/admin/notices") {
        if (!call.requireAdmin()) return@get
        val byId = users.list().associateBy { it.id }
        call.json(JsonArray(platform.recentNotices(50).map { n ->
            buildJsonObject { put("id", n.id); put("title", n.title); put("body", n.body); put("createdAt", n.createdAt)
                put("target", n.userId?.let { byId[it]?.email ?: "?" } ?: "all") }
        }))
    }

    // ---- Bug / crash reports (users ke ऐप se, jinhone ijazat di)
    get("/api/admin/crash-settings") {
        if (!call.requireAdmin()) return@get
        call.json(buildJsonObject { put("retentionDays", platform.crashRetentionDays()) })
    }

    put("/api/admin/crash-settings") {
        if (!call.requireAdmin(mutating = true)) return@put
        val b = runCatching { Json.parseToJsonElement(call.receiveText()).jsonObject }.getOrNull() ?: return@put call.error(HttpStatusCode.BadRequest, "badRequest")
        val d = b["retentionDays"]?.jsonPrimitive?.intOrNull
        if (d == null || d !in 1..365) return@put call.error(HttpStatusCode.BadRequest, "badRequest")
        platform.setCrashRetentionDays(d); platform.purgeCrashes()
        call.json(buildJsonObject { put("retentionDays", d) })
    }

    get("/api/admin/ad-settings") {
        if (!call.requireAdmin()) return@get
        val a = platform.adSettings()
        call.json(buildJsonObject { put("enabled", a.enabled); put("waitSec", a.waitSec) })
    }

    put("/api/admin/ad-settings") {
        if (!call.requireAdmin(mutating = true)) return@put
        val b = runCatching { Json.parseToJsonElement(call.receiveText()).jsonObject }.getOrNull() ?: return@put call.error(HttpStatusCode.BadRequest, "badRequest")
        val on = b["enabled"]?.jsonPrimitive?.booleanOrNull
        val wait = b["waitSec"]?.jsonPrimitive?.intOrNull
        if (on == null || wait == null || wait !in 0..AdSettings.MAX_WAIT) return@put call.error(HttpStatusCode.BadRequest, "badRequest")
        platform.setAdSettings(AdSettings(on, wait))
        call.json(buildJsonObject { put("enabled", on); put("waitSec", wait) })
    }

    get("/api/admin/crashes") {
        if (!call.requireAdmin()) return@get
        platform.purgeCrashes()
        val byId = users.list().associateBy { it.id }
        call.json(JsonArray(platform.recentCrashes(300, 0).map { c ->
            buildJsonObject {
                put("id", c.id); put("createdAt", c.createdAt); put("kind", c.kind); put("signature", c.signature); put("title", c.title)
                put("platform", c.platform); put("appVersion", c.appVersion); put("installId", c.installId.take(8))
                put("user", byId[c.owner]?.email ?: if (c.owner.startsWith("key:")) "key" else "?")
            }
        }))
    }

    get("/api/admin/crashes/{id}") {
        if (!call.requireAdmin()) return@get
        val c = call.parameters["id"]?.toLongOrNull()?.let(platform::crash) ?: return@get call.error(HttpStatusCode.NotFound, "notFound")
        call.json(buildJsonObject { put("id", c.id); put("title", c.title); put("body", c.body); put("createdAt", c.createdAt); put("kind", c.kind) })
    }

    // ---- Developer ke debug build ki editor REC-log (+ aawaz): dekhna, sthiti (open / fixing / fixed / wontfix) aur tippani likhna
    fun metaJson(m: EditorLogStore.Meta, user: String) = buildJsonObject {
        put("id", m.id); put("createdAt", m.createdAt); put("user", user); put("device", m.device); put("appVersion", m.appVersion)
        put("hasAudio", m.hasAudio); put("status", m.status); put("note", m.note); put("edits", m.edits); put("problems", m.problems); put("seconds", m.seconds)
    }
    get("/api/admin/editor-logs") {
        if (!call.requireAdmin()) return@get
        val byId = users.list().associateBy { it.id }
        call.json(JsonArray((editorLogs?.list() ?: emptyList()).map { m -> metaJson(m, byId[m.owner]?.email ?: if (m.owner.startsWith("key:")) "key" else m.owner.take(12)) }))
    }
    get("/api/admin/editor-logs/{id}") {
        if (!call.requireAdmin()) return@get
        val id = call.parameters["id"].orEmpty()
        val m = editorLogs?.meta(id) ?: return@get call.error(HttpStatusCode.NotFound, "notFound")
        val byId = users.list().associateBy { it.id }
        call.json(buildJsonObject { put("meta", metaJson(m, byId[m.owner]?.email ?: m.owner.take(12))); put("text", editorLogs.text(id).orEmpty()) })
    }
    get("/api/admin/editor-logs/{id}/audio") {
        if (!call.requireAdmin()) return@get
        val f = editorLogs?.audio(call.parameters["id"].orEmpty()) ?: return@get call.error(HttpStatusCode.NotFound, "notFound")
        call.respondBytes(f.readBytes(), ContentType("audio", "mp4"))
    }
    put("/api/admin/editor-logs/{id}") {
        if (!call.requireAdmin(mutating = true)) return@put
        val b = runCatching { Json.parseToJsonElement(call.receiveText()).jsonObject }.getOrNull() ?: return@put call.error(HttpStatusCode.BadRequest, "badRequest")
        val ok = editorLogs?.update(call.parameters["id"].orEmpty(), b["status"]?.jsonPrimitive?.contentOrNull.orEmpty(), b["note"]?.jsonPrimitive?.contentOrNull.orEmpty()) == true
        if (ok) call.json(buildJsonObject { put("ok", true) }) else call.error(HttpStatusCode.BadRequest, "badRequest")
    }
    delete("/api/admin/editor-logs/{id}") {
        if (!call.requireAdmin(mutating = true)) return@delete
        if (editorLogs?.delete(call.parameters["id"].orEmpty()) == true) call.json(buildJsonObject { put("ok", true) }) else call.error(HttpStatusCode.NotFound, "notFound")
    }

    delete("/api/admin/crashes/{id}") {
        if (!call.requireAdmin(mutating = true)) return@delete
        val ok = call.parameters["id"]?.toLongOrNull()?.let(platform::deleteCrash) == true
        if (ok) call.json(buildJsonObject { put("ok", true) }) else call.error(HttpStatusCode.NotFound, "notFound")
    }
}
