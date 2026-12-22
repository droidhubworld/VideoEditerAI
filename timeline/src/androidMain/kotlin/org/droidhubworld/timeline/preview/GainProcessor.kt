package org.droidhubworld.timeline.preview

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import org.droidhubworld.timeline.model.Loudness
import org.droidhubworld.timeline.model.SoundTune
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.exp

/** PCM ke har pal par kaam: `gains` bhar do (channel ke hisaab se). Preview player aur export dono isi se. */
@OptIn(UnstableApi::class)
abstract class FrameProcessor(private val stereo: Boolean = false) : BaseAudioProcessor() {
    private var frames = 0L

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT && inputAudioFormat.encoding != C.ENCODING_PCM_FLOAT)
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        // ek hi channel ko baayan-daayan nahi kar sakte: do banao
        return if (stereo && inputAudioFormat.channelCount == 1) AudioProcessor.AudioFormat(inputAudioFormat.sampleRate, 2, inputAudioFormat.encoding) else inputAudioFormat
    }

    /** `values` = is pal ke channel (-1..1), wahi badlo; `at` = shuru se second. */
    protected abstract fun frame(values: FloatArray, at: Double, rate: Int)

    override fun queueInput(inputBuffer: ByteBuffer) {
        val format = inputAudioFormat
        if (!inputBuffer.hasRemaining()) return
        val short = format.encoding == C.ENCODING_PCM_16BIT
        val double = outputAudioFormat.channelCount > format.channelCount
        val out = replaceOutputBuffer(inputBuffer.remaining() * if (double) 2 else 1)
        val values = FloatArray(outputAudioFormat.channelCount)
        while (inputBuffer.hasRemaining()) {
            for (c in 0 until format.channelCount) values[c] = if (short) inputBuffer.short / 32768f else inputBuffer.float
            if (double) values[1] = values[0]
            frame(values, frames.toDouble() / format.sampleRate, format.sampleRate)
            for (v in values) if (short) out.putShort((v * 32768f).toInt().coerceIn(-32768, 32767).toShort()) else out.putFloat(v.coerceIn(-1f, 1f))
            frames++
        }
        out.flip()
    }

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) { frames = 0; restart() }
    override fun onReset() { frames = 0; restart() }
    protected open fun restart() {}
}

/** Volume (0..2), fade, volume ke bindu aur baayan-daayan; `seconds` = is tukde ki lambai (raftaar lagne ke baad). */
@OptIn(UnstableApi::class)
class GainProcessor(private val volume: Double, private val fadeIn: Double, private val fadeOut: Double, private val seconds: Double, private val curve: Int = 0, sound: String = "") :
    FrameProcessor(stereo = SoundTune.parse(sound).pan != 0) {
    private val tune = SoundTune.parse(sound)
    override fun frame(values: FloatArray, at: Double, rate: Int) {
        val gain = Loudness.gain(volume, fadeIn, fadeOut, at, seconds, curve) * tune.level(at)
        for (c in values.indices) values[c] *= (if (values.size != 2) gain else gain * if (c == 0) tune.left else tune.right).toFloat()
    }
}

/** Preview player me chalte-chalte baayan-daayan. */
@OptIn(UnstableApi::class)
class SideProcessor : FrameProcessor(stereo = true) {
    @Volatile var tune = SoundTune()
    override fun frame(values: FloatArray, at: Double, rate: Int) {
        if (tune.pan != 0 && values.size == 2) { values[0] *= tune.left.toFloat(); values[1] *= tune.right.toFloat() }
    }
}

/** Achanak tez awaaz turant dabao, phir dheere chhodo. */
@OptIn(UnstableApi::class)
class LimiterProcessor(private val limit: Float = 0.5f) : FrameProcessor() {
    private var top = 0f
    override fun frame(values: FloatArray, at: Double, rate: Int) {
        val now = values.maxOf { abs(it) }
        top = if (now > top) now else maxOf(now, top * fall(rate))
        if (top > limit) for (c in values.indices) values[c] *= limit / top
    }
    private var fall = 0f
    private fun fall(rate: Int): Float { if (fall == 0f) fall = exp(-1.0 / (rate * 0.12)).toFloat(); return fall }
    override fun restart() { top = 0f; fall = 0f }
}
