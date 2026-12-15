package org.droidhubworld.videomaker.cloud.routes

import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.json.*
import org.droidhubworld.videomaker.cloud.keys.KeyStore

/** Admin: chaabi banao, dekho (asli chaabi nahi), radd karo. Har call me X-Admin-Token chahiye. */
fun Route.keyRoutes(keys: KeyStore, adminToken: String?) {
    fun io.ktor.server.application.ApplicationCall.isAdmin() = org.droidhubworld.videomaker.cloud.admin.tokenEquals(adminToken, request.headers["X-Admin-Token"])

    post("/v1/admin/keys") {
        if (!call.isAdmin()) return@post call.error(HttpStatusCode.Unauthorized, "admin token chahiye")
        val label = runCatching { Json.parseToJsonElement(call.receiveText()).jsonObject["label"]?.jsonPrimitive?.contentOrNull }.getOrNull()
        if (label.isNullOrBlank()) return@post call.error(HttpStatusCode.BadRequest, "'label' chahiye (user ka naam ya email)")
        val (id, key) = keys.create(label.trim())
        call.json(buildJsonObject { put("id", id); put("label", label.trim()); put("key", key); put("note", "ye chaabi dobara nahi dikhegi") }, HttpStatusCode.Created)
    }

    get("/v1/admin/keys") {
        if (!call.isAdmin()) return@get call.error(HttpStatusCode.Unauthorized, "admin token chahiye")
        call.json(JsonArray(keys.list().map {
            buildJsonObject { put("id", it.id); put("label", it.label); put("createdAt", it.createdAt); put("revoked", it.revoked) }
        }))
    }

    delete("/v1/admin/keys/{id}") {
        if (!call.isAdmin()) return@delete call.error(HttpStatusCode.Unauthorized, "admin token chahiye")
        if (keys.revoke(call.parameters["id"].orEmpty())) call.json(buildJsonObject { put("revoked", true) })
        else call.error(HttpStatusCode.NotFound, "chaabi nahi mili")
    }
}
