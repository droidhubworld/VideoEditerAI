package org.droidhubworld.videomaker.tools.autocut

import org.droidhubworld.videomaker.i18n.tr
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.currentCoroutineContext
import org.droidhubworld.videomaker.jobs.AndroidTool
import org.droidhubworld.videomaker.jobs.ToolContext
import org.droidhubworld.videomaker.model.EngineEvent
import org.droidhubworld.videomaker.storage.AppPaths
import java.io.File

/** Awaaz ki taakat, har `windowSec` ki. null = is video me awaaz hi nahi. */
fun interface AudioEnergy { suspend fun windows(video: File, windowSec: Double): DoubleArray? }

/** Video -> bolne wale tukde (Whisper). null = abhi nahi ho sakta (jaise model download nahi hua). */
fun interface Transcriber { suspend fun transcribe(src: File, outDir: File, lang: String, ctx: ToolContext): List<Cue>? }

/** `keep` tukde jodkar `out` banao. progress 0..1. (Asli roop Media3 Transformer se.) */
fun interface VideoCutter { suspend fun cut(src: File, keep: List<Pair<Double, Double>>, out: File, progress: (Float) -> Unit) }

/**
 * autocut.py ka Android roop: bolne wale video se lambi chuppi (aur Whisper aane par um / dohrav) kaat kar jodna.
 * Args desktop jaise hi: <video> [--out folder] [--floor seconds] [--yes]. Original file ko chhuta nahi.
 * Whisper ka model ho to usi se (um / dohrav / chuppi sab); warna awaaz se (sirf chuppi). `--lang hi|en|auto` (default hi).
 */
class AutocutTool(
    private val paths: AppPaths,
    private val energy: AudioEnergy,
    private val durationOf: (File) -> Double,
    private val cutter: VideoCutter,
    private val transcriber: Transcriber = Transcriber { _, _, _, _ -> null },
    /** Tayyar video ko gallery (Movies/VideoMaker) me rakhta hai; true = ho gaya. */
    private val exporter: (File) -> Boolean = { false },
) : AndroidTool {
    private fun opt(args: List<String>, name: String) = args.indexOf(name).takeIf { it >= 0 }?.let { args.getOrNull(it + 1) }

    override suspend fun run(args: List<String>, ctx: ToolContext): Int {
        val out0 = opt(args, "--out")
        val floor = opt(args, "--floor")?.toDoubleOrNull()?.takeIf { it in 0.1..5.0 } ?: 0.45
        val videoArg = args.firstOrNull { !it.startsWith("--") && it != out0 && it != opt(args, "--floor") && it != opt(args, "--lang") }
        val src = videoArg?.let { paths.safe(it) }?.takeIf { it.isFile }
        if (src == null) { ctx.emit(EngineEvent.Error(tr("No video found. Choose a video first.", "वीडियो नहीं मिला। पहले वीडियो चुनो।", "Video नहीं मिला। पहले video select करो।"))); return 2 }
        val outDir = (out0?.let { paths.safe(it) } ?: File(src.parentFile, "autocut")).also { it.mkdirs() }
        val stem = src.nameWithoutExtension

        ctx.emit(EngineEvent.Step(1, 3, tr("Listening to the audio", "आवाज़ पहचान रहा हूँ", "आवाज़ पहचान रहा हूँ")))
        val dur = durationOf(src)
        if (dur <= 0.0) { ctx.emit(EngineEvent.Error(tr("The video could not be read.", "वीडियो पढ़ा नहीं जा सका।", "Video पढ़ा नहीं जा सका।"))); return 2 }
        val lang = opt(args, "--lang")?.takeIf { it in setOf("hi", "en", "auto") } ?: "hi"
        val cues = transcriber.transcribe(src, outDir, lang, ctx)?.takeIf { it.isNotEmpty() } ?: run {
            val rms = energy.windows(src, WINDOW) ?: run { ctx.emit(EngineEvent.Error(tr("This video has no audio. Autocut only works on spoken videos.", "इस वीडियो में आवाज़ नहीं है। ऑटोकट सिर्फ़ बोलने वाले वीडियो के लिए है।", "इस video में audio नहीं है। Autocut सिर्फ़ बोलने वाले video के लिए है।"))); return 2 }
            SpeechGate.cues(rms, WINDOW)
        }
        currentCoroutineContext().ensureActive()
        if (cues.isEmpty()) { ctx.emit(EngineEvent.Error(tr("No speech found.", "कोई बोलती आवाज़ नहीं मिली।", "कोई बोलती आवाज़ नहीं मिली।"))); return 2 }

        ctx.emit(EngineEvent.Step(2, 3, tr("Making the cut list", "कट की सूची बना रहा हूँ", "Cut list बना रहा हूँ")))
        // --tight: chuppi lagbhag poori hata do (dono taraf sirf 0.1s ka thehraav)
        val cuts = DeadAir.plan(cues, floor, if ("--tight" in args) TIGHT_PAD else floor / 2)
        if (cuts.isEmpty()) { ctx.emit(EngineEvent.Log(tr("Nothing to cut. The video is already tight.", "काटने लायक कुछ नहीं मिला। वीडियो पहले से कसा हुआ है।", "काटने लायक कुछ नहीं मिला। वीडियो पहले से कसा हुआ है।"))); return 0 }
        cuts.forEach { ctx.emit(EngineEvent.Log("%-7s %8.2f %8.2f  %5.2f  %s".format(it.kind, it.start, it.end, it.length, it.why))) }
        val keep = DeadAir.keepRanges(cuts, dur)
        val outLen = keep.sumOf { it.second - it.first }
        ctx.emit(EngineEvent.Log(tr("%.1fs -> %.1fs  (%.1fs will be cut, joining %d parts)", "%.1fs -> %.1fs  (%.1fs कटेगा, %d टुकड़े जुड़ेंगे)", "%.1fs -> %.1fs  (%.1fs कटेगा, %d टुकड़े जुड़ेंगे)").format(dur, outLen, dur - outLen, keep.size)))
        File(outDir, "cuts.txt").writeText(buildString {
            appendLine("%.2fs -> %.2fs".format(dur, outLen)); appendLine()
            cuts.forEach { appendLine("%-7s %8.2f -> %8.2f  %s".format(it.kind, it.start, it.end, it.why)) }
        })

        ctx.emit(EngineEvent.Step(3, 3, tr("Cutting and joining (${keep.size} parts)", "काटकर जोड़ रहा हूँ (${keep.size} टुकड़े)", "काटकर जोड़ रहा हूँ (${keep.size} टुकड़े)")))
        val out = File(outDir, "${stem}_cut.mp4")
        cutter.cut(src, keep, out) { f -> ctx.emit(EngineEvent.Progress("render", (f * 100).toInt().coerceIn(0, 100), 100, "", 0)) }
        if (!out.isFile || out.length() == 0L) { ctx.emit(EngineEvent.Error(tr("The video was not created.", "वीडियो नहीं बनी।", "वीडियो बनी नहीं।"))); return 1 }
        ctx.emit(EngineEvent.Log(if (runCatching { exporter(out) }.getOrDefault(false)) tr("Done: saved to gallery, Movies/VideoMaker/${out.name}", "हो गया: गैलरी में Movies/VideoMaker/${out.name}", "Done: gallery में Movies/VideoMaker/${out.name}") else tr("Done: ${out.name}", "हो गया: ${out.name}", "Done: ${out.name}")))
        return 0
    }

    companion object { const val WINDOW = 0.02; const val TIGHT_PAD = 0.1 }
}
