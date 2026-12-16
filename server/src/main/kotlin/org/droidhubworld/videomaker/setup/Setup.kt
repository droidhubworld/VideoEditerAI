package org.droidhubworld.videomaker.setup

import org.droidhubworld.videomaker.config.*
import org.droidhubworld.videomaker.jobs.*
import org.droidhubworld.videomaker.cloudclient.*
import org.droidhubworld.videomaker.setup.*

import kotlinx.serialization.json.*
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions

/** Tools ka cloud se download aur user ke keywords. Tools sirf private folder (Config.tools) me jaate hain. */
object Setup {
    private val managedMarker get() = File(Config.tools, ".managed")
    private val versionFile get() = File(Config.tools, ".version")
    private val etagFile get() = File(Config.tools, ".keywords.etag")
    private val userKeywords get() = File(Config.tools, "user_keywords.json")

    fun client(): CloudClient? = AppSettings.cloudUrl.takeIf { it.isNotBlank() }?.let { CloudClient(it, AppSettings.apiKey) }

    fun scriptsInstalled() = File(Config.tools, "picker.py").exists()
    fun depsInstalled() = Config.python.exists()

    fun status() = buildJsonObject {
        put("scripts", scriptsInstalled()); put("ready", scriptsInstalled() && depsInstalled())
        put("version", versionFile.takeIf { it.exists() }?.readText()?.trim())
        put("cloudConfigured", AppSettings.cloudUrl.isNotBlank())
        put("shareKeywords", AppSettings.shareKeywords)
        // Dev layout (aapke apne Tools): app inhe kabhi overwrite nahi karta
        put("ownTools", scriptsInstalled() && !managedMarker.exists())
    }

    /** Kya ऐप ke download se Tools poore lag chuke hain? (adhoora download ho to folder badla ja sakta hai) */
    fun installed() = managedMarker.exists()

    fun startDownload(withClip: Boolean = false): Job = Jobs.startTask("@download") { download(it, withClip) }

    private fun download(job: Job, withClip: Boolean) {
        val c = client() ?: error("cloud server ka pata Settings me daalo")
        val tools = Config.tools
        if (scriptsInstalled() && !managedMarker.exists()) error("ye Tools app ke download kiye nahi hain, isliye badle nahi jayenge")

        job.step(1, 3, "Server se list le raha hu")
        val m = c.manifest()
        val files = m["files"]!!.jsonArray.map { it.jsonObject }.filter { it["group"]?.jsonPrimitive?.content != "android" && (withClip || it["group"]?.jsonPrimitive?.content != "clip") }
        // Khali list = cloud par Tools abhi publish nahi hue (ya galat folder): "poora hua" na dikhao
        if (files.none { it["group"]?.jsonPrimitive?.content == "tools" }) throw CloudException("cloud server par abhi koi Tools nahi hain (Tools publish karne baaki hain)")
        job.step(2, 3, "Tools utar rahe hain")
        tools.mkdirs(); lock(tools, dir = true)
        val totalBytes = files.sumOf { it["size"]!!.jsonPrimitive.long }.coerceAtLeast(1)
        var doneBytes = 0L; var lastShown = 0L
        files.forEachIndexed { i, f ->
            if (job.stopRequested) throw java.util.concurrent.CancellationException("roka gaya")
            val rel = f["path"]!!.jsonPrimitive.content; val sha = f["sha256"]!!.jsonPrimitive.content
            val size = f["size"]!!.jsonPrimitive.long
            val dest = File(tools, rel).canonicalFile
            require(dest.path.startsWith(tools.canonicalPath + File.separator)) { "galat path: $rel" }
            if (dest.isFile && CloudClient.sha256(dest) == sha) {
                doneBytes += size
            } else {
                job.log("(${i + 1}/${files.size}) $rel  ${size / 1_000_000} MB")
                val before = doneBytes
                val tick = { n: Long ->
                    if (job.stopRequested) throw java.util.concurrent.CancellationException("roka gaya")
                    doneBytes += n
                    if (doneBytes - lastShown >= 1_000_000) { lastShown = doneBytes; job.progress("MB", (doneBytes / 1_000_000).toInt(), (totalBytes / 1_000_000).toInt()) }
                }
                val up = f["upstream"]?.jsonPrimitive?.contentOrNull
                // Bade models pehle unke asli source se; wahan se na ho paye to hamari backup copy se.
                var done = false
                if (up != null) {
                    try { c.downloadUpstream(up, sha, dest, tick); done = true; job.log("asli source se utra") }
                    catch (e: Exception) { if (job.stopRequested) throw e; doneBytes = before; job.log("asli source se nahi utra (${e.message}); hamare server se le raha hu") }
                }
                if (!done) c.download(rel, sha, dest, tick)
                doneBytes = before + size
            }
            lock(dest, dir = false)
            var d = dest.parentFile  // Tools tak ke sabhi beech ke folder band karo
            while (d != null && d != tools.canonicalFile && d.path.startsWith(tools.canonicalPath)) { lock(d, dir = true); d = d.parentFile }
            job.progress("MB", (doneBytes / 1_000_000).toInt(), (totalBytes / 1_000_000).toInt())
        }
        job.step(3, 3, "Poora karta hu")
        c.commitIssued(); versionFile.writeText(m["version"]!!.jsonPrimitive.content); managedMarker.writeText("app-managed\n")
        job.log("Tools tayyar: ${files.size} files")
    }

    /** Sirf is user ko padhne-likhne ka haq (private folder). Windows par chhod diya jata hai. */
    private fun lock(f: File, dir: Boolean) {
        runCatching { Files.setPosixFilePermissions(f.toPath(), PosixFilePermissions.fromString(if (dir) "rwx------" else "rw-------")) }
    }

    // ---- keywords ----
    fun userRules(): JsonArray =
        runCatching { Json.parseToJsonElement(userKeywords.readText()).jsonObject["rules"]!!.jsonArray }.getOrDefault(JsonArray(emptyList()))

    private fun writeRules(rules: List<JsonElement>) {
        userKeywords.parentFile.mkdirs()
        userKeywords.writeText(buildJsonObject { put("rules", JsonArray(rules)) }.toString())
    }

    /** Naya rule: (saved, shared). `shared` tabhi true hoga jab user ne ijazat di ho aur server ne le liya. */
    fun addRule(rule: JsonObject): Pair<Boolean, Boolean> {
        val words = rule["words"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim()?.takeIf(String::isNotEmpty) }.orEmpty()
        require(words.isNotEmpty()) { "kam se kam ek shabd chahiye" }
        val clean = buildJsonObject {
            put("words", JsonArray(words.map { JsonPrimitive(it) }))
            put("bg", rule["bg"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty())
            put("speed", rule["speed"]?.jsonPrimitive?.doubleOrNull ?: 1.0)
            put("motion", rule["motion"]?.jsonPrimitive?.contentOrNull ?: "in")
            put("en", rule["en"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty())
        }
        writeRules(userRules() + clean)
        val shared = AppSettings.shareKeywords == true && runCatching {
            client()?.suggest(buildJsonObject { put("installId", AppSettings.installId); put("rule", clean) }) ?: false
        }.getOrDefault(false)
        return true to shared
    }

    fun removeRule(index: Int): Boolean {
        val r = userRules().toMutableList()
        if (index !in r.indices) return false
        r.removeAt(index); writeRules(r); return true
    }

    /** Server se latest bg_keywords.json. Wapas: true = naya aaya. */
    fun syncKeywords(): Boolean {
        val c = client() ?: throw CloudException("cloud server ka pata Settings me daalo")
        if (!scriptsInstalled()) throw CloudException("pehle Tools download karo")
        val r = c.keywords(etagFile.takeIf { it.exists() }?.readText()?.trim())
        if (r.status == 304 || r.body == null) return false
        Json.parseToJsonElement(r.body).jsonObject["rules"] ?: throw CloudException("server ki keywords file galat hai")
        File(Config.tools, "bg_keywords.json").writeText(r.body)
        r.etag?.let { etagFile.writeText(it) }
        return true
    }
}
