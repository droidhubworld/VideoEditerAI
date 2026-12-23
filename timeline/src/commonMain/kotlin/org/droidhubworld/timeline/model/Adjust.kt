package org.droidhubworld.timeline.model

/** Adjust sheet ki cheezein, isi kram me. */
object Adjust {
    val IDS = listOf("brightness", "contrast", "highlights", "shadows", "whitePoint", "blackPoint", "saturation", "warmth", "tint", "skinTone", "blueTone", "sharpen", "vignette", "softness", "glow", "grain", "retouch", "motionBlur")

    /** Sirf 0..1; baaki -1..1. */
    val ONE_SIDED = setOf("sharpen", "vignette", "softness", "glow", "grain", "retouch", "motionBlur")

    /** Ye color matrix se nahi hote; shader / alag filter. */
    val DETAIL = setOf("highlights", "shadows", "sharpen", "vignette", "softness", "glow", "grain", "retouch", "motionBlur")

    /** Highlights / shadows ki curve (0..1 -> 0..1). Shader aur makereel.py me yahi sutra. */
    fun curve(x: Float, highlights: Float, shadows: Float) = (x + shadows * .6f * x * (1 - x) * (1 - x) + highlights * .6f * x * x * (1 - x)).coerceIn(0f, 1f)

    /** Kinare kitne gehre (0..1 alpha) aur kahan se (aadhe vikarn ka hissa). */
    const val VIGNETTE_FROM = .45f
    const val VIGNETTE_DARK = .75f

    /**
     * Auto Color Enhance: tasveer ke thode pixel (R, G, B 0..1 ek ke baad ek) dekh kar sudhaar. Baaki sudhaar (`now`) waise hi rehte hain.
     * Halka hi rakha hai: raat ki tasveer raat ki hi lage.
     */
    fun auto(pixels: FloatArray, now: Map<String, Double>): Map<String, Double> {
        val n = pixels.size / 3
        if (n == 0) return now
        val light = FloatArray(n) { .2126f * pixels[it * 3] + .7152f * pixels[it * 3 + 1] + .0722f * pixels[it * 3 + 2] }.also { it.sort() }
        fun at(p: Double) = light[((n - 1) * p).toInt()].toDouble()
        val mean = light.average()
        val r = (0 until n).sumOf { pixels[it * 3].toDouble() } / n; val b = (0 until n).sumOf { pixels[it * 3 + 2].toDouble() } / n; val g = (0 until n).sumOf { pixels[it * 3 + 1].toDouble() } / n
        val color = (0 until n).sumOf { i -> val c = pixels.copyOfRange(i * 3, i * 3 + 3); (c.max() - c.min()).toDouble() } / n
        fun round(v: Double, most: Double) = kotlin.math.round(v.coerceIn(-most, most) * 100) / 100
        val out = mapOf(
            "blackPoint" to round(at(.01) * 3, .5).coerceAtLeast(0.0), "whitePoint" to round((1 - at(.99)) * 2, .6).coerceAtLeast(0.0),
            "brightness" to round((.46 - mean) * 1.6, .45), "contrast" to round((.62 - (at(.95) - at(.05))) * .8, .35),
            "shadows" to round((.12 - at(.10)) * 2.5, .4).coerceAtLeast(0.0),
            // sabse surmai ki taraf aadha raasta
            "warmth" to round(if (r + b > .02) (b - r) / (r + b) * 2.5 else 0.0, .3), "tint" to round(if (g > .02) (g - (r + b) / 2) / g * 1.2 else 0.0, .25),
            "saturation" to round((.28 - color) * .9, .3).coerceAtLeast(0.0),
        )
        return (now - out.keys) + out.filterValues { it != 0.0 }
    }
}
