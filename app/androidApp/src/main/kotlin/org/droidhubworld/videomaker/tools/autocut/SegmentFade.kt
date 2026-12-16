@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package org.droidhubworld.videomaker.tools.autocut

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import java.nio.ByteBuffer

/** Ek tukde ke shuru aur ant me awaaz ka halka ramp (Python autocut ke `afade` jaisa), taaki jod par "tak" ki awaaz na aaye. */
object FadeMath {
    /** 0..1: tukde ke `frame`-wen frame par awaaz kitni rahe. */
    fun gain(frame: Long, total: Long, fadeFrames: Long): Double {
        if (total <= 0 || fadeFrames <= 0) return 1.0
        val f = minOf(fadeFrames, total / 2).coerceAtLeast(1)
        return minOf(frame.toDouble() / f, (total - 1 - frame).toDouble() / f, 1.0).coerceAtLeast(0.0)
    }
}

/** `segmentSeconds` lambe tukde par `fadeSeconds` (default 0.05s) ka fade-in aur fade-out. 16-bit PCM par. */
class SegmentFade(private val segmentSeconds: Double, private val fadeSeconds: Double = 0.05) : BaseAudioProcessor() {
    private var pos = 0L; private var total = 0L; private var fade = 0L

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        total = (segmentSeconds * inputAudioFormat.sampleRate).toLong(); fade = (fadeSeconds * inputAudioFormat.sampleRate).toLong()
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val ch = inputAudioFormat.channelCount
        val out = replaceOutputBuffer(inputBuffer.remaining())
        while (inputBuffer.remaining() >= 2 * ch) {
            val g = FadeMath.gain(pos++, total, fade)
            repeat(ch) { out.putShort((inputBuffer.getShort() * g).toInt().toShort()) }
        }
        out.put(inputBuffer)    // bacha hua adhura hissa (agar ho)
        out.flip()
    }

    override fun onFlush() { pos = 0 }
}
