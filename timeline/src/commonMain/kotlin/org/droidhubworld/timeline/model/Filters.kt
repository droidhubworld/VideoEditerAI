package org.droidhubworld.timeline.model

/**
 * Rang wale filters: har ek 3x3 RGB matrix (row = nikalne wala R, G, B). Preview, desktop render
 * (`colorchannelmixer`, makereel.py me yahi table) aur Android render (`RgbMatrix`) sab isi se chalte hain.
 */
object Filters {
    val IDS = listOf("", "warm", "cool", "bw", "sepia", "vivid", "bright", "dark")

    /** Phone ke naye filter (desktop ki soochi me abhi nahi): rang ka gaadhapan, R/G/B guna, contrast, aur har channel me jod (dhundhla kaala). */
    private class Recipe(val sat: Float, val r: Float, val g: Float, val b: Float, val contrast: Float = 1f, val up: Triple<Float, Float, Float> = Triple(0f, 0f, 0f))
    private val RECIPES = linkedMapOf(
        "red" to Recipe(.45f, 1.28f, .74f, .72f, 1.05f), "crimson" to Recipe(.6f, 1.06f, .5f, .54f, 1.18f), "cyanred" to Recipe(1.2f, 1.26f, .97f, .97f, 1.1f, Triple(-.1f, .045f, .08f)),
        "redlips" to Recipe(1.32f, 1.08f, .97f, 1f, 1.04f), "golden" to Recipe(1.08f, 1.15f, 1.02f, .74f, 1f, Triple(.02f, .01f, 0f)), "sunset" to Recipe(1.18f, 1.17f, .93f, .84f, 1.02f, Triple(.03f, 0f, .05f)),
        "backlight" to Recipe(.95f, 1.13f, 1.08f, 1f, .95f, Triple(.07f, .055f, .03f)), "film" to Recipe(.85f, 1.03f, 1f, .94f, .9f, Triple(.05f, .045f, .04f)),
        "retroprint" to Recipe(.7f, 1.09f, .99f, .82f, .88f, Triple(.06f, .04f, .02f)), "matte" to Recipe(.9f, 1f, 1f, 1f, .82f, Triple(.05f, .05f, .055f)),
        "olive" to Recipe(.75f, 1f, 1.03f, .82f, .97f, Triple(.02f, .025f, 0f)), "lavender" to Recipe(.9f, 1.03f, .95f, 1.13f, .97f, Triple(.03f, .01f, .05f)),
        "tealorange" to Recipe(1.15f, 1.12f, 1f, .92f, 1.1f, Triple(-.03f, .01f, .05f)), "moonlight" to Recipe(.6f, .82f, .93f, 1.16f, 1.05f, Triple(-.01f, 0f, .03f)),
        "noir" to Recipe(0f, 1f, 1f, 1f, 1.38f, Triple(-.03f, -.03f, -.03f)), "candy" to Recipe(1.4f, 1.1f, .98f, 1.1f, .94f, Triple(.05f, .01f, .06f)),
        // demo video 25 wale
        "bluesky" to Recipe(1.2f, .9f, 1.02f, 1.22f, 1.04f, Triple(-.01f, .02f, .05f)), "goldennight" to Recipe(1.05f, 1.2f, .98f, .68f, 1.14f, Triple(-.02f, -.02f, .02f)),
        "moodyfall" to Recipe(.78f, 1.14f, .92f, .74f, 1.08f, Triple(.01f, 0f, 0f)), "nightlight" to Recipe(.9f, .92f, .96f, 1.18f, 1.16f, Triple(.02f, .01f, .04f)),
        "lightboost" to Recipe(1.2f, 1.22f, 1.22f, 1.22f, 1f, Triple(.01f, .01f, .01f)), "burntcoffee" to Recipe(.5f, 1.08f, .9f, .72f, 1.12f, Triple(.02f, 0f, -.01f)),
        "neonfire" to Recipe(1.5f, 1.22f, .84f, 1.06f, 1.12f, Triple(.02f, -.03f, .05f)), "glam" to Recipe(1.12f, 1.14f, 1.05f, 1.08f, .96f, Triple(.05f, .03f, .04f)),
        "renoir" to Recipe(.88f, 1.08f, 1.02f, .88f, .86f, Triple(.06f, .05f, .05f)),
        "white" to Recipe(0f, 0f, 0f, 0f, 1f, Triple(1f, 1f, 1f)), "ribbon" to Recipe(0f, 0f, 0f, 0f, 1f, Triple(.89f, .11f, .17f)))
    /** Poora safed / laal: `Looks` ke kinare aur patti. Kisi soochi me nahi dikhte. */
    const val WHITE = "white"; const val RIBBON = "ribbon"
    val MORE = RECIPES.keys.toList() - WHITE - RIBBON
    /** Desktop export iska naam nahi jaanta: rang ka hisaab file me jata hai. */
    fun made(id: String) = id in RECIPES || FilterPro.of(id) != null
    val ALL by lazy { IDS + MORE + FilterPro.IDS }

    /** Filter ka jod (R, G, B); `matrix` ke baad. */
    private fun up(id: String): FloatArray = RECIPES[id]?.let { r -> val mid = (1 - r.contrast) * .5f; floatArrayOf(r.up.first + mid, r.up.second + mid, r.up.third + mid) } ?: FilterPro.of(id)?.let(FilterPro::up) ?: FloatArray(3)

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
        val mix = mix(adjust); val m = matrix(filter) ?: return after(adjust, floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f))
        return after(adjust, if (mix < 1f) FloatArray(9) { m[it] * mix + if (it % 4 == 0) 1 - mix else 0f } else m)
    }
    private fun mix(adjust: Map<String, Double>) = 1 + (adjust[MIX]?.toFloat() ?: 0f).coerceIn(-1f, 0f)

    /** Filter ka jod, baaki sudhaar se guzar kar (R, G, B); `grade` ke saath lagta hai. */
    fun shift(filter: String, adjust: Map<String, Double>): FloatArray {
        val u = up(filter); if (u.all { it == 0f }) return u
        val a = after(adjust, floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)); val k = mix(adjust)
        return FloatArray(3) { i -> k * (a[i * 3] * u[0] + a[i * 3 + 1] * u[1] + a[i * 3 + 2] * u[2]) }
    }

    /** `first` (filter) ke baad rang wale sudhaar. */
    private fun after(raw: Map<String, Double>, first: FloatArray): FloatArray {
        val adjust = Adjust.lit(raw); var m = first
        fun v(id: String) = adjust[id]?.toFloat() ?: 0f
        val sat = v("saturation")
        m = times(saturation(1f + sat * if (sat > 0) .5f else 1f), m)
        if (v("hue") != 0f) m = times(turned(v("hue") * 45f), m)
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

    /** Saare rang `degrees` ghumao, ujaas wahi rakh kar. */
    private fun turned(degrees: Float): FloatArray {
        val a = degrees * kotlin.math.PI / 180; val c = kotlin.math.cos(a).toFloat(); val s = kotlin.math.sin(a).toFloat(); val r = .213f; val g = .715f; val b = .072f
        return floatArrayOf(r + c * (1 - r) - s * r, g - c * g - s * g, b - c * b + s * (1 - b), r - c * r + s * .143f, g + c * (1 - g) + s * .14f, b - c * b - s * .283f, r - c * r - s * (1 - r), g - c * g + s * g, b + c * (1 - b) + s * b)
    }

    /** Har channel par: black / white point, phir contrast. [kala star, safed star, contrast gain]. Fade inhi teen me ghul jata hai: kaala uthta hai, safed dabta hai. */
    fun tone(adjust: Map<String, Double>): FloatArray {
        val black = (adjust["blackPoint"] ?: 0.0).toFloat() * .15f; val white = 1f - (adjust["whitePoint"] ?: 0.0).toFloat() * .2f; val k = 1f + (adjust["contrast"] ?: 0.0).toFloat() * .5f
        val fade = (adjust["fade"] ?: 0.0).toFloat().coerceIn(0f, 1f); if (fade == 0f || k <= .01f) return floatArrayOf(black, white, k)
        val keep = 1 - .32f * fade; val scale = k / (white - black) * keep; val up = (-black * k / (white - black) + (1 - k) / 2) * keep + .18f * fade
        val low = ((1 - k) / 2 - up) / scale; return floatArrayOf(low, low + k / scale, k)
    }

    /** 12 ank: 3x3 matrix, phir R, G, B me jodne wala (0..1 pe). null = kuchh badalna nahi. */
    fun look(filter: String, adjust: Map<String, Double> = emptyMap()): FloatArray? {
        if (matrix(filter) == null && Adjust.lit(adjust).none { it.value != 0.0 && it.key !in Adjust.DETAIL && !Hsl.owns(it.key) }) return null
        val m = grade(filter, adjust); val up = shift(filter, adjust)
        val (black, white, k) = tone(adjust)
        val scale = k / (white - black)
        return FloatArray(12) { i -> if (i < 9) m[i] * scale else (up[i - 9] - black) * scale + (1f - k) * .5f }
    }

    fun look(c: Clip) = look(c.filter, c.adjust)

    /** null = filter nahi (ya anjaan naam). */
    fun matrix(id: String): FloatArray? = FilterPro.of(id)?.let(FilterPro::matrix) ?: when (id) {
        "warm" -> gain(1.10f, 1.02f, .88f)
        "cool" -> gain(.90f, 1.0f, 1.12f)
        "bw" -> saturation(0f)
        "sepia" -> floatArrayOf(.393f, .769f, .189f, .349f, .686f, .168f, .272f, .534f, .131f)
        "vivid" -> saturation(1.35f)
        "bright" -> gain(1.15f, 1.15f, 1.15f)
        "dark" -> gain(.82f, .82f, .82f)
        else -> RECIPES[id]?.let { r -> times(gain(r.r * r.contrast, r.g * r.contrast, r.b * r.contrast), saturation(r.sat)) }
    }
}
