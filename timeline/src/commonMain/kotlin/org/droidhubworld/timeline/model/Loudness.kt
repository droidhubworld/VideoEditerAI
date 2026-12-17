package org.droidhubworld.timeline.model

/** Aawaz: `volume` 0..2 (1 = asli), shuru me dheere-dheere tez (`fadeIn` second) aur ant me dheemi (`fadeOut`). */
object Loudness {
    const val MAX = 2.0
    const val MAX_FADE = 5.0

    /** Tukde ke andar `at` second par kitni guni aawaz. */
    fun gain(volume: Double, fadeIn: Double, fadeOut: Double, at: Double, duration: Double): Double {
        val rise = if (fadeIn > 0) (at / fadeIn).coerceIn(0.0, 1.0) else 1.0
        val fall = if (fadeOut > 0) ((duration - at) / fadeOut).coerceIn(0.0, 1.0) else 1.0
        return volume * rise * fall
    }
}
