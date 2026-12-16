package org.droidhubworld.videomaker.tools.bestclips

import android.media.*
import kotlinx.coroutines.*
import org.droidhubworld.videomaker.tools.autocut.AndroidAudioEnergy
import java.io.File
import java.nio.ByteBuffer

/** Video ke 5 namoone per second: chhoti gray tasveer (96x96) + rang (32x32), MediaCodec se; awaaz alag se. */
class VideoAnalyser {
    suspend fun analyse(file: File): VideoStats? {
        val stats = StatsBuilder()
        val ok = try { read(file, stats) } catch (e: CancellationException) { throw e } catch (e: Exception) { false }
        if (!ok) return null
        val rms = try { AndroidAudioEnergy().windows(file, 1.0 / StatsBuilder.FPS) } catch (e: CancellationException) { throw e } catch (e: Exception) { null }
        return stats.build(rms)
    }

    private suspend fun read(file: File, stats: StatsBuilder): Boolean = withContext(Dispatchers.Default) {
        val ex = MediaExtractor(); var codec: MediaCodec? = null
        try {
            ex.setDataSource(file.path)
            val track = (0 until ex.trackCount).firstOrNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true } ?: return@withContext false
            ex.selectTrack(track)
            val fmt = ex.getTrackFormat(track)
            fmt.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            val dec = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME)!!).also { codec = it }
            dec.configure(fmt, null, null, 0); dec.start()
            val info = MediaCodec.BufferInfo(); var inDone = false; var outDone = false
            var first = -1L; var next = 0; var fullRange = false; var idle = 0
            while (!outDone) {
                currentCoroutineContext().ensureActive()
                if (!inDone) {
                    val i = dec.dequeueInputBuffer(5_000)
                    if (i >= 0) {
                        val size = ex.readSampleData(dec.getInputBuffer(i)!!, 0)
                        if (size < 0) { dec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inDone = true }
                        else { dec.queueInputBuffer(i, 0, size, ex.sampleTime, 0); ex.advance() }
                    }
                }
                val o = dec.dequeueOutputBuffer(info, 5_000)
                if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val f = dec.outputFormat
                    fullRange = f.containsKey(MediaFormat.KEY_COLOR_RANGE) && f.getInteger(MediaFormat.KEY_COLOR_RANGE) == MediaFormat.COLOR_RANGE_FULL
                } else if (o >= 0) {
                    idle = 0
                    if (info.size > 0) {
                        if (first < 0) first = info.presentationTimeUs
                        val t = info.presentationTimeUs - first
                        if (t >= next * STEP_US) dec.getOutputImage(o)?.use { img ->
                            val (gray, sat) = shrink(img, fullRange)
                            while (t >= next * STEP_US) { stats.add(gray, sat); next++ }   // dheemi video: wahi tasveer dobara
                        }
                    }
                    dec.releaseOutputBuffer(o, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outDone = true
                } else if (inDone && ++idle > 400) break   // decoder EOS na bheje to atke nahi
            }
            next > 0
        } finally { runCatching { codec?.stop() }; runCatching { codec?.release() }; ex.release() }
    }

    private class Plane(val buf: ByteBuffer, val row: Int, val pixel: Int, val high: Int)

    /** Image -> 96x96 gray (poori range) aur 32x32 par rang ki taakat (max-min). Har khane se kuchh hi pixel (tez). */
    private fun shrink(img: Image, fullRange: Boolean): Pair<FloatArray, Double> {
        val tenBit = img.format == 54   // ImageFormat.YCBCR_P010: oopar wala byte hi kaafi
        fun plane(i: Int) = img.planes[i].let { Plane(it.buffer, it.rowStride, it.pixelStride, if (tenBit) 1 else 0) }
        val y = plane(0); val u = plane(1); val v = plane(2)
        val crop = img.cropRect; val w = crop.width(); val h = crop.height()
        fun at(p: Plane, x: Int, yy: Int) = p.buf.get(yy * p.row + x * p.pixel + p.high).toInt() and 0xFF
        fun block(p: Plane, side: Int, bx: Int, by: Int, half: Int, taps: Int): Float {
            var sum = 0
            for (j in 0 until taps) for (i in 0 until taps) {
                val px = (crop.left + ((bx + (i + .5f) / taps) * w / side).toInt().coerceIn(0, w - 1)) / half
                val py = (crop.top + ((by + (j + .5f) / taps) * h / side).toInt().coerceIn(0, h - 1)) / half
                sum += at(p, px, py)
            }
            return sum.toFloat() / (taps * taps)
        }
        val side = StatsBuilder.SIDE
        val gray = FloatArray(side * side) { i ->
            val l = block(y, side, i % side, i / side, 1, 6)
            if (fullRange) l else ((l - 16f) * 255f / 219f).coerceIn(0f, 255f)
        }
        var sat = 0.0
        for (j in 0 until 32) for (i in 0 until 32) {
            val l = block(y, 32, i, j, 1, 3); val cb = block(u, 32, i, j, 2, 3) - 128f; val cr = block(v, 32, i, j, 2, 3) - 128f
            val yy = if (fullRange) l else (l - 16f) * 1.164f; val k = if (fullRange) 1f else 1.138f
            val r = (yy + 1.402f * k * cr).coerceIn(0f, 255f); val g = (yy - .344f * k * cb - .714f * k * cr).coerceIn(0f, 255f); val b = (yy + 1.772f * k * cb).coerceIn(0f, 255f)
            sat += maxOf(r, g, b) - minOf(r, g, b)
        }
        return gray to sat / 1024
    }

    private companion object { const val STEP_US = 1_000_000L / StatsBuilder.FPS }
}
