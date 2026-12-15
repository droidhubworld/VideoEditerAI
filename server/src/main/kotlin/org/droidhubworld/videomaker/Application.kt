package org.droidhubworld.videomaker

import org.droidhubworld.videomaker.config.*
import org.droidhubworld.videomaker.jobs.*
import org.droidhubworld.videomaker.cloudclient.*
import org.droidhubworld.videomaker.setup.*

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.plugins.partialcontent.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.sse.*
import org.droidhubworld.videomaker.routes.apiRoutes

fun main() {
    org.droidhubworld.videomaker.logging.CrashLog.install()
    org.droidhubworld.videomaker.config.LocalEnv.load() // asli env pehle; na ho to .env
    if (Config.token == null) {
        Config.token = Config.newToken()
        println("VIDEOMAKER_TOKEN set nahi tha, is baar ke liye ye token banaya: ${Config.token}  (X-Token header me bhejo)")
    }
    startServer(Config.host, Config.port, wait = true)
}

/** `token` do to wahi lagega (desktop ऐप har baar naya deta hai). */
fun startServer(host: String = Config.host, port: Int = Config.port, wait: Boolean = false, token: String? = null) {
    if (token != null) Config.token = token
    Config.host = host
    embeddedServer(Netty, port = port, host = host, module = Application::module).start(wait = wait)
}

private fun loopbackName(h: String) = h == "127.0.0.1" || h == "localhost" || h == "[::1]" || h == "::1"

fun Application.module() {
    Config.ensureWorkspace()
    install(SSE)
    install(PartialContent) // video preview me seek ke liye
    // Browser se aane wali dusri websites ko roko: CORS sirf chune hue Origin ke liye
    if (Config.allowedOrigins.isNotEmpty()) install(CORS) {
        Config.allowedOrigins.forEach { o -> val u = java.net.URI(o); allowHost(u.authority, schemes = listOf(u.scheme)) }
        allowHeader("X-Token"); allowHeader(HttpHeaders.ContentType)
        allowMethod(HttpMethod.Put); allowMethod(HttpMethod.Delete); allowMethod(HttpMethod.Post)
    }

    // Kisi bhi route me aayi anjaani galti: crash-file me likho (stack trace ke saath), phir upar jaane do
    intercept(ApplicationCallPipeline.Monitoring) {
        try { proceed() } catch (e: Throwable) {
            if (e !is kotlinx.coroutines.CancellationException && !isClientGone(e)) org.droidhubworld.videomaker.logging.CrashLog.record("server error: ${call.request.local.method.value} ${call.request.path()}", e)
            throw e
        }
    }

    intercept(ApplicationCallPipeline.Plugins) {
        val req = call.request
        // 1) Browser wali dusri site (Origin) band, jab tak use allow na kiya ho
        val origin = req.headers["Origin"]?.trimEnd('/')
        if (origin != null && origin !in Config.allowedOrigins) {
            call.respondText("""{"error":"origin allowed nahi"}""", ContentType.Application.Json, HttpStatusCode.Forbidden); finish(); return@intercept
        }
        // 2) DNS rebinding: loopback par chalte server ko sirf loopback naam se bulaya ja sakta hai
        if (loopbackName(Config.host)) {
            val h = (req.headers[HttpHeaders.Host] ?: "").substringBeforeLast(":").let { if (it.startsWith("[")) it else it }
            if (!loopbackName(h)) { call.respondText("""{"error":"host allowed nahi"}""", ContentType.Application.Json, HttpStatusCode.Forbidden); finish(); return@intercept }
        }
        // 3) Token (laga ho to har request me)
        val token = Config.token
        if (token != null && req.local.method != HttpMethod.Options) {
            val mediaGet = req.local.method == HttpMethod.Get && (req.path() == "/file" || req.path() == "/thumb")
            val given = req.headers["X-Token"] ?: if (mediaGet) req.queryParameters["token"] else null
            val ok = given != null && java.security.MessageDigest.isEqual(given.toByteArray(), token.toByteArray())
            if (!ok) { call.respondText("""{"error":"token chahiye"}""", ContentType.Application.Json, HttpStatusCode.Unauthorized); finish(); return@intercept }
        }
    }

    apiRoutes()
}

/** Screen band hone/badalne se live-progress ka connection toot jana normal hai, galti nahi: crash-log me nahi likhte. */
private fun isClientGone(e: Throwable): Boolean = generateSequence(e) { it.cause }.any {
    it is io.ktor.util.cio.ChannelWriteException || it is io.ktor.utils.io.ClosedWriteChannelException || it is java.nio.channels.ClosedChannelException ||
        it is java.io.IOException && (it.message ?: "").let { m -> "Broken pipe" in m || "Connection reset" in m }
}
