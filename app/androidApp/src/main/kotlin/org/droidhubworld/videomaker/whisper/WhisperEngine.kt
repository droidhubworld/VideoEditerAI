package org.droidhubworld.videomaker.whisper

import org.droidhubworld.videomaker.i18n.tr
import kotlinx.coroutines.*
import org.droidhubworld.videomaker.tools.autocut.Cue

/** Ek Whisper model (native). Band karna zaroori hai (`close`), warna RAM ghira rehta hai. */
class WhisperEngine(modelPath: String) : AutoCloseable {
    private val h = WhisperNative.nativeInit(modelPath).also { require(it != 0L) { tr("The Whisper model could not be opened", "Whisper मॉडल खुल नहीं पाया", "Whisper model open नहीं हो पाया") } }
    @Volatile private var closed = false

    /** 16 kHz mono float awaaz -> segments. Coroutine cancel hone par native kaam turant rukta hai. */
    suspend fun transcribe(samples: FloatArray, lang: String, threads: Int, onProgress: (Int) -> Unit): List<Cue> = coroutineScope {
        val watcher = launch { while (isActive) { onProgress(WhisperNative.nativeProgress(h)); delay(700) } }
        try {
            val rc = runInterruptible(Dispatchers.Default) { WhisperNative.nativeRun(h, samples, lang, threads) }
            when (rc) { 0 -> Unit; 1 -> throw CancellationException(tr("stopped", "रोका गया", "Stop किया गया")); else -> error("Whisper ne galti di (code $rc)") }
            Transcript.clean((0 until WhisperNative.nativeSegments(h)).map { i ->
                Cue(WhisperNative.nativeStart(h, i) / 100.0, WhisperNative.nativeEnd(h, i) / 100.0, WhisperNative.nativeText(h, i))
            })
        } catch (e: CancellationException) { WhisperNative.nativeAbort(h); throw e }
        finally { watcher.cancel() }
    }

    override fun close() { if (!closed) { closed = true; WhisperNative.nativeFree(h) } }
}
