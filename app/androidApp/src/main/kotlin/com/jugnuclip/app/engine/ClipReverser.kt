package com.jugnuclip.app.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Clip ka ulta roop (app ke saath aaye ffmpeg se). `reverse` filter saare frame memory me rakhta hai,
 * isliye video 1-1 second ke tukdon me ulta karke aakhri tukde se jodte hain; aawaz ek hi baar me.
 */
internal object ClipReverser {
    private const val PIECE = 1.0
    /** Phone ka encoder rang ke galat tag likhta hai (ycgco / log); HD video wale bt709 lagao. */
    const val TAGS = "h264_metadata=colour_primaries=1:transfer_characteristics=1:matrix_coefficients=1:video_full_range_flag=0"

    suspend fun run(ffmpeg: File, source: File, start: Double, seconds: Double, out: File, work: File, straight: Boolean, progress: (Int) -> Unit): Boolean = withContext(Dispatchers.IO) {
        work.deleteRecursively(); work.mkdirs(); out.parentFile?.mkdirs()
        val part = File(out.path + ".part")
        try {
            val pieces = mutableListOf<File>()
            val count = kotlin.math.ceil(seconds / PIECE - 1e-3).toInt().coerceAtLeast(1)
            for (k in count - 1 downTo 0) {
                ensureActive()
                val from = k * PIECE
                val piece = File(work, "p$k.mp4")
                // chhoti side 1080 se badi ho to chhoti karo (memory aur encoder dono ke liye)
                val ok = PhoneEncoder.make(piece) { h264 -> ffmpegRun(ffmpeg, listOf("-ss", "${start + from}", "-t", "${minOf(PIECE, seconds - from)}", "-i", source.path, "-an",
                    "-vf", "scale=w='if(gt(iw,ih),-2,min(1080,iw))':h='if(gt(iw,ih),min(1080,ih),-2)',fps=30,format=yuv420p,reverse") + h264 + listOf("-b:v", "12M", "-g", "30", "-f", "mp4", piece.path)) }
                if (ok) pieces += piece else if (k < count - 1 || count == 1) return@withContext false   // aakhri tukda bahut chhota ho sakta hai
                progress((count - k) * 90 / count)
            }
            val list = File(work, "list.txt").apply { writeText(pieces.joinToString("") { "file '${it.path}'\n" }) }
            val join = listOf("-f", "concat", "-safe", "0", "-i", list.path)
            val done = ffmpegRun(ffmpeg, join + listOf("-ss", "$start", "-t", "$seconds", "-i", source.path, "-map", "0:v", "-map", "1:a:0",
                "-af", if (straight) "anull" else "areverse", "-c:v", "copy", "-bsf:v", TAGS, "-c:a", "aac", "-b:a", "160k", "-shortest", "-movflags", "+faststart", "-f", "mp4", part.path)) ||
                // aawaz hi na ho
                ffmpegRun(ffmpeg, join + listOf("-c", "copy", "-bsf:v", TAGS, "-movflags", "+faststart", "-f", "mp4", part.path))
            progress(100)
            done && part.renameTo(out)
        } finally {
            part.delete(); work.deleteRecursively()
        }
    }
}
