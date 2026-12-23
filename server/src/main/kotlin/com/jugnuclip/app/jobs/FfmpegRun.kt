package com.jugnuclip.app.jobs

import com.jugnuclip.app.config.Config
import java.io.File

/** ffmpeg chalao aur `out_time` se pratishat batao; bani file `.part` se `out` banti hai (adhoori kabhi "bani hui" nahi). */
internal object FfmpegRun {
    fun run(args: (File) -> List<String>, seconds: Double, out: File, progress: (Int) -> Unit): File? {
        val part = File(out.path + ".part")
        val p = ProcessBuilder(listOf(Config.ffmpegCmd(), "-y", "-nostdin", "-v", "error", "-progress", "pipe:1") + args(part)).redirectError(ProcessBuilder.Redirect.DISCARD).start()
        try {
            p.inputStream.bufferedReader().forEachLine { line ->
                val done = line.substringAfter("out_time_us=", "").toLongOrNull()
                if (done != null && seconds > 0) progress((done / 10_000 / seconds).toInt().coerceIn(0, 99))
            }
            return out.takeIf { p.waitFor() == 0 && part.length() > 0 && part.renameTo(out) }
        } finally {
            p.destroyForcibly(); part.delete()
        }
    }
}
