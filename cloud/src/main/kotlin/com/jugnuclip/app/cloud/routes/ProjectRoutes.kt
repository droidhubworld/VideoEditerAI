package com.jugnuclip.app.cloud.routes

import com.jugnuclip.app.cloud.platform.PlatformStore
import com.jugnuclip.app.cloud.projects.ProjectVault
import com.jugnuclip.app.cloud.projects.VaultException
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*

/** Cloud projects: hamesha login wale user ke; saajhi chaabi (static) ya bina khate wali kunji par nahi. */
fun Route.projectRoutes(vault: ProjectVault, platform: PlatformStore, dailyLimit: Long) {
    suspend fun ApplicationCall.with(body: suspend (String) -> Unit) {
        val owner = attributes.getOrNull(OwnerKey)?.takeIf { it.userId != null } ?: return error(HttpStatusCode.Forbidden, "login")
        if (!vault.on) return error(HttpStatusCode.NotFound, "notSetUp")
        try { body(owner.id) } catch (e: VaultException) {
            error(when (e.code) { "cloudFull" -> HttpStatusCode.PayloadTooLarge; "changed", "partsMissing" -> HttpStatusCode.Conflict; "notFound" -> HttpStatusCode.NotFound; "disk" -> HttpStatusCode.InsufficientStorage; else -> HttpStatusCode.BadRequest }, e.code)
        }
    }
    /** `max` se lamba ho to null. */
    suspend fun ApplicationCall.bytes(max: Int): ByteArray? {
        if ((request.contentLength() ?: 0) > max) return null
        return withContext(Dispatchers.IO) { receiveStream().use { it.readNBytes(max + 1) } }.takeIf { it.size <= max }
    }
    suspend fun ApplicationCall.doc(): JsonObject = bytes(ProjectVault.MAX_DOC)?.let { b -> runCatching { Json.parseToJsonElement(b.decodeToString()).jsonObject }.getOrNull() } ?: throw VaultException("bad")

    get("/v1/projects") { call.with { o -> call.json(withContext(Dispatchers.IO) { vault.list(o) }) } }
    post("/v1/projects/missing") { call.with { o ->
        val want = runCatching { call.doc()["parts"]!!.jsonObject.mapValues { it.value.jsonPrimitive.long } }.getOrElse { throw VaultException("bad") }
        call.json(buildJsonObject { put("missing", JsonArray(withContext(Dispatchers.IO) { vault.missing(o, want) }.map(::JsonPrimitive))) })
    } }
    put("/v1/projects/parts/{sha}") { call.with { o ->
        val b = call.bytes(ProjectVault.PART) ?: throw VaultException("bad")
        withContext(Dispatchers.IO) { vault.putPart(o, call.parameters["sha"].orEmpty(), b) }
        call.json(buildJsonObject { put("ok", true) }, HttpStatusCode.Created)
    } }
    get("/v1/projects/parts/{sha}") { call.with { o ->
        val f = withContext(Dispatchers.IO) { vault.part(o, call.parameters["sha"].orEmpty()) } ?: throw VaultException("notFound")
        if (dailyLimit > 0 && platform.downloadedToday(o) + f.length() > dailyLimit) return@with call.error(HttpStatusCode.TooManyRequests, "tooMany")
        platform.addDownloadBytes(o, f.length())
        call.respondBytes(withContext(Dispatchers.IO) { f.readBytes() }, ContentType.Application.OctetStream)
    } }
    post("/v1/projects") { call.with { o -> val d = call.doc(); call.json(withContext(Dispatchers.IO) { vault.put(o, null, d, null) }, HttpStatusCode.Created) } }
    put("/v1/projects/{id}") { call.with { o ->
        val d = call.doc()
        call.json(withContext(Dispatchers.IO) { vault.put(o, call.parameters["id"].orEmpty(), d, d["base"]?.jsonPrimitive?.longOrNull) })
    } }
    get("/v1/projects/{id}") { call.with { o -> call.respondText(withContext(Dispatchers.IO) { vault.get(o, call.parameters["id"].orEmpty()) } ?: throw VaultException("notFound"), ContentType.Application.Json) } }
    delete("/v1/projects/{id}") { call.with { o -> if (!withContext(Dispatchers.IO) { vault.delete(o, call.parameters["id"].orEmpty()) }) throw VaultException("notFound"); call.json(buildJsonObject { put("removed", true) }) } }
}
