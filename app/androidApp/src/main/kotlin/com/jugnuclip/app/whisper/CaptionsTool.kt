package com.jugnuclip.app.whisper

import org.droidhubworld.timeline.model.Captions
import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.jobs.AndroidTool
import com.jugnuclip.app.jobs.ToolContext
import com.jugnuclip.app.model.EngineEvent
import com.jugnuclip.app.storage.AppPaths
import java.io.File

/**
 * Editor ke captions: `--out <folder> --lang <code> [--translate] (--part <from> <length> <video>)...`
 * Saare `--part` tukdon ki jodi hui aawaz ka ek `c0.json`. Desktop par yahi kaam Tools/captions.py karta hai.
 */
class CaptionsTool(private val paths: AppPaths, private val spec: ModelSpec) : AndroidTool {
    override suspend fun run(args: List<String>, ctx: ToolContext): Int {
        fun opt(name: String) = args.indexOf(name).takeIf { it >= 0 }?.let { args.getOrNull(it + 1) }
        val out = opt("--out")?.let { paths.safe(it) } ?: return fail(ctx, "--out")
        val lang = opt("--lang") ?: "auto"
        val translate = "--translate" in args
        // (--part shuru lambai file): sirf timeline wale tukde, ek saath jodkar ek hi baar sunte hain
        val parts = args.indices.filter { args[it] == "--part" && it + 3 < args.size }.map { Triple(args[it + 1].toDouble(), args[it + 2].toDouble(), args[it + 3]) }
        if (!WhisperModels.isReady(paths, spec)) return fail(ctx, tr("Download the voice tools in Setup first.", "पहले Setup में आवाज़ वाले औज़ार डाउनलोड करें।", "पहले Setup में voice tools download करो।"))
        out.mkdirs()
        ctx.emit(EngineEvent.Progress(tr("Understanding speech", "आवाज़ समझ रहा हूँ", "आवाज़ समझ रहा हूँ"), 0, 100, "", 0))
        fun samples(sec: Double) = (sec * 16000).toInt().coerceAtLeast(0)
        val gap = samples(Captions.GAP)
        val joined = FloatArray(parts.sumOf { samples(it.second) + gap })
        if (joined.size > AndroidWhisperTranscriber.MAX_SECONDS * 16000) return fail(ctx, tr("The timeline is too long for captions.", "Captions के लिए timeline बहुत लंबी है।", "Captions के लिए timeline बहुत लंबी है।"))
        val read = HashMap<String, FloatArray?>()
        var at = 0
        parts.forEach { (from, length, path) ->
            val file = paths.safe(path)?.takeIf { it.isFile } ?: return fail(ctx, tr("Video not found: ${File(path).name}", "वीडियो नहीं मिला: ${File(path).name}", "Video नहीं मिला: ${File(path).name}"))
            val audio = read.getOrPut(path) { Pcm16k.read(file) }
            if (audio != null) {
                val first = samples(from).coerceAtMost(audio.size)
                audio.copyInto(joined, at, first, (first + samples(length)).coerceAtMost(audio.size))
            }
            at += samples(length) + gap
        }
        val cues = WhisperEngine(WhisperModels.file(paths, spec).path).use { whisper ->
            whisper.transcribe(joined, lang, WhisperEngine.threads(), translate) { p -> ctx.emit(EngineEvent.Progress(tr("Understanding speech", "आवाज़ समझ रहा हूँ", "आवाज़ समझ रहा हूँ"), p.coerceIn(0, 100), 100, "", 0)) }
        }
        Transcript.write(File(out, "c0.json"), cues)
        return 0
    }

    private fun fail(ctx: ToolContext, text: String): Int { ctx.emit(EngineEvent.Error(text)); return 2 }
}
