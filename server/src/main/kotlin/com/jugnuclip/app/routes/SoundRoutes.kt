package com.jugnuclip.app.routes

import com.jugnuclip.app.sounds.SoundPack
import io.ktor.server.routing.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*

/** Editor ki library ke sound effects. */
fun Route.soundRoutes() {
    get("/sounds") {
        val all = withContext(Dispatchers.IO) { SoundPack.list() }
        call.json(JsonArray(all.map { s -> buildJsonObject { put("path", s.file.path); put("kind", s.kind); put("seconds", s.seconds) } }))
    }
}
