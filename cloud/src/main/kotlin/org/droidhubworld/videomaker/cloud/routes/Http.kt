package org.droidhubworld.videomaker.cloud.routes

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import kotlinx.serialization.json.*

/** Cloud routes ke saajha madadgar. */
internal suspend fun ApplicationCall.json(el: JsonElement, status: HttpStatusCode = HttpStatusCode.OK) =
    respondText(el.toString(), ContentType.Application.Json, status)

internal suspend fun ApplicationCall.error(status: HttpStatusCode, msg: String) =
    json(buildJsonObject { put("error", msg) }, status)

/** Kaun sa maalik (user ya bina-user kunji) is /v1 request ko bhej raha hai. */
data class Owner(val userId: String?, val id: String)
val OwnerKey = io.ktor.util.AttributeKey<Owner>("owner")

/** Proxy ke peeche (CLOUD_TRUST_PROXY=true) sabka pata ek hi na dikhe: proxy ka jodha hua aakhri X-Forwarded-For. */
fun ApplicationCall.clientIp(trustProxy: Boolean): String {
    if (trustProxy) request.headers["X-Forwarded-For"]?.split(",")?.lastOrNull()?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
    return request.local.remoteHost
}
