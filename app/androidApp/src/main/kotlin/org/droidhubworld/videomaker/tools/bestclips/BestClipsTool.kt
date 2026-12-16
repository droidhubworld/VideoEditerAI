package org.droidhubworld.videomaker.tools.bestclips

import org.droidhubworld.videomaker.i18n.tr
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.json.*
import org.droidhubworld.videomaker.jobs.AndroidTool
import org.droidhubworld.videomaker.jobs.ToolContext
import org.droidhubworld.videomaker.model.EngineEvent
import org.droidhubworld.videomaker.storage.AppPaths
import java.io.File

/** Ek tukda: file, kahan se, kitna. */
data class Part(val file: File, val start: Double, val length: Double)

/** Video ka kaam jo sirf phone par ho sakta hai (test me nakli). */
interface ClipMedia {
    /** chaudai > oonchai? nahi to false (khadi video). */
    fun isWide(file: File): Boolean
    suspend fun join(parts: List<Part>, width: Int, height: Int, out: File, progress: (Float) -> Unit)
    /** Har part ke beech ke pal ki tasveer, naam ke saath, ek jaali me. */
    fun contactSheet(parts: List<Part>, labels: List<String>, out: File)
}

/** bestclips.py ka Android roop: <video ya folder> [--out folder] [--len sec] [--top n] [--yes]. */
class BestClipsTool(
    private val paths: AppPaths,
    private val analyse: suspend (File) -> VideoStats?,
    private val media: ClipMedia,
    private val exporter: (File) -> Boolean = { false },
) : AndroidTool {
    override suspend fun run(args: List<String>, ctx: ToolContext): Int {
        fun opt(name: String) = args.indexOf(name).takeIf { it >= 0 }?.let { args.getOrNull(it + 1) }
        val flagVals = setOf(opt("--out"), opt("--len"), opt("--top"))
        val src = args.firstOrNull { !it.startsWith("--") && it !in flagVals }?.let { paths.safe(it) }
        val videos = VideoFiles.under(src)
        if (src == null || videos.isEmpty()) return fail(ctx, tr("No video found. Choose videos first.", "कोई वीडियो नहीं मिला। पहले वीडियो चुनो।", "कोई video नहीं मिला। पहले video select करो।"))
        val len = (opt("--len")?.toDoubleOrNull() ?: 3.0).coerceIn(1.0, 10.0)
        val top = (opt("--top")?.toIntOrNull() ?: 8).coerceIn(1, 30)
        val outDir = (opt("--out")?.let { paths.safe(it) } ?: File(if (src.isDirectory) src else src.parentFile, "bestclips")).also { it.mkdirs() }

        ctx.emit(EngineEvent.Step(1, 3, tr("Looking for good moments in ${videos.size} videos", "${videos.size} वीडियो में अच्छे पल ढूँढ रहा हूँ", "${videos.size} video में अच्छे पल ढूँढ रहा हूँ")))
        val stats = videos.mapIndexed { i, v ->
            currentCoroutineContext().ensureActive()
            val s = analyse(v)
            ctx.emit(EngineEvent.Progress("videos", i + 1, videos.size, v.name, 0))
            v.path to s
        }
        val (picks, notes) = ClipScorer.best(stats, len, top)
        if (picks.isEmpty()) return fail(ctx, tr("No good part found (videos too short?).", "कोई अच्छा टुकड़ा नहीं मिला (वीडियो बहुत छोटे?)।", "कोई अच्छा टुकड़ा नहीं मिला (वीडियो बहुत छोटे?)।"))
        val story = picks.sortedWith(compareBy({ p -> videos.indexOfFirst { it.path == p.video } }, { it.start }))
        val parts = story.map { Part(File(it.video), it.start, len) }
        val labels = story.mapIndexed { i, p -> "%02d  %s @ %.1fs  (%+.2f)".format(i + 1, File(p.video).name, p.start, p.score) }
        labels.forEach { ctx.emit(EngineEvent.Log(it)) }
        notes.filter { !it.used }.forEach { ctx.emit(EngineEvent.Log("⚠️ ${File(it.video).name}: ${it.why}")) }

        val (w, h) = if (media.isWide(parts[0].file)) 1920 to 1080 else 1080 to 1920
        ctx.emit(EngineEvent.Step(2, 3, tr("Cutting ${parts.size} clips (${len.toInt()}s)", "${parts.size} क्लिप काट रहा हूँ (${len.toInt()}s)", "${parts.size} clips काट रहा हूँ (${len.toInt()}s)")))
        val clipDir = File(outDir, "clips").also { it.deleteRecursively(); it.mkdirs() }
        parts.forEachIndexed { i, p ->
            media.join(listOf(p), w, h, File(clipDir, "%02d_%s_%05.1fs.mp4".format(java.util.Locale.ROOT, i + 1, p.file.nameWithoutExtension, p.start))) {}
            ctx.emit(EngineEvent.Progress("clips", i + 1, parts.size, "", 0))
        }

        ctx.emit(EngineEvent.Step(3, 3, tr("highlight.mp4 and contact sheet", "highlight.mp4 और तस्वीरों की शीट", "highlight.mp4 और contact sheet")))
        val highlight = File(outDir, "highlight.mp4")
        media.join(parts, w, h, highlight) { f -> ctx.emit(EngineEvent.Progress("render", (f * 100).toInt().coerceIn(0, 100), 100, "", 0)) }
        if (!highlight.isFile || highlight.length() == 0L) return fail(ctx, tr("The video was not created.", "वीडियो नहीं बनी।", "वीडियो बनी नहीं।"))
        runCatching { media.contactSheet(parts, labels, File(outDir, "contact_sheet.jpg")) }
        File(outDir, "report.txt").writeText(labels.joinToString("\n") + "\n" + notes.filter { !it.used }.joinToString("") { "छोड़ा ${File(it.video).name}: ${it.why}\n" })
        File(outDir, "reel.json").writeText(draft(story, len, if (w > h) "16:9" else "9:16", src.path))

        val named = File(ctx.workDir.apply { mkdirs() }, "highlight_${System.currentTimeMillis()}.mp4")
        val saved = runCatching { highlight.copyTo(named, overwrite = true); exporter(named) }.getOrDefault(false)
        named.delete()
        ctx.emit(EngineEvent.Log(if (saved) tr("Done: saved to gallery, Movies/VideoMaker/${named.name}", "हो गया: गैलरी में Movies/VideoMaker/${named.name}", "Done: gallery में Movies/VideoMaker/${named.name}") else tr("Done: highlight.mp4", "हो गया: highlight.mp4", "Done: highlight.mp4")))
        return 0
    }

    /** Khaali text wala draft scene file (desktop jaisa). */
    private fun draft(picks: List<Pick>, len: Double, fmt: String, raw: String) = buildJsonObject {
        put("topic", ""); put("format", fmt); put("raw", raw); put("music", JsonNull)
        put("scenes", JsonArray(picks.map { p -> buildJsonObject {
            put("video", p.video); put("start", p.start); put("speed", 1.0); put("motion", "in"); put("duration", len); put("lines", JsonArray(emptyList())) } }))
    }.toString()

    private fun fail(ctx: ToolContext, text: String): Int { ctx.emit(EngineEvent.Error(text)); return 2 }
}

object VideoFiles {
    private val EXT = setOf("mp4", "mov", "m4v", "mkv", "webm", "3gp", "ts")
    /** File ho to wahi; folder ho to uske saare videos (apne banaye output folder chhodkar). */
    fun under(src: File?): List<File> = when {
        src == null -> emptyList()
        src.isFile -> listOf(src).filter { it.extension.lowercase() in EXT }
        else -> src.walkTopDown().onEnter { it == src || it.name !in setOf("bestclips", "autocut", "clips", "work") }
            .filter { it.isFile && it.extension.lowercase() in EXT && it.name !in setOf("final.mp4", "highlight.mp4") }.sortedBy { it.name }.toList()
    }
}
