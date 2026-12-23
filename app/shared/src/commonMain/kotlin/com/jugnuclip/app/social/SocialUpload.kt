package com.jugnuclip.app.social

import io.ktor.client.plugins.onUpload
import com.jugnuclip.app.engine.Engine
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.*
import io.ktor.client.request.forms.InputProvider
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.http.content.OutgoingContent
import io.ktor.utils.io.ByteWriteChannel
import io.ktor.utils.io.writeFully
import kotlinx.coroutines.delay
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.serialization.json.*

enum class Place(val label: String, val provider: String) { YOUTUBE("YouTube", "youtube"), INSTAGRAM("Instagram", "meta"), FACEBOOK("Facebook", "meta") }

/** Jahan video jayegi. `token` thodi der ka; kahin rakha nahi jata. */
class SocialAccount(val place: Place, val id: String, val name: String, internal val token: String, internal val version: String)

/** `privacy` sirf YouTube: private | unlisted | public. */
data class Post(val title: String, val text: String, val privacy: String = "private", val forKids: Boolean = false)

class SocialError(message: String) : Exception(message)

/** Cloud se khata (jodna, hatana, token), aur video seedha is device se company ko. Video hamare server se nahi guzarti. */
class SocialUpload(private val engine: Engine, private val http: HttpClient = HttpClient { install(HttpTimeout) { connectTimeoutMillis = 15_000; requestTimeoutMillis = 6 * 3_600_000L; socketTimeoutMillis = 180_000 } }) {
    /** provider -> (taiyar, juda) */
    suspend fun state(): Map<String, Pair<Boolean, Boolean>> = obj(engine.social("GET", "")).mapValues { (_, v) ->
        v.jsonObject.let { (it["ready"]?.jsonPrimitive?.booleanOrNull == true) to (it["connected"]?.jsonPrimitive?.booleanOrNull == true) } }
    suspend fun connectUrl(provider: String): String = obj(engine.social("POST", "/$provider/start")).text("url").takeIf { it.startsWith("https://") || it.startsWith("http://localhost") || it.startsWith("http://127.0.0.1") } ?: throw SocialError("link")
    suspend fun disconnect(provider: String) { engine.social("DELETE", "/$provider") }

    suspend fun accounts(place: Place): List<SocialAccount> {
        val o = obj(engine.social("POST", "/${place.provider}/token"))
        val version = o.text("version").ifEmpty { "v27.0" }
        return o["accounts"]?.jsonArray.orEmpty().map { it.jsonObject }.filter { it.text("kind") == place.name.lowercase() }
            .map { SocialAccount(place, it.text("id"), it.text("name"), it.text("token"), version) }
    }

    /** Lautata: video ka link (na mile to khaali). */
    suspend fun send(file: String, to: SocialAccount, post: Post, seconds: Double?, tall: Boolean, progress: (Float?) -> Unit): String = when (to.place) {
        Place.YOUTUBE -> youtube(file, to, post, progress)
        Place.INSTAGRAM -> instagram(file, to, post, progress)
        Place.FACEBOOK -> if (tall && seconds != null && seconds in 3.0..90.0) reel(file, to, post, progress) else pageVideo(file, to, post, progress)
    }

    // ---- YouTube: tukdon me, beech me toote to wahin se
    private suspend fun youtube(file: String, to: SocialAccount, post: Post, progress: (Float?) -> Unit): String {
        val size = sizeOf(file)
        val body = buildJsonObject {
            putJsonObject("snippet") { put("title", post.title.filter { it != '<' && it != '>' }.take(100).ifBlank { "Video" }); put("description", post.text.filter { it != '<' && it != '>' }.take(4900)); put("categoryId", "22") }
            putJsonObject("status") { put("privacyStatus", post.privacy); put("selfDeclaredMadeForKids", post.forKids) }
        }
        val start = http.post("https://www.googleapis.com/upload/youtube/v3/videos?uploadType=resumable&part=snippet,status") {
            bearerAuth(to.token); contentType(ContentType.Application.Json.withParameter("charset", "UTF-8")); setBody(body.toString())
            header("X-Upload-Content-Length", size); header("X-Upload-Content-Type", "video/*")
        }
        if (!start.status.isSuccess()) fail(start)
        val session = start.headers["Location"] ?: throw SocialError("YouTube: no upload address")
        var at = 0L; var tries = 0
        while (true) {
            val end = minOf(at + CHUNK, size)
            val r = runCatching { http.put(session) { bearerAuth(to.token); header("Content-Range", "bytes $at-${end - 1}/$size"); setBody(FilePart(file, at, end - at) { progress((at + it).toFloat() / size) }) } }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }.getOrNull()
            when {
                r != null && r.status.isSuccess() -> return obj(r.bodyAsText()).text("id").let { if (it.isEmpty()) "" else "https://youtu.be/$it" }
                r != null && r.status.value == 308 -> { at = received(r); tries = 0 }
                r == null || r.status.value in setOf(500, 502, 503, 504) -> {
                    if (++tries > 6) throw SocialError(if (r == null) "network" else "YouTube: ${r.status.value}")
                    delay(1000L shl tries)
                    val ask = runCatching { http.put(session) { bearerAuth(to.token); header("Content-Range", "bytes */$size") } }.getOrNull() ?: continue
                    if (ask.status.isSuccess()) return obj(ask.bodyAsText()).text("id").let { if (it.isEmpty()) "" else "https://youtu.be/$it" }
                    if (ask.status.value == 308) at = received(ask)
                }
                else -> fail(r)
            }
        }
    }
    private fun received(r: HttpResponse) = r.headers["Range"]?.substringAfterLast('-')?.toLongOrNull()?.plus(1) ?: 0L

    // ---- Instagram Reel: dabba -> file -> taiyar hone ka intezaar -> chhapo
    private suspend fun instagram(file: String, to: SocialAccount, post: Post, progress: (Float?) -> Unit): String {
        val graph = "https://graph.facebook.com/${to.version}"
        val made = graph(http.post("$graph/${to.id}/media") { auth(to); setBody(form("media_type" to "REELS", "upload_type" to "resumable", "caption" to post.text.take(2200))) })
        val box = made.text("id")
        rupload(made.text("uri").ifEmpty { "https://rupload.facebook.com/ig-api-upload/${to.version}/$box" }, file, to, progress)
        progress(null)
        for (i in 0 until 60) {
            delay(5000)
            when (graph(http.get("$graph/$box?fields=status,status_code") { auth(to) }).let { state = it.text("status"); it.text("status_code") }) {
                "FINISHED" -> {
                    val id = graph(http.post("$graph/${to.id}/media_publish") { auth(to); setBody(form("creation_id" to box)) }).text("id")
                    return runCatching { graph(http.get("$graph/$id?fields=permalink") { auth(to) }).text("permalink") }.getOrDefault("")
                }
                "ERROR", "EXPIRED" -> throw SocialError("Instagram: $state")
            }
        }
        throw SocialError("Instagram: still working on the video after 5 minutes")
    }
    private var state = ""

    // ---- Facebook Page
    private suspend fun reel(file: String, to: SocialAccount, post: Post, progress: (Float?) -> Unit): String {
        val url = "https://graph.facebook.com/${to.version}/${to.id}/video_reels"
        val start = graph(http.post(url) { auth(to); setBody(form("upload_phase" to "start")) })
        val id = start.text("video_id")
        rupload(start.text("upload_url").ifEmpty { "https://rupload.facebook.com/video-upload/${to.version}/$id" }, file, to, progress)
        progress(null)
        graph(http.post(url) { auth(to); setBody(form("video_id" to id, "upload_phase" to "finish", "video_state" to "PUBLISHED", "title" to post.title, "description" to post.text)) })
        return "https://www.facebook.com/reel/$id"
    }

    private suspend fun pageVideo(file: String, to: SocialAccount, post: Post, progress: (Float?) -> Unit): String {
        val r = http.submitFormWithBinaryData("https://graph-video.facebook.com/${to.version}/${to.id}/videos", formData {
            append("title", post.title); append("description", post.text)
            append("source", InputProvider(sizeOf(file)) { SystemFileSystem.source(Path(file)).buffered() }, Headers.build { append(HttpHeaders.ContentType, "video/mp4"); append(HttpHeaders.ContentDisposition, "filename=\"video.mp4\"") })
        }) { auth(to); onUpload { sent, all -> all?.let { progress(sent.toFloat() / it) } } }
        return graph(r).text("id").let { if (it.isEmpty()) "" else "https://www.facebook.com/${to.id}/videos/$it" }
    }

    private fun HttpRequestBuilder.auth(to: SocialAccount) { header(HttpHeaders.Authorization, "OAuth ${to.token}") }
    private fun form(vararg p: Pair<String, String>) = io.ktor.client.request.forms.FormDataContent(parameters { p.forEach { append(it.first, it.second) } })

    private suspend fun rupload(url: String, file: String, to: SocialAccount, progress: (Float?) -> Unit) {
        val size = sizeOf(file)
        val r = http.post(url) { auth(to); header("offset", "0"); header("file_size", size.toString()); setBody(FilePart(file, 0, size) { progress(it.toFloat() / size) }) }
        if (!r.status.isSuccess() || obj(r.bodyAsText())["success"]?.jsonPrimitive?.booleanOrNull == false) fail(r)
    }

    private suspend fun graph(r: HttpResponse): JsonObject { if (!r.status.isSuccess()) fail(r); return obj(r.bodyAsText()) }

    private suspend fun fail(r: HttpResponse): Nothing {
        val e = runCatching { obj(r.bodyAsText())["error"]?.jsonObject }.getOrNull()
        throw SocialError(e?.text("error_user_msg")?.ifEmpty { null } ?: e?.text("message")?.ifEmpty { null } ?: "HTTP ${r.status.value}")
    }

    private fun obj(t: String) = runCatching { Json.parseToJsonElement(t).jsonObject }.getOrDefault(JsonObject(emptyMap()))
    private fun JsonObject.text(k: String) = (this[k] as? JsonPrimitive)?.contentOrNull.orEmpty()
    private fun sizeOf(file: String) = SystemFileSystem.metadataOrNull(Path(file))?.size?.takeIf { it > 0 } ?: throw SocialError("file")

    companion object { private const val CHUNK = 8L * 1024 * 1024 }
}

/** File ka ek hissa, dheere-dheere padh kar (poori video yaad me nahi). */
private class FilePart(private val file: String, private val from: Long, private val count: Long, private val sent: (Long) -> Unit) : OutgoingContent.WriteChannelContent() {
    override val contentLength = count
    override val contentType = ContentType.parse("video/mp4")
    override suspend fun writeTo(channel: ByteWriteChannel) {
        val input = SystemFileSystem.source(Path(file)).buffered()
        try {
            input.skip(from)
            val buf = ByteArray(64 * 1024); var done = 0L
            while (done < count) {
                val n = input.readAtMostTo(buf, 0, minOf(buf.size.toLong(), count - done).toInt())
                if (n <= 0) throw SocialError("file")
                channel.writeFully(buf, 0, n); done += n; sent(done)
            }
        } finally { input.close() }
    }
}
