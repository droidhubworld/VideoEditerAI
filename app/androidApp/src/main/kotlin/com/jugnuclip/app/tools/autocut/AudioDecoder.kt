package com.jugnuclip.app.tools.autocut

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File

/** Video ki awaaz ko MediaCodec se kholkar mono float (-1..1) tukdon me deta hai. Poora PCM kabhi ek saath yaad me nahi. */
object AudioDecoder {
    /** Awaaz mili to true; video me audio track hi na ho to false. `onChunk(mono, count, sampleRate)`. `from`..`to` second hi (0, null = poora). */
    suspend fun decode(video: File, from: Double = 0.0, to: Double? = null, onRaw: ((java.nio.ShortBuffer, frames: Int, channels: Int, rate: Int) -> Unit)? = null, onChunk: (FloatArray, Int, Int) -> Unit): Boolean {
        val ex = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            ex.setDataSource(video.path)
            val track = (0 until ex.trackCount).firstOrNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true } ?: return false
            ex.selectTrack(track)
            if (from > 0) ex.seekTo((from * 1_000_000).toLong(), MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            val endUs = to?.let { (it * 1_000_000).toLong() } ?: Long.MAX_VALUE
            val fmt = ex.getTrackFormat(track)
            codec = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME)!!).apply { configure(fmt, null, null, 0); start() }
            var rate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE); var ch = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            val info = MediaCodec.BufferInfo(); var inDone = false; var outDone = false
            var mono = FloatArray(16384)
            while (!outDone) {
                currentCoroutineContext().ensureActive()
                if (!inDone) {
                    val i = codec.dequeueInputBuffer(5_000)
                    if (i >= 0) {
                        val size = ex.readSampleData(codec.getInputBuffer(i)!!, 0)
                        if (size < 0 || ex.sampleTime > endUs) { codec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inDone = true }
                        else { codec.queueInputBuffer(i, 0, size, ex.sampleTime, 0); ex.advance() }
                    }
                }
                val o = codec.dequeueOutputBuffer(info, 5_000)
                when {
                    o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> { val f = codec.outputFormat; rate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE); ch = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT) }
                    o >= 0 -> {
                        val buf = codec.getOutputBuffer(o)!!.order(java.nio.ByteOrder.nativeOrder()).asShortBuffer()
                        val frames = info.size / 2 / ch
                        if (mono.size < frames) mono = FloatArray(frames)
                        val base = info.offset / 2
                        if (frames > 0) onRaw?.invoke(buf.duplicate().apply { position(base); limit(base + frames * ch) }.slice(), frames, ch, rate)
                        for (k in 0 until frames) {
                            var m = 0f
                            for (c in 0 until ch) m += buf.get(base + k * ch + c) / 32768f
                            mono[k] = m / ch
                        }
                        if (frames > 0) onChunk(mono, frames, rate)
                        codec.releaseOutputBuffer(o, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outDone = true
                    }
                }
            }
            return true
        } finally { runCatching { codec?.stop() }; runCatching { codec?.release() }; ex.release() }
    }
}
