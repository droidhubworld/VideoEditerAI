package com.jugnuclip.app.jobs

import com.jugnuclip.app.routes.hasAudio
import com.jugnuclip.app.video.RemakeChain
import java.io.File

/** Editor ka `Remake`: clip ke hisse se nayi file (ulta, sthir, narm slow motion, sirf aawaz). */
internal object ClipRemake {
    fun run(source: File, start: Double, seconds: Double, how: String, dest: File, progress: (Int) -> Unit): File? {
        if (how.startsWith("reverse")) return ClipReverse.run(source, start, seconds, dest, how == "reverse:straight", progress)
        dest.mkdirs()
        val cut = listOf("-ss", "$start", "-t", "$seconds", "-i", source.path)
        fun file(ext: String) = File(dest, "${source.nameWithoutExtension}_${how.replace(':', '-')}_${System.currentTimeMillis()}.$ext")
        RemakeChain.sound(how)?.let { (ext, codec) ->
            return if (!hasAudio(source)) null else FfmpegRun.run({ cut + listOf("-vn", "-map", "0:a:0") + codec + it.path }, seconds, file(ext), progress)
        }
        val filter = RemakeChain.filter(how) ?: return null
        return FfmpegRun.run({ cut + listOf("-map", "0:v:0", "-map", "0:a:0?", "-vf", filter, "-c:v", "libx264", "-preset", "veryfast", "-crf", "16", "-pix_fmt", "yuv420p",
            "-c:a", "aac", "-b:a", "192k", "-movflags", "+faststart", "-f", "mp4", it.path) }, seconds, file("mp4"), progress)
    }
}
