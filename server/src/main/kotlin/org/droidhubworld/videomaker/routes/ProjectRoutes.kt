package org.droidhubworld.videomaker.routes

import io.ktor.http.*
import io.ktor.server.routing.*
import kotlinx.serialization.json.*
import org.droidhubworld.videomaker.config.Config
import org.droidhubworld.videomaker.projects.AppProject
import org.droidhubworld.videomaker.projects.ProjectException
import org.droidhubworld.videomaker.projects.ProjectStore

private val store by lazy { ProjectStore(Config.appHome) }

private fun AppProject.toJson() = buildJsonObject { put("id", id); put("name", name); put("createdAt", createdAt); put("updatedAt", updatedAt) }

/** User ke apne projects (naam + tareekh), is computer ke ऐप-folder me. Folder-scan wala purana `/projects` alag hai. */
internal fun Routing.projectRoutes() {
    get("/my-projects") { call.json(JsonArray(store.list().map { it.toJson() })) }

    post("/my-projects") {
        val b = call.bodyObject() ?: return@post call.error(HttpStatusCode.BadRequest, "JSON chahiye")
        runCatching { store.create(b["name"]?.jsonPrimitive?.contentOrNull.orEmpty()) }
            .onSuccess { call.json(it.toJson(), HttpStatusCode.Created) }
            .onFailure { call.projectError(it) }
    }

    put("/my-projects/{id}") {
        val b = call.bodyObject() ?: return@put call.error(HttpStatusCode.BadRequest, "JSON chahiye")
        runCatching { store.rename(call.parameters["id"].orEmpty(), b["name"]?.jsonPrimitive?.contentOrNull.orEmpty()) }
            .onSuccess { call.json(it.toJson()) }.onFailure { call.projectError(it) }
    }

    delete("/my-projects/{id}") {
        if (store.delete(call.parameters["id"].orEmpty())) call.json(buildJsonObject { put("ok", true) })
        else call.json(buildJsonObject { put("error", "project nahi mila"); put("code", "notFound") }, HttpStatusCode.NotFound)
    }
}

private suspend fun io.ktor.server.application.ApplicationCall.projectError(t: Throwable) {
    val e = t as? ProjectException
    val status = when (e?.code) { "nameTaken" -> HttpStatusCode.Conflict; "notFound" -> HttpStatusCode.NotFound; null -> HttpStatusCode.InternalServerError; else -> HttpStatusCode.BadRequest }
    json(buildJsonObject { put("error", e?.message ?: "kuch gadbad hui"); put("code", e?.code) }, status)
}
