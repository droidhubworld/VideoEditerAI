package org.droidhubworld.timeline.model

import kotlin.math.PI
import kotlin.math.sin

/** Ek pal par clip ki harkat: `dx`/`dy` frame ke hisse me, `turn` degree (ghadi ki disha). */
data class AnimPose(val alpha: Float = 1f, val scale: Float = 1f, val dx: Float = 0f, val dy: Float = 0f, val turn: Float = 0f)

/**
 * Clip ke shuru / ant ki harkat, aur Combo (poori clip par). Preview aur Android render yahi ganit chalate hain;
 * makereel.py me iski nakal hai. Combo ki id `c_` se shuru hoti hai aur `animIn` me rahti hai.
 */
object ClipAnim {
    val IN_OUT = listOf("fade", "zoom", "left", "right", "up", "down", "zoomup", "spin", "swing", "spinfly", "rise", "bounce")
    val COMBO = listOf("c_sway", "c_pulse", "c_float", "c_rock")
    /** Reference grid jitni tiles: In 56, Out 41, Combo 22. Jo abhi bane nahi unki ginti (sirf tile chalti hai). */
    val SOON_IN = 56 - IN_OUT.size
    val SOON_OUT = 41 - IN_OUT.size
    val SOON_COMBO = 22 - COMBO.size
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
        "zoomup" -> AnimPose(alpha = 1f - off, scale = 1f - .5f * off)
        "spin" -> AnimPose(scale = 1f - .5f * off, turn = -360f * off)
        "swing" -> AnimPose(scale = 1f + .15f * off, turn = 25f * off)
        "spinfly" -> AnimPose(scale = 1f - .3f * off, dx = off, turn = 60f * off)
        "rise" -> AnimPose(alpha = 1f - off, dy = .5f * off)
        "bounce" -> AnimPose(scale = 1f + .25f * sin(off * (PI * 1.5).toFloat()))
        else -> AnimPose()
    }

    private fun combo(id: String, t: Double): AnimPose = when (id) {
        "c_sway" -> AnimPose(scale = 1.12f, turn = (7 * sin(t * PI)).toFloat())
        "c_pulse" -> AnimPose(scale = (1 + .05 * (1 - kotlin.math.cos(2 * PI * t))).toFloat())
        "c_float" -> AnimPose(scale = 1.08f, dy = (.03 * sin(t * PI * 1.2)).toFloat())
        "c_rock" -> AnimPose(scale = (1.06 + .05 * sin(PI * t)).toFloat(), turn = (4 * sin(2 * PI * t)).toFloat())
        else -> AnimPose()
    }

    private fun off(passed: Double, length: Double): Float {
        val left = 1f - (passed / length).toFloat().coerceIn(0f, 1f)
        return left * left
    }

    fun pose(animIn: String, animOut: String, local: Double, duration: Double): AnimPose {
        if (animIn.startsWith("c_")) return combo(animIn, local)
        val length = seconds(duration)
        if (length <= 0.0 || (animIn.isEmpty() && animOut.isEmpty())) return AnimPose()
        val a = one(animIn, off(local, length))
        val b = one(animOut, off(duration - local, length))
        return AnimPose(a.alpha * b.alpha, a.scale * b.scale, a.dx + b.dx, a.dy + b.dy, a.turn + b.turn)
    }
}
