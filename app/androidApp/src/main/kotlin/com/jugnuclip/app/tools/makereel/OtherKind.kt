package com.jugnuclip.app.tools.makereel

import android.graphics.Bitmap
import com.jugnuclip.app.engine.ffmpegTo
import com.jugnuclip.app.video.GifWriter
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.droidhubworld.timeline.model.ExportSettings
import java.io.File
import kotlin.math.roundToInt

/** Bani final.mp4 se chuna hua roop (makereel.py ke `other_kind` jaisa): bina aawaz, MOV, ya GIF. Wahi file gallery me jati hai. */
internal object OtherKind {
    private const val GIF_FPS = 15
    private const val GIF_SIDE = 540
    /** Isse lambi GIF bahut badi hoti hai. */
    private const val GIF_MOST = 60.0

    suspend fun make(ffmpeg: File, final: File, s: ExportSettings, seconds: Double, progress: (Float) -> Unit): File {
        if (!s.audio) {
            val quiet = File(final.parentFile, "final.quiet.mp4")
            if (ffmpegTo(ffmpeg, seconds, quiet, {}) { listOf("-i", final.path, "-map", "0:v:0", "-c", "copy", "-movflags", "+faststart", "-f", "mp4", it.path) }) { final.delete(); quiet.renameTo(final) }
        }
        return when (s.kind) {
            "mov" -> File(final.parentFile, "final.mov").also { it.delete() }.takeIf { out ->
                ffmpegTo(ffmpeg, seconds, out, {}) { listOf("-i", final.path, "-map", "0:v:0", "-map", "0:a?", "-c", "copy", "-movflags", "+faststart", "-f", "mov", it.path) } } ?: final
            "gif" -> gif(final, minOf(seconds, GIF_MOST), progress) ?: final
            else -> final
        }
    }

    private suspend fun gif(final: File, seconds: Double, progress: (Float) -> Unit): File? {
        val frames = VideoFrames.open(final, GIF_SIDE * 2, GIF_SIDE) ?: return null
        val part = File(final.parentFile, "final.gif.part"); val out = File(final.parentFile, "final.gif")
        try {
            val count = (seconds * GIF_FPS).toInt().coerceAtLeast(1)
            val first = frames.at(0.0) ?: return null
            val scale = minOf(1f, GIF_SIDE.toFloat() / minOf(first.width, first.height))
            val w = (first.width * scale).roundToInt(); val h = (first.height * scale).roundToInt()
            fun pixels(t: Double): IntArray? {
                val raw = frames.at(t) ?: return null
                val soft = if (raw.config == Bitmap.Config.HARDWARE) raw.copy(Bitmap.Config.ARGB_8888, false) else raw
                val small = if (soft.width == w && soft.height == h) soft else Bitmap.createScaledBitmap(soft, w, h, true)
                return IntArray(w * h).also { small.getPixels(it, 0, w, 0, 0, w, h) }
            }
            // rang: poori video ke 8 pal se
            val looks = (0 until 8).mapNotNull { pixels(seconds * it / 8) }
            val palette = GifWriter.palette(IntArray(24_000) { i -> looks[i % looks.size].let { p -> p[(i.toLong() * 7919 % p.size).toInt()] } })
            part.outputStream().buffered().use { stream ->
                val gif = GifWriter(w, h, palette) { stream.write(it) }
                var shown = 0
                for (i in 0 until count) {
                    currentCoroutineContext().ensureActive()
                    val till = ((i + 1) * 100.0 / GIF_FPS).roundToInt()   // 6.67 -> 7, 6, 7: kul lambai sahi
                    pixels(i.toDouble() / GIF_FPS)?.let { gif.frame(it, till - shown); shown = till }
                    progress((i + 1f) / count)
                }
                gif.end()
            }
            out.delete()
            return out.takeIf { part.renameTo(out) }
        } finally { frames.close(); part.delete() }
    }
}
