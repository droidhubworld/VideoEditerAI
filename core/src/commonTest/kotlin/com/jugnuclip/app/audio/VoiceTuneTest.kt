package com.jugnuclip.app.audio

import kotlin.math.*
import kotlin.test.*

class VoiceTuneTest {
    private val rate = 22050
    /** Gale jaisi aawaz: har kampan par ek chhota ghanta (`body` Hz ka gala). */
    private fun voice(f: Double, body: Double, seconds: Double = 1.0): ShortArray {
        val out = DoubleArray((rate * seconds).toInt()); var at = 0.0
        while (at < out.size) { for (k in 0 until 400) { val i = at.roundToInt() + k; if (i < out.size) out[i] += exp(-k / 60.0) * sin(2 * PI * body * k / rate) }; at += rate / f }
        return ShortArray(out.size) { (out[it] * 9000).toInt().coerceIn(-32000, 32000).toShort() }
    }
    private fun pitch(s: ShortArray) = VoiceTune.pitches(FloatArray(s.size) { s[it] / 32768f }, rate, rate / 100).filter { it > 0 }.sorted().let { it[it.size / 2] }
    private fun power(s: ShortArray, f: Double): Double { var a = 0.0; var b = 0.0; for (i in s.indices) { a += s[i] * cos(2 * PI * f * i / rate); b += s[i] * sin(2 * PI * f * i / rate) }; return hypot(a, b) }

    @Test fun tuneMovesToTheNearestNote() {
        val got = pitch(VoiceTune.run(voice(227.0, 900.0), 1, rate, "tune"))   // A3 220, A#3 233.08
        assertEquals(233.08, got, 1.5)
    }

    @Test fun formantKeepsThePitch() {
        val plain = voice(150.0, 900.0); val made = VoiceTune.run(plain, 1, rate, "formant:4")
        assertEquals(150.0, pitch(made), 1.5); assertEquals(plain.size, made.size)
        // gale ki choti 900 se ~1134 Hz par
        assertTrue(power(made, 1200.0) / power(made, 900.0) > 2 * power(plain, 1200.0) / power(plain, 900.0))
    }

    @Test fun nothingAskedNothingLost() {
        val plain = voice(180.0, 700.0); val made = VoiceTune.run(plain, 1, rate, "")
        val from = plain.size / 4; var err = 0.0; var all = 0.0
        for (i in from until from * 3) { err += (plain[i] - made[i]).toDouble().pow(2); all += plain[i].toDouble().pow(2) }
        assertTrue(err / all < .15, "${err / all}")
        assertFalse(VoiceTune.wanted("clean,deep")); assertTrue(VoiceTune.wanted("clean,formant:-2"))
    }
}
