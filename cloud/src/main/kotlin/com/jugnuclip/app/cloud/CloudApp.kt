package com.jugnuclip.app.cloud

import com.jugnuclip.app.cloud.social.Social
import com.jugnuclip.app.cloud.social.PgSocialStore
import com.jugnuclip.app.cloud.social.MemorySocialStore
import com.jugnuclip.app.cloud.routes.socialRoutes
import com.jugnuclip.app.cloud.config.Env
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.json.*
import com.jugnuclip.app.cloud.catalog.Catalog
import com.jugnuclip.app.cloud.catalog.Suggestions
import com.jugnuclip.app.cloud.accounts.FileSessionStore
import com.jugnuclip.app.cloud.accounts.FileUserStore
import com.jugnuclip.app.cloud.mirror.Mirror
import com.jugnuclip.app.cloud.keys.CachedKeyStore
import com.jugnuclip.app.cloud.platform.*
import com.jugnuclip.app.cloud.admin.AdminAuth
import com.jugnuclip.app.cloud.routes.*
import com.jugnuclip.app.cloud.signing.Signer
import com.jugnuclip.app.cloud.keys.FileKeyStore
import com.jugnuclip.app.cloud.keys.KeyStore
import com.jugnuclip.app.cloud.accounts.SessionStore
import com.jugnuclip.app.cloud.accounts.MemoryResetStore
import com.jugnuclip.app.cloud.accounts.ResetStore
import com.jugnuclip.app.cloud.mail.*
import com.jugnuclip.app.cloud.accounts.UserStore
import com.jugnuclip.app.cloud.db.*
import com.jugnuclip.app.cloud.routes.accountRoutes
import io.ktor.server.http.content.singlePageApplication
import com.jugnuclip.app.cloud.routes.keyRoutes
import com.jugnuclip.app.cloud.routes.cloudRoutes
import com.jugnuclip.app.cloud.routes.error
import java.io.File

/**
 * JugnuClip ka cloud server (kisi bhi VPS par chalta hai):
 *   GET  /v1/manifest               Tools ki files + sha256 + version
 *   GET  /v1/tools/{path...}        ek file download
 *   GET  /v1/keywords               bg_keywords.json (ETag ke saath)
 *   POST /v1/keywords/suggest       user ka naya keyword rule (sirf jab user ne ijazat di ho)
 *   GET  /v1/keywords/suggestions   admin: sabse zyada mange gaye shabd (CLOUD_ADMIN_TOKEN chahiye)
 * Data folder: CLOUD_DATA (default ./cloud-data). Tools ki files `<data>/tools/` me rakho.
 */
fun main() {
    Env.load()
    Env.loadedFrom?.let { println("Settings .env se padhi: ${it.path}") }
    val port = Env.get("PORT")?.toIntOrNull() ?: 8090
    embeddedServer(Netty, port = port, host = "0.0.0.0") {
        cloudModule(
            File(Env.get("CLOUD_DATA") ?: "cloud-data"),
            Env.get("CLOUD_ADMIN_TOKEN")?.takeIf { it.isNotBlank() },
            apiKeys = Env.get("CLOUD_API_KEYS")?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }?.toSet().orEmpty(),
        )
    }.start(wait = true)
}

fun Application.cloudModule(
    dataDir: File, adminToken: String?, suggestionsPerDay: Int = 50, apiKeys: Set<String> = emptySet(),
    secureCookie: Boolean = Env.get("CLOUD_COOKIE_SECURE") == "true", // HTTPS ke peeche chalate waqt true karo
    dataSource: javax.sql.DataSource? = null,
    signer: Signer? = Signer.fromBase64(Env.get("CLOUD_SIGNING_KEY")),
    mailer: Mailer? = mailerFromEnv(),
    publicUrl: String? = publicUrlFromEnv(),
    maxDevices: Int = Env.get("CLOUD_MAX_DEVICES")?.toIntOrNull()?.coerceIn(1, 50) ?: 5,
    admin: AdminAuth = AdminAuth(Env.get("CLOUD_ADMIN_EMAIL"), Env.get("CLOUD_ADMIN_PASSWORD"), Env.get("CLOUD_SESSION_SECRET")),
    dailyLimit: Long = Env.get("CLOUD_DAILY_DOWNLOAD_BYTES")?.toLongOrNull() ?: 6_000_000_000L,
    projectBytes: Long = Env.get("CLOUD_PROJECT_BYTES")?.toLongOrNull() ?: 1_000_000_000L,   // har user ke cloud projects ki jagah; 0 = band
    social: Social? = null,   // test me nakli; warna YOUTUBE_* / META_* settings se
) {
    // Admin login chalu hai ya nahi, saaf bata do (chhota password chupchap band rakhta tha)
    if (!admin.enabled) environment.log.warn(
        if (Env.get("CLOUD_ADMIN_EMAIL").isNullOrBlank() && Env.get("CLOUD_ADMIN_PASSWORD").isNullOrBlank()) "admin login band: CLOUD_ADMIN_EMAIL aur CLOUD_ADMIN_PASSWORD set nahi hain"
        else "admin login BAND hai: CLOUD_ADMIN_PASSWORD kam se kam 12 akshar ka hona chahiye (aur CLOUD_ADMIN_EMAIL bhi bhara ho)")
    val mirror = Mirror(dataDir)
    val tests = com.jugnuclip.app.cloud.platform.TestStore(File(dataDir, "editor-tests"))
    val editorLogs = com.jugnuclip.app.cloud.platform.EditorLogStore(File(dataDir, "editor-logs"))
    val vault = com.jugnuclip.app.cloud.projects.ProjectVault(File(dataDir, "projects"), projectBytes)
    val catalog = Catalog(dataDir, mirror.items().associate { it.path to it.url })
    // Server chalte hi models ki backup copy dekh lo (peeche, server rukta nahi). CLOUD_MIRROR=false se band.
    if (Env.get("CLOUD_MIRROR") != "false" && mirror.items().isNotEmpty())
        Thread({ mirror.sync { environment.log.info("mirror: $it") } }, "model-mirror").apply { isDaemon = true }.start()
    val suggestions = Suggestions(File(dataDir, "suggestions.jsonl"), suggestionsPerDay)
    // DATABASE_URL ho to users, kunjiyan aur sessions PostgreSQL me; warna (sirf dev) data folder ki JSON files me.
    val pg = dataSource ?: Database.fromEnv()
    val keys: KeyStore = CachedKeyStore(if (pg != null) PgKeyStore(pg) else FileKeyStore(File(dataDir, "keys.json")))
    val platform: PlatformStore = if (pg != null) PgPlatformStore(pg) else MemoryPlatformStore()
    val hub = NoticeHub()
    install(io.ktor.server.websocket.WebSockets) { pingPeriodMillis = 25_000; timeoutMillis = 60_000; maxFrameSize = 4096 }
    val trustProxy = Env.get("CLOUD_TRUST_PROXY") == "true"

    val users: UserStore = if (pg != null) PgUserStore(pg) else FileUserStore(File(dataDir, "users.json"))
    val sessions: SessionStore = if (pg != null) PgSessionStore(pg) else FileSessionStore()
    val resets: ResetStore = if (pg != null) PgResetStore(pg) else MemoryResetStore()
    val links = social ?: Social.fromEnv(if (pg != null) PgSocialStore(pg) else MemorySocialStore(), publicUrl, Env::get)
    environment.log.info("video bhejna: " + if (!links.on) "band (CLOUD_SOCIAL_KEY aur CLOUD_PUBLIC_URL chahiye)" else links.providers.joinToString { it.id }.ifEmpty { "koi company set nahi" })
    environment.log.info(when {
        mailer == null -> "email band (MAIL_PROVIDER set nahi): 'password bhool gaye' chhupa rahega"
        publicUrl == null -> "email ${mailer.name} taiyar hai par CLOUD_PUBLIC_URL set nahi: 'password bhool gaye' band"
        else -> "email chalu: ${mailer.name}; reset link ${publicUrl}/reset?token=..."
    })

    // Adhoora download wahin se jaari ho sake (Range) aur HEAD chale
    install(io.ktor.server.plugins.partialcontent.PartialContent)
    install(io.ktor.server.plugins.autohead.AutoHeadResponse)
    // Pehla manifest dheema na ho: badi files ka hash server chalte hi peeche ban jaye (cache size+mtime par)
    Thread({ runCatching { Catalog.ARCHS.forEach { catalog.manifest(it) }; catalog.manifest(null) } }, "catalog-warmup").apply { isDaemon = true }.start()

    // Surakshit header: dusri site me frame/script nahi, HTTPS par HSTS.
    intercept(ApplicationCallPipeline.Plugins) {
        val h = call.response.headers
        h.append("X-Content-Type-Options", "nosniff"); h.append("X-Frame-Options", "DENY"); h.append("Referrer-Policy", "no-referrer")
        h.append("Content-Security-Policy", "default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; connect-src 'self'; frame-ancestors 'none'; base-uri 'none'; form-action 'self'")
        if (secureCookie) h.append("Strict-Transport-Security", "max-age=31536000")
    }

    // Jaise hi koi chaabi (env ya admin se) bani, har /v1 request me X-Api-Key chahiye (health aur admin ko chhodkar).
    // Isse sirf licence-dhari users hi Tools aur keywords utaar sakte hain; chaabi radd karke kisi ko bhi rok sakte ho.
    intercept(ApplicationCallPipeline.Plugins) {
        val p = call.request.path()
        val open = p == "/v1/health" || p.startsWith("/v1/admin/") || p == "/v1/keywords/suggestions"
        if (p.startsWith("/v1/") && !open) {
            val given = call.request.headers["X-Api-Key"]
            val entry = keys.lookup(given)
            when {
                given != null && given in apiKeys -> call.attributes.put(OwnerKey, Owner(null, "static"))
                entry != null && !entry.revoked -> call.attributes.put(OwnerKey, Owner(entry.userId, entry.userId ?: ("key:" + entry.id)))
                // PostgreSQL (asli) me hamesha chaabi chahiye: koi chaabi na ho tab bhi server khula nahi chhodte. Dev (file) me pehli chaabi tak khula.
                apiKeys.isNotEmpty() || pg != null || keys.any() -> { call.error(HttpStatusCode.Unauthorized, "api key chahiye"); finish() }
            }
        }
    }

    routing {
        cloudRoutes(catalog, suggestions, adminToken, signer, platform, dailyLimit)
        clientRoutes(platform, hub, editorLogs, tests) { id -> id?.let { users.get(it)?.plan } ?: "free" }
        adminRoutes(admin, users, keys, platform, hub, secureCookie, trustProxy, mailer, publicUrl, editorLogs, com.jugnuclip.app.cloud.platform.GuideStore(File(dataDir, "guide-media")), vault, tests, com.jugnuclip.app.cloud.platform.RoadmapStore(File(dataDir, "roadmap.json")))
        keyRoutes(keys, adminToken)
        accountRoutes(users, sessions, keys, resets, mailer, publicUrl, secureCookie, trustProxy, maxDevices, onDelete = { platform.deleteOwner(it); links.deleteOwner(it); vault.deleteOwner(it); tests.deleteOwner(it) })
        projectRoutes(vault, platform, dailyLimit)
        socialRoutes(links, secureCookie) { id -> id?.let { users.get(it)?.email } }
        // React web app (npm run build -> src/main/resources/web). /, /login, /signup, /account sab index.html se.
        // purani file (naye build ke baad) ki jagah index.html nahi, saaf 404: tab browser ka page khud taaza ho jata hai
        get(Regex("/assets/(?<file>[A-Za-z0-9_-]{1,120}\\.(js|css))")) {
            val name = call.parameters["file"].orEmpty(); val bytes = com.jugnuclip.app.cloud.platform.GuideStore::class.java.getResourceAsStream("/web/assets/$name")?.use { it.readBytes() }
            if (bytes == null) return@get call.respond(HttpStatusCode.NotFound)
            call.response.headers.append(HttpHeaders.CacheControl, "public, max-age=31536000, immutable"); call.respondBytes(bytes, ContentType.defaultForFilePath(name))
        }
        singlePageApplication { useResources = true; filesPath = "web"; defaultPage = "index.html" }
    }
}

/** MAIL_* settings se email bhejne wala; set na ho to null. Galat ho to server shuru hi nahi hota (saaf wajah ke saath). */
fun mailerFromEnv(): Mailer? = try { MailFactory.fromEnv { Env.get(it) } } catch (e: MailConfigException) { throw IllegalStateException("email settings galat: ${e.message}") }

/** Email ke link ka pata (CLOUD_PUBLIC_URL), bina aakhri '/'. https hona chahiye (apne machine par http chalta hai). */
fun publicUrlFromEnv(): String? {
    val u = Env.get("CLOUD_PUBLIC_URL")?.trim()?.trimEnd('/')?.takeIf { it.isNotEmpty() } ?: return null
    val local = u.startsWith("http://localhost") || u.startsWith("http://127.0.0.1")
    check(u.startsWith("https://") || local) { "CLOUD_PUBLIC_URL https:// se shuru ho (apne machine par http://localhost chalta hai)" }
    return u
}
