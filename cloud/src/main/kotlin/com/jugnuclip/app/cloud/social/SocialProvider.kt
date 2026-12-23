package com.jugnuclip.app.cloud.social

import kotlinx.serialization.json.*
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/** (method, url, form) -> (status, body). Test me nakli. */
typealias Fetch = (method: String, url: String, form: Map<String, String>?) -> Pair<Int, String>

class SocialException(message: String) : Exception(message)

fun form(m: Map<String, String>) = m.entries.joinToString("&") { "${URLEncoder.encode(it.key, "UTF-8")}=${URLEncoder.encode(it.value, "UTF-8")}" }

/** Asli jaal: jawab ki galti me kunji na chhape isliye sirf company ka sandesh aage jata hai. */
object SocialHttp {
    private val http by lazy { HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build() }
    val fetch: Fetch = { method, url, body ->
        val b = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30))
        if (body == null) b.method(method, HttpRequest.BodyPublishers.noBody())
        else b.header("Content-Type", "application/x-www-form-urlencoded").method(method, HttpRequest.BodyPublishers.ofString(form(body)))
        val r = try { http.send(b.build(), HttpResponse.BodyHandlers.ofString()) } catch (e: java.io.IOException) { throw SocialException("network: ${e.message}") }
        r.statusCode() to r.body()
    }
}

/**
 * Ek company ka login (OAuth). `link` = jo hum sambhal kar rakhte hain (refresh token / page token), JSON me.
 * Company ka secret sirf yahin (server par) rehta hai; app ko thodi der chalne wala token milta hai aur wo video seedha company ko bhejta hai.
 */
interface SocialProvider {
    val id: String
    fun loginUrl(redirect: String, state: String): String
    fun connect(code: String, redirect: String): JsonObject
    /** App ke liye: {"accounts":[{kind,id,name,token}], "version"}. Khata hata diya gaya ho to SocialException. */
    fun access(link: JsonObject): JsonObject
    /** Company ke paas bhi jod tod do (na ho paye to bhi chalega). */
    fun forget(link: JsonObject) {}
}

private fun JsonObject.text(k: String) = this[k]?.jsonPrimitive?.contentOrNull

internal fun Fetch.json(method: String, url: String, body: Map<String, String>? = null): JsonObject {
    val (code, text) = this(method, url, body)
    val o = runCatching { Json.parseToJsonElement(text).jsonObject }.getOrNull()
    if (code in 200..299 && o != null) return o
    val e = o?.get("error")
    val why = (e as? JsonObject)?.text("message") ?: o?.text("error_description") ?: (e as? JsonPrimitive)?.contentOrNull ?: "HTTP $code"
    throw SocialException(why)
}

/** YouTube: Google Cloud ka "Web application" OAuth client. */
class YouTubeProvider(private val clientId: String, private val secret: String, private val fetch: Fetch = SocialHttp.fetch) : SocialProvider {
    override val id = "youtube"

    override fun loginUrl(redirect: String, state: String) = "https://accounts.google.com/o/oauth2/v2/auth?" + form(mapOf(
        "client_id" to clientId, "redirect_uri" to redirect, "response_type" to "code", "scope" to SCOPES,
        "access_type" to "offline", "prompt" to "consent", "state" to state))

    override fun connect(code: String, redirect: String): JsonObject {
        val t = fetch.json("POST", TOKEN, mapOf("code" to code, "client_id" to clientId, "client_secret" to secret, "redirect_uri" to redirect, "grant_type" to "authorization_code"))
        val refresh = t.text("refresh_token") ?: throw SocialException("Google did not send a refresh token")
        return buildJsonObject { put("refresh", refresh) }
    }

    override fun access(link: JsonObject): JsonObject {
        val t = fetch.json("POST", TOKEN, mapOf("refresh_token" to link.text("refresh").orEmpty(), "client_id" to clientId, "client_secret" to secret, "grant_type" to "refresh_token"))
        return buildJsonObject { putJsonArray("accounts") { addJsonObject { put("kind", "youtube"); put("id", ""); put("name", "YouTube"); put("token", t.text("access_token").orEmpty()) } } }
    }

    override fun forget(link: JsonObject) { fetch("POST", "https://oauth2.googleapis.com/revoke", mapOf("token" to link.text("refresh").orEmpty())) }

    companion object {
        const val TOKEN = "https://oauth2.googleapis.com/token"
        /** Sirf video bhejna; channel padhna / mitana nahi. */
        const val SCOPES = "https://www.googleapis.com/auth/youtube.upload"
    }
}

/** Instagram aur Facebook Page: ek hi Meta app, ek hi login. */
class MetaProvider(private val appId: String, private val secret: String, private val version: String = "v27.0", private val fetch: Fetch = SocialHttp.fetch) : SocialProvider {
    override val id = "meta"
    private val graph = "https://graph.facebook.com/$version"

    override fun loginUrl(redirect: String, state: String) = "https://www.facebook.com/$version/dialog/oauth?" + form(mapOf(
        "client_id" to appId, "redirect_uri" to redirect, "response_type" to "code", "scope" to SCOPES, "state" to state))

    /** code -> user token -> 60 din wala -> har Page ka apna token (iski miyaad nahi hoti). */
    override fun connect(code: String, redirect: String): JsonObject {
        val app = mapOf("client_id" to appId, "client_secret" to secret)
        val short = fetch.json("GET", "$graph/oauth/access_token?" + form(app + mapOf("redirect_uri" to redirect, "code" to code))).text("access_token").orEmpty()
        val long = fetch.json("GET", "$graph/oauth/access_token?" + form(app + mapOf("grant_type" to "fb_exchange_token", "fb_exchange_token" to short))).text("access_token") ?: short
        val pages = fetch.json("GET", "$graph/me/accounts?" + form(mapOf("limit" to "100", "fields" to "id,name,access_token,instagram_business_account{id,username}", "access_token" to long)))["data"]?.jsonArray.orEmpty().map { it.jsonObject }
        if (pages.isEmpty()) throw SocialException("No Facebook Page was allowed. Choose your Page (and its Instagram account) on the Facebook screen.")
        return buildJsonObject { putJsonArray("accounts") { for (p in pages) {
            val token = p.text("access_token") ?: continue
            addJsonObject { put("kind", "facebook"); put("id", p.text("id")); put("name", p.text("name")); put("token", token) }
            (p["instagram_business_account"] as? JsonObject)?.let { ig ->
                addJsonObject { put("kind", "instagram"); put("id", ig.text("id")); put("name", "@" + ig.text("username").orEmpty()); put("token", token) } }
        } } }
    }

    override fun access(link: JsonObject) = JsonObject(link + ("version" to JsonPrimitive(version)))

    companion object { const val SCOPES = "pages_show_list,pages_read_engagement,pages_manage_posts,instagram_basic,instagram_content_publish" }
}

/** Chalu companies: jiski kunji bhari ho. CLOUD_SOCIAL_KEY ya CLOUD_PUBLIC_URL na ho to sab band. */
class Social(val providers: List<SocialProvider>, private val store: SocialStore, private val sealed: Sealed?, val publicUrl: String?) {
    val on get() = sealed != null && publicUrl != null
    fun provider(id: String?) = providers.firstOrNull { it.id == id }?.takeIf { on }
    fun link(owner: String, p: SocialProvider): JsonObject? = store.get(owner, p.id)?.let { sealed?.open(it, owner) }?.let { Json.parseToJsonElement(it).jsonObject }
    fun save(owner: String, p: SocialProvider, link: JsonObject) = store.put(owner, p.id, sealed!!.close(link.toString(), owner))
    fun remove(owner: String, p: SocialProvider) { link(owner, p)?.let { runCatching { p.forget(it) } }; store.delete(owner, p.id) }
    fun deleteOwner(owner: String) { providers.forEach { p -> runCatching { remove(owner, p) } }; store.deleteOwner(owner) }

    companion object {
        fun fromEnv(store: SocialStore, publicUrl: String?, env: (String) -> String?): Social {
            fun v(k: String) = env(k)?.trim()?.takeIf { it.isNotEmpty() }
            val list = listOfNotNull(
                v("YOUTUBE_CLIENT_ID")?.let { id -> v("YOUTUBE_CLIENT_SECRET")?.let { YouTubeProvider(id, it) } },
                v("META_APP_ID")?.let { id -> v("META_APP_SECRET")?.let { MetaProvider(id, it, v("META_GRAPH_VERSION") ?: "v27.0") } })
            val key = v("CLOUD_SOCIAL_KEY")
            check(key == null || key.length >= 24) { "CLOUD_SOCIAL_KEY kam se kam 24 akshar ka ho" }
            return Social(list, store, key?.let(::Sealed), publicUrl)
        }
    }
}
