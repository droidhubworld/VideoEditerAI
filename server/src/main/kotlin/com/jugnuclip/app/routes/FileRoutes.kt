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
import com.jugnuclip.app.projects.LightCopies
import com.jugnuclip.app.config.AppSettings
import com.jugnuclip.app.config.Config
import com.jugnuclip.app.audio.AudioChain
import com.jugnuclip.app.jobs.AudioProcess
import com.jugnuclip.app.jobs.ClipRemake
import com.jugnuclip.app.jobs.ClipReverse
import com.jugnuclip.app.jobs.Jobs
import com.jugnuclip.app.setup.Setup
import com.jugnuclip.app.sounds.SoundPack
import java.io.File

/** Path ko Config.root ke andar hi rakho (../ se bahar nahi). */
private fun safe(path: String?): File? {
    val base = Config.root.canonicalFile
    val f = (if (path.isNullOrBlank()) base else File(path)).canonicalFile
    if (SoundPack.owns(f)) return f   // app ke apne sound effect
    // workspace + wo folders jo user ne khud chune (allowFolder)
    val bases = listOf(base) + AppSettings.extraRoots.map { it.canonicalFile }
    return f.takeIf { x -> bases.any { x == it || x.path.startsWith(it.path + File.separator) } && !Config.isPrivate(x) }
}

/** System ka file manager kholne ka command. `select` = folder khol kar file chuni hui dikhao (Linux par sirf folder khulta hai). */
internal fun folderCommand(f: File, select: Boolean, os: String = System.getProperty("os.name")): List<String> = when {
    os.startsWith("Mac") -> if (select) listOf("open", "-R", f.path) else listOf("open", f.path)
    os.startsWith("Windows") -> listOf("explorer.exe", if (select) "/select,${f.path}" else f.path)
    else -> listOf("xdg-open", if (select) f.parent else f.path)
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
/** Preview ke frame ki maangi chaudai (View › Preview quality); na ho to 360. */
private fun frameWidth(asked: String?) = (asked?.toIntOrNull() ?: 360).coerceIn(120, 1080)
private val soundGate = kotlinx.coroutines.sync.Semaphore(2)

/** Cache 500 files se zyada na ho: sabse purani hatao. */
private fun pruneThumbs(dir: File) {
    val files = dir.listFiles() ?: return
    if (files.size > 500) files.sortedBy { it.lastModified() }.take(files.size - 400).forEach { it.delete() }
}

/** Preview me ek tukde ki sabse badi lambai (galat number se bachav). */
private const val DAY = 86_400.0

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
        withContext(Dispatchers.IO) { ProcessBuilder(folderCommand(f.canonicalFile, select = false)).start() }
        call.json(buildJsonObject { put("opened", true) })
    }

    // Media ki file uske folder me dikhao (file chalti nahi, sirf chuni hui dikhti hai)
    post("/reveal") {
        val f = safe(call.request.queryParameters["path"])
        if (f == null || !f.isFile) return@post call.error(HttpStatusCode.NotFound, "file nahi mili")
        withContext(Dispatchers.IO) { ProcessBuilder(folderCommand(f, select = true)).start() }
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
        val seconds = (q["seconds"]?.toDoubleOrNull() ?: 1.0).coerceIn(0.05, DAY)
        val speed = (q["speed"]?.toDoubleOrNull() ?: 1.0).coerceIn(0.1, 10.0)
        val width = frameWidth(q["width"])
        // halki copy 540 chaudi tak hi hai: usse zyada saaf chahiye to asli file
        val source = if (width > 540) f else LightCopies.of(f)
        val cmd = listOf(Config.ffmpegCmd(), "-v", "error", "-ss", from.toString(), "-i", source.path, "-an",
            "-vf", "setpts=(PTS-STARTPTS)/$speed,fps=24,scale=$width:-2", "-t", seconds.toString(),
            "-f", "image2pipe", "-vcodec", "mjpeg", "-q:v", "5", "pipe:1")
        call.respondOutputStream(ContentType.Application.OctetStream) {
            val p = ProcessBuilder(cmd).redirectError(ProcessBuilder.Redirect.DISCARD).start()
            try { p.inputStream.use { it.copyTo(this, 32 * 1024) } } finally { p.destroyForcibly() }
        }
    }

    // Aawaz ka tukda (mono, 8000 Hz, s16le): timeline ki lehar aur beat ke liye
    get("/pcm") {
        val q = call.request.queryParameters
        val f = safe(q["path"])
        if (f == null || !f.isFile || kindOf(f) !in setOf("video", "audio")) return@get call.error(HttpStatusCode.NotFound, "file nahi mili")
        val from = (q["from"]?.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
        val seconds = (q["seconds"]?.toDoubleOrNull() ?: 20.0).coerceIn(0.1, 60.0)
        val cmd = listOf(Config.ffmpegCmd(), "-v", "error", "-ss", from.toString(), "-t", seconds.toString(), "-i", f.path, "-vn", "-ac", "1", "-ar", "8000", "-f", "s16le", "pipe:1")
        val bytes = soundGate.withPermit { withContext(Dispatchers.IO) {
            val p = ProcessBuilder(cmd).redirectError(ProcessBuilder.Redirect.DISCARD).start()
            try { p.inputStream.readBytes() } finally { p.destroyForcibly() }
        } }
        call.respondBytes(bytes, ContentType.Application.OctetStream)   // bina aawaz ki video: khali
    }

    // Timeline preview ki aawaz (PCM): {"from":s,"music":path?,"clips":[{"path","start","speed","duration"}]}
    post("/preview-audio") {
        fun tune(e: JsonObject) = (e["soundMix"] as? JsonObject)?.let { m ->
            fun side(k: String) = (m[k]?.jsonPrimitive?.doubleOrNull ?: 1.0).coerceIn(0.0, 1.0)
            Tune((m["points"] as? JsonArray).orEmpty().take(200).mapNotNull { p -> p.jsonArray.mapNotNull { it.jsonPrimitive.doubleOrNull }.takeIf { it.size == 2 }?.let { it[0] to it[1].coerceIn(0.0, 2.0) } }
                .sortedBy { it.first }.distinctBy { it.first }, side("left"), side("right"), m["tape"]?.jsonPrimitive?.booleanOrNull == true)
        } ?: Tune()
        val o = runCatching { Json.parseToJsonElement(call.receiveText()).jsonObject }.getOrNull()
        val parts = runCatching {
            o!!["clips"]!!.jsonArray.take(100).map { e ->
                val c = e.jsonObject
                fun n(k: String, d: Double) = c[k]?.jsonPrimitive?.doubleOrNull ?: d
                AudioPart(c["path"]?.jsonPrimitive?.contentOrNull?.let { safe(it) }?.takeIf { it.isFile && kindOf(it) == "video" },
                    n("start", 0.0).coerceAtLeast(0.0), n("speed", 1.0).coerceIn(0.1, 10.0), n("duration", 1.0).coerceIn(0.05, DAY), n("volume", 1.0).coerceIn(0.0, 2.0), n("fadeIn", 0.0).coerceIn(0.0, 30.0), n("fadeOut", 0.0).coerceIn(0.0, 30.0), tune(c))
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
                VoicePart(file, n("start", 0.0).coerceAtLeast(0.0), n("duration", 1.0).coerceIn(0.05, DAY), n("volume", 1.0).coerceIn(0.0, 2.0), n("from", 0.0).coerceIn(0.0, DAY), n("fadeIn", 0.0).coerceIn(0.0, 30.0), n("fadeOut", 0.0).coerceIn(0.0, 30.0), n("fade", 0.0).toInt(), tune(v))
            }
        }.getOrDefault(emptyList())
        val cmd = withContext(Dispatchers.IO) { previewAudioCommand(parts, music, from, voices, o?.get("limiter")?.jsonPrimitive?.booleanOrNull == true) }
        // tukdon me: client jitna bajata hai utna hi aage banta hai, padhna roke to ffmpeg bhi rukta hai
        call.respondOutputStream(ContentType.Application.OctetStream) {
            val p = ProcessBuilder(cmd).redirectError(ProcessBuilder.Redirect.DISCARD).start()
            try { val part = ByteArray(32 * 1024); while (true) { val n = p.inputStream.read(part); if (n < 0) break; write(part, 0, n); flush() } } finally { p.destroyForcibly() }
        }
    }

    get("/duration") {
        val f = safe(call.request.queryParameters["path"])
        if (f == null || !f.isFile || kindOf(f) !in setOf("video", "audio")) return@get call.error(HttpStatusCode.NotFound, "file nahi mili")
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
        val width = frameWidth(call.request.queryParameters["w"])
        // Disk cache: file ka path+badlav-samay+second se key; wahi frame dobara ffmpeg se nahi banta.
        val cached = File(Config.appHome, "thumbs/${com.jugnuclip.app.projects.ProjectCaches.thumbName(f, t, width)}")
        if (cached.isFile) return@get call.respondBytes(cached.readBytes(), ContentType.Image.JPEG)
        val bytes = thumbGate.withPermit { withContext(Dispatchers.IO) {
            val p = ProcessBuilder(listOf(Config.ffmpegCmd(), "-v", "error") + seek +
                listOf("-i", f.path, "-frames:v", "1", "-vf", "scale=$width:-2", "-f", "image2pipe", "-vcodec", "mjpeg", "pipe:1"))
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

    // Editor me narm chalne ke liye halki copy: pratishat ki lines, aakhir me "ok" / "failed"
    post("/light-copy") {
        val f = safe(call.bodyObject()?.get("path")?.jsonPrimitive?.contentOrNull)?.takeIf { it.isFile && kindOf(it) == "video" }
            ?: return@post call.error(HttpStatusCode.NotFound, "file nahi mili")
        call.respondTextWriter(ContentType.Text.Plain) { write((if (LightCopies.make(f) { write("$it\n"); flush() }) "ok" else "failed") + "\n") }
    }
    delete("/light-copy") { withContext(Dispatchers.IO) { LightCopies.clear() }; call.json(buildJsonObject { put("ok", true) }) }

    // Clip se nayi file (`Remake`: ulta, sthir, narm slow motion, sirf aawaz): har tukde ke baad pratishat ki line, aakhir me nayi file ka path (na bane to "failed")
    post("/remake") {
        val o = call.bodyObject()
        val f = safe(o?.get("path")?.jsonPrimitive?.contentOrNull)?.takeIf { it.isFile && kindOf(it) == "video" }
            ?: return@post call.error(HttpStatusCode.NotFound, "file nahi mili")
        val dest = o?.get("dest")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }?.let { safe(it) }
            ?: return@post call.error(HttpStatusCode.NotFound, outsideMsg())
        val start = (o["start"]?.jsonPrimitive?.doubleOrNull ?: 0.0).coerceAtLeast(0.0)
        val seconds = (o["seconds"]?.jsonPrimitive?.doubleOrNull ?: 0.0).coerceIn(0.05, 7200.0)
        val how = o["how"]?.jsonPrimitive?.contentOrNull ?: "reverse"
        call.respondTextWriter(ContentType.Text.Plain) {
            val made = ClipRemake.run(f, start, seconds, how, dest) { write("$it\n"); flush() }   // sunne wala chala gaya to yahin ruk jata hai
            write((made?.path ?: "failed") + "\n")
        }
    }

    // Freeze frame: us pal ki poore naap ki tasveer (path, na bane to "failed")
    post("/still") {
        val o = call.bodyObject()
        val f = safe(o?.get("path")?.jsonPrimitive?.contentOrNull)?.takeIf { it.isFile && kindOf(it) == "video" }
            ?: return@post call.error(HttpStatusCode.NotFound, "file nahi mili")
        val dest = o?.get("dest")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }?.let { safe(it) }
            ?: return@post call.error(HttpStatusCode.NotFound, outsideMsg())
        val at = (o["seconds"]?.jsonPrimitive?.doubleOrNull ?: 0.0).coerceAtLeast(0.0)
        val made = withContext(Dispatchers.IO) {
            dest.mkdirs()
            val out = File(dest, "${f.nameWithoutExtension}_still_${System.currentTimeMillis()}.jpg")
            // aakhri pal par frame na mile to zara pehle wala
            out.takeIf { listOf(at, maxOf(0.0, at - 0.1)).any { t -> ClipReverse.ffmpeg("-ss", "$t", "-i", f.path, "-frames:v", "1", "-q:v", "2", out.path) && out.length() > 0 } }
        }
        call.respondText((made?.path ?: "failed") + "\n")
    }

    // Aawaz par cleanup / EQ / voice effect / raftaar (`AudioChain`): pratishat ki lines, aakhir me nayi file (na bane to "failed")
    post("/process-audio") {
        val o = call.bodyObject()
        val f = safe(o?.get("path")?.jsonPrimitive?.contentOrNull)?.takeIf { it.isFile && kindOf(it) in setOf("video", "audio") }
            ?: return@post call.error(HttpStatusCode.NotFound, "file nahi mili")
        val dest = o?.get("dest")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }?.let { safe(it) }
            ?: return@post call.error(HttpStatusCode.NotFound, outsideMsg())
        val effects = o["effects"]?.jsonPrimitive?.contentOrNull.orEmpty().take(200)
        if (AudioChain.filter(effects).isEmpty()) return@post call.error(HttpStatusCode.BadRequest, "'effects' chahiye")
        call.respondTextWriter(ContentType.Text.Plain) {
            val made = AudioProcess.run(f, effects, dest) { write("$it\n"); flush() }
            write((made?.path ?: "failed") + "\n")
        }
    }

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

    // Preview / download (Range support ke saath)
    get("/file") {
        val f = safe(call.request.queryParameters["path"])
        if (f == null) return@get call.error(HttpStatusCode.NotFound, outsideMsg())
        if (!f.isFile) return@get call.error(HttpStatusCode.NotFound, "file nahi mili")
        call.respondFile(f)
    }
}
