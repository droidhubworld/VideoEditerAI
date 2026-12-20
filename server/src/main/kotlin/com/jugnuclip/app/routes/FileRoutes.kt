package com.jugnuclip.app.routes

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.server.sse.*
import io.ktor.sse.ServerSentEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.json.*
import com.jugnuclip.app.config.AppSettings
import com.jugnuclip.app.config.Config
import com.jugnuclip.app.jobs.Jobs
import com.jugnuclip.app.setup.Setup
import java.io.File

/** Path ko Config.root ke andar hi rakho (../ se bahar nahi). */
private fun safe(path: String?): File? {
    val base = Config.root.canonicalFile
    val f = (if (path.isNullOrBlank()) base else File(path)).canonicalFile
    // workspace + wo folders jo user ne khud chune (allowFolder)
    val bases = listOf(base) + AppSettings.extraRoots.map { it.canonicalFile }
    return f.takeIf { x -> bases.any { x == it || x.path.startsWith(it.path + File.separator) } && !Config.isPrivate(x) }
}

/** Kaam ke folder ke bahar ka path: saaf bataao ki kya karna hai (Setup me kaam ka folder badlo). */
private fun outsideMsg() = "ye folder kaam ke folder ke bahar hai (${Config.root.path}). Setup me 'kaam ka folder' badlo ya wahi folder chuno."

private fun kindOf(f: File): String = when {
    f.isDirectory -> "dir"
    f.extension.lowercase() in setOf("mp4", "mov", "m4v", "mkv", "avi", "webm", "mts", "m2ts", "ts", "3gp", "wmv", "flv", "mpg", "mpeg", "hevc") -> "video"
    f.extension.lowercase() in setOf("jpg", "jpeg", "png", "heic", "webp", "tif", "tiff", "bmp") -> "image"
    f.extension.lowercase() in setOf("mp3", "wav", "m4a", "aac") -> "audio"
    f.extension.lowercase() == "json" -> "json"
    else -> "file"
}

/** Ek saath 2 se zyada ffmpeg nahi (scene editor ek saath bahut thumbnails maangta hai). */
private val thumbGate = kotlinx.coroutines.sync.Semaphore(2)

/** Cache 500 files se zyada na ho: sabse purani hatao. */
private fun pruneThumbs(dir: File) {
    val files = dir.listFiles() ?: return
    if (files.size > 500) files.sortedBy { it.lastModified() }.take(files.size - 400).forEach { it.delete() }
}

/** Workspace ki files: /files, /file, /thumb, /text, /open, /projects. Tools folder yahan se kabhi nahi dikhta. */
fun Route.fileRoutes() {
    // Paste kiya hua text file ki tarah rakho (text2reel ko path chahiye)
    post("/text") {
        val body = call.receiveText()
        val content = runCatching { Json.parseToJsonElement(body).jsonObject["content"]?.jsonPrimitive?.contentOrNull }.getOrNull()
        if (content.isNullOrBlank()) return@post call.error(HttpStatusCode.BadRequest, "'content' chahiye")
        // Chipkaya hua text ऐप ke apne private folder me (user ke folders me kuch extra nahi banta)
        // Project diya ho to uske `input/text.txt` me (ek hi file, naya text use badalta hai): user ko saaf dikhe ki usne kya diya
        val proj = runCatching { Json.parseToJsonElement(body).jsonObject["project"]?.jsonPrimitive?.contentOrNull }.getOrNull()?.takeIf { it.isNotBlank() }?.let { safe(it) }?.takeIf { it.isDirectory }
        val f = if (proj != null) File(File(proj, "input").apply { mkdirs() }, "text.txt").apply { writeText(content) }
        else File(File(Config.appHome, "inputs").apply { mkdirs() }, "text_${System.currentTimeMillis()}.txt").apply { writeText(content) }
        call.json(buildJsonObject { put("path", f.path) }, HttpStatusCode.Created)
    }

    // User ne ek folder chuna (Output/Raw jaise, workspace ke bahar): ab ऐप use padh/likh sakta hai
    post("/allow-folder") {
        val p = call.request.queryParameters["path"]
        try { call.json(buildJsonObject { put("path", AppSettings.allowFolder(p.orEmpty()).path) }) }
        catch (e: IllegalArgumentException) { call.error(HttpStatusCode.BadRequest, e.message ?: "galat folder") }
    }

    // Mac ke Finder me folder kholo (sirf root ke andar)
    post("/open") {
        // Workspace ke andar ho ya user ka chuna hua Output folder (jaise external drive par): bas folder ho,
        // Tools/ऐप ka private folder na ho, aur .app jaisa program na ho (open usse chala deta).
        val raw = call.request.queryParameters["path"]
        val f = safe(raw) ?: raw?.takeIf { it.startsWith("/") }?.let { java.io.File(it) }
        if (f == null || !f.isDirectory) return@post call.error(HttpStatusCode.NotFound, "folder nahi mila")
        if (Config.isPrivate(f) || f.name.endsWith(".app")) return@post call.error(HttpStatusCode.Forbidden, "ye folder nahi khul sakta")
        withContext(Dispatchers.IO) { ProcessBuilder("open", f.canonicalPath).start() }
        call.json(buildJsonObject { put("opened", true) })
    }

    // Output ke wo folders jinme reel.json hai (2 star tak)
    get("/projects") {
        val out = File(Config.root, "Output")
        val found = out.walkTopDown().maxDepth(2).filter { it.isFile && it.name == "reel.json" }
            .map { it.parentFile }.filter { !it.path.contains("/work") }
            .sortedByDescending { it.lastModified() }
            .map {
                buildJsonObject {
                    put("name", it.relativeTo(out).path); put("path", it.path)
                    put("hasFinal", File(it, "final.mp4").exists()); put("modified", it.lastModified())
                }
            }.toList()
        call.json(JsonArray(found))
    }

    // ---- files ----
    get("/files") {
        val dir = safe(call.request.queryParameters["path"])
        if (dir == null || !dir.isDirectory) return@get call.error(HttpStatusCode.BadRequest, "folder nahi mila ya bahar hai")
        val items = (dir.listFiles() ?: emptyArray())
            .filter { !it.name.startsWith(".") && !Config.isPrivate(it) }
            .sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
            .map {
                buildJsonObject {
                    put("name", it.name); put("path", it.path); put("kind", kindOf(it))
                    put("size", if (it.isFile) it.length() else 0L); put("modified", it.lastModified())
                }
            }
        call.json(buildJsonObject {
            put("path", dir.path)
            put("parent", if (dir == Config.root.canonicalFile) null else dir.parent)
            put("items", JsonArray(items))
        })
    }

    // Sirf reel.json save ho sakti hai (Scene Editor se), root ke andar
    put("/file") {
        val f = safe(call.request.queryParameters["path"])
        if (f == null) return@put call.error(HttpStatusCode.Forbidden, outsideMsg())
        if (f.name != "reel.json" || f.parentFile?.isDirectory != true)
            return@put call.error(HttpStatusCode.Forbidden, "sirf reel.json save ho sakti hai")
        val body = call.receiveText()
        if (runCatching { Json.parseToJsonElement(body).jsonObject["scenes"] }.getOrNull() == null)
            return@put call.error(HttpStatusCode.BadRequest, "reel.json galat hai (scenes chahiye)")
        withContext(Dispatchers.IO) { f.writeText(body) }
        call.json(buildJsonObject { put("saved", true) })
    }

    // Timeline preview: clip ke hisse ke lagataar JPEG frames (MJPEG). Client padhna roke to ffmpeg bhi rukta hai.
    get("/preview-frames") {
        val q = call.request.queryParameters
        val f = safe(q["path"])
        if (f == null || !f.isFile || kindOf(f) != "video") return@get call.error(HttpStatusCode.NotFound, "file nahi mili")
        val from = (q["t"]?.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
        val seconds = (q["seconds"]?.toDoubleOrNull() ?: 1.0).coerceIn(0.05, 60.0)
        val speed = (q["speed"]?.toDoubleOrNull() ?: 1.0).coerceIn(0.1, 5.0)
        val cmd = listOf(Config.ffmpegCmd(), "-v", "error", "-ss", from.toString(), "-i", f.path, "-an",
            "-vf", "setpts=(PTS-STARTPTS)/$speed,fps=24,scale=360:-2", "-t", seconds.toString(),
            "-f", "image2pipe", "-vcodec", "mjpeg", "-q:v", "5", "pipe:1")
        call.respondOutputStream(ContentType.Application.OctetStream) {
            val p = ProcessBuilder(cmd).redirectError(ProcessBuilder.Redirect.DISCARD).start()
            try { p.inputStream.use { it.copyTo(this, 32 * 1024) } } finally { p.destroyForcibly() }
        }
    }

    // Timeline preview ki aawaz (PCM): {"from":s,"music":path?,"clips":[{"path","start","speed","duration"}]}
    post("/preview-audio") {
        val o = runCatching { Json.parseToJsonElement(call.receiveText()).jsonObject }.getOrNull()
        val parts = runCatching {
            o!!["clips"]!!.jsonArray.take(100).map { e ->
                val c = e.jsonObject
                fun n(k: String, d: Double) = c[k]?.jsonPrimitive?.doubleOrNull ?: d
                AudioPart(c["path"]?.jsonPrimitive?.contentOrNull?.let { safe(it) }?.takeIf { it.isFile && kindOf(it) == "video" },
                    n("start", 0.0).coerceAtLeast(0.0), n("speed", 1.0).coerceIn(0.1, 5.0), n("duration", 1.0).coerceIn(0.05, 60.0), n("volume", 1.0).coerceIn(0.0, 1.0))
            }
        }.getOrNull()
        if (parts.isNullOrEmpty()) return@post call.error(HttpStatusCode.BadRequest, "'clips' chahiye")
        val music = o?.get("music")?.jsonPrimitive?.contentOrNull?.let { safe(it) }?.takeIf { it.isFile }
        val from = (o?.get("from")?.jsonPrimitive?.doubleOrNull ?: 0.0).coerceAtLeast(0.0)
        val voices = runCatching {
            o?.get("voices")?.jsonArray.orEmpty().take(50).mapNotNull { e ->
                val v = e.jsonObject
                fun n(k: String, d: Double) = v[k]?.jsonPrimitive?.doubleOrNull ?: d
                val file = v["path"]?.jsonPrimitive?.contentOrNull?.let { safe(it) }?.takeIf { it.isFile } ?: return@mapNotNull null
                VoicePart(file, n("start", 0.0).coerceAtLeast(0.0), n("duration", 1.0).coerceIn(0.05, 3600.0), n("volume", 1.0).coerceIn(0.0, 1.0), n("from", 0.0).coerceIn(0.0, 3600.0))
            }
        }.getOrDefault(emptyList())
        val bytes = withContext(Dispatchers.IO) {
            val p = ProcessBuilder(previewAudioCommand(parts, music, from, voices)).redirectError(ProcessBuilder.Redirect.DISCARD).start()
            try { p.inputStream.readBytes() } finally { p.destroyForcibly() }
        }
        call.respondBytes(bytes, ContentType.Application.OctetStream)
    }

    get("/duration") {
        val f = safe(call.request.queryParameters["path"])
        if (f == null || !f.isFile || kindOf(f) != "video") return@get call.error(HttpStatusCode.NotFound, "file nahi mili")
        val seconds = withContext(Dispatchers.IO) { durationSeconds(f) }
        call.json(buildJsonObject { if (seconds != null) put("seconds", seconds) })
    }

    // Ek frame ki chhoti tasveer (scene editor ke thumbnail)
    get("/thumb") {
        val f = safe(call.request.queryParameters["path"])
        if (f == null || !f.isFile || kindOf(f) !in setOf("video", "image"))
            return@get call.error(HttpStatusCode.NotFound, "file nahi mili")
        val t = call.request.queryParameters["t"]?.toDoubleOrNull() ?: 0.0
        val seek = if (kindOf(f) == "video") listOf("-ss", t.toString()) else emptyList()
        // Disk cache: file ka path+badlav-samay+second se key; wahi frame dobara ffmpeg se nahi banta.
        val key = java.security.MessageDigest.getInstance("SHA-256").digest("${f.canonicalPath}|${f.lastModified()}|${f.length()}|$t".toByteArray()).joinToString("") { "%02x".format(it) }.take(32)
        val cached = File(Config.appHome, "thumbs/$key.jpg")
        if (cached.isFile) return@get call.respondBytes(cached.readBytes(), ContentType.Image.JPEG)
        val bytes = thumbGate.withPermit { withContext(Dispatchers.IO) {
            val p = ProcessBuilder(listOf(Config.ffmpegCmd(), "-v", "error") + seek +
                listOf("-i", f.path, "-frames:v", "1", "-vf", "scale=360:-2", "-f", "image2pipe", "-vcodec", "mjpeg", "pipe:1"))
                .redirectError(ProcessBuilder.Redirect.DISCARD).start()
            val out = p.inputStream.readBytes()
            if (!p.waitFor(20, java.util.concurrent.TimeUnit.SECONDS)) p.destroyForcibly()
            out
        } }
        if (bytes.isEmpty()) call.error(HttpStatusCode.InternalServerError, "thumbnail nahi bana")
        else {
            runCatching { cached.parentFile.mkdirs(); cached.writeBytes(bytes); pruneThumbs(cached.parentFile) }
            call.respondBytes(bytes, ContentType.Image.JPEG)
        }
    }

    // Preview / download (Range support ke saath)
    // Cut out ke mask (desktop preview): Tools/cutout.py wala hi, jo export bhi istemal karta hai
    post("/cutout") {
        val o = call.bodyObject()
        val f = safe(o?.get("path")?.jsonPrimitive?.contentOrNull)?.takeIf { it.isFile }
            ?: return@post call.error(HttpStatusCode.NotFound, outsideMsg())
        if (!File(Config.tools, "cutout.py").isFile) return@post call.error(HttpStatusCode.NotFound, "cutout.py nahi mili (Setup se Tools utaro)")
        val from = (o?.get("from")?.jsonPrimitive?.doubleOrNull ?: 0.0).coerceAtLeast(0.0)
        val seconds = (o?.get("seconds")?.jsonPrimitive?.doubleOrNull ?: 0.0).coerceIn(0.0, 600.0)
        val code = "import sys; sys.path.insert(0, sys.argv[1]); import cutout; cutout.make(sys.argv[2], float(sys.argv[3]), float(sys.argv[4]))"
        val pb = ProcessBuilder(Config.pythonCmd(), "-c", code, Config.tools.path, f.path, from.toString(), seconds.toString())
            .directory(Config.tools).redirectErrorStream(true)
        Jobs.applyToolsEnv(pb.environment())
        val (exit, tail) = withContext(Dispatchers.IO) {
            val proc = pb.start()
            try {
                val lines = proc.inputStream.bufferedReader().readLines()
                proc.waitFor() to lines.takeLast(3).joinToString(" ")
            } finally { proc.destroy() }
        }
        if (exit != 0) return@post call.error(HttpStatusCode.InternalServerError, tail)
        call.json(JsonObject(emptyMap()))
    }

    get("/file") {
        val f = safe(call.request.queryParameters["path"])
        if (f == null) return@get call.error(HttpStatusCode.NotFound, outsideMsg())
        if (!f.isFile) return@get call.error(HttpStatusCode.NotFound, "file nahi mili")
        call.respondFile(f)
    }
}
