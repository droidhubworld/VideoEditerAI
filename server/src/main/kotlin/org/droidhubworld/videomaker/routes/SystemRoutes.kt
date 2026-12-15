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

/** Server ki sehat aur System Check: /, /health, /doctor */
fun Route.systemRoutes() {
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
}
