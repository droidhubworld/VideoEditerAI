package com.jugnuclip.app

import com.jugnuclip.app.timeline.VoiceCapture
import java.io.File
import javax.sound.sampled.AudioFileFormat
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.DataLine
import javax.sound.sampled.TargetDataLine
import kotlin.concurrent.thread
import kotlin.math.abs

private val FORMAT = AudioFormat(44100f, 16, 1, true, false)

/** Computer ka mic -> WAV (44.1k mono). macOS pehli baar khud ijazat poochta hai. */
object DesktopMic : VoiceCapture.Mic {
    private var line: TargetDataLine? = null
    private var writer: Thread? = null
    private var file: File? = null

    override var input = ""
    @Volatile override var level = 0f
        private set

    private fun mixers() = AudioSystem.getMixerInfo().filter { m ->
        runCatching { AudioSystem.getMixer(m).isLineSupported(DataLine.Info(TargetDataLine::class.java, FORMAT)) }.getOrDefault(false)
    }

    /** Sirf naam padhta hai: mic nahi khulta. "Default …" wala system ka chunav hai, wo alag se dikhta hai. */
    override val inputs get() = mixers().map { it.name }.filter { !it.startsWith("Default ") }.distinct()

    override suspend fun start(folder: String): Boolean = runCatching {
        stop()
        // chuna hua mic nikal liya gaya ho to system wala
        val mic = mixers().firstOrNull { input.isNotEmpty() && it.name == input }?.let { AudioSystem.getTargetDataLine(FORMAT, it) } ?: AudioSystem.getTargetDataLine(FORMAT)
        mic.open(FORMAT); mic.start()
        val out = File(folder).apply { mkdirs() }.resolve("voice-${System.currentTimeMillis()}.wav")
        line = mic; file = out
        writer = thread { AudioSystem.write(Metered(mic), AudioFileFormat.Type.WAVE, out) }
    }.isSuccess

    override fun stop(): String? {
        val mic = line ?: return null
        line = null
        mic.stop(); mic.close()
        writer?.join(3000)
        level = 0f
        return file?.takeIf { it.length() > 44 }?.path
    }

    override fun discard() { if (line == null) return; stop(); file?.delete(); file = null }

    /** File me jaate-jaate har tukde ki sabse oonchi aawaz naap leta hai. */
    private class Metered(mic: TargetDataLine) : AudioInputStream(mic) {
        override fun read(b: ByteArray, off: Int, len: Int): Int {
            val n = super.read(b, off, len)
            var top = 0
            for (i in 0 until n / 2) top = maxOf(top, abs((b[off + i * 2 + 1].toInt() shl 8) or (b[off + i * 2].toInt() and 0xFF)))
            level = top / 32768f
            return n
        }
    }
}
