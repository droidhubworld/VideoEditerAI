package com.jugnuclip.app.routes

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
import com.jugnuclip.app.config.AppSettings
import com.jugnuclip.app.config.Config
import com.jugnuclip.app.jobs.Jobs
import com.jugnuclip.app.setup.Setup
import java.io.File

/** Server ki sehat aur System Check: /, /health, /doctor */
fun Route.systemRoutes() {
    get("/") {
        call.json(buildJsonObject { put("name", "JugnuClip server"); put("root", Config.root.path) })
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
