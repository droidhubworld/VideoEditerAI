package com.jugnuclip.app.tools.makereel

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import org.droidhubworld.timeline.model.Loudness
import java.nio.ByteBuffer

/** Volume (0..2) aur fade in / out; `seconds` = is tukde ki lambai (raftaar lagne ke baad). */
@OptIn(UnstableApi::class)
internal class GainProcessor(private val volume: Double, private val fadeIn: Double, private val fadeOut: Double, private val seconds: Double) : BaseAudioProcessor() {
    private var frames = 0L

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT && inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT)
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val size = inputBuffer.remaining()
        if (size == 0) return
        val out = replaceOutputBuffer(size)
        val short = inputAudioFormat.encoding == C.ENCODING_PCM_16BIT
        while (inputBuffer.hasRemaining()) {
            val gain = Loudness.gain(volume, fadeIn, fadeOut, frames.toDouble() / inputAudioFormat.sampleRate, seconds).toFloat()
            repeat(inputAudioFormat.channelCount) {
                if (short) out.putShort((inputBuffer.short * gain).toInt().coerceIn(-32768, 32767).toShort())
                else out.putFloat((inputBuffer.float * gain).coerceIn(-1f, 1f))
            }
            frames++
        }
        out.flip()
    }

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) { frames = 0 }

    override fun onReset() { frames = 0 }
}
