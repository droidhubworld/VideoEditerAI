package com.jugnuclip.app

import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertTrue

class DesktopAudioOutTest {
    /** Asli sound line, khamoshi ke saath (kuch sunai nahi dega): do second se zyada ek saath nahi bharta. Sound device na ho to turant lautta hai. */
    @Test fun fourSecondsOfSilenceDoNotHang() = runBlocking {
        val out = DesktopAudioOut(); val from = System.nanoTime()
        out.feed(ByteArray(44100 * 4)); out.start(); repeat(6) { out.feed(ByteArray(88_201)) }; out.stop()
        val ms = (System.nanoTime() - from) / 1_000_000
        println("RESULT 4s of silence fed in ${ms}ms"); assertTrue(ms < 6000)
    }
}
