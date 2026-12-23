package com.jugnuclip.app.engine

import com.jugnuclip.app.audio.pcmMovHead
import com.jugnuclip.app.audio.VoiceTune
import com.jugnuclip.app.audio.AudioChain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Aawaz par shor-kami aur/ya voice effect (`AudioFx`) lagakar nayi file (app ke ffmpeg se).
 * Video jaisa ka taisa copy hota hai, isliye clip ke start / trim wahi rehte hain.
 */
internal object AudioCleaner {
    fun filter(effects: String) = AudioChain.filter(effects).ifEmpty { if (VoiceTune.wanted(effects)) "anull" else "" }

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
        val tuned = if (VoiceTune.wanted(effects)) tune(source, effects, seconds, File(out.path + ".tune.mov")) { progress(it * 7 / 10) } ?: return@withContext false else null
        val at = if (tuned != null) 1 else 0
        try { ffmpegTo(ffmpeg, seconds, out, { progress(if (tuned != null) 70 + it * 3 / 10 else it) }) { part ->
            listOf("-i", source.path) + (if (tuned != null) listOf("-i", tuned.path) else emptyList()) + (if (out.extension == "m4a") listOf("-vn", "-map", "$at:a:0") else listOf("-map", "0:v:0?", "-map", "$at:a:0", "-c:v", "copy")) +
                listOf("-af", filter(effects), "-c:a", "aac", "-b:a", "160k", "-movflags", "+faststart", "-f", "mp4", part.path)
        } } finally { tuned?.delete() }
    }

    /** Poori aawaz yaad me kholkar `VoiceTune`; 10 minute tak. */
    private suspend fun tune(source: File, effects: String, seconds: Double, to: File, progress: (Int) -> Unit): File? {
        var sound = ShortArray(0); var used = 0; var channels = 1; var rate = 44100
        val limit = minOf(seconds + 1, 600.0)
        com.jugnuclip.app.tools.autocut.AudioDecoder.decode(source, 0.0, limit, onRaw = { buf, n, ch, hz ->
            channels = ch; rate = hz; val k = n * ch
            if (used + k > sound.size) sound = sound.copyOf(maxOf((limit * hz * ch).toInt(), used + k))
            buf.get(sound, used, k); used += k
        }) { _, _, _ -> }
        if (used == 0) return null
        val made = VoiceTune.run(sound.copyOf(used), channels, rate, effects, progress)
        to.outputStream().buffered(1 shl 16).use { out ->
            out.write(pcmMovHead(made.size / channels, channels, rate))
            for (v in made) { out.write(v.toInt() and 255); out.write(v.toInt() shr 8 and 255) }
        }
        return to
    }
}
