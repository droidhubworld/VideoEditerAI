package org.droidhubworld.videomaker.cloud.routes

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.json.*
import org.droidhubworld.videomaker.cloud.catalog.Catalog
import org.droidhubworld.videomaker.cloud.catalog.Suggestions
import org.droidhubworld.videomaker.cloud.signing.Signer

/** Cloud server ke saare routes: manifest, Tools download, keywords, suggestions. */
fun Route.cloudRoutes(
    catalog: Catalog, suggestions: Suggestions, adminToken: String?, signer: Signer? = null,
    platform: org.droidhubworld.videomaker.cloud.platform.PlatformStore? = null, dailyLimitBytes: Long = 0,
) {
        get("/v1/health") { call.json(buildJsonObject { put("ok", true) }) }

        get("/v1/manifest") {
            val body = catalog.manifestBody(call.request.queryParameters["arch"])
            signer?.let { call.response.header("X-Signature", it.sign(body.toByteArray(Charsets.UTF_8))) }
            call.respondText(body, ContentType.Application.Json)
        }

        get("/v1/tools/{path...}") {
            val rel = call.parameters.getAll("path")?.joinToString("/").orEmpty()
            val f = catalog.resolve(rel, call.request.queryParameters["arch"]) ?: return@get call.error(HttpStatusCode.NotFound, "file nahi mili")
            // Ek maalik ek din me kitna utaar sakta hai (bandwidth ka durupayog roka jaye). 0 = seema nahi.
            val owner = call.attributes.getOrNull(OwnerKey)?.id
            if (owner != null && platform != null) {
                val start = Regex("bytes=(\\d+)-").find(call.request.headers[HttpHeaders.Range].orEmpty())?.groupValues?.get(1)?.toLongOrNull() ?: 0L
                val bytes = (f.length() - start).coerceAtLeast(0)
                if (dailyLimitBytes > 0 && platform.downloadedToday(owner) + bytes > dailyLimitBytes)
                    return@get call.error(HttpStatusCode.TooManyRequests, "aaj ki download seema poori ho gayi, kal koshish karo")
                platform.addDownloadBytes(owner, bytes)
            }
            call.respondFile(f)
        }

        get("/v1/keywords") {
            val f = catalog.resolve("bg_keywords.json") ?: return@get call.error(HttpStatusCode.NotFound, "bg_keywords.json nahi hai")
            val etag = "\"${catalog.sha256(f).take(16)}\""
            if (call.request.headers[HttpHeaders.IfNoneMatch] == etag) return@get call.respond(HttpStatusCode.NotModified)
            call.response.header(HttpHeaders.ETag, etag)
            val text = f.readText(Charsets.UTF_8)
            signer?.let { call.response.header("X-Signature", it.sign(text.toByteArray(Charsets.UTF_8))) }
            call.respondText(text, ContentType.Application.Json)
        }

        post("/v1/keywords/suggest") {
            if ((call.request.contentLength() ?: 0L) > 4096L) return@post call.error(HttpStatusCode.PayloadTooLarge, "bahut bada")
            val body = runCatching { Json.parseToJsonElement(call.receiveText()).jsonObject }.getOrNull()
                ?: return@post call.error(HttpStatusCode.BadRequest, "JSON chahiye")
            when (val r = suggestions.add(body)) {
                Suggestions.Result.Ok -> call.json(buildJsonObject { put("recorded", true) }, HttpStatusCode.Created)
                is Suggestions.Result.Invalid -> call.error(HttpStatusCode.BadRequest, r.why)
                Suggestions.Result.RateLimited -> call.error(HttpStatusCode.TooManyRequests, "aaj ki limit poori")
            }
        }

        get("/v1/keywords/suggestions") {
            if (!org.droidhubworld.videomaker.cloud.admin.tokenEquals(adminToken, call.request.headers["X-Admin-Token"]))
                return@get call.error(HttpStatusCode.Unauthorized, "admin token chahiye")
            call.json(suggestions.aggregate())
        }
}
