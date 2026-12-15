package org.droidhubworld.videomaker

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.plugins.partialcontent.*
import io.ktor.server.response.*
import io.ktor.server.sse.*

fun main() {
    embeddedServer(Netty, port = Config.port, host = "0.0.0.0", module = Application::module)
        .start(wait = true)
}

fun Application.module() {
    install(SSE)
    install(PartialContent) // video preview me seek ke liye
    install(CORS) {
        anyHost() // web app alag port se baat karega; local network ke liye hi hai
        allowHeader("X-Token")
        allowHeader(HttpHeaders.ContentType)
        allowMethod(HttpMethod.Post)
    }

    Config.token?.let { token ->
        intercept(ApplicationCallPipeline.Plugins) {
            val given = call.request.headers["X-Token"] ?: call.request.queryParameters["token"]
            if (call.request.local.method != HttpMethod.Options && given != token) {
                call.respondText("""{"error":"token chahiye"}""", ContentType.Application.Json, HttpStatusCode.Unauthorized)
                finish()
            }
        }
    }

    apiRoutes()
}
