package com.jugnuclip.app.jobs

import com.jugnuclip.app.audio.AudioChain
import com.jugnuclip.app.config.Config
import com.jugnuclip.app.routes.durationSeconds
import com.jugnuclip.app.routes.hasAudio
import java.io.File

/**
 * Aawaz par `AudioChain` laga kar nayi file (phone ke `AudioCleaner` jaisa). Video waisa hi copy hota hai, isliye clip ke
 * start / trim wahi rehte hain; raftaar badli ho to sirf aawaz (m4a). Wahi source + effects = wahi file.
 */
internal object AudioProcess {
    fun run(source: File, effects: String, dest: File, progress: (Int) -> Unit): File? {
        val chain = AudioChain.filter(effects)
        if (chain.isEmpty() || !hasAudio(source)) return null
        dest.mkdirs()
        val sound = source.extension.lowercase() in setOf("m4a", "aac", "mp3", "wav", "ogg", "flac") || AudioChain.tempo(effects) != 1.0
        val out = File(dest, "${source.nameWithoutExtension}_${effects.replace(',', '-').replace(':', '_')}_${source.length()}.${if (sound) "m4a" else "mp4"}")
        if (out.length() > 0) return out
        val part = File(out.path + ".part")
        val seconds = (durationSeconds(source) ?: 0.0) / AudioChain.tempo(effects)
        val streams = if (sound) listOf("-vn", "-map", "0:a:0") else listOf("-map", "0:v:0?", "-map", "0:a:0", "-c:v", "copy")
        val p = ProcessBuilder(listOf(Config.ffmpegCmd(), "-y", "-nostdin", "-v", "error", "-progress", "pipe:1", "-i", source.path) + streams +
            listOf("-af", chain, "-c:a", "aac", "-b:a", "192k", "-movflags", "+faststart", "-f", "mp4", part.path)).redirectError(ProcessBuilder.Redirect.DISCARD).start()
        try {
            p.inputStream.bufferedReader().forEachLine { line ->
                val done = line.substringAfter("out_time_us=", "").toLongOrNull()
                if (done != null && seconds > 0) progress((done / 10_000 / seconds).toInt().coerceIn(0, 99))
            }
            return out.takeIf { p.waitFor() == 0 && part.renameTo(out) }
        } finally {
            p.destroyForcibly(); part.delete()
        }
    }
}
