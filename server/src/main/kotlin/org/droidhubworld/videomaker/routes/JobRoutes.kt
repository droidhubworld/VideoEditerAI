package org.droidhubworld.videomaker.routes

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
import org.droidhubworld.videomaker.config.AppSettings
import org.droidhubworld.videomaker.config.Config
import org.droidhubworld.videomaker.jobs.Jobs
import org.droidhubworld.videomaker.setup.Setup
import java.io.File

/** Scripts chalana: /jobs, /jobs/{id}, /jobs/{id}/stop, /jobs/{id}/events (live progress) */
fun Route.jobRoutes() {
    // ---- jobs ----
    // POST /jobs {"script":"makereel","args":["/path/folder","--out","/path/out"]}
    post("/jobs") {
        val body = runCatching { Json.parseToJsonElement(call.receiveText()).jsonObject }.getOrNull()
            ?: return@post call.error(HttpStatusCode.BadRequest, "JSON body chahiye")
        val script = body["script"]?.jsonPrimitive?.contentOrNull
            ?: return@post call.error(HttpStatusCode.BadRequest, "'script' chahiye")
        if (script !in Config.scripts && script !in Config.tasks)
            return@post call.error(HttpStatusCode.BadRequest, "script allowed nahi: $script (allowed: ${Config.scripts + Config.tasks})")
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
}
