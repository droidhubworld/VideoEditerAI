package org.droidhubworld.videomaker.cloud

import kotlinx.serialization.json.*
import java.net.HttpURLConnection
import java.net.URL

class CloudException(message: String, val code: String? = null) : Exception(message)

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
            201 -> return Json.parseToJsonElement(r.body).jsonObject["key"]?.jsonPrimitive?.contentOrNull ?: throw CloudException("server ne chaabi nahi di")
            401 -> throw CloudException("email ya password galat", "badLogin")
            403 -> throw CloudException("ye khata band hai", "keyRevoked")
            429 -> throw CloudException("bahut koshishein, thodi der baad", "tooMany")
            else -> throw CloudException("login: server ne ${r.status} diya")
        }
    }

    /** Khate ka plan ("free" ya kharida hua). Jawab na mile to exception: bulane wala purana yaad rakha plan istemal kare. */
    fun plan(key: String): String {
        val r = call("GET", "/v1/plan", key)
        if (r.status != 200) throw CloudException("plan: ${r.status}")
        return Json.parseToJsonElement(r.body).jsonObject["plan"]?.jsonPrimitive?.contentOrNull ?: "free"
    }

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

    fun postCrash(key: String, body: JsonObject): Boolean = runCatching { call("POST", "/v1/crash", key, body.toString()).status == 201 }.getOrDefault(false)
}
