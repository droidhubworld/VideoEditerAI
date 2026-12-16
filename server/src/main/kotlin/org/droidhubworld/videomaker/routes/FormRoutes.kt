package org.droidhubworld.videomaker.routes

import io.ktor.http.*
import io.ktor.server.routing.*
import kotlinx.serialization.json.*
import org.droidhubworld.videomaker.config.Config
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

private const val MAX_TOTAL = 2_000_000 // akshar: itna bada form-yaad nahi

private val file get() = File(Config.appHome, "forms.json")

/**
 * Form me bhari cheezein (paste kiya text, chuni file...) ऐप band hone ke baad bhi yaad rahein.
 * Sirf is computer par, ऐप ke private folder me, sirf is user ko padhne ka haq. Kahin bheja nahi jata.
 */
internal fun Routing.formRoutes() {
    get("/forms") {
        val o = runCatching { Json.parseToJsonElement(file.readText()).jsonObject }.getOrDefault(JsonObject(emptyMap()))
        call.json(o)
    }

    put("/forms") {
        val b = call.bodyObject() ?: return@put call.error(HttpStatusCode.BadRequest, "JSON chahiye")
        // sirf string wali entries, aur kul size par roak
        val clean = b.filterValues { it is JsonPrimitive && it.isString }
        if (clean.values.sumOf { it.jsonPrimitive.content.length } > MAX_TOTAL) return@put call.error(HttpStatusCode.PayloadTooLarge, "form ka text bahut bada hai")
        Config.appHome.mkdirs()
        val tmp = File(Config.appHome, "forms.json.tmp"); tmp.writeText(JsonObject(clean).toString())
        runCatching { Files.setPosixFilePermissions(tmp.toPath(), java.nio.file.attribute.PosixFilePermissions.fromString("rw-------")) }
        Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        call.json(buildJsonObject { put("saved", true) })
    }
}
