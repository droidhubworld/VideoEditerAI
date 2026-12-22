package com.jugnuclip.app.timeline

/** Platform ka mic (phone: MainActivity, desktop: main.kt yahan deta hai). null = recording nahi. */
object VoiceCapture {
    interface Mic {
        /** `folder` me nayi file banani shuru karo; ijazat na mile ya mic na khule to false. */
        suspend fun start(folder: String): Boolean
        /** Band karke file ka path. */
        fun stop(): String?
        // baaki `VoiceRecorder` jaise
        fun discard() { stop() }
        val inputs: List<String> get() = emptyList()
        var input: String get() = ""; set(_) {}
        val level: Float get() = 0f
    }
    var mic: Mic? = null
}
