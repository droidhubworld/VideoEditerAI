package org.droidhubworld.timeline.model

/** Adjust sheet ki cheezein, isi kram me. */
object Adjust {
    val IDS = listOf("brightness", "contrast", "highlights", "shadows", "whitePoint", "blackPoint", "saturation", "warmth", "tint", "skinTone", "blueTone", "sharpen", "vignette", "softness", "glow", "grain", "retouch", "motionBlur")
    /** Phone ke naye (desktop ki soochi me abhi nahi), Adjust me sabse aage. */
    val MORE = listOf("brilliance", "clarity", "hue", "fade", "vibrance")
    /** Phone ki qataar: pehle user ke video (21.19.52) wala kram, phir hamare baaki. */
    val PHONE = listOf("brightness", "contrast", "saturation", "brilliance", "sharpen", "clarity", "highlights", "shadows", "whitePoint", "blackPoint", "warmth", "hue", "fade", "vibrance").let { it + (IDS - it.toSet() - MotionBlur.AMOUNT) }
    /** Overlay par: kinare, dhundh, daane aur twacha chhodkar sab (Vibrance aur HSL rang ki table se aate hain). */
    val OVER = PHONE.filter { it == Hsl.VIBRANCE || it !in setOf("vignette", "softness", "glow", "grain", "retouch") }
    /** Overlay par bareeki wale (shader se): Brilliance inhi me ghul jata hai. */
    val OVER_DETAIL = setOf("clarity", "highlights", "shadows", "sharpen")
    fun overDetail(adjust: Map<String, Double>) = lit(adjust).filter { it.key in OVER_DETAIL && it.value != 0.0 }
    /** Phone par ulta dikhta hai ("Blacks"): baayen = gehra. Andar ka maan wahi purana. */
    const val FLIPPED = "blackPoint"
    fun known(id: String) = id in IDS || id in MORE || id in MotionBlur.KEYS || Hsl.owns(id)

    /**
     * Brilliance ek saath kai sudhaar hai: gehre hisse khulte hain, tez hisse sambhalte hain, bareeki aur rang thode badhte hain.
     * Isliye use yahin baaki sudhaaron me mila dete hain; aage kisi ko iska pata nahi chahiye.
     */
    fun lit(adjust: Map<String, Double>): Map<String, Double> {
        val b = adjust["brilliance"]?.takeIf { it != 0.0 } ?: return adjust
        fun more(id: String, by: Double) = id to ((adjust[id] ?: 0.0) + b * by).coerceIn(-1.0, 1.0)
        return adjust - "brilliance" + listOf(more("shadows", .55), more("highlights", -.3), more("clarity", .3), more("saturation", .12))
    }

    /** Sirf 0..1; baaki -1..1. */
    val ONE_SIDED = setOf("sharpen", "vignette", "softness", "glow", "grain", "retouch", "motionBlur", "fade")

    /** Ye color matrix se nahi hote; shader / alag filter. */
    val DETAIL = setOf("vibrance", "brilliance", "clarity", "highlights", "shadows", "sharpen", "vignette", "softness", "glow", "grain", "retouch", "motionBlur", MotionBlur.BLEND, MotionBlur.SIDE, MotionBlur.TIMES)

    /** Color correction: `auto` ka sirf rang wala hissa (safed ko safed), roshni waisi hi. */
    fun balance(pixels: FloatArray, now: Map<String, Double>): Map<String, Double> { val fresh = auto(pixels, emptyMap()); return (now - setOf("warmth", "tint")) + fresh.filterKeys { it == "warmth" || it == "tint" } }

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
