package org.droidhubworld.timeline.model

/** Pichhli clip ka aakhri frame is pal kaise dikhe. Hisse 0..1 me (chaudai ke). */
data class TransitionPose(
    val alpha: Float = 1f, val shiftX: Float = 0f, val scale: Float = 1f,
    /** Baayen se itni chaudai tak dikhe. */
    val visible: Float = 1f,
    /** Upar kala parda. */
    val black: Float = 0f,
)

/**
 * Transition nayi clip ke shuru me chalta hai: pichhli clip ka aakhri frame uske upar se hatta hai.
 * Isliye kul lambai, text aur aawaz ka samay nahi badalta. Desktop render ffmpeg `xfade` se,
 * preview aur Android render isi ganit se.
 */
object Transitions {
    val IDS = listOf("", "fade", "dissolve", "slide", "wipe", "zoom")
    const val SECONDS = 0.5

    /** Is clip par transition kitni der; 0 = nahi. */
    fun seconds(c: Clip) = if (c.transition in IDS && c.transition.isNotEmpty()) minOf(SECONDS, c.duration / 2) else 0.0

    /** `p` = 0 (shuru) .. 1 (khatam). */
    fun pose(id: String, p: Float): TransitionPose = when (id) {
        "fade" -> if (p < .5f) TransitionPose(black = 2 * p) else TransitionPose(alpha = 0f, black = 2 - 2 * p)
        "dissolve" -> TransitionPose(alpha = 1 - p)
        "slide" -> TransitionPose(shiftX = -p)
        "wipe" -> TransitionPose(visible = 1 - p)
        // xfade `zoomin` jaisa: pehle aadhe me bas zoom, phir nayi clip ubharti hai
        "zoom" -> TransitionPose(alpha = ((1 - p) / .47f).coerceIn(0f, 1f), scale = 1 + 3 * p)
        else -> TransitionPose(alpha = 0f)
    }
}
