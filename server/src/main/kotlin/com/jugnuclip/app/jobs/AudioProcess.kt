package com.jugnuclip.app.jobs

import com.jugnuclip.app.audio.pcmMovHead
import com.jugnuclip.app.audio.VoiceTune
import com.jugnuclip.app.audio.AudioChain
import com.jugnuclip.app.routes.durationSeconds
import com.jugnuclip.app.routes.hasAudio
import java.io.File

/**
 * Aawaz par `AudioChain` laga kar nayi file (phone ke `AudioCleaner` jaisa). Video waisa hi copy hota hai, isliye clip ke
 * start / trim wahi rehte hain; raftaar badli ho to sirf aawaz (m4a). Wahi source + effects = wahi file.
 */
internal object AudioProcess {
    fun run(source: File, effects: String, dest: File, progress: (Int) -> Unit): File? {
        val chain = AudioChain.filter(effects).ifEmpty { if (VoiceTune.wanted(effects)) "anull" else "" }
        if (chain.isEmpty() || !hasAudio(source)) return null
        dest.mkdirs()
        val sound = source.extension.lowercase() in setOf("m4a", "aac", "mp3", "wav", "ogg", "flac") || AudioChain.tempo(effects) != 1.0
        val out = File(dest, "${source.nameWithoutExtension}_${effects.replace(',', '-').replace(':', '_')}_${source.length()}.${if (sound) "m4a" else "mp4"}")
        if (out.length() > 0) return out
        val seconds = (durationSeconds(source) ?: 0.0) / AudioChain.tempo(effects)
        val tuned = if (VoiceTune.wanted(effects)) tune(source, effects, File(out.path + ".tune.mov")) { progress(it * 7 / 10) } ?: return null else null
        val at = if (tuned != null) 1 else 0
        val streams = if (sound) listOf("-vn", "-map", "$at:a:0") else listOf("-map", "0:v:0?", "-map", "$at:a:0", "-c:v", "copy")
        try { return FfmpegRun.run({ part -> listOf("-i", source.path) + (if (tuned != null) listOf("-i", tuned.path) else emptyList()) + streams + listOf("-af", chain, "-c:a", "aac", "-b:a", "192k", "-movflags", "+faststart", "-f", "mp4", part.path) }, seconds, out) { progress(if (tuned != null) 70 + it * 3 / 10 else it) } } finally { tuned?.delete() }
    }

    /** Poori aawaz `VoiceTune` se; 20 minute tak (utni hi yaad me aati hai). */
    private fun tune(source: File, effects: String, to: File, progress: (Int) -> Unit): File? {
        val rate = 44100
        val p = ProcessBuilder(com.jugnuclip.app.config.Config.ffmpegCmd(), "-nostdin", "-v", "error", "-i", source.path, "-vn", "-map", "0:a:0", "-t", "1200", "-ac", "2", "-ar", "$rate", "-f", "s16le", "-")
            .redirectError(ProcessBuilder.Redirect.DISCARD).start()
        val raw = try { p.inputStream.readBytes() } finally { p.destroyForcibly() }
        val sound = ShortArray(raw.size / 2).also { java.nio.ByteBuffer.wrap(raw).order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(it) }
        if (sound.isEmpty()) return null
        return to.also { VoiceTuneFile.write(it, VoiceTune.run(sound, 2, rate, effects, progress), 2, rate) }
    }
}

internal object VoiceTuneFile {
    fun write(to: File, sound: ShortArray, channels: Int, rate: Int) = to.outputStream().buffered().use { out ->
        out.write(pcmMovHead(sound.size / channels, channels, rate))
        val part = java.nio.ByteBuffer.allocate(1 shl 16).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        for (v in sound) { part.putShort(v); if (!part.hasRemaining()) { out.write(part.array()); part.clear() } }
        out.write(part.array(), 0, part.position())
    }
}
