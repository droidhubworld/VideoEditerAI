package org.droidhubworld.videomaker

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.sse.*
import io.ktor.sse.ServerSentEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import java.io.File

private suspend fun ApplicationCall.json(el: JsonElement, status: HttpStatusCode = HttpStatusCode.OK) =
    respondText(el.toString(), ContentType.Application.Json, status)

private suspend fun ApplicationCall.error(status: HttpStatusCode, msg: String) =
    json(buildJsonObject { put("error", msg) }, status)

/** Path ko Config.root ke andar hi rakho (../ se bahar nahi). */
private fun safe(path: String?): File? {
    val base = Config.root.canonicalFile
    val f = (if (path.isNullOrBlank()) base else File(path)).canonicalFile
    return f.takeIf { it == base || it.path.startsWith(base.path + File.separator) }
}

private fun kindOf(f: File): String = when {
    f.isDirectory -> "dir"
    f.extension.lowercase() in setOf("mp4", "mov", "m4v", "mkv", "avi", "webm", "mts", "m2ts", "ts", "3gp", "wmv", "flv", "mpg", "mpeg", "hevc") -> "video"
    f.extension.lowercase() in setOf("jpg", "jpeg", "png", "heic", "webp", "tif", "tiff", "bmp") -> "image"
    f.extension.lowercase() in setOf("mp3", "wav", "m4a", "aac") -> "audio"
    f.extension.lowercase() == "json" -> "json"
    else -> "file"
}

fun Application.apiRoutes() = routing {
    get("/") {
        call.json(buildJsonObject { put("name", "VideoMaker server"); put("root", Config.root.path) })
    }

    get("/health") {
        call.json(buildJsonObject {
            put("ok", true)
            put("root", Config.root.path)
            put("tools", Config.tools.exists())
            put("python", Config.python.exists())
        })
    }

    // System Check: doctor.py --json ka output jaisa hai waisa
    get("/doctor") {
        val (code, out) = withContext(Dispatchers.IO) { Jobs.runOnce("doctor.py", "--json") }
        if (code == 0) call.respondText(out, ContentType.Application.Json)
        else call.error(HttpStatusCode.InternalServerError, "doctor fail ($code): ${out.take(300)}")
    }

    // ---- jobs ----
    // POST /jobs {"script":"makereel","args":["/path/folder","--out","/path/out"]}
    post("/jobs") {
        val body = runCatching { Json.parseToJsonElement(call.receiveText()).jsonObject }.getOrNull()
            ?: return@post call.error(HttpStatusCode.BadRequest, "JSON body chahiye")
        val script = body["script"]?.jsonPrimitive?.contentOrNull
            ?: return@post call.error(HttpStatusCode.BadRequest, "'script' chahiye")
        if (script !in Config.scripts)
            return@post call.error(HttpStatusCode.BadRequest, "script allowed nahi: $script (allowed: ${Config.scripts})")
        val args = body["args"]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList()
        val job = runCatching { withContext(Dispatchers.IO) { Jobs.start(script, args) } }
            .getOrElse { return@post call.error(HttpStatusCode.InternalServerError, it.message ?: "start fail") }
        call.json(job.toJson(), HttpStatusCode.Created)
    }

    get("/jobs") { call.json(JsonArray(Jobs.list().map { it.toJson() })) }

    get("/jobs/{id}") {
        val job = Jobs.get(call.parameters["id"]!!) ?: return@get call.error(HttpStatusCode.NotFound, "job nahi mila")
        call.json(job.toJson())
    }

    post("/jobs/{id}/stop") {
        val job = Jobs.get(call.parameters["id"]!!) ?: return@post call.error(HttpStatusCode.NotFound, "job nahi mila")
        call.json(buildJsonObject { put("stopped", Jobs.stop(job)) })
    }

    // Live progress: pehle ab tak ki saari events, phir nayi aate hi. Job khatam hone par band.
    sse("/jobs/{id}/events") {
        val job = Jobs.get(call.parameters["id"]!!)
        if (job == null) {
            send(ServerSentEvent(data = """{"type":"error","text":"job nahi mila"}""")); return@sse
        }
        var sent = 0
        while (true) {
            val seen = job.version.value
            val n = job.events.size
            while (sent < n) send(ServerSentEvent(data = job.events[sent++]))
            if (!job.running && sent >= job.events.size) break
            job.version.first { it != seen }
        }
        send(ServerSentEvent(event = "end", data = job.toJson().toString()))
    }

    // ---- files ----
    get("/files") {
        val dir = safe(call.request.queryParameters["path"])
        if (dir == null || !dir.isDirectory) return@get call.error(HttpStatusCode.BadRequest, "folder nahi mila ya bahar hai")
        val items = (dir.listFiles() ?: emptyArray())
            .filter { !it.name.startsWith(".") }
            .sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
            .map {
                buildJsonObject {
                    put("name", it.name); put("path", it.path); put("kind", kindOf(it))
                    put("size", if (it.isFile) it.length() else 0L); put("modified", it.lastModified())
                }
            }
        call.json(buildJsonObject {
            put("path", dir.path)
            put("parent", if (dir == Config.root.canonicalFile) null else dir.parent)
            put("items", JsonArray(items))
        })
    }

    // Preview / download (Range support ke saath)
    get("/file") {
        val f = safe(call.request.queryParameters["path"])
        if (f == null || !f.isFile) return@get call.error(HttpStatusCode.NotFound, "file nahi mili")
        call.respondFile(f)
    }
}
