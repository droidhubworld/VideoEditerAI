package com.jugnuclip.app.cloud.routes

import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.routing.*
import io.ktor.server.websocket.*
import io.ktor.websocket.*
import kotlinx.serialization.json.*
import com.jugnuclip.app.cloud.platform.*

/** ऐप ke liye: /v1/usage (sirf ginti) aur /v1/notifications (poll). Dono me X-Api-Key chahiye (interceptor dekhta hai). */
fun Route.clientRoutes(platform: PlatformStore, hub: NoticeHub = NoticeHub(), editorLogs: EditorLogStore? = null, tests: TestStore? = null, planOf: (String?) -> String = { "free" }) {
    val logLimit = com.jugnuclip.app.cloud.accounts.RateLimiter(30, 3_600_000L)
    val crashLimit = com.jugnuclip.app.cloud.accounts.RateLimiter(20, 3_600_000L) // ek maalik ke ghante me 20 report
    /** Seedha jud kar sandesh pao. X-Api-Key wahi interceptor jaanchta hai jo baaki /v1/ ko. Ek kunji ke 5 se zyada connection nahi. */
    webSocket("/v1/notifications/ws") {
        val owner = call.attributes.getOrNull(OwnerKey)
        val mine = hub.countFor(owner?.id)
        if (mine >= 5) { close(CloseReason(CloseReason.Codes.TRY_AGAIN_LATER, "bahut connection")); return@webSocket }
        val c = NoticeHub.Conn(owner?.userId, owner?.id) { m -> outgoing.trySend(Frame.Text(m)) }
        hub.add(c)
        try { for (f in incoming) { /* ऐप se kuch lena nahi; ping/pong khud chalta hai */ } } finally { hub.remove(c) }
    }

    post("/v1/usage") {
        if ((call.request.contentLength() ?: 0L) > 8192L) return@post call.error(HttpStatusCode.PayloadTooLarge, "bahut bada")
        val b = runCatching { Json.parseToJsonElement(call.receiveText()).jsonObject }.getOrNull() ?: return@post call.error(HttpStatusCode.BadRequest, "JSON chahiye")
        val counts = b["counts"]?.jsonObject?.mapValues { it.value.jsonPrimitive.longOrNull ?: 0L }.orEmpty()
        val report = UsageRules.clean(UsageReport(b["installId"]?.jsonPrimitive?.contentOrNull.orEmpty(), b["platform"]?.jsonPrimitive?.contentOrNull.orEmpty(),
            b["appVersion"]?.jsonPrimitive?.contentOrNull.orEmpty(), counts, b["deviceId"]?.jsonPrimitive?.contentOrNull.orEmpty())) ?: return@post call.error(HttpStatusCode.BadRequest, "installId galat")
        platform.recordUsage(call.attributes.getOrNull(OwnerKey)?.id ?: "anon", report)
        call.json(buildJsonObject { put("recorded", true) }, HttpStatusCode.Created)
    }

    // Crash / fail-job ki saaf ki hui report (ऐप ki Settings me user ne ijazat di ho tabhi bhejta hai). Body 32 KB tak.
    post("/v1/crash") {
        if ((call.request.contentLength() ?: 0L) > 32_768L) return@post call.error(HttpStatusCode.PayloadTooLarge, "bahut bada")
        val owner = call.attributes.getOrNull(OwnerKey)?.id ?: "anon"
        if (!crashLimit.allow(owner)) return@post call.error(HttpStatusCode.TooManyRequests, "bahut report")
        val b = runCatching { Json.parseToJsonElement(call.receiveText()).jsonObject }.getOrNull() ?: return@post call.error(HttpStatusCode.BadRequest, "JSON chahiye")
        fun f(k: String) = b[k]?.jsonPrimitive?.contentOrNull.orEmpty()
        val rec = CrashRules.clean(f("installId"), f("platform"), f("appVersion"), f("kind"), f("title"), f("body"), System.currentTimeMillis())
            ?: return@post call.error(HttpStatusCode.BadRequest, "report galat")
        platform.purgeCrashes()
        val id = platform.addCrash(owner, rec)
        call.json(buildJsonObject { put("id", id) }, HttpStatusCode.Created)
    }

    // Developer ke debug build ka editor REC-log (+ aawaz, base64). Admin web-app par dikhta hai. Body 12 MB tak.
    post("/v1/editor-log") {
        val store = editorLogs ?: return@post call.error(HttpStatusCode.NotFound, "notFound")
        if ((call.request.contentLength() ?: 0L) > 12_000_000L) return@post call.error(HttpStatusCode.PayloadTooLarge, "bahut bada")
        val owner = call.attributes.getOrNull(OwnerKey)?.id ?: "anon"
        if (!logLimit.allow(owner)) return@post call.error(HttpStatusCode.TooManyRequests, "bahut report")
        val b = runCatching { Json.parseToJsonElement(call.receiveText()).jsonObject }.getOrNull() ?: return@post call.error(HttpStatusCode.BadRequest, "JSON chahiye")
        val text = b["text"]?.jsonPrimitive?.contentOrNull.orEmpty()
        if (text.isBlank() || text.length > EditorLogStore.MAX_TEXT || !text.contains("JugnuClip editor log")) return@post call.error(HttpStatusCode.BadRequest, "log galat")
        val audio = store.decodeAudio(b["audio"]?.jsonPrimitive?.contentOrNull)
        if (audio != null && audio.size > EditorLogStore.MAX_AUDIO) return@post call.error(HttpStatusCode.PayloadTooLarge, "aawaz bahut badi")
        val m = store.add(owner, b["installId"]?.jsonPrimitive?.contentOrNull.orEmpty(), b["appVersion"]?.jsonPrimitive?.contentOrNull.orEmpty(), text, audio, LookRules.at(b, System.currentTimeMillis()))
        call.json(buildJsonObject { put("id", m.id) }, HttpStatusCode.Created)
    }

    /** App ko bataye: is khate ka plan. "free" ho tabhi app me vigyapan; koi bhi kharida hua plan = vigyapan nahi. */
    // App ka naya version: APP_VERSION_DESKTOP / APP_VERSION_ANDROID aur APP_DOWNLOAD_URL; na bhare hon to khaali
    get("/v1/version") {
        val android = call.request.queryParameters["platform"] == "android"
        call.json(buildJsonObject {
            put("version", com.jugnuclip.app.cloud.config.Env.get(if (android) "APP_VERSION_ANDROID" else "APP_VERSION_DESKTOP").orEmpty())
            put("url", com.jugnuclip.app.cloud.config.Env.get("APP_DOWNLOAD_URL")?.takeIf { it.startsWith("https://") }.orEmpty())
        })
    }

    get("/v1/plan") {
        val user = call.attributes.getOrNull(OwnerKey)?.userId; val plan = planOf(user)
        val ads = platform.adSettings()
        call.json(buildJsonObject { put("plan", plan); put("ads", plan == "free" && ads.enabled); put("adWaitSec", ads.waitSec); put("lookLog", platform.setting("look_log") != "off"); put("likeThis", LookRules.allowed(platform, user)); put("tests", user != null && user in LookRules.chosen(platform)) })
    }

    // Editor ke test app me: sirf maalik ke chune khate ("Make one like this" wale), sabke liye khula ho tab bhi. Baaki ko 404.
    fun io.ktor.server.application.ApplicationCall.tester(): String? = attributes.getOrNull(OwnerKey)?.userId?.takeIf { it in LookRules.chosen(platform) }
    get("/v1/tests") {
        val who = call.tester() ?: return@get call.error(HttpStatusCode.NotFound, "notFound")
        val text = TestStore.text() ?: return@get call.error(HttpStatusCode.NotFound, "notFound")
        call.json(buildJsonObject { put("groups", Json.parseToJsonElement(text).jsonObject["groups"]!!); put("results", JsonArray(tests?.seenBy(who).orEmpty().map { (id, status) -> buildJsonObject { put("id", id); put("status", status) } })) })
    }
    // likhi baat aur tasveerein website wali hi rehti hain; app sirf nateeja badalti hai
    put("/v1/tests/{id}") {
        val who = call.tester() ?: return@put call.error(HttpStatusCode.NotFound, "notFound")
        val b = runCatching { Json.parseToJsonElement(call.receiveText()).jsonObject }.getOrNull() ?: return@put call.error(HttpStatusCode.BadRequest, "badRequest")
        fun s(k: String) = (b[k] as? JsonPrimitive)?.contentOrNull.orEmpty()
        if (tests?.mark(who, call.parameters["id"].orEmpty(), s("status"), s("device"), LookRules.at(b, System.currentTimeMillis())) == true) call.json(buildJsonObject { put("ok", true) }) else call.error(HttpStatusCode.BadRequest, "badRequest")
    }

    // "Video dekhkar banao" ne kya samjha aur kya nahi. Maalik band kare to yahan kuchh darj nahi hota.
    post("/v1/look") {
        if ((call.request.contentLength() ?: 0L) > 65_536L) return@post call.error(HttpStatusCode.PayloadTooLarge, "bahut bada")
        if (platform.setting("look_log") == "off") return@post call.json(buildJsonObject { put("recorded", false) })
        val owner = call.attributes.getOrNull(OwnerKey)?.id ?: "anon"
        if (!logLimit.allow(owner)) return@post call.error(HttpStatusCode.TooManyRequests, "bahut report")
        val sent = runCatching { Json.parseToJsonElement(call.receiveText()).jsonObject }.getOrNull(); val body = sent?.let(LookRules::clean) ?: return@post call.error(HttpStatusCode.BadRequest, "log galat")
        platform.addLook(owner, body.toString(), LookRules.at(sent, System.currentTimeMillis())); call.json(buildJsonObject { put("recorded", true) }, HttpStatusCode.Created)
    }

    get("/v1/notifications") {
        val after = call.request.queryParameters["after"]?.toLongOrNull() ?: 0L
        val items = platform.noticesFor(call.attributes.getOrNull(OwnerKey)?.userId, after)
        call.json(buildJsonObject { put("items", JsonArray(items.map { n ->
            buildJsonObject { put("id", n.id); put("title", n.title); put("body", n.body); put("createdAt", n.createdAt) } })) })
    }
}
