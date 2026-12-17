package org.droidhubworld.timeline.model

/** Adjust sheet ki cheezein, isi kram me. */
object Adjust {
    val IDS = listOf("brightness", "contrast", "highlights", "shadows", "whitePoint", "blackPoint", "saturation", "warmth", "tint", "skinTone", "blueTone", "sharpen", "vignette")

    /** Sirf 0..1; baaki -1..1. */
    val ONE_SIDED = setOf("sharpen", "vignette")

    /** Ye color matrix se nahi hote; shader / alag filter. */
    val DETAIL = setOf("highlights", "shadows", "sharpen", "vignette")

    /** Highlights / shadows ki curve (0..1 -> 0..1). Shader aur makereel.py me yahi sutra. */
    fun curve(x: Float, highlights: Float, shadows: Float) = (x + shadows * .6f * x * (1 - x) * (1 - x) + highlights * .6f * x * x * (1 - x)).coerceIn(0f, 1f)

    /** Kinare kitne gehre (0..1 alpha) aur kahan se (aadhe vikarn ka hissa). */
    const val VIGNETTE_FROM = .45f
    const val VIGNETTE_DARK = .75f
}
