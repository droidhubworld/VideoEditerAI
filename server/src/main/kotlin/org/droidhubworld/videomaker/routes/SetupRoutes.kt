package org.droidhubworld.videomaker.routes

import io.ktor.http.*
import org.droidhubworld.videomaker.cloudclient.CloudException
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import org.droidhubworld.videomaker.config.AppSettings
import org.droidhubworld.videomaker.setup.Setup
import org.droidhubworld.videomaker.setup.Telemetry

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
        org.droidhubworld.videomaker.config.Config.ensureWorkspace()
        call.json(AppSettings.toJson())
    }

    /** UI har ~minute isi ko poochhta hai: nayi notifications, aur (agar waqt ho) upyog ki ginti cloud ko. */
    get("/notifications") {
        Telemetry.startLive()
        withContext(Dispatchers.IO) { Telemetry.flushIfDue(); org.droidhubworld.videomaker.logging.CrashUpload.flushIfDue() }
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
