package com.jugnuclip.app.engine

import android.util.Log
import com.jugnuclip.app.audio.AudioChain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/**
 * Aawaz par shor-kami aur/ya voice effect (`AudioFx`) lagakar nayi file (app ke ffmpeg se).
 * Video jaisa ka taisa copy hota hai, isliye clip ke start / trim wahi rehte hain.
 */
internal object AudioCleaner {
    fun filter(effects: String) = AudioChain.filter(effects)

    /** Har source + effects ki ek hi file: naam me source ka size, taaki file badle to nayi bane. */
    fun target(source: File, folder: File, effects: String): File {
        // raftaar badli ho to video saath nahi chal sakti: sirf aawaz
        val kind = if (source.extension.lowercase() in setOf("m4a", "aac", "mp3", "wav") || AudioChain.tempo(effects) != 1.0) "m4a" else "mp4"
        return File(folder, "${source.nameWithoutExtension}_${effects.replace(',', '-').replace(':', '_')}_${source.length()}.$kind")
    }

    suspend fun run(ffmpeg: File, source: File, effects: String, seconds: Double, out: File, progress: (Int) -> Unit): Boolean = withContext(Dispatchers.IO) {
        if (out.length() > 0) return@withContext true   // pehle ban chuki; poori hi hoti hai (.part se rename)
        if (filter(effects).isEmpty()) return@withContext false
        out.parentFile?.mkdirs()
        val part = File(out.path + ".part")
        val process = ProcessBuilder(ffmpeg.path, "-y", "-nostdin", "-v", "error", "-progress", "pipe:1", "-i", source.path,
            *(if (out.extension == "m4a") arrayOf("-vn", "-map", "0:a:0") else arrayOf("-map", "0:v:0?", "-map", "0:a:0", "-c:v", "copy")), "-af", filter(effects), "-c:a", "aac", "-b:a", "160k", "-movflags", "+faststart", "-f", "mp4", part.path)
            .redirectErrorStream(true).start()
        val log = StringBuilder()
        val reader = thread {
            runCatching {
                process.inputStream.bufferedReader().forEachLine { line ->
                    val done = line.substringAfter("out_time_us=", "").toLongOrNull()
                    if (done != null) { if (seconds > 0) progress((done / 10_000 / seconds).toInt().coerceIn(0, 99)) }
                    else if ('=' !in line && log.length < 2000) log.appendLine(line)
                }
            }
        }
        try {
            while (!process.waitFor(100, TimeUnit.MILLISECONDS)) ensureActive()
            reader.join(500)
            if (process.exitValue() != 0) Log.w("AudioCleaner", "ffmpeg ${process.exitValue()}: $log")
            process.exitValue() == 0 && part.renameTo(out)
        } finally {
            if (process.isAlive) process.destroyForcibly()
            part.delete()
        }
    }
}
