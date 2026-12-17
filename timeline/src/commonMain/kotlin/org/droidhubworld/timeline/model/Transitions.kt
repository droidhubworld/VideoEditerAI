package org.droidhubworld.timeline.model

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Pichhle frame ka kaunsa hissa abhi dikhe. */
enum class TransitionMask { NONE, LEFT, TOP, CIRCLE, DIAGONAL, RADIAL }

/** Pichhli clip ka aakhri frame is pal kaise dikhe. Khiskav chaudai / unchai ke hisse me. */
data class TransitionPose(
    val alpha: Float = 1f, val shiftX: Float = 0f, val shiftY: Float = 0f, val scale: Float = 1f,
    val mask: TransitionMask = TransitionMask.NONE,
    /** Mask kitna aage badha (0..1). */
    val cut: Float = 0f,
    /** Upar rang ka parda (kala, ya `white` ho to safed). */
    val cover: Float = 0f, val white: Boolean = false,
)

/**
 * Transition nayi clip ke shuru me chalta hai: pichhli clip ka aakhri frame uske upar se hatta hai.
 * Isliye kul lambai, text aur aawaz ka samay nahi badalta. Desktop render ffmpeg `xfade` se,
 * preview aur Android render isi ganit se.
 */
object Transitions {
    val IDS = listOf("", "dissolve", "fade", "fadewhite", "wipeup", "wipe", "diagonal", "circle", "radial", "slide", "slideup", "zoom")
    const val SECONDS = 0.5
    const val MIN_SECONDS = 0.2
    const val MAX_SECONDS = 2.0

    /** Is clip par transition kitni der; 0 = nahi. Clip ki aadhi lambai se zyada nahi. */
    fun seconds(c: Clip) = seconds(c.transition, c.transitionSeconds, c.duration)
    fun seconds(id: String, wanted: Double, duration: Double) =
        if (id in IDS && id.isNotEmpty()) minOf(wanted.coerceIn(MIN_SECONDS, MAX_SECONDS), duration / 2) else 0.0

    /** `p` = 0 (shuru) .. 1 (khatam). */
    fun pose(id: String, p: Float): TransitionPose = when (id) {
        "dissolve" -> TransitionPose(alpha = 1 - p)
        "fade", "fadewhite" -> (id == "fadewhite").let { white ->
            if (p < .5f) TransitionPose(cover = 2 * p, white = white) else TransitionPose(alpha = 0f, cover = 2 - 2 * p, white = white)
        }
        "wipe" -> TransitionPose(mask = TransitionMask.LEFT, cut = p)
        "wipeup" -> TransitionPose(mask = TransitionMask.TOP, cut = p)
        "circle" -> TransitionPose(mask = TransitionMask.CIRCLE, cut = p)
        "diagonal" -> TransitionPose(mask = TransitionMask.DIAGONAL, cut = p)
        "radial" -> TransitionPose(mask = TransitionMask.RADIAL, cut = p)
        "slide" -> TransitionPose(shiftX = -p)
        "slideup" -> TransitionPose(shiftY = -p)
        // xfade `zoomin` jaisa: pehle aadhe me bas zoom, phir nayi clip ubharti hai
        "zoom" -> TransitionPose(alpha = ((1 - p) / .47f).coerceIn(0f, 1f), scale = 1 + 3 * p)
        else -> TransitionPose(alpha = 0f)
    }

    /** Pichhle frame ka dikhne wala hissa: bahubhuj [x0,y0,x1,y1,...]; null = poora. */
    fun region(pose: TransitionPose, w: Float, h: Float): FloatArray? {
        val p = pose.cut.coerceIn(0f, 1f)
        val cx = w / 2; val cy = h / 2
        val far = w + h
        fun around(radius: Float, from: Float, to: Float, out: MutableList<Float>) {
            for (i in 0..STEPS) {
                val a = (from + (to - from) * i / STEPS) * 2 * PI
                out.add(cx + radius * sin(a).toFloat()); out.add(cy - radius * cos(a).toFloat())   // 12 baje se ghadi ki disha
            }
        }
        return when (pose.mask) {
            TransitionMask.NONE -> null
            TransitionMask.LEFT -> floatArrayOf(0f, 0f, w * (1 - p), 0f, w * (1 - p), h, 0f, h)
            TransitionMask.TOP -> floatArrayOf(0f, 0f, w, 0f, w, h * (1 - p), 0f, h * (1 - p))
            // nayi clip upar-baayen kone se: x/w + y/h < 2p
            TransitionMask.DIAGONAL -> if (p <= .5f) floatArrayOf(2 * p * w, 0f, w, 0f, w, h, 0f, h, 0f, 2 * p * h)
                else (2 * p - 1).let { q -> floatArrayOf(w, q * h, w, h, q * w, h) }
            // beech se badhta gol chhed: bahar ka ghera seedha, andar ka ulta
            TransitionMask.CIRCLE -> mutableListOf<Float>().also { around(far, 0f, 1f, it); around(p * hypot(cx, cy), 1f, 0f, it) }.toFloatArray()
            TransitionMask.RADIAL -> mutableListOf(cx, cy).also { around(far, p, 1f, it) }.toFloatArray()
        }
    }

    private const val STEPS = 64
}
