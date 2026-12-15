package org.droidhubworld.videomaker.routes

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import kotlinx.serialization.json.*

/** Sab routes ke saajha chhote madadgar. */
internal suspend fun ApplicationCall.json(el: JsonElement, status: HttpStatusCode = HttpStatusCode.OK) =
    respondText(el.toString(), ContentType.Application.Json, status)

internal suspend fun ApplicationCall.error(status: HttpStatusCode, msg: String) =
    json(buildJsonObject { put("error", msg) }, status)

internal suspend fun ApplicationCall.bodyObject(): JsonObject? =
    runCatching { Json.parseToJsonElement(receiveText()).jsonObject }.getOrNull()
