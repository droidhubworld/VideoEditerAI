package org.droidhubworld.timeline.model

/**
 * Rang wale filters: har ek 3x3 RGB matrix (row = nikalne wala R, G, B). Preview, desktop render
 * (`colorchannelmixer`, makereel.py me yahi table) aur Android render (`RgbMatrix`) sab isi se chalte hain.
 */
object Filters {
    val IDS = listOf("", "warm", "cool", "bw", "sepia", "vivid", "bright", "dark")

    private fun gain(r: Float, g: Float, b: Float) = floatArrayOf(r, 0f, 0f, 0f, g, 0f, 0f, 0f, b)

    private fun saturation(s: Float): FloatArray {
        val lum = floatArrayOf(.2126f, .7152f, .0722f)
        return FloatArray(9) { i -> (1 - s) * lum[i % 3] + if (i / 3 == i % 3) s else 0f }
    }

    /** Filter + sudhaar ka 3x3 (contrast ke bina). */
    fun grade(filter: String, brightness: Double, saturation: Double, warmth: Double): FloatArray {
        val f = matrix(filter) ?: floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
        val s = saturation(1f + saturation.toFloat() * if (saturation > 0) .5f else 1f)
        val light = 1f + brightness.toFloat() * .3f
        val warm = warmth.toFloat() * .15f
        val gains = floatArrayOf(light * (1 + warm), light, light * (1 - warm))
        return FloatArray(9) { i -> val r = i / 3; val c = i % 3; gains[r] * (0..2).sumOf { k -> (s[r * 3 + k] * f[k * 3 + c]).toDouble() }.toFloat() }
    }

    /** 1 = jaisa hai. */
    fun contrastGain(contrast: Double) = 1f + contrast.toFloat() * .5f

    /** 12 ank: 3x3 matrix, phir R, G, B me jodne wala (0..1 pe). null = kuchh badalna nahi. */
    fun look(filter: String, brightness: Double = 0.0, contrast: Double = 0.0, saturation: Double = 0.0, warmth: Double = 0.0): FloatArray? {
        if (matrix(filter) == null && brightness == 0.0 && contrast == 0.0 && saturation == 0.0 && warmth == 0.0) return null
        val m = grade(filter, brightness, saturation, warmth)
        val k = contrastGain(contrast)
        return FloatArray(12) { i -> if (i < 9) m[i] * k else (1f - k) * .5f }
    }

    fun look(c: Clip) = look(c.filter, c.brightness, c.contrast, c.saturation, c.warmth)

    /** null = filter nahi (ya anjaan naam). */
    fun matrix(id: String): FloatArray? = when (id) {
        "warm" -> gain(1.10f, 1.02f, .88f)
        "cool" -> gain(.90f, 1.0f, 1.12f)
        "bw" -> saturation(0f)
        "sepia" -> floatArrayOf(.393f, .769f, .189f, .349f, .686f, .168f, .272f, .534f, .131f)
        "vivid" -> saturation(1.35f)
        "bright" -> gain(1.15f, 1.15f, 1.15f)
        "dark" -> gain(.82f, .82f, .82f)
        else -> null
    }
}
