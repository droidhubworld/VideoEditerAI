package org.droidhubworld.videomaker

import org.droidhubworld.videomaker.ui.editor.AudioOut
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip

/** Timeline preview ki aawaz, Java ke apne sound se (koi library nahi). */
class DesktopAudioOut : AudioOut {
    private var clip: Clip? = null

    override fun play(pcm: ByteArray) {
        stop()
        if (pcm.size < 4) return
        // sound device na ho to preview bina aawaz chale
        clip = runCatching {
            AudioSystem.getClip().apply { open(AudioFormat(44100f, 16, 2, true, false), pcm, 0, pcm.size - pcm.size % 4); start() }
        }.getOrNull()
    }

    override fun stop() {
        clip?.run { stop(); close() }
        clip = null
    }
}
