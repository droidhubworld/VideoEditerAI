package com.jugnuclip.app.cloud.routes

import io.ktor.util.escapeHTML
import com.jugnuclip.app.cloud.social.Social
import com.jugnuclip.app.cloud.social.SocialException
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap

/**
 * YouTube / Instagram / Facebook ka khata jodna. App `/v1/social/{p}/start` se link leta hai, browser me khulta hai;
 * pehle hamara panna batata hai kis JugnuClip khate se jud raha hai (kisi ne link bhej kar bahkaya ho to pata chale),
 * phir company ka login, phir `/social/{p}/callback`. Cookie: wahi browser jisne shuru kiya.
 */
fun Route.socialRoutes(social: Social, secureCookie: Boolean, nameOf: (String?) -> String?) {
    class Wait(val owner: String, val provider: String, val name: String, val until: Long)
    val waiting = ConcurrentHashMap<String, Wait>()
    val random = SecureRandom()

    /** Saajhi chaabi (static) par khata nahi judta: sab ka ek ho jata. */
    fun ApplicationCall.owner(): Owner? = attributes.getOrNull(OwnerKey)?.takeIf { it.id != "static" }
    suspend fun ApplicationCall.page(title: String, body: String, status: HttpStatusCode = HttpStatusCode.OK) = respondText(PAGE.replace("{title}", title).replace("{body}", body), ContentType.Text.Html, status)
    fun redirect(p: String) = "${social.publicUrl}/social/$p/callback"

    get("/v1/social") {
        val owner = call.owner()
        call.json(buildJsonObject { for (id in listOf("youtube", "meta")) {
            val p = social.provider(id)
            putJsonObject(id) { put("ready", p != null && owner != null); put("connected", p != null && owner != null && social.link(owner.id, p) != null) }
        } })
    }

    post("/v1/social/{p}/start") {
        val p = social.provider(call.parameters["p"]) ?: return@post call.error(HttpStatusCode.NotFound, "notSetUp")
        val owner = call.owner() ?: return@post call.error(HttpStatusCode.Forbidden, "login chahiye")
        val now = System.currentTimeMillis()
        waiting.values.removeIf { it.until < now || it.owner == owner.id && it.provider == p.id }
        val state = Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(24).also(random::nextBytes))
        waiting[state] = Wait(owner.id, p.id, nameOf(owner.userId) ?: "JugnuClip", now + 10 * 60_000)
        call.json(buildJsonObject { put("url", "${social.publicUrl}/social/${p.id}/go?state=$state") })
    }

    post("/v1/social/{p}/token") {
        val p = social.provider(call.parameters["p"]) ?: return@post call.error(HttpStatusCode.NotFound, "notSetUp")
        val owner = call.owner() ?: return@post call.error(HttpStatusCode.Forbidden, "login chahiye")
        val link = social.link(owner.id, p) ?: return@post call.error(HttpStatusCode.NotFound, "notConnected")
        try { call.json(withContext(Dispatchers.IO) { p.access(link) }) }
        catch (e: SocialException) { call.error(HttpStatusCode.BadGateway, e.message ?: "") }
    }

    delete("/v1/social/{p}") {
        val p = social.provider(call.parameters["p"]) ?: return@delete call.error(HttpStatusCode.NotFound, "notSetUp")
        val owner = call.owner() ?: return@delete call.error(HttpStatusCode.Forbidden, "login chahiye")
        withContext(Dispatchers.IO) { social.remove(owner.id, p) }
        call.json(buildJsonObject { put("removed", true) })
    }

    get("/social/{p}/go") {
        val state = call.request.queryParameters["state"].orEmpty()
        val w = waiting[state]?.takeIf { it.until > System.currentTimeMillis() && it.provider == call.parameters["p"] }
        val p = social.provider(w?.provider)
        if (w == null || p == null) return@get call.page("Link expired", "<p>Go back to JugnuClip and press Connect again.</p>", HttpStatusCode.Gone)
        call.response.cookies.append(Cookie(COOKIE, state, path = "/social", maxAge = 600, httpOnly = true, secure = secureCookie, extensions = mapOf("SameSite" to "Lax")))
        val company = if (p.id == "youtube") "YouTube" else "Facebook and Instagram"
        call.page("Connect $company", "<p>This will let the JugnuClip account</p><p class=who>${w.name.escapeHTML()}</p><p>send videos to your $company account.</p>" +
            "<a class=go href=\"${p.loginUrl(redirect(p.id), state).escapeHTML()}\">Continue</a><p class=small>If this is not your JugnuClip account, close this page.</p>")
    }

    get("/social/{p}/callback") {
        val q = call.request.queryParameters
        val state = q["state"].orEmpty()
        val mine = state.isNotEmpty() && call.request.cookies[COOKIE] == state
        val w = if (mine) waiting.remove(state)?.takeIf { it.until > System.currentTimeMillis() && it.provider == call.parameters["p"] } else null
        val p = social.provider(w?.provider)
        if (w == null || p == null) return@get call.page("Link expired", "<p>Go back to JugnuClip and press Connect again.</p>", HttpStatusCode.Gone)
        val code = q["code"] ?: return@get call.page("Not connected", "<p>You did not allow it. Nothing was changed.</p>", HttpStatusCode.OK)
        try {
            withContext(Dispatchers.IO) { social.save(w.owner, p, p.connect(code, redirect(p.id))) }
            call.page("Connected ✓", "<p>Go back to JugnuClip. You can close this page.</p>")
        } catch (e: SocialException) { call.page("Not connected", "<p>${(e.message ?: "").escapeHTML()}</p>", HttpStatusCode.BadGateway) }
    }
}

private const val COOKIE = "vm_social"
private const val PAGE = """<!doctype html><html lang=en><meta charset=utf-8><meta name=viewport content="width=device-width,initial-scale=1"><title>{title}</title>
<style>body{font:17px system-ui;background:#17181a;color:#eee;display:grid;place-items:center;min-height:100vh;margin:0}main{max-width:420px;padding:32px;text-align:center}
.who{font-weight:700;font-size:20px;color:#ffd23f}.go{display:inline-block;margin:18px;padding:14px 34px;border-radius:12px;background:#ffd23f;color:#17181a;font-weight:700;text-decoration:none}.small{color:#9aa0a4;font-size:14px}</style>
<main><h1>{title}</h1>{body}</main></html>"""
