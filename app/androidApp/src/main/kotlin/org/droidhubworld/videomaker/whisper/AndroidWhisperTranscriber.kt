package org.droidhubworld.videomaker.whisper

import org.droidhubworld.videomaker.i18n.tr
import org.droidhubworld.videomaker.jobs.ToolContext
import org.droidhubworld.videomaker.model.EngineEvent
import org.droidhubworld.videomaker.storage.AppPaths
import org.droidhubworld.videomaker.tools.autocut.*
import java.io.File

/**
 * Video ko Whisper se text me badalta hai (poora phone par, offline). Model abhi download nahi hua ho to null:
 * autocut tab sirf awaaz se chuppi kaat sakta hai. Nateeja project ke `<video>.transcript.json` me rakhta hai (dobara nahi chalata).
 */
class AndroidWhisperTranscriber(private val paths: AppPaths, private val spec: ModelSpec) : Transcriber {
    override suspend fun transcribe(src: File, outDir: File, lang: String, ctx: ToolContext): List<Cue>? {
        if (!WhisperModels.isReady(paths, spec)) {
            ctx.emit(EngineEvent.Log(tr("The Whisper model is not downloaded yet, so only silences will be cut (download the model in Setup to remove um / repeats).", "Whisper मॉडल अभी डाउनलोड नहीं हुआ, इसलिए सिर्फ़ चुप्पी कटेगी (um / दोहराव के लिए Setup में मॉडल उतारो)।", "Whisper model अभी download नहीं हुआ, इसलिए सिर्फ़ चुप्पी कटेगी (um / repeat हटाने के लिए Setup में model download करो)।")))
            return null
        }
        val tj = File(outDir, "${src.nameWithoutExtension}.$lang.transcript.json")
        Transcript.read(tj)?.let { ctx.emit(EngineEvent.Log(tr("Found an earlier transcript, using it.", "पुरानी लिखाई मिली, वही इस्तेमाल कर रहा हूँ।", "पुराना transcript मिला, वही use कर रहा हूँ।"))); return it }

        ctx.emit(EngineEvent.Spin(tr("Preparing the audio", "आवाज़ तैयार कर रहा हूँ", "audio ready कर रहा हूँ"), "start", 0))
        val samples = FloatArray(0).let { Pcm16k.read(src) } ?: return null
        ctx.emit(EngineEvent.Spin(tr("Preparing the audio", "आवाज़ तैयार कर रहा हूँ", "audio ready कर रहा हूँ"), "ok", 0))
        if (samples.size > MAX_SECONDS * 16000) { ctx.emit(EngineEvent.Error(tr("The video is too long (maximum ${MAX_SECONDS / 60} minutes).", "वीडियो बहुत लंबा है (अधिकतम ${MAX_SECONDS / 60} मिनट)।", "video बहुत लंबा है (maximum ${MAX_SECONDS / 60} minute)।"))); return null }

        val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
        val cues = WhisperEngine(WhisperModels.file(paths, spec).path).use { w ->
            w.transcribe(samples, lang, threads) { p -> ctx.emit(EngineEvent.Progress("Whisper", p.coerceIn(0, 100), 100, "", 0)) }
        }
        if (cues.isNotEmpty()) Transcript.write(tj, cues)
        return cues
    }

    companion object { const val MAX_SECONDS = 60 * 60 }
}

/** Video ki awaaz: 16 kHz mono float (Whisper ki zaroorat). */
object Pcm16k {
    suspend fun read(video: File): FloatArray? {
        var out = FloatArray(1 shl 20); var n = 0; var rs: Resampler? = null; var rate0 = 0
        val tmp = ArrayList<Float>(16384)
        val has = AudioDecoder.decode(video) { mono, count, rate ->
            if (rs == null || rate0 != rate) { rs = Resampler(rate); rate0 = rate }
            tmp.clear(); rs!!.feed(mono, count, tmp)
            if (n + tmp.size > out.size) out = out.copyOf(maxOf(out.size * 2, n + tmp.size))
            for (v in tmp) out[n++] = v
        }
        return if (has) out.copyOf(n) else null
    }
}
