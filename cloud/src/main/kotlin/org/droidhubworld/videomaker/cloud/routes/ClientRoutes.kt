package org.droidhubworld.videomaker.cloud.routes

import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.routing.*
import io.ktor.server.websocket.*
import io.ktor.websocket.*
import kotlinx.serialization.json.*
import org.droidhubworld.videomaker.cloud.platform.*

/** ऐप ke liye: /v1/usage (sirf ginti) aur /v1/notifications (poll). Dono me X-Api-Key chahiye (interceptor dekhta hai). */
fun Route.clientRoutes(platform: PlatformStore, hub: NoticeHub = NoticeHub()) {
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
            b["appVersion"]?.jsonPrimitive?.contentOrNull.orEmpty(), counts)) ?: return@post call.error(HttpStatusCode.BadRequest, "installId galat")
        platform.recordUsage(call.attributes.getOrNull(OwnerKey)?.id ?: "anon", report)
        call.json(buildJsonObject { put("recorded", true) }, HttpStatusCode.Created)
    }

    get("/v1/notifications") {
        val after = call.request.queryParameters["after"]?.toLongOrNull() ?: 0L
        val items = platform.noticesFor(call.attributes.getOrNull(OwnerKey)?.userId, after)
        call.json(buildJsonObject { put("items", JsonArray(items.map { n ->
            buildJsonObject { put("id", n.id); put("title", n.title); put("body", n.body); put("createdAt", n.createdAt) } })) })
    }
}
