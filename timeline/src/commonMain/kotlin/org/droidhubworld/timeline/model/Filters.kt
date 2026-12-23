package org.droidhubworld.timeline.model

/**
 * Rang wale filters: har ek 3x3 RGB matrix (row = nikalne wala R, G, B). Preview, desktop render
 * (`colorchannelmixer`, makereel.py me yahi table) aur Android render (`RgbMatrix`) sab isi se chalte hain.
 */
object Filters {
    val IDS = listOf("", "warm", "cool", "bw", "sepia", "vivid", "bright", "dark")

    /** `adjust` me filter kitna halka: 0 = poora, -1 = bilkul nahi (preset ki "tezi"). */
    const val MIX = "filterMix"

    /** Clip ka colour space (`adjust` me): 0 = Rec. 709, .5 = Display P3, 1 = Rec. 2020. Sirf rang ke mool bindu (SDR); HDR ka tone map nahi. */
    const val SPACE = "colorSpace"
    private val SPACES = listOf(0.0, .5, 1.0)
    val SPACE_NAMES = listOf("Rec. 709", "Display P3", "Rec. 2020")
    fun space(adjust: Map<String, Double>) = SPACES.indexOf(adjust[SPACE] ?: 0.0).coerceAtLeast(0)
    fun spaced(adjust: Map<String, Double>, n: Int) = if (n == 0) adjust - SPACE else adjust + (SPACE to SPACES[n])
    /** Chaude colour space ke rang -> Rec. 709 (linear matrix, yahan seedha gamma wale maan par: andaaza). */
    private fun toRec709(space: Float) = when {
        space > .75f -> floatArrayOf(1.6605f, -.5876f, -.0728f, -.1246f, 1.1329f, -.0083f, -.0182f, -.1006f, 1.1187f)
        space > .25f -> floatArrayOf(1.2249f, -.2247f, 0f, -.0420f, 1.0419f, 0f, -.0197f, -.0786f, 1.0979f)
        else -> null
    }

    private fun gain(r: Float, g: Float, b: Float) = floatArrayOf(r, 0f, 0f, 0f, g, 0f, 0f, 0f, b)

    private fun saturation(s: Float): FloatArray {
        val lum = floatArrayOf(.2126f, .7152f, .0722f)
        return FloatArray(9) { i -> (1 - s) * lum[i % 3] + if (i / 3 == i % 3) s else 0f }
    }

    /** Filter + rang wale sudhaar ka 3x3 (levels aur contrast ke bina; wo `tone` me). */
    fun grade(filter: String, adjust: Map<String, Double>): FloatArray {
        fun v(id: String) = adjust[id]?.toFloat() ?: 0f
        var m = matrix(filter) ?: floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
        val mix = 1 + v(MIX).coerceIn(-1f, 0f)
        if (mix < 1f) m = FloatArray(9) { m[it] * mix + if (it % 4 == 0) 1 - mix else 0f }
        val sat = v("saturation")
        m = times(saturation(1f + sat * if (sat > 0) .5f else 1f), m)
        val skin = v("skinTone")   // surmai rang waisa hi rehta hai
        m = times(floatArrayOf(1 + .1f * skin, -.1f * skin, 0f, -.05f * skin, 1 + .05f * skin, 0f, 0f, 0f, 1f), m)
        val light = 1f + v("brightness") * .3f
        val warm = v("warmth") * .15f
        val tint = v("tint")
        val blue = v("blueTone")
        val out = times(gain(light * (1 + warm) * (1 + .1f * tint) * (1 - .05f * blue), light * (1 - .15f * tint), light * (1 - warm) * (1 + .1f * tint) * (1 + .2f * blue)), m)
        return toRec709(v(SPACE))?.let { times(out, it) } ?: out   // sabse pehle lagta hai
    }

    private fun times(a: FloatArray, b: FloatArray) = FloatArray(9) { i -> (0..2).sumOf { k -> (a[i / 3 * 3 + k] * b[k * 3 + i % 3]).toDouble() }.toFloat() }

    /** Har channel par: black / white point, phir contrast. [kala star, safed star, contrast gain] */
    fun tone(adjust: Map<String, Double>) = floatArrayOf(
        (adjust["blackPoint"] ?: 0.0).toFloat() * .15f, 1f - (adjust["whitePoint"] ?: 0.0).toFloat() * .2f, 1f + (adjust["contrast"] ?: 0.0).toFloat() * .5f)

    /** 12 ank: 3x3 matrix, phir R, G, B me jodne wala (0..1 pe). null = kuchh badalna nahi. */
    fun look(filter: String, adjust: Map<String, Double> = emptyMap()): FloatArray? {
        if (matrix(filter) == null && adjust.none { it.value != 0.0 && it.key !in Adjust.DETAIL }) return null
        val m = grade(filter, adjust)
        val (black, white, k) = tone(adjust)
        val scale = k / (white - black)
        return FloatArray(12) { i -> if (i < 9) m[i] * scale else -black * scale + (1f - k) * .5f }
    }

    fun look(c: Clip) = look(c.filter, c.adjust)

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
