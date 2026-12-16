package org.droidhubworld.videomaker.ui.editor

/** PCM (s16le, stereo, 44100 Hz) bajane wala. */
interface AudioOut {
    fun play(pcm: ByteArray)
    fun stop()
}

/** Platform apna player yahan deta hai (desktop: main.kt). null = preview bina aawaz. */
object PreviewSound {
    var create: (() -> AudioOut)? = null
}
