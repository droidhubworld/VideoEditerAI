package com.jugnuclip.app.routes

import io.ktor.server.response.respondText
import io.ktor.http.*
import com.jugnuclip.app.cloudclient.CloudException
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import com.jugnuclip.app.config.AppSettings
import com.jugnuclip.app.setup.Setup
import com.jugnuclip.app.setup.Telemetry

/** Settings, Tools ka status, aur user ke keywords. */
fun Route.setupRoutes() {
    get("/setup/status") { call.json(Setup.status()) }

    get("/settings") { call.json(AppSettings.toJson()) }
    put("/settings") {
        val b = call.bodyObject() ?: return@put call.error(HttpStatusCode.BadRequest, "JSON chahiye")
        // Logout (chaabi khali): pehle cloud se is device ki chaabi hatao, phir yahan se
        if (b["apiKey"]?.jsonPrimitive?.contentOrNull?.isBlank() == true && AppSettings.apiKey.isNotBlank())
            withContext(Dispatchers.IO) { runCatching { Setup.client()?.appLogout() } }
        try { AppSettings.apply(b) } catch (e: CloudException) { return@put call.error(HttpStatusCode.BadRequest, e.message ?: "cloud ka pata galat") }
        catch (e: IllegalArgumentException) { return@put call.error(HttpStatusCode.BadRequest, e.message ?: "galat maan") }
        com.jugnuclip.app.config.Config.ensureWorkspace()
        call.json(AppSettings.toJson())
    }

    post("/report") {
        val text = call.bodyObject()?.get("text")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
        if (text.isEmpty()) return@post call.error(HttpStatusCode.BadRequest, "likhawat chahiye")
        val sent = withContext(Dispatchers.IO) { runCatching { Setup.client()?.postCrash(buildJsonObject {
            put("installId", AppSettings.installId); put("platform", Telemetry.platform); put("appVersion", Telemetry.appVersion)
            put("kind", "report"); put("title", text.lineSequence().first().take(200)); put("body", text.take(20_000)) }) }.getOrNull() == true }
        if (sent) call.json(buildJsonObject { put("sent", true) }) else call.error(HttpStatusCode.BadGateway, "nahi gaya")
    }

    get("/version") {
        val o = withContext(Dispatchers.IO) { runCatching { Setup.client()?.latest("desktop") }.getOrNull() }
        call.json(buildJsonObject { put("now", Telemetry.appVersion); put("latest", o?.get("version")?.jsonPrimitive?.contentOrNull.orEmpty()); put("url", o?.get("url")?.jsonPrimitive?.contentOrNull.orEmpty()) })
    }

    // YouTube / Instagram / Facebook ka khata: cloud ke /v1/social ki khidki (chaabi UI tak nahi aati)
    route("/social/{rest...}") { handle {
        val rest = call.parameters.getAll("rest").orEmpty()
        if (rest.any { !it.matches(Regex("[a-z]{1,20}")) }) return@handle call.error(HttpStatusCode.BadRequest, "galat pata")
        val client = Setup.client() ?: return@handle call.error(HttpStatusCode.ServiceUnavailable, "cloud ka pata set nahi")
        runCatching { withContext(Dispatchers.IO) { client.social(call.request.local.method.value, rest.joinToString("") { "/$it" }) } }
            .onSuccess { (code, body) -> call.respondText(body, io.ktor.http.ContentType.Application.Json, HttpStatusCode.fromValue(code)) }
            .onFailure { call.error(HttpStatusCode.BadGateway, it.message ?: "cloud") }
    } }

    // Cloud projects: cloud ke /v1/projects ki khidki. Galti `code` ke saath (login, cloudFull, changed ...)
    route("/cloud-projects/{rest...}") { handle {
        val path = call.parameters.getAll("rest").orEmpty().joinToString("") { "/$it" }
        suspend fun bad(status: HttpStatusCode, code: String) = call.json(buildJsonObject { put("error", code); put("code", code) }, status)
        if (!path.matches(Regex("(/missing|/parts/[0-9a-f]{64}|/[0-9a-f]{12})?"))) return@handle bad(HttpStatusCode.BadRequest, "bad")
        val client = Setup.client() ?: return@handle bad(HttpStatusCode.ServiceUnavailable, "login")
        val body = call.receive<ByteArray>()
        runCatching { withContext(Dispatchers.IO) { client.projects(call.request.local.method.value, path, body.takeIf { it.isNotEmpty() }) } }
            .onSuccess { (code, bytes) ->
                if (code in 200..299) call.respondBytes(bytes, io.ktor.http.ContentType.Application.OctetStream)
                else bad(HttpStatusCode.fromValue(code), if (code == 401) "login" else runCatching { Json.parseToJsonElement(bytes.decodeToString()).jsonObject["error"]!!.jsonPrimitive.content }.getOrDefault("server"))
            }
            .onFailure { bad(HttpStatusCode.BadGateway, "offline") }
    } }

    /** UI har ~minute isi ko poochhta hai: nayi notifications, aur (agar waqt ho) upyog ki ginti cloud ko. */
    get("/notifications") {
        Telemetry.startLive()
        withContext(Dispatchers.IO) { Telemetry.flushIfDue(); com.jugnuclip.app.logging.CrashUpload.flushIfDue() }
        runCatching { withContext(Dispatchers.IO) { Telemetry.newNotices() } }
            .onSuccess { call.json(buildJsonObject { put("items", it) }) }
            .onFailure { call.json(buildJsonObject { put("items", JsonArray(emptyList())); put("offline", true) }) }
    }

    /**
     * ऐप ke andar login: email+password cloud ko jaate hain (sirf is call me, kahin rakhe nahi jaate), chaabi lauti to
     * Keychain me. Chaabi UI tak kabhi nahi lauti. Khata band ho to 403 `keyRevoked`.
     */
    post("/account/login") {
        val b = call.bodyObject() ?: return@post call.error(HttpStatusCode.BadRequest, "JSON chahiye")
        val client = Setup.client() ?: return@post call.error(HttpStatusCode.BadRequest, "pehle cloud server ka pata daalo")
        val email = b["email"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty(); val pw = b["password"]?.jsonPrimitive?.contentOrNull.orEmpty()
        if (email.isEmpty() || pw.isEmpty()) return@post call.error(HttpStatusCode.BadRequest, "email aur password chahiye")
        runCatching { withContext(Dispatchers.IO) { client.appLogin(email, pw, Telemetry.platform) } }
            .onSuccess { AppSettings.apply(buildJsonObject { put("apiKey", it) }); call.json(buildJsonObject { put("ok", true) }) }
            .onFailure {
                val e = it as? CloudException
                val status = when (e?.code) { "badLogin" -> HttpStatusCode.Unauthorized; "keyRevoked" -> HttpStatusCode.Forbidden; "tooMany" -> HttpStatusCode.TooManyRequests; else -> HttpStatusCode.BadGateway }
                call.json(buildJsonObject { put("error", it.message ?: "login nahi hua"); put("code", e?.code) }, status)
            }
    }

    get("/keywords") {
        call.json(buildJsonObject { put("rules", Setup.userRules()); put("share", AppSettings.shareKeywords) })
    }
    post("/keywords") {
        val b = call.bodyObject() ?: return@post call.error(HttpStatusCode.BadRequest, "JSON chahiye")
        runCatching { withContext(Dispatchers.IO) { Setup.addRule(b) } }
            .onSuccess { (saved, shared) -> call.json(buildJsonObject { put("saved", saved); put("shared", shared) }, HttpStatusCode.Created) }
            .onFailure { call.error(HttpStatusCode.BadRequest, it.message ?: "galat rule") }
    }
    delete("/keywords/{index}") {
        val i = call.parameters["index"]?.toIntOrNull() ?: -1
        if (Setup.removeRule(i)) call.json(buildJsonObject { put("removed", true) }) else call.error(HttpStatusCode.NotFound, "rule nahi mila")
    }
    post("/keywords/sync") {
        runCatching { withContext(Dispatchers.IO) { Setup.syncKeywords() } }
            .onSuccess { call.json(buildJsonObject { put("updated", it) }) }
            .onFailure { call.error(HttpStatusCode.BadGateway, it.message ?: "sync nahi hua") }
    }
}
