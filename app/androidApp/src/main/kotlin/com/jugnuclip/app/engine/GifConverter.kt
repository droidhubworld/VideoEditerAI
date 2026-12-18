package com.jugnuclip.app.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Movie
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

/**
 * GIF -> mp4. Bundled ffmpeg me GIF decoder nahi, isliye frames Android ke `Movie` se PNG banate hain, phir ffmpeg unhe jodta hai.
 * Zyada se zyada 10 s / 150 frame, lambi bhuja 480 px. Paardarshita kaale rang par.
 */
internal object GifConverter {
    private const val FPS = 15
    private const val MAX_FRAMES = 150
    private const val SIDE = 480

    suspend fun run(ffmpeg: File, gif: File, out: File, work: File): Boolean = withContext(Dispatchers.IO) {
        val movie = gif.inputStream().use { Movie.decodeStream(it) } ?: return@withContext false
        if (movie.width() <= 0 || movie.height() <= 0) return@withContext false
        val scale = minOf(1f, SIDE.toFloat() / maxOf(movie.width(), movie.height()))
        val w = (movie.width() * scale).toInt() / 2 * 2
        val h = (movie.height() * scale).toInt() / 2 * 2
        if (w < 2 || h < 2) return@withContext false
        val length = movie.duration().takeIf { it > 0 } ?: 1000
        val frames = minOf(MAX_FRAMES, maxOf(2, length * FPS / 1000))
        work.deleteRecursively(); work.mkdirs()
        val part = File(out.path + ".part")
        try {
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            for (i in 0 until frames) {
                coroutineContext.ensureActive()
                movie.setTime((i * 1000 / FPS) % length)
                bitmap.eraseColor(Color.BLACK)
                canvas.save(); canvas.scale(scale, scale); movie.draw(canvas, 0f, 0f); canvas.restore()
                File(work, "%04d.png".format(i)).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 0, it) }
            }
            bitmap.recycle()
            out.parentFile?.mkdirs()
            val process = ProcessBuilder(ffmpeg.path, "-y", "-nostdin", "-v", "error", "-framerate", "$FPS", "-i", File(work, "%04d.png").path,
                "-vf", "format=yuv420p", "-c:v", "h264_mediacodec", "-b:v", "4M", "-g", "30", "-movflags", "+faststart", "-f", "mp4", part.path)
                .redirectErrorStream(true).start()
            try {
                while (!process.waitFor(100, TimeUnit.MILLISECONDS)) coroutineContext.ensureActive()
            } finally { if (process.isAlive) process.destroyForcibly() }
            if (process.exitValue() != 0 || !part.isFile || part.length() == 0L) return@withContext false
            part.renameTo(out)
        } finally {
            work.deleteRecursively(); part.delete()
        }
    }
}
