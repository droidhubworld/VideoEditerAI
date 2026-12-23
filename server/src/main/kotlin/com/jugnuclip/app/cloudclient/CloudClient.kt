package com.jugnuclip.app.cloudclient

import com.jugnuclip.app.config.*
import com.jugnuclip.app.jobs.*
import com.jugnuclip.app.cloudclient.*
import com.jugnuclip.app.setup.*

import kotlinx.serialization.json.*
import java.io.File
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.security.MessageDigest
import java.time.Duration

class CloudException(message: String, val code: String? = null) : Exception(message)

/** Cloud server (cloud module) se baat. JDK ka apna HTTP client; koi extra library nahi. */
class CloudClient(baseUrl: String, private val apiKey: String?) {
    companion object {
        /** Sirf https (ya apni hi mashin localhost). Warna beech me koi Tools badal sakta hai. VIDEOMAKER_ALLOW_INSECURE=1 sirf dev ke liye. */
        fun sha256(f: File): String {
            val md = MessageDigest.getInstance("SHA-256")
            f.inputStream().use { ins -> val buf = ByteArray(64 * 1024); while (true) { val n = ins.read(buf); if (n < 0) break; md.update(buf, 0, n) } }
            return md.digest().joinToString("") { "%02x".format(it) }
        }

        fun requireSecure(url: String) {
            val u = runCatching { URI(url) }.getOrNull() ?: throw CloudException("cloud ka pata galat hai")
            val local = u.host in setOf("localhost", "127.0.0.1", "[::1]", "::1")
            if (u.scheme == "https" || (u.scheme == "http" && (local || LocalEnv.get("VIDEOMAKER_ALLOW_INSECURE") == "1"))) return
            throw CloudException("cloud ka pata https:// se shuru hona chahiye")
        }
    }

    private val base = baseUrl.trimEnd('/').also { requireSecure(it) }
    private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NORMAL).build()

    private val upstreamHttp = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NORMAL).build()

    private fun req(path: String) = HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(120)).apply {
        if (!apiKey.isNullOrBlank()) header("X-Api-Key", apiKey)
    }

    private fun <T> send(r: HttpRequest, h: HttpResponse.BodyHandler<T>): HttpResponse<T> =
        try { http.send(r, h) } catch (e: java.io.IOException) { throw CloudException("cloud server se jud nahi paya: ${e.message}") }

    private fun check(code: Int, what: String) {
        when (code) {
            200, 201, 206, 304 -> {}
            401 -> throw CloudException("ye device ab login nahi hai (khate se hata diya gaya ya password badla). ऐप me dobara login karo", "loginAgain")
            else -> throw CloudException("$what: server ne $code diya")
        }
    }

    /** Is Mac ki chip: cloud usi ke hisaab se compile kiye modules deta hai. */
    val arch: String = System.getProperty("os.arch").lowercase().let { if (it.contains("aarch64") || it.contains("arm64")) "arm64" else "x86_64" }

    fun manifest(): JsonObject {
        val r = send(req("/v1/manifest?arch=$arch").GET().build(), HttpResponse.BodyHandlers.ofByteArray())
        check(r.statusCode(), "manifest")
        Verifier.verify(r.body(), r.headers().firstValue("X-Signature").orElse(null), "manifest")
        val m = Json.parseToJsonElement(r.body().toString(Charsets.UTF_8)).jsonObject
        // Purana (roll-back) manifest nahi: issuedAt peeche nahi ja sakta
        val issued = m["issuedAt"]?.jsonPrimitive?.longOrNull ?: throw CloudException("manifest me issuedAt nahi")
        val marker = File(Config.appHome, ".manifest.issued")
        val last = runCatching { marker.readText().trim().toLong() }.getOrDefault(0L)
        if (issued < last) throw CloudException("server ne purana manifest diya (roll-back roka gaya)")
        return m.also { pendingIssued = issued }
    }

    /**
     * File utaro, sha256 milao, tabhi `dest` me rakho.
     * Net toot jaye to adhoori `.part` file rehti hai; agli baar `Range` se wahin se aage badhta hai.
     * Checksum na mile to `.part` hata di jaati hai (kharab bytes se resume nahi hota).
     */
    fun download(rel: String, sha256: String, dest: File, onBytes: (Long) -> Unit = {}) {
        val enc = rel.split("/").joinToString("/") { URLEncoder.encode(it, Charsets.UTF_8).replace("+", "%20") }
        val tmp = File(dest.parentFile, dest.name + ".part").also { it.parentFile.mkdirs() }
        val have = if (tmp.isFile) tmp.length() else 0L
        val b = req("/v1/tools/$enc?arch=$arch").GET()
        if (have > 0) b.header("Range", "bytes=$have-")
        val r = send(b.build(), HttpResponse.BodyHandlers.ofInputStream())
        var corrupt = false
        try {
            if (r.statusCode() == 416) { tmp.delete(); throw CloudException("$rel: adhoora hissa mel nahi khaya, dobara koshish karo") }
            check(r.statusCode(), rel)
            val resume = r.statusCode() == 206 && have > 0
            val md = java.security.MessageDigest.getInstance("SHA-256")
            if (resume) { tmp.inputStream().use { ins -> val buf = ByteArray(256 * 1024); while (true) { val n = ins.read(buf); if (n < 0) break; md.update(buf, 0, n) } }; onBytes(have) }
            r.body().use { ins -> java.io.FileOutputStream(tmp, resume).use { out ->
                val buf = ByteArray(256 * 1024)
                while (true) { val n = ins.read(buf); if (n < 0) break; out.write(buf, 0, n); md.update(buf, 0, n); onBytes(n.toLong()) }
            } }
            if (md.digest().joinToString("") { "%02x".format(it) } != sha256) { corrupt = true; throw CloudException("$rel ka checksum nahi mila (file kharab)") }
        } catch (e: Throwable) { if (corrupt) tmp.delete(); throw e }
        java.nio.file.Files.move(tmp.toPath(), dest.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING)
    }

    /**
     * Asli (upstream) source se utaro. Hamari API kunji wahan kabhi nahi jati: alag client, koi header nahi.
     * Sirf https; sha256 na mile to file nahi rakhi jati.
     */
    fun downloadUpstream(url: String, sha256: String, dest: File, onBytes: (Long) -> Unit = {}) {
        require(url.startsWith("https://") || isLoopbackHttp(url)) { "sirf https source" }
        val tmp = File(dest.parentFile, dest.name + ".part").also { it.parentFile.mkdirs() }
        // Adhoora utra hissa bacha rehta hai: ऐप band/net toote to agli baar wahin se aage (pehle har baar 0 se shuru hota tha)
        val have = if (tmp.isFile) tmp.length() else 0L
        val rb = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofMinutes(30)).GET()
        if (have > 0) rb.header("Range", "bytes=$have-")
        val r = try {
            upstreamHttp.send(rb.build(), HttpResponse.BodyHandlers.ofInputStream())
        } catch (e: java.io.IOException) { throw CloudException("asli source se jud nahi paya: ${e.message}") }
        var corrupt = false
        try {
            if (r.statusCode() == 416) { tmp.delete(); throw CloudException("asli source: adhoora hissa mel nahi khaya, dobara koshish karo") }
            if (r.statusCode() != 200 && r.statusCode() != 206) throw CloudException("asli source ne ${r.statusCode()} diya")
            val resume = r.statusCode() == 206 && have > 0 // 200 = source ne Range nahi mana, shuru se
            val md = MessageDigest.getInstance("SHA-256")
            if (resume) { tmp.inputStream().use { ins -> val buf = ByteArray(256 * 1024); while (true) { val n = ins.read(buf); if (n < 0) break; md.update(buf, 0, n) } }; onBytes(have) }
            r.body().use { ins -> java.io.FileOutputStream(tmp, resume).use { out ->
                val buf = ByteArray(256 * 1024)
                while (true) { val n = ins.read(buf); if (n < 0) break; out.write(buf, 0, n); md.update(buf, 0, n); onBytes(n.toLong()) }
            } }
            if (md.digest().joinToString("") { "%02x".format(it) } != sha256) { corrupt = true; throw CloudException("asli source ki file ka checksum nahi mila") }
        } catch (e: Throwable) { if (corrupt) tmp.delete(); throw e } // sirf kharab file hatao, adhoori nahi
        java.nio.file.Files.move(tmp.toPath(), dest.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING)
    }

    /** Sirf tests ke liye: apne hi computer (127.0.0.1/localhost) par http chalta hai, baaki sab https. */
    private fun isLoopbackHttp(u: String) = runCatching { URI.create(u).let { it.scheme == "http" && (it.host == "127.0.0.1" || it.host == "localhost") } }.getOrDefault(false)

    /** Download poora hone par hi `commitIssued()` se yaad rakho. */
    private var pendingIssued = 0L
    fun commitIssued() { runCatching { File(Config.appHome, ".manifest.issued").apply { parentFile.mkdirs() }.writeText(pendingIssued.toString()) } }

    class KeywordsResponse(val status: Int, val body: String?, val etag: String?)

    /** 304 = jo aapke paas hai wahi latest hai. */
    fun keywords(etag: String?): KeywordsResponse {
        val b = req("/v1/keywords").GET(); if (etag != null) b.header("If-None-Match", etag)
        val r = send(b.build(), HttpResponse.BodyHandlers.ofByteArray())
        check(r.statusCode(), "keywords")
        if (r.statusCode() != 304) Verifier.verify(r.body(), r.headers().firstValue("X-Signature").orElse(null), "keywords")
        return KeywordsResponse(r.statusCode(), if (r.statusCode() == 304) null else r.body().toString(Charsets.UTF_8), r.headers().firstValue("ETag").orElse(null))
    }

    /**
     * Email+password se is device ki apni chhupi chaabi lao (password sirf is ek call me jaata hai, kahin rakha nahi jaata).
     * Har login par is device ke liye nayi chaabi banti hai; `device` sirf platform ka naam hai (Mac ka naam ya path nahi).
     */
    fun appLogin(email: String, password: String, device: String = "App"): String {
        val body = buildJsonObject { put("email", email); put("password", password); put("device", device) }
        val r = send(HttpRequest.newBuilder(URI.create("$base/api/app/key")).timeout(Duration.ofSeconds(30)).header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build(), HttpResponse.BodyHandlers.ofString())
        when (r.statusCode()) {
            201 -> return Json.parseToJsonElement(r.body()).jsonObject["key"]?.jsonPrimitive?.contentOrNull ?: throw CloudException("server ne chaabi nahi di")
            401 -> throw CloudException("email ya password galat", "badLogin")
            403 -> throw CloudException("ye khata band hai", "keyRevoked")
            429 -> throw CloudException("bahut koshishein, thodi der baad", "tooMany")
            else -> throw CloudException("login: server ne ${r.statusCode()} diya")
        }
    }

    /** Logout: is device ki chaabi cloud se bhi hatao (nahi ho paya to bhi koi baat nahi: user khate ke "Devices" se hata sakta hai). */
    fun appLogout(): Boolean = runCatching {
        send(HttpRequest.newBuilder(URI.create("$base/api/app/key")).timeout(Duration.ofSeconds(10)).DELETE().apply {
            if (!apiKey.isNullOrBlank()) header("X-Api-Key", apiKey)
        }.build(), HttpResponse.BodyHandlers.discarding()).statusCode() == 200
    }.getOrDefault(false)

    /** Ek saaf ki hui crash/fail-job report. true = cloud ne le li. */
    fun postCrash(body: JsonObject): Boolean {
        val r = send(req("/v1/crash").header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build(), HttpResponse.BodyHandlers.discarding())
        return r.statusCode() == 201
    }

    fun postUsage(body: JsonObject): Boolean {
        val r = send(req("/v1/usage").header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build(), HttpResponse.BodyHandlers.discarding())
        return r.statusCode() == 201
    }

    /** `after` ke baad ki notifications (is user ki ya sabki). */
    fun notices(after: Long): JsonArray {
        val r = send(req("/v1/notifications?after=$after").GET().build(), HttpResponse.BodyHandlers.ofString())
        check(r.statusCode(), "notifications")
        return Json.parseToJsonElement(r.body()).jsonObject["items"]?.jsonArray ?: JsonArray(emptyList())
    }

    /** Seedha jud kar nayi notifications pao. Band hone par `onClose` bulata hai. http->ws, https->wss. */
    fun listenNotices(onMessage: (String) -> Unit, onClose: () -> Unit): java.net.http.WebSocket {
        val wsUrl = base.replaceFirst("http", "ws") + "/v1/notifications/ws"
        val buf = StringBuilder()
        val listener = object : java.net.http.WebSocket.Listener {
            override fun onText(ws: java.net.http.WebSocket, data: CharSequence, last: Boolean): java.util.concurrent.CompletionStage<*>? {
                buf.append(data); if (last) { val m = buf.toString(); buf.setLength(0); runCatching { onMessage(m) } }
                ws.request(1); return null
            }
            override fun onClose(ws: java.net.http.WebSocket, code: Int, reason: String): java.util.concurrent.CompletionStage<*>? { onClose(); return null }
            override fun onError(ws: java.net.http.WebSocket, error: Throwable) { onClose() }
        }
        val b = http.newWebSocketBuilder().connectTimeout(Duration.ofSeconds(8))
        if (!apiKey.isNullOrBlank()) b.header("X-Api-Key", apiKey)
        try { return b.buildAsync(URI.create(wsUrl), listener).get(10, java.util.concurrent.TimeUnit.SECONDS) }
        catch (e: Exception) { throw CloudException("live jud nahi paya: ${e.cause?.message ?: e.message}") }
    }

    /** /v1/social...: jaisa jawab waisa hi aage (status, body). */
    fun social(method: String, path: String): Pair<Int, String> {
        val r = send(req("/v1/social$path").method(method, HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString())
        return r.statusCode() to r.body()
    }

    /** /v1/projects...: jaisa jawab waisa hi aage. */
    fun projects(method: String, path: String, body: ByteArray?): Pair<Int, ByteArray> {
        val r = send(req("/v1/projects$path").timeout(Duration.ofMinutes(5)).header("Content-Type", "application/octet-stream")
            .method(method, if (body == null) HttpRequest.BodyPublishers.noBody() else HttpRequest.BodyPublishers.ofByteArray(body)).build(), HttpResponse.BodyHandlers.ofByteArray())
        return r.statusCode() to r.body()
    }

    fun latest(platform: String): JsonObject? = send(req("/v1/version?platform=$platform").GET().build(), HttpResponse.BodyHandlers.ofString()).takeIf { it.statusCode() == 200 }?.let { Json.parseToJsonElement(it.body()).jsonObject }

    fun suggest(body: JsonObject): Boolean {
        val r = send(req("/v1/keywords/suggest").header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body.toString())).build(), HttpResponse.BodyHandlers.discarding())
        return r.statusCode() == 201
    }

}
