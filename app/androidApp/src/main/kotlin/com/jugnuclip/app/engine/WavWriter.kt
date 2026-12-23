package com.jugnuclip.app.engine

import com.jugnuclip.app.tools.autocut.AudioDecoder
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Video ki aawaz `start` se `seconds` tak 16 bit WAV me (phone ka ffmpeg WAV nahi likhta). */
internal object WavWriter {
    suspend fun write(source: File, start: Double, seconds: Double, out: File, progress: (Int) -> Unit): Boolean {
        val part = File(out.path + ".part"); out.parentFile?.mkdirs()
        try {
            var rate = 0; var channels = 0; var frames = 0L
            RandomAccessFile(part, "rw").use { f ->
                f.setLength(0); f.write(ByteArray(44))
                val heard = AudioDecoder.decode(source, start, start + seconds, onRaw = { buf, n, ch, hz ->
                    rate = hz; channels = ch
                    val room = (seconds * hz).toLong() - frames
                    val take = minOf(n.toLong(), room).toInt()
                    if (take > 0) {
                        val bytes = ByteBuffer.allocate(take * ch * 2).order(ByteOrder.LITTLE_ENDIAN)
                        repeat(take * ch) { bytes.putShort(buf.get(it)) }
                        f.write(bytes.array()); frames += take
                        progress((frames * 100 / (seconds * hz)).toInt().coerceIn(0, 99))
                    }
                }) { _, _, _ -> }
                if (!heard || frames == 0L) return false
                val size = (frames * channels * 2).toInt()
                val head = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
                head.put("RIFF".toByteArray()).putInt(36 + size).put("WAVEfmt ".toByteArray()).putInt(16).putShort(1).putShort(channels.toShort())
                    .putInt(rate).putInt(rate * channels * 2).putShort((channels * 2).toShort()).putShort(16).put("data".toByteArray()).putInt(size)
                f.seek(0); f.write(head.array())
            }
            return part.renameTo(out)
        } finally { part.delete() }
    }
}
