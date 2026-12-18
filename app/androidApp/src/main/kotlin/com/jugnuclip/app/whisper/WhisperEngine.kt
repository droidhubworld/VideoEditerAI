package com.jugnuclip.app.whisper

import com.jugnuclip.app.i18n.tr
import kotlinx.coroutines.*
import com.jugnuclip.app.tools.autocut.Cue

/** Ek Whisper model (native). Band karna zaroori hai (`close`), warna RAM ghira rehta hai. */
class WhisperEngine(modelPath: String) : AutoCloseable {
    private val h = WhisperNative.nativeInit(modelPath).also { require(it != 0L) { tr("The voice tools could not be opened", "आवाज़ वाले औज़ार खुल नहीं पाए", "voice tools open नहीं हो पाए") } }
    @Volatile private var closed = false

    /** 16 kHz mono float awaaz -> segments. Coroutine cancel hone par native kaam turant rukta hai. */
    suspend fun transcribe(samples: FloatArray, lang: String, threads: Int, translate: Boolean = false, onProgress: (Int) -> Unit): List<Cue> = coroutineScope {
        // rokne ka ishara isi se jata hai: native kaam thread ko pakde rehta hai, isliye abort uske lautne se pehle dena zaroori
        var finished = false
        val watcher = launch(Dispatchers.Default) {
            try { while (isActive) { onProgress(WhisperNative.nativeProgress(h)); delay(700) } }
            finally { if (!finished) WhisperNative.nativeAbort(h) }
        }
        try {
            val rc = runInterruptible(Dispatchers.Default) { WhisperNative.nativeRun(h, samples, lang, threads, translate).also { finished = true } }
            when (rc) { 0 -> Unit; 1 -> throw CancellationException(tr("stopped", "रोका गया", "Stop किया गया")); else -> error(tr("Could not understand the speech (code $rc)", "आवाज़ समझने में गड़बड़ (code $rc)", "आवाज़ समझने में गड़बड़ (code $rc)")) }
            Transcript.clean((0 until WhisperNative.nativeSegments(h)).map { i ->
                Cue(WhisperNative.nativeStart(h, i) / 100.0, WhisperNative.nativeEnd(h, i) / 100.0, WhisperNative.nativeText(h, i).decodeToString().replace("\uFFFD", ""))
            })
        } finally { finished = true; watcher.cancel() }
    }

    companion object {
        /** Sirf tez (bade) core: dheeme core saath lagane se sab unka intezar karte hain aur kaam dheema hota hai. */
        fun threads(): Int {
            val speeds = (0 until Runtime.getRuntime().availableProcessors()).mapNotNull {
                runCatching { java.io.File("/sys/devices/system/cpu/cpu$it/cpufreq/cpuinfo_max_freq").readText().trim().toLong() }.getOrNull()
            }
            val slowest = speeds.minOrNull() ?: return 4
            return speeds.count { it > slowest }.let { if (it == 0) 4 else it.coerceIn(2, 4) }
        }
    }

    override fun close() { if (!closed) { closed = true; WhisperNative.nativeFree(h) } }
}
