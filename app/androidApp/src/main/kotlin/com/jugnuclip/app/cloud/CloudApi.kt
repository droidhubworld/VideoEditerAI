package com.jugnuclip.app.cloud

import com.jugnuclip.app.i18n.tr
import kotlinx.serialization.json.*
import java.net.HttpURLConnection
import java.net.URL

class CloudException(message: String, val code: String? = null) : Exception(message)

/** Khate ka plan aur free user ke vigyapan ki admin wali setting. `waitSec` null = purana server. */
data class PlanInfo(val plan: String, val ads: Boolean = true, val waitSec: Int? = null, val lookLog: Boolean = false, val likeThis: Boolean = false, val tests: Boolean = false)

/** Seedha cloud se baat (ऐप ke andar koi server nahi). Sirf HttpURLConnection, koi naya library nahi. */
class CloudApi(base: String) {
    private val base = base.trimEnd('/')

    private data class Resp(val status: Int, val body: String)

    private fun call(method: String, path: String, key: String?, json: String? = null): Resp {
        val c = URL(base + path).openConnection() as HttpURLConnection
        try {
            c.requestMethod = method; c.connectTimeout = 15_000; c.readTimeout = 30_000
            if (key != null) c.setRequestProperty("X-Api-Key", key)
            if (json != null) { c.doOutput = true; c.setRequestProperty("Content-Type", "application/json"); c.outputStream.use { it.write(json.toByteArray()) } }
            val code = c.responseCode
            val body = (if (code >= 400) c.errorStream else c.inputStream)?.use { it.readBytes().toString(Charsets.UTF_8) }.orEmpty()
            return Resp(code, body)
        } finally { c.disconnect() }
    }

    /** Is device ke liye chaabi. Galti par CloudException(code = badLogin | keyRevoked | tooMany). */
    fun login(email: String, password: String): String {
        val body = buildJsonObject { put("email", email); put("password", password); put("device", "Android") }.toString()
        val r = call("POST", "/api/app/key", null, body)
        when (r.status) {
            201 -> return Json.parseToJsonElement(r.body).jsonObject["key"]?.jsonPrimitive?.contentOrNull ?: throw CloudException(tr("The server did not return a key", "server ने कुंजी नहीं दी", "server ने key नहीं दी"))
            401 -> throw CloudException("email ya password galat", "badLogin")
            403 -> throw CloudException(tr("This account is blocked", "यह खाता बंद है", "यह account बंद है"), "keyRevoked")
            429 -> throw CloudException("bahut koshishein, thodi der baad", "tooMany")
            else -> throw CloudException("login: server ne ${r.status} diya")
        }
    }

    /** Khate ka plan ("free" ya kharida hua). Jawab na mile to exception: bulane wala purana yaad rakha plan istemal kare. */
    fun plan(key: String): PlanInfo {
        val r = call("GET", "/v1/plan", key)
        if (r.status != 200) throw CloudException("plan: ${r.status}")
        val o = Json.parseToJsonElement(r.body).jsonObject
        return PlanInfo(o["plan"]?.jsonPrimitive?.contentOrNull ?: "free",
            o["ads"]?.jsonPrimitive?.booleanOrNull ?: true, o["adWaitSec"]?.jsonPrimitive?.intOrNull, o["lookLog"]?.jsonPrimitive?.booleanOrNull ?: false, o["likeThis"]?.jsonPrimitive?.booleanOrNull ?: false, o["tests"]?.jsonPrimitive?.booleanOrNull ?: false)
    }

    fun social(method: String, path: String, key: String): String {
        val r = call(method, "/v1/social$path", key)
        if (r.status in 200..299) return r.body
        throw CloudException(runCatching { Json.parseToJsonElement(r.body).jsonObject["error"]?.jsonPrimitive?.contentOrNull }.getOrNull() ?: "server: ${r.status}")
    }

    /** /v1/projects...; galti par CloudException(code = "login", "cloudFull", "changed" ...). */
    fun projects(method: String, path: String, key: String, body: ByteArray?): ByteArray {
        val c = URL("$base/v1/projects$path").openConnection() as HttpURLConnection
        try {
            c.requestMethod = method; c.connectTimeout = 15_000; c.readTimeout = 300_000
            c.setRequestProperty("X-Api-Key", key)
            if (body != null) { c.doOutput = true; c.setFixedLengthStreamingMode(body.size); c.setRequestProperty("Content-Type", "application/octet-stream"); c.outputStream.use { it.write(body) } }
            val code = c.responseCode
            val bytes = (if (code >= 400) c.errorStream else c.inputStream)?.use { it.readBytes() } ?: ByteArray(0)
            if (code in 200..299) return bytes
            val why = if (code == 401) "login" else runCatching { Json.parseToJsonElement(bytes.decodeToString()).jsonObject["error"]!!.jsonPrimitive.content }.getOrDefault("server")
            throw CloudException(why, why)
        } catch (e: java.io.IOException) { throw CloudException("offline", "offline") } finally { c.disconnect() }
    }

    fun latest(key: String?): Pair<String, String>? = runCatching {
        val o = Json.parseToJsonElement(call("GET", "/v1/version?platform=android", key).body).jsonObject
        o["version"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotEmpty() }?.let { it to o["url"]?.jsonPrimitive?.contentOrNull.orEmpty() }
    }.getOrNull()

    fun logout(key: String): Boolean = runCatching { call("DELETE", "/api/app/key", key).status == 200 }.getOrDefault(false)

    /** `after` ke baad ki notifications: (id, title, body). */
    fun notices(key: String, after: Long): List<Triple<Long, String, String>> {
        val r = call("GET", "/v1/notifications?after=$after", key)
        if (r.status != 200) throw CloudException("notifications: ${r.status}")
        return Json.parseToJsonElement(r.body).jsonObject["items"]?.jsonArray.orEmpty().mapNotNull {
            val o = it.jsonObject
            Triple(o["id"]?.jsonPrimitive?.longOrNull ?: return@mapNotNull null, o["title"]?.jsonPrimitive?.contentOrNull.orEmpty(), o["body"]?.jsonPrimitive?.contentOrNull.orEmpty())
        }
    }

    /** HTTP status (201 = le li); net na mile to 0. */
    fun postCrash(key: String, body: JsonObject): Int = runCatching { call("POST", "/v1/crash", key, body.toString()).status }.getOrDefault(0)

    /** Debug build ka editor REC-log (+ aawaz) developer ke admin web-app ke liye. 201 = le li; net na mile to 0. */
    /** Editor ke test ki suchi (JSON); na mile to null. */
    fun tests(key: String): String? = runCatching { call("GET", "/v1/tests", key).takeIf { it.status == 200 }?.body }.getOrNull()
    fun testResult(key: String, id: String, body: JsonObject): Int = runCatching { call("PUT", "/v1/tests/$id", key, body.toString()).status }.getOrDefault(0)

    fun postEditorLog(key: String, body: JsonObject): Int = runCatching { call("POST", "/v1/editor-log", key, body.toString()).status }.getOrDefault(0)

    /** "Video dekhkar banao" ne kya samjha aur kya nahi (sirf ank aur naam, koi tasveer nahi). */
    fun postLook(key: String, body: JsonObject): Int = runCatching { call("POST", "/v1/look", key, body.toString()).status }.getOrDefault(0)

    /** Upyog ki ginti (sirf ginti, koi naam nahi). HTTP status; net na mile to 0. */
    fun postUsage(key: String, body: JsonObject): Int = runCatching { call("POST", "/v1/usage", key, body.toString()).status }.getOrDefault(0)

    /** User ka naya keyword rule (sirf jab usne ijazat di ho). 201 = le liya. */
    fun suggest(key: String, body: JsonObject): Int = runCatching { call("POST", "/v1/keywords/suggest", key, body.toString()).status }.getOrDefault(0)

    class Keywords(val status: Int, val body: String?, val etag: String?)

    /** Latest bg_keywords.json. 304 = jo paas hai wahi latest. */
    fun keywords(key: String, etag: String?): Keywords {
        val c = URL("$base/v1/keywords").openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 15_000; c.readTimeout = 30_000
            c.setRequestProperty("X-Api-Key", key)
            if (etag != null) c.setRequestProperty("If-None-Match", etag)
            val code = c.responseCode
            if (code == 304) return Keywords(304, null, etag)
            if (code != 200) throw CloudException("keywords: $code")
            return Keywords(code, c.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }, c.getHeaderField("ETag"))
        } finally { c.disconnect() }
    }
}
