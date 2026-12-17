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
