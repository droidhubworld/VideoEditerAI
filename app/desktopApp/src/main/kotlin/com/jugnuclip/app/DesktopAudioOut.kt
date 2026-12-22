package com.jugnuclip.app

import kotlinx.coroutines.delay
import org.droidhubworld.timeline.preview.AudioOut
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.SourceDataLine

private const val SECOND = 44100 * 4

/** Timeline preview ki aawaz, Java ke apne sound se (koi library nahi). Do second hi yaad me rahte hain. */
class DesktopAudioOut : AudioOut {
    // sound device na ho to preview bina aawaz chale
    private val line: SourceDataLine? = runCatching {
        val format = AudioFormat(44100f, 16, 2, true, false)
        AudioSystem.getSourceDataLine(format).apply { open(format, 2 * SECOND) }
    }.getOrNull()
    private var rest = ByteArray(0)   // adhoora frame (4 byte se kam) agle tukde ke saath

    override suspend fun feed(pcm: ByteArray) {
        val out = line ?: return
        val all = rest + pcm
        val whole = all.size - all.size % 4
        rest = all.copyOfRange(whole, all.size)
        var at = 0
        while (at < whole && out.isOpen) {
            val n = minOf(out.available(), whole - at) / 4 * 4
            if (n > 0) at += out.write(all, at, n) else delay(20)
        }
    }

    override fun start() { line?.start() }

    override fun stop() { line?.run { stop(); flush(); close() } }
}
