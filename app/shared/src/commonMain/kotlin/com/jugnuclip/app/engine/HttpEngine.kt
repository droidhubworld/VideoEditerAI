package com.jugnuclip.app.engine

import org.droidhubworld.timeline.model.Voice
import org.droidhubworld.timeline.host.PreviewClip
import io.ktor.client.plugins.timeout
import io.ktor.utils.io.readAvailable
import io.ktor.utils.io.readUTF8Line
import io.ktor.client.*
import io.ktor.client.call.body
import io.ktor.client.plugins.*
import io.ktor.client.plugins.sse.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.*
import com.jugnuclip.app.model.CheckResult
import com.jugnuclip.app.model.CloudSettings
import com.jugnuclip.app.model.EngineEvent
import com.jugnuclip.app.model.KeywordRule
import com.jugnuclip.app.model.SetupStatus

class EngineException(message: String, val code: String? = null) : Exception(message)

/** Ktor server (Tools ke upar) se baat karta hai. Desktop aur Android dono yahi use karte hain. */
class HttpEngine(baseUrl: String, private val token: String? = null, private val patience: Long = 180_000) : Engine {
    private val base = baseUrl.trimEnd('/')
    private val client = HttpClient {
        install(SSE)
        install(HttpTimeout) { requestTimeoutMillis = patience; connectTimeoutMillis = 8_000 }
    }

    private fun HttpRequestBuilder.auth() { token?.let { header("X-Token", it) } }

    private suspend fun ok(r: HttpResponse): String {
        val body = r.bodyAsText()
        if (!r.status.isSuccess()) {
            val msg = runCatching { Json.parseToJsonElement(body).jsonObject["error"]?.jsonPrimitive?.content }.getOrNull()
            val code = runCatching { Json.parseToJsonElement(body).jsonObject["code"]?.jsonPrimitive?.contentOrNull }.getOrNull()
            throw EngineException(msg ?: "HTTP ${r.status.value}", code)
        }
        return body
    }

    private suspend fun get(path: String, vararg q: Pair<String, String>) =
        ok(client.get("$base$path") { auth(); q.forEach { parameter(it.first, it.second) } })

    private suspend fun post(path: String, json: String = "{}", vararg q: Pair<String, String>) =
        ok(client.post("$base$path") {
            auth(); contentType(ContentType.Application.Json); setBody(json); q.forEach { parameter(it.first, it.second) }
        })

    private fun jobOf(o: JsonObject) = JobInfo(
        o["id"]!!.jsonPrimitive.content, o["script"]?.jsonPrimitive?.content ?: "",
        o["status"]?.jsonPrimitive?.content ?: "", o["exitCode"]?.jsonPrimitive?.intOrNull,
    )

    override suspend fun doctor() = CheckResult.parseList(get("/doctor"))

    override suspend fun startJob(script: String, args: List<String>): JobInfo {
        val body = buildJsonObject { put("script", script); put("args", JsonArray(args.map { JsonPrimitive(it) })) }
        return jobOf(Json.parseToJsonElement(post("/jobs", body.toString())).jsonObject)
    }

    override fun events(jobId: String): Flow<EngineEvent> = flow {
        client.sse("$base/jobs/$jobId/events", request = {
            auth()
            timeout { requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS; socketTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS }
        }) {
            incoming.collect { ev ->
                if (ev.event != "end") ev.data?.let { EngineEvent.parse(it) }?.let { emit(it) }
            }
        }
    }

    override suspend fun job(jobId: String) = jobOf(Json.parseToJsonElement(get("/jobs/$jobId")).jsonObject)

    override suspend fun stop(jobId: String) { post("/jobs/$jobId/stop") }

    override suspend fun saveText(content: String, projectPath: String?): String =
        Json.parseToJsonElement(post("/text", buildJsonObject { put("content", content); projectPath?.let { put("project", it) } }.toString()))
            .jsonObject["path"]!!.jsonPrimitive.content

    override suspend fun openFolder(path: String) { post("/open", "{}", "path" to path) }
    override suspend fun revealFile(path: String) = runCatching { post("/reveal", "{}", "path" to path) }.isSuccess
    override suspend fun loadForms(): Map<String, String> =
        Json.parseToJsonElement(get("/forms")).jsonObject.mapValues { it.value.jsonPrimitive.content }
    override suspend fun saveForms(values: Map<String, String>) {
        ok(client.put("$base/forms") { auth(); contentType(ContentType.Application.Json); setBody(JsonObject(values.mapValues { JsonPrimitive(it.value) }).toString()) })
    }
    override suspend fun sounds() = Json.parseToJsonElement(get("/sounds")).jsonArray.map { it.jsonObject }.map {
        org.droidhubworld.timeline.host.LibrarySound(it["path"]!!.jsonPrimitive.content, it["kind"]!!.jsonPrimitive.content, it["seconds"]!!.jsonPrimitive.double)
    }
    override suspend fun allowFolder(path: String) { post("/allow-folder", "{}", "path" to path) }

    private fun appProjectOf(o: JsonObject) = AppProject(
        o["id"]!!.jsonPrimitive.content, o["name"]!!.jsonPrimitive.content,
        o["path"]?.jsonPrimitive?.contentOrNull.orEmpty(), o["raw"]?.jsonPrimitive?.contentOrNull.orEmpty(),
        o["createdAt"]?.jsonPrimitive?.longOrNull ?: 0L, o["updatedAt"]?.jsonPrimitive?.longOrNull ?: 0L,
    )
    override suspend fun myProjects(): List<AppProject> = Json.parseToJsonElement(get("/my-projects")).jsonArray.map { appProjectOf(it.jsonObject) }
    override suspend fun createProject(name: String, path: String): AppProject =
        appProjectOf(Json.parseToJsonElement(post("/my-projects", buildJsonObject { put("name", name); put("path", path) }.toString())).jsonObject)
    override suspend fun setProjectRaw(id: String, raw: String): AppProject {
        val r = client.put("$base/my-projects/${id.encodeURLPath()}") { auth(); contentType(ContentType.Application.Json); setBody(buildJsonObject { put("raw", raw) }.toString()) }
        ok(r)
        return appProjectOf(Json.parseToJsonElement(r.bodyAsText()).jsonObject)
    }
    override suspend fun deleteProject(id: String, cleanup: Boolean) {
        ok(client.delete("$base/my-projects/${id.encodeURLPath()}" + if (cleanup) "?cleanup=1" else "") { auth() })
    }
    override suspend fun projectCleanup(id: String): CleanupInfo {
        val o = Json.parseToJsonElement(get("/my-projects/${id.encodeURLPath()}/cleanup")).jsonObject
        return CleanupInfo(o["count"]?.jsonPrimitive?.intOrNull ?: 0, o["bytes"]?.jsonPrimitive?.longOrNull ?: 0L, o["keeps"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty())
    }

    override suspend fun projects(): List<Project> =
        Json.parseToJsonElement(get("/projects")).jsonArray.map {
            val o = it.jsonObject
            Project(
                o["name"]!!.jsonPrimitive.content, o["path"]!!.jsonPrimitive.content,
                o["hasFinal"]?.jsonPrimitive?.booleanOrNull ?: false, o["modified"]?.jsonPrimitive?.longOrNull ?: 0L,
            )
        }

    override suspend fun listFiles(path: String?): FileListing {
        val o = Json.parseToJsonElement(if (path == null) get("/files") else get("/files", "path" to path)).jsonObject
        return FileListing(
            o["path"]!!.jsonPrimitive.content, o["parent"]?.jsonPrimitive?.contentOrNull,
            o["items"]!!.jsonArray.map {
                val f = it.jsonObject
                FileEntry(
                    f["name"]!!.jsonPrimitive.content, f["path"]!!.jsonPrimitive.content,
                    f["kind"]!!.jsonPrimitive.content, f["size"]?.jsonPrimitive?.longOrNull ?: 0L,
                )
            },
        )
    }

    override suspend fun readText(path: String) = get("/file", "path" to path)

    override suspend fun writeText(path: String, content: String) {
        ok(client.put("$base/file") { auth(); parameter("path", path); contentType(ContentType.Application.Json); setBody(content) })
    }

    override suspend fun imageBytes(path: String): ByteArray {
        val r = client.get("$base/file") { auth(); parameter("path", path) }
        if (!r.status.isSuccess()) throw EngineException("image HTTP ${r.status.value}")
        return r.body()
    }

    override suspend fun thumbnail(path: String, seconds: Double): ByteArray {
        val r = client.get("$base/thumb") { auth(); parameter("path", path); parameter("t", seconds) }
        if (!r.status.isSuccess()) throw EngineException("thumbnail HTTP ${r.status.value}")
        return r.body()
    }

    override var previewWidth = 360

    override suspend fun frameAt(path: String, seconds: Double) = previewFrame(path, seconds)

    override suspend fun previewFrame(path: String, seconds: Double): ByteArray {
        val r = client.get("$base/thumb") { auth(); parameter("path", path); parameter("t", seconds); parameter("w", previewWidth) }
        if (!r.status.isSuccess()) throw EngineException("preview frame HTTP ${r.status.value}")
        return r.body()
    }

    override suspend fun previewFrames(path: String, from: Double, seconds: Double, speed: Double, onFrame: suspend (ByteArray) -> Unit) {
        client.prepareGet("$base/preview-frames") {
            auth(); parameter("path", path); parameter("t", from); parameter("seconds", seconds); parameter("speed", speed); parameter("width", previewWidth)
            timeout { requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS }   // jab tak clip chale
        }.execute { r ->
            if (!r.status.isSuccess()) throw EngineException("preview HTTP ${r.status.value}")
            val body = r.bodyAsChannel()
            val split = JpegSplitter()
            val chunk = ByteArray(32 * 1024)
            while (true) {
                val n = body.readAvailable(chunk, 0, chunk.size)
                if (n < 0) break
                split.feed(chunk, n).forEach { onFrame(it) }
            }
        }
    }

    override fun canRemake(how: String) = true
    override val canMakeFiles get() = true

    override suspend fun processAudio(dest: String, path: String, effects: String, onProgress: (Int) -> Unit): String? =
        madeFile("$base/process-audio", buildJsonObject { put("dest", dest); put("path", path); put("effects", effects) }, onProgress)

    override suspend fun still(dest: String, path: String, seconds: Double): String? =
        madeFile("$base/still", buildJsonObject { put("dest", dest); put("path", path); put("seconds", seconds) }) {}

    override suspend fun remake(dest: String, path: String, start: Double, seconds: Double, how: String, onProgress: (Int) -> Unit): String? =
        madeFile("$base/remake", buildJsonObject { put("dest", dest); put("path", path); put("start", start); put("seconds", seconds); put("how", how) }, onProgress)

    override val lightCopies get() = true
    override suspend fun lightCopy(path: String, onProgress: (Int) -> Unit) = madeFile("$base/light-copy", buildJsonObject { put("path", path) }, onProgress) == "ok"
    override suspend fun dropLightCopies() { ok(client.delete("$base/light-copy") { auth() }) }

    /** Server beech-beech me pratishat bhejta hai, aakhir me nayi file ka path. Rad karne par server bhi rukta hai. */
    private suspend fun madeFile(url: String, body: JsonObject, onProgress: (Int) -> Unit): String? =
        client.preparePost(url) {
            auth(); contentType(ContentType.Application.Json); setBody(body.toString())
            timeout { requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS; socketTimeoutMillis = 600_000 }
        }.execute { r ->
            if (!r.status.isSuccess()) return@execute null
            val lines = r.bodyAsChannel()
            var made: String? = null
            while (true) {
                val line = lines.readUTF8Line() ?: break
                val percent = line.toIntOrNull()
                if (percent != null) onProgress(percent) else if (line != "failed") made = line
            }
            made
        }

    override suspend fun cutout(path: String, from: Double, seconds: Double, onProgress: (Int) -> Unit): Boolean? {
        val body = buildJsonObject { put("path", path); put("from", from); put("seconds", seconds) }
        val r = client.post("$base/cutout") {
            auth(); contentType(ContentType.Application.Json); setBody(body.toString())
            timeout { requestTimeoutMillis = 1_800_000; socketTimeoutMillis = 1_800_000 }
        }
        return r.status.isSuccess()
    }

    override suspend fun matte(path: String, seconds: Double): ByteArray? {
        val r = client.get("$base/file") { auth(); parameter("path", org.droidhubworld.timeline.model.Cutout.file(path, seconds)) }
        return if (r.status.isSuccess()) r.body() else null
    }

    override suspend fun previewAudio(clips: List<PreviewClip>, music: String?, from: Double, voices: List<Voice>, limiter: Boolean, onSound: suspend (ByteArray) -> Unit) {
        val body = buildJsonObject {
            put("from", from); put("limiter", limiter)
            if (!music.isNullOrBlank()) put("music", music)
            putJsonArray("voices") { voices.forEach { v -> addJsonObject { put("path", v.source); put("start", v.start); put("duration", v.duration); put("volume", v.volume); put("from", v.from); put("fadeIn", v.fadeIn); put("fadeOut", v.fadeOut); put("fade", v.fade); if (v.sound.isNotEmpty()) put("soundMix", com.jugnuclip.app.model.soundMix(v.sound)) } } }
            putJsonArray("clips") { clips.forEach { c -> addJsonObject { put("path", c.path); put("start", c.start); put("speed", c.speed); put("duration", c.duration); put("volume", c.volume); put("fadeIn", c.fadeIn); put("fadeOut", c.fadeOut); if (c.sound.isNotEmpty()) put("soundMix", com.jugnuclip.app.model.soundMix(c.sound)) } } }
        }
        client.preparePost("$base/preview-audio") {
            auth(); contentType(ContentType.Application.Json); setBody(body.toString())
            timeout { requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS }
        }.execute { r ->
            if (!r.status.isSuccess()) throw EngineException("preview audio HTTP ${r.status.value}")
            val sound = r.bodyAsChannel()
            val chunk = ByteArray(32 * 1024)
            while (true) {
                val n = sound.readAvailable(chunk, 0, chunk.size)
                if (n < 0) break
                if (n > 0) onSound(chunk.copyOf(n))
            }
        }
    }

    override suspend fun pcm(path: String, from: Double, seconds: Double): ByteArray? {
        val r = client.get("$base/pcm") { auth(); parameter("path", path); parameter("from", from); parameter("seconds", seconds) }
        if (!r.status.isSuccess()) throw EngineException("pcm HTTP ${r.status.value}")
        return r.body()
    }

    /** Pehle 10 minute ke beat; ek-ek minute mangwa kar (poora gaana yaad me nahi). */
    override suspend fun beatLevels(path: String): List<Float> {
        val meter = org.droidhubworld.timeline.model.Beats.Meter(8000)
        for (minute in 0 until 10) {
            val bytes = pcm(path, minute * 60.0, 60.0) ?: break
            val mono = FloatArray(bytes.size / 2) { ((bytes[it * 2 + 1].toInt() shl 8) or (bytes[it * 2].toInt() and 0xFF)) / 32768f }
            meter.feed(mono, mono.size)
            if (mono.size < 8000 * 59) break
        }
        return meter.levels
    }

    override suspend fun mediaDuration(path: String): Double? =
        Json.parseToJsonElement(get("/duration", "path" to path)).jsonObject["seconds"]?.jsonPrimitive?.doubleOrNull

    override suspend fun setupStatus(): SetupStatus {
        val o = Json.parseToJsonElement(get("/setup/status")).jsonObject
        fun b(k: String) = o[k]?.jsonPrimitive?.booleanOrNull ?: false
        return SetupStatus(b("scripts"), b("ready"), o["version"]?.jsonPrimitive?.contentOrNull, b("cloudConfigured"),
            o["shareKeywords"]?.jsonPrimitive?.booleanOrNull, b("ownTools"))
    }

    private fun cloudSettingsOf(o: JsonObject) = CloudSettings(
        o["cloudUrl"]?.jsonPrimitive?.contentOrNull.orEmpty(), o["apiKeySet"]?.jsonPrimitive?.booleanOrNull ?: false,
        o["shareKeywords"]?.jsonPrimitive?.booleanOrNull, o["shareUsage"]?.jsonPrimitive?.booleanOrNull ?: true, o["cloudUrlFixed"]?.jsonPrimitive?.booleanOrNull ?: false,
        o["toolsParent"]?.jsonPrimitive?.contentOrNull, o["toolsFreeGb"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
        o["workspace"]?.jsonPrimitive?.contentOrNull.orEmpty(), o["workspaceCustom"]?.jsonPrimitive?.booleanOrNull ?: false, o["workspaceFreeGb"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
    )

    override suspend fun settings() = cloudSettingsOf(Json.parseToJsonElement(get("/settings")).jsonObject)

    override suspend fun loginForKey(email: String, password: String): String? {
        val body = buildJsonObject { put("email", email); put("password", password) }
        val r = client.post("$base/account/login") { auth(); contentType(ContentType.Application.Json); setBody(body.toString()) }
        if (r.status.isSuccess()) return null
        val o = runCatching { Json.parseToJsonElement(r.bodyAsText()).jsonObject }.getOrNull()
        return o?.get("code")?.jsonPrimitive?.contentOrNull ?: o?.get("error")?.jsonPrimitive?.contentOrNull ?: "HTTP ${r.status.value}"
    }

    override suspend fun notices(): List<com.jugnuclip.app.model.Notice> =
        Json.parseToJsonElement(get("/notifications")).jsonObject["items"]?.jsonArray.orEmpty().mapNotNull {
            val o = it.jsonObject
            val id = o["id"]?.jsonPrimitive?.longOrNull ?: return@mapNotNull null
            com.jugnuclip.app.model.Notice(id, o["title"]?.jsonPrimitive?.contentOrNull.orEmpty(), o["body"]?.jsonPrimitive?.contentOrNull.orEmpty())
        }

    override suspend fun report(text: String) = runCatching { post("/report", buildJsonObject { put("text", text) }.toString()) }.isSuccess
    override suspend fun latest() = runCatching { Json.parseToJsonElement(get("/version")).jsonObject.let { o ->
        version = o["now"]?.jsonPrimitive?.contentOrNull.orEmpty()
        o["latest"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotEmpty() }?.let { it to o["url"]?.jsonPrimitive?.contentOrNull.orEmpty() } } }.getOrNull()
    private var version = ""
    override val appVersion get() = version
    override suspend fun cloudProjects(method: String, path: String, body: ByteArray?): ByteArray {
        val r = client.request("$base/cloud-projects$path") {
            this.method = HttpMethod(method); auth()
            if (body != null) { contentType(ContentType.Application.OctetStream); setBody(body) }
            timeout { requestTimeoutMillis = 300_000; socketTimeoutMillis = 300_000 }
        }
        if (r.status.isSuccess()) return r.body()
        ok(r); return ByteArray(0)
    }
    override suspend fun social(method: String, path: String): String = ok(client.request("$base/social$path") { this.method = HttpMethod(method); auth() })

    override suspend fun saveSettings(cloudUrl: String?, apiKey: String?, shareKeywords: Boolean?, shareUsage: Boolean?, toolsParent: String?, workspace: String?) {
        val body = buildJsonObject {
            cloudUrl?.let { put("cloudUrl", it) }; apiKey?.let { put("apiKey", it) }; shareKeywords?.let { put("shareKeywords", it) }; shareUsage?.let { put("shareUsage", it) }; toolsParent?.let { put("toolsParent", it) }; workspace?.let { put("workspace", it) }
        }
        ok(client.put("$base/settings") { auth(); contentType(ContentType.Application.Json); setBody(body.toString()) })
    }

    override suspend fun keywords(): List<KeywordRule> =
        Json.parseToJsonElement(get("/keywords")).jsonObject["rules"]!!.jsonArray.map {
            val o = it.jsonObject
            KeywordRule(
                o["words"]?.jsonArray?.map { w -> w.jsonPrimitive.content }.orEmpty(), o["bg"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                o["en"]?.jsonPrimitive?.contentOrNull.orEmpty(), o["speed"]?.jsonPrimitive?.doubleOrNull ?: 1.0, o["motion"]?.jsonPrimitive?.contentOrNull ?: "in",
            )
        }

    override suspend fun addKeyword(rule: KeywordRule): Boolean {
        val body = buildJsonObject {
            put("words", JsonArray(rule.words.map { JsonPrimitive(it) })); put("bg", rule.bg); put("en", rule.en)
            put("speed", rule.speed); put("motion", rule.motion)
        }
        return Json.parseToJsonElement(post("/keywords", body.toString())).jsonObject["shared"]?.jsonPrimitive?.booleanOrNull ?: false
    }

    override suspend fun removeKeyword(index: Int) {
        ok(client.delete("$base/keywords/$index") { auth() })
    }

    override suspend fun syncKeywords(): Boolean =
        Json.parseToJsonElement(post("/keywords/sync")).jsonObject["updated"]?.jsonPrimitive?.booleanOrNull ?: false

    override fun fileUrl(path: String) =
        "$base/file?path=${path.encodeURLParameter()}" + (token?.let { "&token=${it.encodeURLParameter()}" } ?: "")
}
