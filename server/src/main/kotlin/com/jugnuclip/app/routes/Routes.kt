package com.jugnuclip.app.routes

import io.ktor.server.application.*
import io.ktor.server.routing.*

/** Server ke saare routes yahin se judte hain; har hissa apni file me hai:
 *  SystemRoutes, JobRoutes, FileRoutes, SetupRoutes (settings, Tools download, keywords). */
fun Application.apiRoutes() = routing {
    systemRoutes()
    jobRoutes()
    fileRoutes()
    soundRoutes()
    setupRoutes()
    projectRoutes()
    formRoutes()
}
