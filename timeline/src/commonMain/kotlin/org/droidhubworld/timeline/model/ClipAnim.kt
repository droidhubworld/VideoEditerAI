package org.droidhubworld.timeline.model

/** Ek pal par clip ki harkat: `dx`/`dy` frame ke hisse me. */
data class AnimPose(val alpha: Float = 1f, val scale: Float = 1f, val dx: Float = 0f, val dy: Float = 0f)

/** Clip ke shuru / ant ki harkat. Preview, Android render aur makereel.py ek hi ganit chalate hain. */
object ClipAnim {
    val IDS = listOf("", "fade", "zoom", "left", "right", "up", "down")
    const val SECONDS = 0.5

    fun seconds(duration: Double) = minOf(SECONDS, duration / 2)

    /** `off` 1 = poora bahar, 0 = apni jagah. */
    private fun one(id: String, off: Float) = when (id) {
        "fade" -> AnimPose(alpha = 1f - off)
        "zoom" -> AnimPose(scale = 1f + .4f * off)
        "left" -> AnimPose(dx = -off)
        "right" -> AnimPose(dx = off)
        "up" -> AnimPose(dy = off)
        "down" -> AnimPose(dy = -off)
        else -> AnimPose()
    }

    private fun off(passed: Double, length: Double): Float {
        val left = 1f - (passed / length).toFloat().coerceIn(0f, 1f)
        return left * left
    }

    fun pose(animIn: String, animOut: String, local: Double, duration: Double): AnimPose {
        val length = seconds(duration)
        if (length <= 0.0 || (animIn.isEmpty() && animOut.isEmpty())) return AnimPose()
        val a = one(animIn, off(local, length))
        val b = one(animOut, off(duration - local, length))
        return AnimPose(a.alpha * b.alpha, a.scale * b.scale, a.dx + b.dx, a.dy + b.dy)
    }
}
