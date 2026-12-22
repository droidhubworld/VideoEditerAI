package org.droidhubworld.timeline.model

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Aawaz: `volume` 0..2 (1 = asli), shuru me dheere-dheere tez (`fadeIn` second) aur ant me dheemi (`fadeOut`). */
object Loudness {
    const val MAX = 2.0
    const val MAX_FADE = 5.0

    /** Tukde ke andar `at` second par kitni guni aawaz. */
    fun gain(volume: Double, fadeIn: Double, fadeOut: Double, at: Double, duration: Double, curve: Int = 0): Double {
        val rise = if (fadeIn > 0) (at / fadeIn).coerceIn(0.0, 1.0) else 1.0
        val fall = if (fadeOut > 0) ((duration - at) / fadeOut).coerceIn(0.0, 1.0) else 1.0
        return volume * bend(rise, curve) * bend(fall, curve)
    }

    /** ffmpeg `afade` ke naam: 0 seedha, 1 mulayam, 2 tez. */
    val CURVES = listOf("tri", "hsin", "qsin")
    fun bend(x: Double, curve: Int) = when (curve) { 1 -> (1 - cos(PI * x)) / 2; 2 -> sin(PI / 2 * x); else -> x }
}
