package com.jugnuclip.app.tools.blueprint

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import com.jugnuclip.app.tools.autocut.AudioDecoder
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Video ki awaaz ek alag chhoti file me: AAC ho to jaisi hai waisi (.m4a), warna kholkar .wav. */
object SoundCut {
    /** null = video me awaaz hi nahi. */
    suspend fun cut(video: File, from: Double, seconds: Double, folder: File, name: String): File? {
        folder.mkdirs(); val plain = name.replace(Regex("[^\\p{L}\\p{M}\\p{N} _-]"), " ").trim().take(40).ifEmpty { "sound" }
        fun free(ext: String) = generateSequence(1) { it + 1 }.map { File(folder, plain + (if (it == 1) "" else " $it") + "." + ext) }.first { !it.exists() }
        val m4a = free("m4a"); when (runCatching { copy(video, from, seconds, m4a) }.getOrNull()) { true -> return m4a; false -> { m4a.delete(); return null }; null -> m4a.delete() }
        val wav = free("wav"); var size = 0L; var ch = 0; var rate = 0
        val ok = try { RandomAccessFile(wav, "rw").use { f -> f.setLength(0); f.write(ByteArray(44))
            val got = AudioDecoder.decode(video, from, from + seconds, onRaw = { s, frames, c, r -> ch = c; rate = r; val n = minOf(s.remaining(), frames * c); val b = ByteBuffer.allocate(n * 2).order(ByteOrder.LITTLE_ENDIAN); for (i in 0 until n) b.putShort(s.get(s.position() + i)); f.write(b.array()); size += n * 2 }) { _, _, _ -> }
            if (got && size > 0) { val h = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN); h.put("RIFF".toByteArray()).putInt((36 + size).toInt()).put("WAVEfmt ".toByteArray()).putInt(16).putShort(1).putShort(ch.toShort()).putInt(rate).putInt(rate * ch * 2).putShort((ch * 2).toShort()).putShort(16).put("data".toByteArray()).putInt(size.toInt()); f.seek(0); f.write(h.array()) }
            got && size > 0 } } catch (e: Throwable) { wav.delete(); throw e }
        return if (ok) wav else { wav.delete(); null }
    }

    /** true = likh diya, false = awaaz nahi; AAC na ho to fail. */
    private fun copy(video: File, from: Double, seconds: Double, out: File): Boolean {
        val ex = MediaExtractor()
        try {
            ex.setDataSource(video.path); val t = (0 until ex.trackCount).firstOrNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true } ?: return false
            val fmt = ex.getTrackFormat(t); check(fmt.getString(MediaFormat.KEY_MIME) == MediaFormat.MIMETYPE_AUDIO_AAC)
            ex.selectTrack(t); val start = (from * 1e6).toLong(); val end = start + (seconds * 1e6).toLong(); ex.seekTo(start, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            val mux = MediaMuxer(out.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4); var first = -1L; var any = false
            try { val to = mux.addTrack(fmt); mux.start(); val buf = ByteBuffer.allocate(1 shl 18); val info = MediaCodec.BufferInfo()
                while (true) { val n = ex.readSampleData(buf, 0); val us = ex.sampleTime; if (n < 0 || us < 0 || us > end) break; if (first < 0) first = us; info.set(0, n, us - first, MediaCodec.BUFFER_FLAG_KEY_FRAME); mux.writeSampleData(to, buf, info); any = true; ex.advance() }
                check(any); mux.stop() } finally { runCatching { mux.release() } }
            return true
        } finally { ex.release() }
    }
}
