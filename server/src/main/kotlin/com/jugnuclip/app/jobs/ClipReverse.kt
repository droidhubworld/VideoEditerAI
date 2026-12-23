package com.jugnuclip.app.jobs

import com.jugnuclip.app.config.Config
import com.jugnuclip.app.routes.hasAudio
import com.jugnuclip.app.routes.mediaInfo
import java.io.File
import java.nio.file.Files
import kotlin.math.ceil

/**
 * Clip ka ulta roop (phone ke `ClipReverser` jaisa, par asli naap aur fps me). `reverse` filter saare frame
 * memory me rakhta hai, isliye chhote tukde ulte karke aakhri se pehle tak jode jate hain.
 */
internal object ClipReverse {
    fun run(source: File, start: Double, seconds: Double, dest: File, straight: Boolean = false, progress: (Int) -> Unit): File? {
        dest.mkdirs()
        val info = mediaInfo(source).lineSequence().firstOrNull { "Video:" in it } ?: return null
        val fps = Regex("([0-9.]+) fps").find(info)?.groupValues?.get(1)?.toDoubleOrNull()?.takeIf { it in 5.0..120.0 } ?: 30.0
        val pixels = Regex(" (\\d{2,5})x(\\d{2,5})").find(info)?.destructured?.let { (w, h) -> w.toLong() * h.toLong() } ?: 0
        val piece = if (pixels > 2_100_000 || fps > 60) 0.5 else 1.0
        val colour = if ("10le" in info) "yuv420p10le" else "yuv420p"
        val work = Files.createTempDirectory("reverse").toFile()
        val out = File(dest, "${source.nameWithoutExtension}_rev_${System.currentTimeMillis()}.mp4")
        val part = File(out.path + ".part")
        try {
            val count = ceil(seconds / piece - 1e-3).toInt().coerceAtLeast(1)
            val made = mutableListOf<File>()
            for (k in count - 1 downTo 0) {
                val from = k * piece
                val file = File(work, "p$k.mp4")
                val ok = ffmpeg("-ss", "${start + from}", "-t", "${minOf(piece, seconds - from)}", "-i", source.path, "-an", "-vf", "fps=$fps,reverse", "-pix_fmt", colour,
                    "-c:v", "libx264", "-preset", "veryfast", "-crf", "16", file.path) && file.length() > 0
                if (ok) made += file else if (k < count - 1 || count == 1) return null   // aakhri tukda bahut chhota ho sakta hai
                progress((count - k) * 90 / count)
            }
            val list = File(work, "list.txt").apply { writeText(made.joinToString("") { "file '${it.path}'\n" }) }
            val join = arrayOf("-f", "concat", "-safe", "0", "-i", list.path)
            val done = if (hasAudio(source)) ffmpeg(*join, "-ss", "$start", "-t", "$seconds", "-i", source.path, "-map", "0:v", "-map", "1:a:0", "-af", if (straight) "anull" else "areverse",
                "-c:v", "copy", "-c:a", "aac", "-b:a", "192k", "-shortest", "-movflags", "+faststart", "-f", "mp4", part.path)
            else ffmpeg(*join, "-c", "copy", "-movflags", "+faststart", "-f", "mp4", part.path)
            progress(100)
            return out.takeIf { done && part.renameTo(out) }
        } finally {
            part.delete(); work.deleteRecursively()
        }
    }

    internal fun ffmpeg(vararg args: String): Boolean {
        val p = ProcessBuilder(listOf(Config.ffmpegCmd(), "-y", "-nostdin", "-v", "error") + args).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start()
        try { return p.waitFor() == 0 } finally { p.destroyForcibly() }
    }
}
