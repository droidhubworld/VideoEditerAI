package com.jugnuclip.app.cloud.routes

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.plugins.origin
import io.ktor.server.request.*
import io.ktor.server.routing.*
import kotlinx.serialization.json.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.jugnuclip.app.cloud.accounts.RateLimiter
import com.jugnuclip.app.cloud.accounts.ResetStore
import com.jugnuclip.app.cloud.accounts.SessionStore
import com.jugnuclip.app.cloud.accounts.UserStore
import com.jugnuclip.app.cloud.keys.KeyStore
import com.jugnuclip.app.cloud.mail.Mailer

private const val SESSION_COOKIE = "vm_session"

/**
 * React web app ke liye JSON API: /api/auth/{signup,login,logout,me,password,forgot,reset,features}, /api/devices;
 * ऐप ke liye /api/app/key (POST login, DELETE logout).
 * Cookie HttpOnly + SameSite=Lax; badlaav wale har call me JSON content-type, same Origin aur X-CSRF header chahiye.
 * Har device ki apni alag chaabi (zyada se zyada `maxDevices` chalu). Baad me payment isi khate (`plan`) se judega.
 */
fun Route.accountRoutes(
    users: UserStore, sessions: SessionStore, keys: KeyStore, resets: ResetStore, mailer: Mailer?, publicUrl: String?,
    secureCookie: Boolean, trustProxy: Boolean = false, maxDevices: Int = 5,
    onDelete: (userId: String) -> Unit = {},
) {
    val resetEnabled = mailer != null && publicUrl != null
    val forgotIpLimit = RateLimiter(10, 60 * 60_000L)
    val forgotMailLimit = RateLimiter(3, 60 * 60_000L)
    val resetLimit = RateLimiter(10, 15 * 60_000L)
    val pwLimit = RateLimiter(10, 10 * 60_000L)
    val loginLimit = RateLimiter(10, 10 * 60_000L)
    val signupLimit = RateLimiter(5, 60 * 60_000L)

    fun ApplicationCall.session() = sessions.get(request.cookies[SESSION_COOKIE])
    fun ApplicationCall.ip() = clientIp(trustProxy)

    /** Dusre site se aaya request (CSRF) radd: Origin/Referer ka host hamare host jaisa ho. */
    fun ApplicationCall.sameOrigin(): Boolean {
        val o = request.headers[HttpHeaders.Origin] ?: request.headers[HttpHeaders.Referrer] ?: return true
        val host = request.headers[HttpHeaders.Host] ?: return false
        return runCatching { java.net.URI(o).authority == host }.getOrDefault(false)
    }

    fun ApplicationCall.startSession(userId: String): SessionStore.Session {
        val (token, sess) = sessions.create(userId)
        response.cookies.append(Cookie(SESSION_COOKIE, token, path = "/", httpOnly = true, secure = secureCookie, maxAge = 7 * 24 * 3600,
            extensions = mapOf("SameSite" to "Lax")))
        return sess
    }

    suspend fun ApplicationCall.body(): JsonObject? {
        if (!request.contentType().match(ContentType.Application.Json)) return null
        if ((request.contentLength() ?: 0L) > 4096L) return null
        return runCatching { Json.parseToJsonElement(receiveText()).jsonObject }.getOrNull()
    }

    fun JsonObject.str(k: String) = this[k]?.jsonPrimitive?.contentOrNull.orEmpty()

    /** Admin ne is user ki koi chaabi radd ki ho to wo band hai (nayi chaabi nahi milti). */
    fun blocked(userId: String) = keys.listForUser(userId).any { it.revoked }
    fun devicesOf(userId: String) = keys.listForUser(userId).filter { !it.revoked }

    fun userJson(u: UserStore.User, csrf: String) = buildJsonObject {
        put("email", u.email); put("name", u.name); put("plan", u.plan); put("csrf", csrf); put("blocked", blocked(u.id)); put("devices", devicesOf(u.id).size)
    }

    /** Naya password lagao: sabhi device-chaabiyan aur login hatao (chori hui chaabi bhi bekaar). */
    fun ApplicationCall.afterPasswordChange(userId: String): SessionStore.Session {
        keys.deleteActiveForUser(userId); sessions.destroyAll(userId); return startSession(userId)
    }

    suspend fun ApplicationCall.noStore() { response.headers.append(HttpHeaders.CacheControl, "no-store") }

    post("/api/auth/signup") {
        call.noStore()
        if (!call.sameOrigin()) return@post call.error(HttpStatusCode.Forbidden, "badRequest")
        if (!signupLimit.allow(call.ip())) return@post call.error(HttpStatusCode.TooManyRequests, "tooMany")
        val b = call.body() ?: return@post call.error(HttpStatusCode.BadRequest, "badRequest")
        when (val r = users.signup(b.str("email"), b.str("password"), name = b.str("name"))) {
            is UserStore.Signup.Ok -> { val s = call.startSession(r.user.id); call.json(userJson(r.user, s.csrf), HttpStatusCode.Created) }
            UserStore.Signup.EmailTaken -> call.error(HttpStatusCode.Conflict, "taken")
            is UserStore.Signup.Invalid -> call.error(HttpStatusCode.BadRequest, if (r.why == "email") "badEmail" else "badPassword")
        }
    }

    post("/api/auth/login") {
        call.noStore()
        if (!call.sameOrigin()) return@post call.error(HttpStatusCode.Forbidden, "badRequest")
        val b = call.body() ?: return@post call.error(HttpStatusCode.BadRequest, "badRequest")
        if (!loginLimit.allow(call.ip() + "|" + users.normalize(b.str("email")))) return@post call.error(HttpStatusCode.TooManyRequests, "tooMany")
        val u = users.authenticate(b.str("email"), b.str("password")) ?: return@post call.error(HttpStatusCode.Unauthorized, "badLogin")
        call.startSession(u.id); call.json(buildJsonObject { put("ok", true) })
    }

    post("/api/auth/logout") {
        if (!call.sameOrigin()) return@post call.error(HttpStatusCode.Forbidden, "badRequest")
        sessions.destroy(call.request.cookies[SESSION_COOKIE])
        call.response.cookies.append(Cookie(SESSION_COOKIE, "", path = "/", maxAge = 0, httpOnly = true))
        call.json(buildJsonObject { put("ok", true) })
    }

    get("/api/auth/me") {
        call.noStore()
        val s = call.session() ?: return@get call.error(HttpStatusCode.Unauthorized, "loginRequired")
        val u = users.get(s.userId) ?: return@get call.error(HttpStatusCode.Unauthorized, "loginRequired")
        call.json(userJson(u, s.csrf))
    }

    /** Web ko pata ho ki "Password bhool gaye" dikhana hai ya nahi (email set hai ya nahi). */
    get("/api/auth/features") { call.json(buildJsonObject { put("passwordReset", resetEnabled) }) }

    /** Password badlo (login ho, purana password do). Sabhi device-chaabiyan aur dusre login hat jate hain. */
    post("/api/auth/password") {
        call.noStore()
        if (!call.sameOrigin()) return@post call.error(HttpStatusCode.Forbidden, "badRequest")
        val s = call.session() ?: return@post call.error(HttpStatusCode.Unauthorized, "loginRequired")
        if (call.request.headers["X-CSRF"] != s.csrf) return@post call.error(HttpStatusCode.Forbidden, "badRequest")
        val u = users.get(s.userId) ?: return@post call.error(HttpStatusCode.Unauthorized, "loginRequired")
        val b = call.body() ?: return@post call.error(HttpStatusCode.BadRequest, "badRequest")
        if (!pwLimit.allow(u.id)) return@post call.error(HttpStatusCode.TooManyRequests, "tooMany")
        if (users.authenticate(u.email, b.str("current")) == null) return@post call.error(HttpStatusCode.Unauthorized, "badLogin")
        if (users.setPassword(u.id, b.str("password")) != null) return@post call.error(HttpStatusCode.BadRequest, "badPassword")
        val ns = call.afterPasswordChange(u.id)
        call.json(buildJsonObject { put("ok", true); put("csrf", ns.csrf) })
    }

    /**
     * Khata mitao (Play Store ki shart): login + CSRF + password. Chaabiyan, login, usage, crash report aur khata sab hat jate hain.
     */
    post("/api/auth/delete") {
        call.noStore()
        if (!call.sameOrigin()) return@post call.error(HttpStatusCode.Forbidden, "badRequest")
        val s = call.session() ?: return@post call.error(HttpStatusCode.Unauthorized, "loginRequired")
        if (call.request.headers["X-CSRF"] != s.csrf) return@post call.error(HttpStatusCode.Forbidden, "badRequest")
        val u = users.get(s.userId) ?: return@post call.error(HttpStatusCode.Unauthorized, "loginRequired")
        val b = call.body() ?: return@post call.error(HttpStatusCode.BadRequest, "badRequest")
        if (!pwLimit.allow(u.id)) return@post call.error(HttpStatusCode.TooManyRequests, "tooMany")
        if (users.authenticate(u.email, b.str("password")) == null) return@post call.error(HttpStatusCode.Unauthorized, "badLogin")
        keys.deleteAllForUser(u.id); sessions.destroyAll(u.id); onDelete(u.id); users.delete(u.id)
        call.response.cookies.append(Cookie(SESSION_COOKIE, "", path = "/", maxAge = 0, httpOnly = true))
        call.json(buildJsonObject { put("ok", true) })
    }

    /**
     * "Password bhool gaye": hamesha ek jaisa jawab (email registered hai ya nahi, kuch nahi khulta). Email peeche se jata hai,
     * link CLOUD_PUBLIC_URL se banta hai (Host header se nahi, warna koi link badal sakta). Email set na ho to 503 `mailOff`.
     */
    post("/api/auth/forgot") {
        call.noStore()
        if (!call.sameOrigin()) return@post call.error(HttpStatusCode.Forbidden, "badRequest")
        if (!resetEnabled) return@post call.error(HttpStatusCode.ServiceUnavailable, "mailOff")
        val b = call.body() ?: return@post call.error(HttpStatusCode.BadRequest, "badRequest")
        val email = users.normalize(b.str("email"))
        if (!forgotIpLimit.allow(call.ip()) || !forgotMailLimit.allow(email)) return@post call.error(HttpStatusCode.TooManyRequests, "tooMany")
        val u = users.byEmail(email)
        if (u != null && !blocked(u.id)) {
            val token = resets.create(u.id)
            val link = "$publicUrl/reset?token=$token"
            call.application.launch(Dispatchers.IO) {
                runCatching { mailer!!.send(u.email, "JugnuClip: password reset / पासवर्ड रीसेट", resetMailText(link)) }
                    .onFailure { call.application.environment.log.warn("reset email nahi gaya (${mailer!!.name}): ${it.message}") }
            }
        } else if (u == null) users.authenticate("nobody@invalid.example", "x") // samay ek jaisa
        call.json(buildJsonObject { put("ok", true) })
    }

    /** Email wale link ka token + naya password. Token ek hi baar chalta hai; sabhi purani chaabiyan aur login hat jate hain. */
    post("/api/auth/reset") {
        call.noStore()
        if (!call.sameOrigin()) return@post call.error(HttpStatusCode.Forbidden, "badRequest")
        val b = call.body() ?: return@post call.error(HttpStatusCode.BadRequest, "badRequest")
        if (!resetLimit.allow(call.ip())) return@post call.error(HttpStatusCode.TooManyRequests, "tooMany")
        if (!com.jugnuclip.app.cloud.accounts.PasswordRules.ok(b.str("password"))) return@post call.error(HttpStatusCode.BadRequest, "badPassword")
        val userId = resets.consume(b.str("token")) ?: return@post call.error(HttpStatusCode.BadRequest, "resetInvalid")
        if (users.setPassword(userId, b.str("password")) != null) return@post call.error(HttpStatusCode.BadRequest, "badPassword")
        call.afterPasswordChange(userId)
        call.json(buildJsonObject { put("ok", true) })
    }

    /** Is khate ke chalu device (naam, kab jude). Asli chaabi kabhi nahi. */
    get("/api/devices") {
        call.noStore()
        val s = call.session() ?: return@get call.error(HttpStatusCode.Unauthorized, "loginRequired")
        call.json(JsonArray(devicesOf(s.userId).map { buildJsonObject { put("id", it.id); put("label", it.label); put("createdAt", it.createdAt) } }))
    }

    /** Ek device hatao: uski chaabi turant bekaar, ऐप ko dobara login karna padega. */
    delete("/api/devices/{id}") {
        call.noStore()
        if (!call.sameOrigin()) return@delete call.error(HttpStatusCode.Forbidden, "badRequest")
        val s = call.session() ?: return@delete call.error(HttpStatusCode.Unauthorized, "loginRequired")
        if (call.request.headers["X-CSRF"] != s.csrf) return@delete call.error(HttpStatusCode.Forbidden, "badRequest")
        val mine = devicesOf(s.userId).firstOrNull { it.id == call.parameters["id"] } ?: return@delete call.error(HttpStatusCode.NotFound, "deviceMissing")
        keys.delete(mine.id); call.json(buildJsonObject { put("removed", true) })
    }

    /**
     * Desktop/Android ऐप ke liye: email+password se *is device ki* apni chaabi. Har login par nayi chaabi (purani nahi lautti),
     * isliye ek device ki chaabi kho jaye to sirf wahi hatao. Zyada se zyada `maxDevices`; usse zyada par sabse purani hat jati hai.
     * Browser (Origin header) se nahi; login jaisi hi dar-seema. Admin ne band kiya ho to 403 `keyRevoked`.
     */
    post("/api/app/key") {
        call.noStore()
        if (call.request.headers[HttpHeaders.Origin] != null) return@post call.error(HttpStatusCode.Forbidden, "badRequest")
        val b = call.body() ?: return@post call.error(HttpStatusCode.BadRequest, "badRequest")
        if (!loginLimit.allow(call.ip() + "|" + users.normalize(b.str("email")))) return@post call.error(HttpStatusCode.TooManyRequests, "tooMany")
        val u = users.authenticate(b.str("email"), b.str("password")) ?: return@post call.error(HttpStatusCode.Unauthorized, "badLogin")
        if (blocked(u.id)) return@post call.error(HttpStatusCode.Forbidden, "keyRevoked")
        val device = b.str("device").filter { it.isLetterOrDigit() || it in " ._-" }.trim().take(40).ifEmpty { "App" }
        val (_, key) = keys.addDevice(u.id, device, maxDevices)
        call.json(buildJsonObject { put("key", key) }, HttpStatusCode.Created)
    }

    /** ऐप se logout: is device ki chaabi cloud se bhi hat jati hai (X-Api-Key se pehchaan). */
    delete("/api/app/key") {
        call.noStore()
        if (call.request.headers[HttpHeaders.Origin] != null) return@delete call.error(HttpStatusCode.Forbidden, "badRequest")
        val e = keys.lookup(call.request.headers["X-Api-Key"]) ?: return@delete call.error(HttpStatusCode.Unauthorized, "loginRequired")
        if (!e.revoked) keys.delete(e.id) // admin ki radd ki hui pankti rehti hai (band user khulna nahi chahiye)
        call.json(buildJsonObject { put("ok", true) })
    }
}

/** Email ka matn: Hindi + English, ek hi sandesh me. */
internal fun resetMailText(link: String) = """
Someone asked to reset the password of your JugnuClip account.
Open this link within 1 hour to choose a new password:

$link

For your safety, all signed-in apps and devices will be logged out after the change.
If this was not you, ignore this email; your password stays as it is.

----

आपके JugnuClip खाते का पासवर्ड बदलने का अनुरोध आया है।
नया पासवर्ड चुनने के लिए 1 घंटे के भीतर यह लिंक खोलें:

$link

सुरक्षा के लिए बदलाव के बाद सभी ऐप और डिवाइस से आप लॉग आउट हो जाएँगे।
यह आपने नहीं किया तो इस ईमेल को अनदेखा करें; आपका पासवर्ड वैसा ही रहेगा।
""".trimIndent()
