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
    editorLogs: EditorLogStore? = null, guide: GuideStore? = null, vault: com.jugnuclip.app.cloud.projects.ProjectVault? = null, tests: TestStore? = null, roadmap: RoadmapStore? = null,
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

    /** Pehchane hue device jin par do ya zyada khate chale; har device ki pankti, haal ka user pehle. */
    fun shared(ids: Set<String>): List<List<DeviceRow>> = platform.deviceRows().filter { it.known && it.owner in ids }.groupBy { it.device }.values.filter { it.size > 1 }.sortedByDescending { it.size }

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
            // ek phone par do user ho to bhi phone ek hi
            val rows = platform.deviceRows()
            put("installs", rows.filter { it.known }.map { it.device }.distinct().size + rows.groupBy { it.owner }.values.filter { l -> l.none { it.known } }.sumOf { it.size })
            put("sharedDevices", shared(all.map { it.id }.toSet()).size)
            put("jobs30d", usage.values.sumOf { it.jobs30d })
            put("downloadBytes30d", usage.values.sumOf { it.downloadBytes30d })
            // dashboard ke chart: 30 din, aaj aakhri; din maalik ke yahan (India) ka
            val zone = java.time.ZoneId.of("Asia/Kolkata")
            fun day(ms: Long) = java.time.Instant.ofEpochMilli(ms).atZone(zone).toLocalDate().toEpochDay()
            val today = day(now)
            val perDay = all.groupingBy { today - day(it.createdAt) }.eachCount()
            put("signups", JsonArray((29L downTo 0L).map { JsonPrimitive(perDay[it] ?: 0) }))
            put("platforms", buildJsonObject { usage.values.mapNotNull { it.platform?.takeIf(String::isNotBlank) }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.forEach { (k, v) -> put(k, v) } })
            put("crashes7d", platform.recentCrashes(2000, 0).count { it.createdAt >= now - 7 * DAY_MS })
            put("logsOpen", editorLogs?.list()?.count { it.status == "open" } ?: 0)
        })
    }

    get("/api/admin/users") {
        if (!call.requireAdmin()) return@get
        val q = call.request.queryParameters["q"]?.trim()?.lowercase().orEmpty()
        val page = (call.request.queryParameters["page"]?.toIntOrNull() ?: 0).coerceAtLeast(0)
        val show = call.request.queryParameters["show"].orEmpty(); val sort = call.request.queryParameters["sort"].orEmpty()
        val size = (call.request.queryParameters["size"]?.toIntOrNull() ?: 25).coerceIn(1, 100)
        val now = System.currentTimeMillis(); val usage = platform.usageByOwner(now); val ks = keys.list()
        val mates = shared(users.list().map { it.id }.toSet())
        val rows = users.list().filter { q.isEmpty() || it.email.contains(q) || it.name.lowercase().contains(q) }.map { u ->
            val mine = ks.filter { it.userId == u.id }; val use = usage[u.id]
            buildJsonObject {
                put("id", u.id); put("email", u.email); put("name", u.name); put("plan", u.plan); put("createdAt", u.createdAt)
                put("key", if (mine.any { it.revoked }) "revoked" else if (mine.isNotEmpty()) "active" else "none"); put("keyCount", mine.count { !it.revoked })
                put("lastSeen", use?.lastSeen); put("platform", use?.platform); put("appVersion", use?.appVersion)
                put("devices", use?.devices ?: 0); put("sharedWith", mates.filter { l -> l.any { it.owner == u.id } }.flatten().map { it.owner }.distinct().count { it != u.id }); put("jobs30d", use?.jobs30d ?: 0); put("downloadBytes30d", use?.downloadBytes30d ?: 0)
            }
        }.filter { r -> fun n(k: String) = r[k]?.jsonPrimitive?.longOrNull ?: 0L
            when (show) { "active" -> n("lastSeen") >= now - 7 * DAY_MS; "never" -> n("lastSeen") == 0L; "blocked" -> r["key"]!!.jsonPrimitive.content == "revoked"; "shared" -> n("sharedWith") > 0; else -> true }
        }.sortedByDescending { r -> r[when (sort) { "seen" -> "lastSeen"; "jobs" -> "jobs30d"; "data" -> "downloadBytes30d"; else -> "createdAt" }]?.jsonPrimitive?.longOrNull ?: 0L }
        call.json(buildJsonObject {
            put("total", rows.size); put("page", page); put("size", size)
            put("items", JsonArray(rows.drop(page * size).take(size)))
        })
    }

    /** Ek hi phone / computer par chalne wale alag-alag user; sabse zyada user wala pehle. */
    get("/api/admin/shared-devices") {
        if (!call.requireAdmin()) return@get
        val everyone = users.list().associateBy { it.id }
        call.json(JsonArray(shared(everyone.keys).map { l -> buildJsonObject { put("platform", l[0].platform); put("version", l[0].version)
            put("users", JsonArray(l.map { d -> buildJsonObject { put("id", d.owner); put("email", everyone.getValue(d.owner).email); put("name", everyone.getValue(d.owner).name); put("first", d.first); put("last", d.last) } })) } }))
    }

    /** Ek user ki poori jaankari: device, 30 din ka kaam aur download, crash, cloud ki jagah. Uske project ke naam nahi, sirf kitne aur kitni jagah. */
    get("/api/admin/users/{id}") {
        if (!call.requireAdmin()) return@get
        val u = users.get(call.parameters["id"].orEmpty()) ?: return@get call.error(HttpStatusCode.NotFound, "userMissing")
        val now = System.currentTimeMillis(); val today = now / DAY_MS; val days = platform.ownerDays(u.id, now); val jobs = days.filter { it.kind.startsWith("job:") }
        fun perDay(list: List<OwnerDay>, of: (OwnerDay) -> Long) = JsonArray((29L downTo 0L).map { back -> JsonPrimitive(list.filter { it.day == today - back }.sumOf(of)) })
        val cloud = vault?.list(u.id)
        call.json(buildJsonObject {
            put("id", u.id); put("email", u.email); put("name", u.name); put("plan", u.plan); put("createdAt", u.createdAt)
            put("key", keys.listForUser(u.id).let { l -> if (l.any { it.revoked }) "revoked" else if (l.isNotEmpty()) "active" else "none" })
            val everyone = users.list().associateBy { it.id }; val mates = shared(everyone.keys)
            put("devices", JsonArray(platform.deviceRows(u.id).sortedByDescending { it.known }.map { d -> buildJsonObject { put("platform", d.platform); put("version", d.version); put("first", d.first); put("last", d.last); put("known", d.known)
                put("others", JsonArray(mates.firstOrNull { it[0].device == d.device }.orEmpty().filter { it.owner != u.id }.map { o -> buildJsonObject { put("id", o.owner); put("email", everyone.getValue(o.owner).email); put("last", o.last) } })) } }))
            put("jobs", buildJsonObject { jobs.groupBy { it.kind.removePrefix("job:") }.mapValues { (_, l) -> l.sumOf { it.n } }.entries.sortedByDescending { it.value }.forEach { (k, v) -> put(k, v) } })
            put("jobDays", perDay(jobs) { it.n }); put("byteDays", perDay(days.filter { it.kind == "download" }) { it.bytes }); put("downloads", days.filter { it.kind == "download" }.sumOf { it.n })
            put("crashes7d", platform.recentCrashes(2000, 0).count { it.owner == u.id && it.createdAt >= now - 7 * DAY_MS })
            put("cloudProjects", cloud?.get("items")?.jsonArray?.size ?: 0); put("cloudBytes", cloud?.get("used")?.jsonPrimitive?.longOrNull ?: 0L); put("cloudQuota", cloud?.get("quota")?.jsonPrimitive?.longOrNull ?: 0L)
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
    // ---- App guide: likhai, app ki screens, aur maalik ke apne video / photo ----
    get("/api/admin/guide") {
        if (!call.requireAdmin()) return@get
        val text = GuideStore.text() ?: return@get call.error(HttpStatusCode.NotFound, "notFound")
        call.json(buildJsonObject { Json.parseToJsonElement(text).jsonObject.forEach { (k, v) -> put(k, v) }
            put("media", JsonArray(guide?.list().orEmpty().map { m -> buildJsonObject { put("id", m.id); put("kind", m.kind.name.lowercase()); put("at", m.file.lastModified()); put("bytes", m.file.length()) } })) })
    }
    get("/api/admin/scripts") {
        if (!call.requireAdmin()) return@get
        call.json(Json.parseToJsonElement(GuideStore.scripts() ?: return@get call.error(HttpStatusCode.NotFound, "notFound")).jsonObject)
    }
    get("/api/admin/guide/shot/{name}") {
        if (!call.requireAdmin()) return@get
        val bytes = GuideStore.shot(call.parameters["name"].orEmpty()) ?: return@get call.error(HttpStatusCode.NotFound, "notFound")
        call.respondBytes(bytes, ContentType("image", "webp"))
    }
    get("/api/admin/guide/media/{id}/{kind}") {
        if (!call.requireAdmin()) return@get
        val m = GuideStore.Kind.of(call.parameters["kind"].orEmpty())?.let { guide?.find(call.parameters["id"].orEmpty(), it) } ?: return@get call.error(HttpStatusCode.NotFound, "notFound")
        call.respond(io.ktor.server.http.content.LocalFileContent(m.file, ContentType.parse(m.type)))
    }
    put("/api/admin/guide/media/{id}/{kind}") {
        if (!call.requireAdmin(mutating = true)) return@put
        val kind = GuideStore.Kind.of(call.parameters["kind"].orEmpty()) ?: return@put call.error(HttpStatusCode.BadRequest, "badRequest")
        if ((call.request.contentLength() ?: Long.MAX_VALUE) > GuideStore.MAX) return@put call.error(HttpStatusCode.PayloadTooLarge, "fileTooBig")
        val bytes = call.receive<ByteArray>()
        if (guide?.put(call.parameters["id"].orEmpty(), kind, bytes) == null) return@put call.error(HttpStatusCode.UnsupportedMediaType, "fileType")
        call.json(buildJsonObject { put("ok", true) })
    }
    delete("/api/admin/guide/media/{id}/{kind}") {
        if (!call.requireAdmin(mutating = true)) return@delete
        if (GuideStore.Kind.of(call.parameters["kind"].orEmpty())?.let { guide?.delete(call.parameters["id"].orEmpty(), it) } == true) call.json(buildJsonObject { put("ok", true) }) else call.error(HttpStatusCode.NotFound, "notFound")
    }

    // ---- Editor ke test: suchi, nateeja, likhi baat aur tasveerein ----
    fun resultJson(r: TestStore.Result) = buildJsonObject { put("id", r.id); put("status", r.status); put("note", r.note); put("device", r.device); put("at", r.at); put("pics", JsonArray(r.pics.map(::JsonPrimitive))) }
    fun reportJson(r: TestStore.Report) = buildJsonObject { put("id", r.id); put("kind", r.kind); put("name", r.name); put("group", r.group); put("status", r.status); put("note", r.note); put("device", r.device); put("at", r.at); put("made", r.made); put("pics", JsonArray(r.pics.map(::JsonPrimitive))) }
    get("/api/admin/tests") {
        if (!call.requireAdmin()) return@get
        val text = TestStore.text() ?: return@get call.error(HttpStatusCode.NotFound, "notFound")
        call.json(buildJsonObject { Json.parseToJsonElement(text).jsonObject.forEach { (k, v) -> put(k, v) }; put("results", JsonArray(tests?.list().orEmpty().map(::resultJson))); put("reports", JsonArray(tests?.reports().orEmpty().map(::reportJson)))
            put("testers", JsonArray(tests?.marks().orEmpty().groupBy { it.user }.map { (id, l) -> val u = users.get(id); buildJsonObject { put("id", id); put("name", u?.name.orEmpty()); put("email", u?.email.orEmpty())
                put("marks", JsonObject(l.associate { it.id to buildJsonObject { put("status", it.status); put("device", it.device); put("at", it.at) } })) } })) })
    }
    put("/api/admin/tests/{id}") {
        if (!call.requireAdmin(mutating = true)) return@put
        val b = runCatching { Json.parseToJsonElement(call.receiveText()).jsonObject }.getOrNull() ?: return@put call.error(HttpStatusCode.BadRequest, "badRequest")
        fun s(k: String) = (b[k] as? JsonPrimitive)?.contentOrNull.orEmpty()
        call.json(resultJson(tests?.save(call.parameters["id"].orEmpty(), s("status"), s("note"), s("device")) ?: return@put call.error(HttpStatusCode.BadRequest, "badRequest")))
    }
    suspend fun ApplicationCall.fields(): (String) -> String { val b = runCatching { Json.parseToJsonElement(receiveText()).jsonObject }.getOrNull(); return { k -> (b?.get(k) as? JsonPrimitive)?.contentOrNull.orEmpty() } }
    suspend fun ApplicationCall.report(id: String?) {
        if (!requireAdmin(mutating = true)) return
        val f = fields(); json(reportJson(tests?.saveReport(id, f("kind"), f("name"), f("group"), f("status").ifEmpty { "open" }, f("note"), f("device")) ?: return error(HttpStatusCode.BadRequest, "badRequest")))
    }
    post("/api/admin/tests/reports") { call.report(null) }
    put("/api/admin/tests/reports/{id}") { call.report(call.parameters["id"].orEmpty()) }
    delete("/api/admin/tests/reports/{id}") {
        if (!call.requireAdmin(mutating = true)) return@delete
        if (tests?.deleteReport(call.parameters["id"].orEmpty()) == true) call.json(buildJsonObject { put("ok", true) }) else call.error(HttpStatusCode.NotFound, "notFound")
    }
    post("/api/admin/tests/{id}/pics") {
        if (!call.requireAdmin(mutating = true)) return@post
        val id = call.parameters["id"].orEmpty()
        if ((call.request.contentLength() ?: Long.MAX_VALUE) > GuideStore.MAX) return@post call.error(HttpStatusCode.PayloadTooLarge, "fileTooBig")
        if (tests == null || tests.full(id)) return@post call.error(HttpStatusCode.Conflict, "tooMany")
        val name = tests.addPic(id, call.receive<ByteArray>()) ?: return@post call.error(HttpStatusCode.UnsupportedMediaType, "fileType")
        call.json(buildJsonObject { put("name", name) })
    }
    get("/api/admin/tests/pics/{name}") {
        if (!call.requireAdmin()) return@get
        val (file, type) = tests?.pic(call.parameters["name"].orEmpty()) ?: return@get call.error(HttpStatusCode.NotFound, "notFound")
        call.respond(io.ktor.server.http.content.LocalFileContent(file, ContentType.parse(type)))
    }
    delete("/api/admin/tests/pics/{name}") {
        if (!call.requireAdmin(mutating = true)) return@delete
        if (tests?.deletePic(call.parameters["name"].orEmpty()) == true) call.json(buildJsonObject { put("ok", true) }) else call.error(HttpStatusCode.NotFound, "notFound")
    }

    // ---- Aage ka kaam: suchi, haal, zaroorat, apna kaam ----
    get("/api/admin/roadmap") {
        if (!call.requireAdmin()) return@get
        call.json(buildJsonObject { put("areas", RoadmapStore.areas); put("items", JsonArray(roadmap?.items().orEmpty())) })
    }
    post("/api/admin/roadmap") {
        if (!call.requireAdmin(mutating = true)) return@post
        val f = call.fields(); val id = roadmap?.add(f("name"), f("about"), f("area"), f("first").toIntOrNull() ?: 0) ?: return@post call.error(HttpStatusCode.BadRequest, "badRequest")
        call.json(buildJsonObject { put("id", id) })
    }
    put("/api/admin/roadmap/{id}") {
        if (!call.requireAdmin(mutating = true)) return@put
        val f = call.fields()
        if (roadmap?.save(call.parameters["id"].orEmpty(), f("status"), f("first").toIntOrNull() ?: 0, f("note")) == true) call.json(buildJsonObject { put("ok", true) }) else call.error(HttpStatusCode.BadRequest, "badRequest")
    }
    delete("/api/admin/roadmap/{id}") {
        if (!call.requireAdmin(mutating = true)) return@delete
        if (roadmap?.delete(call.parameters["id"].orEmpty()) == true) call.json(buildJsonObject { put("ok", true) }) else call.error(HttpStatusCode.NotFound, "notFound")
    }

    // "Video dekhkar banao" ka log: kya nahi mila (naam ke hisaab se jodkar) aur har baar ka byora
    fun lookMarks() = runCatching { Json.parseToJsonElement(platform.setting("look_status").orEmpty()).jsonObject }.getOrDefault(JsonObject(emptyMap()))
    get("/api/admin/looks") {
        if (!call.requireAdmin()) return@get
        val byId = users.list().associateBy { it.id }; val marks = lookMarks(); val all = platform.looks().mapNotNull { r -> runCatching { Json.parseToJsonElement(r.body).jsonObject }.getOrNull()?.let { r to it } }
        val gaps = all.flatMap { (r, b) -> b["gaps"]!!.jsonArray.map { r to it.jsonObject } }.groupBy { (_, g) -> LookRules.key(g["kind"]!!.jsonPrimitive.content, g["name"]!!.jsonPrimitive.content) }
        call.json(buildJsonObject {
            put("on", platform.setting("look_log") != "off"); put("total", all.size); put("forAll", LookRules.forAll(platform)); val chosen = LookRules.chosen(platform)
            put("users", JsonArray(byId.values.map { u -> buildJsonObject { put("id", u.id); put("name", u.name); put("email", u.email); put("on", u.id in chosen) } })); put("names", LookRules.names)
            put("gaps", JsonArray(gaps.entries.sortedByDescending { it.value.size }.map { (key, l) -> val g = l.first().second; val m = marks[key] as? JsonObject
                buildJsonObject { put("key", key); put("kind", g["kind"]!!); put("name", g["name"]!!); put("ours", g["ours"]!!); put("times", l.size); put("users", l.map { it.first.owner }.distinct().size); put("last", l.maxOf { it.first.at }); put("status", m?.get("status") ?: JsonPrimitive("open")); put("note", m?.get("note") ?: JsonPrimitive("")) } }))
            put("logs", JsonArray(all.take(60).map { (r, b) -> buildJsonObject { put("id", r.id); put("at", r.at); val u = byId[r.owner]; put("user", u?.let { it.name.ifEmpty { it.email } } ?: "key"); for ((k, v) in b) put(k, v) } }))
        })
    }
    put("/api/admin/looks") {
        if (!call.requireAdmin(mutating = true)) return@put
        val b = runCatching { Json.parseToJsonElement(call.receiveText()).jsonObject }.getOrNull() ?: return@put call.error(HttpStatusCode.BadRequest, "badRequest")
        fun s(k: String) = b[k]?.jsonPrimitive?.contentOrNull.orEmpty()
        val on = b["on"]?.jsonPrimitive?.booleanOrNull; val key = s("key").take(90)
        when {
            on != null -> platform.setSetting("look_log", if (on) "on" else "off")
            b["forAll"]?.jsonPrimitive?.booleanOrNull != null -> platform.setSetting("like_who", if (b["forAll"]!!.jsonPrimitive.boolean) "all" else "chosen")
            b["allow"]?.jsonPrimitive?.booleanOrNull != null && users.get(s("user")) != null -> LookRules.allow(platform, s("user"), b["allow"]!!.jsonPrimitive.boolean)
            key.substringBefore(':') in LookRules.KINDS && s("status") in LookRules.STATUSES -> platform.setSetting("look_status", JsonObject(lookMarks() + (key to buildJsonObject { put("status", s("status")); put("note", s("note").take(500)) })).toString())
            else -> return@put call.error(HttpStatusCode.BadRequest, "badRequest")
        }
        call.json(buildJsonObject { put("ok", true) })
    }
    delete("/api/admin/looks") {
        if (!call.requireAdmin(mutating = true)) return@delete
        call.json(buildJsonObject { put("removed", platform.clearLooks()) })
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
