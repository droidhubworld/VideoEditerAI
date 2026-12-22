package org.droidhubworld.timeline.preview

/** PCM (s16le, stereo, 44100 Hz) bajane wala. */
interface AudioOut {
    /** Agla tukda (kitna bhi lamba); jagah na ho to rukta hai. `start` se pehle bhi bhar sakte hain. */
    suspend fun feed(pcm: ByteArray)
    fun start()
    fun stop()
}

/** Platform apna player yahan deta hai (desktop: main.kt). null = preview bina aawaz. */
object PreviewSound {
    var create: (() -> AudioOut)? = null
}
