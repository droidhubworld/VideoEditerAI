package org.droidhubworld.videomaker.routes

import io.ktor.http.*
import io.ktor.server.routing.*
import kotlinx.serialization.json.*
import java.io.File
import org.droidhubworld.videomaker.config.AppSettings
import org.droidhubworld.videomaker.config.Config
import org.droidhubworld.videomaker.projects.AppProject
import org.droidhubworld.videomaker.projects.ProjectCleanup
import org.droidhubworld.videomaker.projects.ProjectException
import org.droidhubworld.videomaker.projects.ProjectStore

private val store by lazy { ProjectStore(Config.appHome, File(Config.root, "Output")) }

private fun AppProject.toJson() = buildJsonObject { put("id", id); put("name", name); put("path", path); put("raw", raw); put("createdAt", createdAt); put("updatedAt", updatedAt) }

/** User ke apne projects (naam + tareekh), is computer ke ऐप-folder me. Folder-scan wala purana `/projects` alag hai. */
internal fun Routing.projectRoutes() {
    get("/my-projects") { call.json(JsonArray(store.list().map { it.toJson() })) }

    post("/my-projects") {
        val b = call.bodyObject() ?: return@post call.error(HttpStatusCode.BadRequest, "JSON chahiye")
        runCatching {
            val folder = prepareFolder(b["path"]?.jsonPrimitive?.contentOrNull.orEmpty(), "pathEmpty")
            store.create(b["name"]?.jsonPrimitive?.contentOrNull.orEmpty(), folder, b["raw"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }?.let { prepareFolder(it, "pathEmpty") }.orEmpty())
        }
            .onSuccess { call.json(it.toJson(), HttpStatusCode.Created) }
            .onFailure { call.projectError(it) }
    }

    put("/my-projects/{id}") {
        val b = call.bodyObject() ?: return@put call.error(HttpStatusCode.BadRequest, "JSON chahiye")
        runCatching {
            val id = call.parameters["id"].orEmpty()
            var p = store.list().firstOrNull { it.id == id } ?: throw ProjectException("notFound", "project nahi mila")
            b["name"]?.jsonPrimitive?.contentOrNull?.let { p = store.rename(id, it) }
            b["raw"]?.jsonPrimitive?.contentOrNull?.let { r -> p = store.setRaw(id, if (r.isBlank()) "" else prepareFolder(r, "pathBad")) }
            p
        }
            .onSuccess { call.json(it.toJson()) }.onFailure { call.projectError(it) }
    }

    // Hatane se pehle dikhao: kaun si beech ki files jayengi, kitna size, aur kaun si final rahengi
    get("/my-projects/{id}/cleanup") {
        val p = store.list().firstOrNull { it.id == call.parameters["id"] } ?: return@get call.error(HttpStatusCode.NotFound, "project nahi mila")
        val plan = ProjectCleanup.plan(File(p.path), p.raw.takeIf { it.isNotBlank() }?.let(::File))
        call.json(buildJsonObject {
            put("count", plan.items.size); put("bytes", plan.bytes)
            put("keeps", JsonArray(plan.keeps.map { JsonPrimitive(it) })); put("items", JsonArray(plan.items.map { JsonPrimitive(it.name) }))
        })
    }

    delete("/my-projects/{id}") {
        // ?cleanup=1: project hatane ke saath uski beech ki files bhi (final output chhodkar)
        if (call.request.queryParameters["cleanup"] == "1") store.list().firstOrNull { it.id == call.parameters["id"] }?.let { p ->
            ProjectCleanup.run(File(p.path), p.raw.takeIf { it.isNotBlank() }?.let(::File))
        }
        if (store.delete(call.parameters["id"].orEmpty())) call.json(buildJsonObject { put("ok", true) })
        else call.json(buildJsonObject { put("error", "project nahi mila"); put("code", "notFound") }, HttpStatusCode.NotFound)
    }
}

private suspend fun io.ktor.server.application.ApplicationCall.projectError(t: Throwable) {
    val e = t as? ProjectException
    val status = when (e?.code) { "nameTaken" -> HttpStatusCode.Conflict; "notFound" -> HttpStatusCode.NotFound; null -> HttpStatusCode.InternalServerError; else -> HttpStatusCode.BadRequest }
    json(buildJsonObject { put("error", e?.message ?: "kuch gadbad hui"); put("code", e?.code) }, status)
}

/** User ke chune folder ko jaancho aur ऐप ko uski ijazat do (padhne/likhne ki). Naya folder (parent maujood) ho to bana do. */
private fun prepareFolder(raw: String, emptyCode: String): String {
    if (raw.isBlank()) throw ProjectException(emptyCode, "folder chuno")
    val f = File(raw.trim())
    if (!f.isAbsolute) throw ProjectException("pathBad", "poora folder chuno (jaise /Volumes/Drive/Folder)")
    if (!f.exists() && f.parentFile?.isDirectory == true) f.mkdir()
    return try { AppSettings.allowFolder(f.path).path } catch (e: IllegalArgumentException) { throw ProjectException("pathBad", e.message ?: "galat folder") }
}
