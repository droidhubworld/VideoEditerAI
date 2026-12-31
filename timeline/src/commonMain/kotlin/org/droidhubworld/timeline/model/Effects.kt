package org.droidhubworld.timeline.model

import kotlin.math.sin

/**
 * Effects: clip aur overlay ke `motion` field me ek hi id. Kuch harkat (camera), kuch rang.
 * Ganit yahin; Android export yahi use karta hai, makereel.py me iski nakal hai.
 */
object Effects {
    val MOTION = listOf("in", "out", "left", "right", "up", "down", "shake")
    private val COLOR_BASE = listOf("night", "xray", "vivid", "teal", "nostalgia", "infrared", "flash")
    /** Rang wale jo SOON ki soochi me apni purani jagah par hain (naam kram nahi badalta). */
    val EXTRA_COLOR = listOf("leak", "flare", "oldfilm")
    val COLOR = COLOR_BASE + EXTRA_COLOR
    /** Grid me dikhte hain, abhi bane nahi. */
    val SOON = listOf("blur", "aura", "edgeblur", "fisheye", "glass", "prism", "mirror", "ghost", "leak", "flare", "oldfilm", "filmcut",
        "torn", "crumpled", "tiles", "magnify", "spin", "stretch", "thermal", "retrotv", "vhs", "glasses3d")
    /** Grid ka kram; `EditorLabels.effectNames` isi kram me. */
    val IDS = listOf("none") + MOTION + COLOR_BASE + SOON
    /** Pixel wale (shader): kram wahi jo `FxShader` ke `uKind` 1..19 ka. */
    val SPATIAL = listOf("blur", "aura", "edgeblur", "fisheye", "glass", "prism", "mirror", "ghost", "filmcut", "torn", "crumpled", "tiles", "magnify",
        "spin", "stretch", "thermal", "retrotv", "vhs", "glasses3d")
    /** Flash aur beat (demo video wale): phone ke popup me. `FX_CORE` ka `uKind` 22 se, isi kram me (20, 21 = `FxPass` ke rang aur camera). */
    val BEAT = listOf("blackflash", "whiteflash", "flashbeat", "darken", "strobe", "jitter", "quake", "ripple", "wiggle", "zoombeat", "chromatic", "sway")
    /** Naye pixel effect; naam `Prop.FX_NAMES` ke isi kram me. Naye hamesha ant me jodo (number file me nahi jata, par kram shader ka hai). */
    val MORE get() = NEW
    private val NEW by lazy { BEAT + FILM + MONO + SOFT + LIGHT + EXTRA }
    /** `FxExtra.kt` ke (uKind `EXTRA_FIRST` se, isi kram me): kataav aur zoom, rang, sajavat, frame aur 3D. Naye ant me; phir `scripts/fx_to_python.py`. */
    val EXTRA = listOf("slashreveal", "slantslice", "scenecut", "diamondzoom", "lightzoom", "ghostblast", "flashshards", "flashsegments", "hyperfocus", "plank", "flashymotion", "distort",
        "heatimprint", "astral", "technicolor", "silentfilm", "reflectlight", "sunset", "chalky",
        "butterflies", "lovepaint", "lighthearts", "twinkle", "stellar", "kirakira", "dotsnow", "cutpaste", "explosion",
        "player", "musicplayer", "cdplayer", "wall3d", "waterfloor", "pageflip", "figureglare", "camcorder", "sparklegrain")
    val CUTS = EXTRA.subList(0, 12)
    val DECOR = EXTRA.subList(19, 28) + "sparklegrain"
    val FRAMES = EXTRA.subList(28, 34) + "camcorder"
    /** Purani film aur noise (demo video wale): `FX_CORE` ka `film()`, `uKind` 34 se. */
    val FILM = listOf("oldfootage", "fuzzy", "retroflicker", "vintagefilm", "noir", "bwpulse", "vhsnoise", "videonoise", "retronoise", "noiseleak", "blacknoise", "jumpyfilm")
    /** Blur, phir roshni aur dhundh: `FX_CORE` ka `glow()`, `uKind` 56 se. */
    val SOFT = listOf("chromeblur", "haloblur", "radialblur", "motionblur", "galaxyblur", "dynamicblur", "smokyfocus")
    val LIGHT = listOf("leak2", "godrays", "delicaterays", "passinglight", "lightswipe", "lightpulse", "backlight", "sunflare", "dreamylight", "lightbokeh", "edgeglow", "hazynoir", "dreamyclouds", "whiteout")
    /** Black & white: `FX_CORE` ka `mono()`, `uKind` 46 se. */
    val MONO = listOf("bwclassic", "bwcomic", "bwsketch", "bwelectric", "bwflash", "bwvhs", "bwerror", "bwbrush", "bwtrippy", "bwcinema")
    /** Insaan ke mask wale (`BodyShader` ka `uKind` 1..6); sirf mukhya patti ki clip par. Naam `Shelf.B_GLOW` se. */
    val BODY = listOf("b_glow", "b_clone", "b_bolt", "b_holo", "b_spark", "b_trail")
    fun body(id: String) = BODY.indexOf(id) + 1
    /** Samay ke saath badalta hai (tile par chala kar dikhao). */
    fun moves(id: String) = id in MOTION || id == "flash" || kind(id) > 0 || body(id) > 0
    /** Ab bhi nahi bane. */
    val PENDING = SOON - EXTRA_COLOR.toSet() - SPATIAL.toSet()
    /** Shader ka number (1..19, 22..); 0 = pixel effect nahi. */
    fun kind(id: String) = SPATIAL.indexOf(id).takeIf { it >= 0 }?.plus(1) ?: EXTRA.indexOf(id).takeIf { it >= 0 }?.plus(org.droidhubworld.timeline.preview.EXTRA_FIRST) ?: MORE.indexOf(id).takeIf { it >= 0 }?.plus(22) ?: Pro.kind(id)

    fun shake(seconds: Double) = Pair(.5 + .4 * sin(seconds * 37), .5 + .4 * sin(seconds * 29 + 1))

    /** Clip ka camera: (zoom, x, y). `p` = scene ka hissa 0..1, `seconds` = scene ke andar samay. */
    fun camera(motion: String, p: Double, seconds: Double, punch: Boolean = true, strength: Double): Triple<Double, Double, Double> =
        camera(motion, p, seconds, punch).let { (z, x, y) -> if (strength >= 1) Triple(z, x, y) else Triple(1 + (z - 1) * strength, .5 + (x - .5) * strength, .5 + (y - .5) * strength) }

    fun camera(motion: String, p: Double, seconds: Double, punch: Boolean = true): Triple<Double, Double, Double> {
        val jolt = if (punch) .15 * maxOf(0.0, 1 - seconds * 30 / 8) else 0.0   // cut par chhota sa jhatka
        return when (motion) {
            "in" -> Triple(1.05 + .10 * p + jolt, .5, .5)
            "out" -> Triple(1.17 - .10 * p + jolt, .5, .5)
            "left" -> Triple(1.14 + jolt, 1 - p, .5)
            "right" -> Triple(1.14 + jolt, p, .5)
            "up" -> Triple(1.14 + jolt, .5, 1 - p)
            "down" -> Triple(1.14 + jolt, .5, p)
            "shake" -> shake(seconds).let { Triple(1.12 + jolt, it.first, it.second) }
            "none", in COLOR, in SPATIAL, in MORE, in BODY -> Triple(1.0, .5, .5)
            else -> if (Pro.has(motion)) Triple(1.0, .5, .5) else Triple(1.1, .5, .5)
        }
    }

    // 3x3 (r, g, b ki kataarein) + 3 jod (0..1)
    private fun matrix(id: String): FloatArray? = when (id) {
        "night" -> floatArrayOf(.03f, .12f, .01f, .36f, 1.15f, .14f, .04f, .14f, .02f, 0f, 0f, 0f)
        "xray" -> floatArrayOf(-.3f, -.59f, -.11f, -.3f, -.59f, -.11f, -.3f, -.59f, -.11f, 1f, 1f, 1f)
        "vivid" -> floatArrayOf(1.54f, -.39f, -.07f, -.2f, 1.35f, -.07f, -.2f, -.39f, 1.67f, -.05f, -.05f, -.05f)
        "teal" -> floatArrayOf(1.2f, 0f, -.1f, 0f, 1.02f, 0f, -.1f, .1f, 1f, -.03f, 0f, .06f)
        "nostalgia" -> floatArrayOf(.70f, .38f, .09f, .17f, .84f, .08f, .14f, .27f, .56f, .04f, .02f, 0f)
        "infrared" -> floatArrayOf(0f, 1.3f, 0f, 1f, 0f, 0f, 0f, .2f, .8f, 0f, 0f, 0f)
        "leak" -> floatArrayOf(1.05f, .05f, 0f, 0f, 1f, 0f, 0f, 0f, .9f, .10f, .03f, 0f)
        "flare" -> floatArrayOf(1.1f, .05f, .05f, .05f, 1.08f, .05f, .05f, .05f, 1f, .08f, .07f, .04f)
        "oldfilm" -> floatArrayOf(.45f, .45f, .1f, .3f, .5f, .1f, .25f, .35f, .1f, .06f, .04f, .02f)
        else -> null
    }

    private fun flash(seconds: Double): Float {
        val phase = seconds.mod(1.0)
        return if (phase < .083) .5f else if (phase < .166) .33f else if (phase < .25) .17f else 0f
    }

    /** `base` (filter + adjust) ke upar effect ka rang; dono na hon to null. */
    fun color(base: FloatArray?, id: String, seconds: Double, strength: Double = 1.0): FloatArray? {
        val over = if (id == "flash") flash(seconds).takeIf { it > 0f }?.let { floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f, it, it, it) }
        else matrix(id)
        if (over == null) return base
        val k = strength.toFloat()
        if (k < 1f) for (i in 0..11) over[i] = over[i] * k + if (i < 9 && i % 4 == 0) 1 - k else 0f
        if (base == null) return over
        return FloatArray(12) { i ->
            if (i < 9) (0..2).fold(0f) { sum, k -> sum + over[i / 3 * 3 + k] * base[k * 3 + i % 3] }
            else (0..2).fold(over[i]) { sum, k -> sum + over[(i - 9) * 3 + k] * base[9 + k] }
        }
    }
}
