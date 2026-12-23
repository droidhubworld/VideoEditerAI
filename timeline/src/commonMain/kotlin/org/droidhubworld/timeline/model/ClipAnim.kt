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
    val IN_OUT = listOf("fade", "zoom", "left", "right", "up", "down", "zoomup", "spin", "swing", "spinfly", "rise", "bounce",
        "leftfade", "rightfade", "upfade", "downfade", "zoomfade", "zoomout", "bigzoom", "shrinkfade", "spinfade", "spincw", "tilt", "tiltl", "swingl", "fall", "lift", "farleft", "farright", "diagfly", "diagfly2", "pop", "grow", "wobble", "shake", "jelly", "heartbeat", "vshake", "rubber", "swirl", "whirl", "slideturnl", "slideturnr", "bounceup", "bouncel", "breeze", "floatup", "sink", "zoomspin", "cornerul", "cornerur", "cornerdl", "cornerdr", "snap", "dive", "thump")
    val COMBO = listOf("c_sway", "c_pulse", "c_float", "c_rock",
        "c_sway2", "c_drift", "c_bob", "c_wave", "c_zoomin", "c_zoomout", "c_tilt", "c_pulse2", "c_heart", "c_shiver", "c_swayx", "c_swayy", "c_circle", "c_spin", "c_breathe", "c_wobble", "c_sweep", "c_swirl")
    /** Reference grid jitni tiles: In 56, Out 41, Combo 22. Jo abhi bane nahi unki ginti (sirf tile chalti hai). */
    val SOON_IN = maxOf(0, 56 - IN_OUT.size)
    val SOON_OUT = maxOf(0, 41 - IN_OUT.size)
    val SOON_COMBO = maxOf(0, 22 - COMBO.size)
    const val SECONDS = 0.5

    /** Kitni der chun sakte hain. */
    val RANGE = 0.2..3.0

    fun seconds(duration: Double, wanted: Double = SECONDS) = minOf(wanted.coerceIn(RANGE), duration / 2)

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
        "leftfade" -> AnimPose(alpha = 1f - off, dx = -0.5f*off)
        "rightfade" -> AnimPose(alpha = 1f - off, dx = 0.5f*off)
        "upfade" -> AnimPose(alpha = 1f - off, dy = 0.5f*off)
        "downfade" -> AnimPose(alpha = 1f - off, dy = -0.5f*off)
        "zoomfade" -> AnimPose(alpha = 1f - off, scale = (1f+0.4f*off))
        "zoomout" -> AnimPose(scale = (1f-0.4f*off))
        "bigzoom" -> AnimPose(alpha = 1f - off, scale = (1f+1.2f*off))
        "shrinkfade" -> AnimPose(alpha = 1f - off, scale = (1f-0.5f*off))
        "spinfade" -> AnimPose(alpha = 1f - off, turn = -180f*off)
        "spincw" -> AnimPose(scale = (1f-0.5f*off), turn = 360f*off)
        "tilt" -> AnimPose(alpha = 1f - off, turn = 15f*off)
        "tiltl" -> AnimPose(alpha = 1f - off, turn = -15f*off)
        "swingl" -> AnimPose(scale = (1f+0.15f*off), turn = -25f*off)
        "fall" -> AnimPose(dy = 1.0f*off)
        "lift" -> AnimPose(dy = -1.0f*off)
        "farleft" -> AnimPose(dx = -1.2f*off)
        "farright" -> AnimPose(dx = 1.2f*off)
        "diagfly" -> AnimPose(scale = (1f-0.3f*off), dx = off, dy = 0.6f*off)
        "diagfly2" -> AnimPose(scale = (1f-0.3f*off), dx = -off, dy = -0.6f*off)
        "pop" -> AnimPose(alpha = 1f - off, scale = (1f+0.3f*sinf(off*1.5708f)))
        "grow" -> AnimPose(scale = (1f-0.5f*off))
        "wobble" -> AnimPose(turn = 12f*sinf(off*18.85f)*off)
        "shake" -> AnimPose(dx = 0.04f*sinf(off*37f)*off)
        "jelly" -> AnimPose(scale = (1f+0.2f*sinf(off*18.85f)*off))
        "heartbeat" -> AnimPose(scale = (1f+0.15f*sinf(off*12.566f)*off))
        "vshake" -> AnimPose(dy = 0.04f*sinf(off*31f)*off)
        "rubber" -> AnimPose(scale = (1f+0.3f*sinf(off*9.42f)*off), dx = 0.02f*sinf(off*25f)*off)
        "swirl" -> AnimPose(alpha = 1f - off, scale = (1f-0.5f*off), turn = -540f*off)
        "whirl" -> AnimPose(scale = (1f-0.5f*off), turn = 720f*off)
        "slideturnl" -> AnimPose(dx = -0.6f*off, turn = -20f*off)
        "slideturnr" -> AnimPose(dx = 0.6f*off, turn = 20f*off)
        "bounceup" -> AnimPose(dy = 0.25f*sinf(off*4.712f))
        "bouncel" -> AnimPose(dx = 0.25f*sinf(off*4.712f))
        "breeze" -> AnimPose(alpha = 1f - off, dx = 0.3f*off, dy = 0.1f*sinf(off*6.28f))
        "floatup" -> AnimPose(alpha = 1f - off, scale = (1f+0.1f*off), dy = -0.3f*off)
        "sink" -> AnimPose(alpha = 1f - off, scale = (1f-0.1f*off), dy = 0.3f*off)
        "zoomspin" -> AnimPose(alpha = 1f - off, scale = (1f+0.6f*off), turn = 90f*off)
        "cornerul" -> AnimPose(dx = -off, dy = -off)
        "cornerur" -> AnimPose(dx = off, dy = -off)
        "cornerdl" -> AnimPose(dx = -off, dy = off)
        "cornerdr" -> AnimPose(dx = off, dy = off)
        "snap" -> AnimPose(scale = (1f+0.12f*off))
        "dive" -> AnimPose(alpha = 1f - off, scale = (1f+0.8f*off), dy = 0.5f*off)
        "thump" -> AnimPose(scale = (1f+0.5f*off*off))
        else -> AnimPose()
    }

    private fun combo(id: String, td: Double): AnimPose = td.toFloat().let { t -> when (id) {
        "c_sway" -> AnimPose(scale = 1.12f, turn = (7 * sin(td * PI)).toFloat())
        "c_pulse" -> AnimPose(scale = (1 + .05 * (1 - kotlin.math.cos(2 * PI * td))).toFloat())
        "c_float" -> AnimPose(scale = 1.08f, dy = (.03 * sin(td * PI * 1.2)).toFloat())
        "c_rock" -> AnimPose(scale = (1.06 + .05 * sin(PI * td)).toFloat(), turn = (4 * sin(2 * PI * td)).toFloat())
        "c_sway2" -> AnimPose(scale = 1.15f, turn = 10f*sinf(t*PIF*1.5f))
        "c_drift" -> AnimPose(scale = 1.1f, dx = 0.02f*sinf(t*PIF*0.8f))
        "c_bob" -> AnimPose(scale = 1.06f, dy = 0.03f*sinf(t*6.28f))
        "c_wave" -> AnimPose(scale = 1.08f, dy = 0.015f*sinf(t*3.14f), turn = 3f*sinf(t*6.28f))
        "c_zoomin" -> AnimPose(scale = (1f+0.04f*t))
        "c_zoomout" -> AnimPose(scale = (1.2f-0.04f*t))
        "c_tilt" -> AnimPose(scale = 1.1f, turn = 5f*sinf(t*PIF*0.5f))
        "c_pulse2" -> AnimPose(scale = (1f+0.04f*(1f-cosf(4f*PIF*t))))
        "c_heart" -> AnimPose(scale = (1f+0.06f*absf(sinf(t*6.28f))))
        "c_shiver" -> AnimPose(scale = 1.05f, dx = 0.006f*sinf(t*80f), dy = 0.006f*sinf(t*67f))
        "c_swayx" -> AnimPose(scale = 1.12f, dx = 0.03f*sinf(t*PIF))
        "c_swayy" -> AnimPose(scale = 1.12f, dy = 0.03f*sinf(t*PIF))
        "c_circle" -> AnimPose(scale = 1.1f, dx = 0.02f*cosf(t*6.28f), dy = 0.02f*sinf(t*6.28f))
        "c_spin" -> AnimPose(scale = 1.3f, turn = 12f*t)
        "c_breathe" -> AnimPose(scale = (1.05f+0.04f*sinf(t*3.14f)))
        "c_wobble" -> AnimPose(scale = 1.1f, turn = 6f*sinf(t*12.566f))
        "c_sweep" -> AnimPose(scale = 1.15f, dx = 0.05f*sinf(t*PIF*0.6f))
        "c_swirl" -> AnimPose(scale = 1.1f, dx = 0.02f*cosf(t*PIF), turn = 8f*sinf(t*PIF))
        else -> AnimPose()
    } }

    private fun off(passed: Double, length: Double): Float {
        val left = 1f - (passed / length).toFloat().coerceIn(0f, 1f)
        return left * left
    }

    fun pose(animIn: String, animOut: String, local: Double, duration: Double, wanted: Double = SECONDS): AnimPose {
        if (animIn.startsWith("c_")) return combo(animIn, local)
        val length = seconds(duration, wanted)
        if (length <= 0.0 || (animIn.isEmpty() && animOut.isEmpty())) return AnimPose()
        val a = one(animIn, off(local, length))
        val b = one(animOut, off(duration - local, length))
        return AnimPose(a.alpha * b.alpha, a.scale * b.scale, a.dx + b.dx, a.dy + b.dy, a.turn + b.turn)
    }

    private const val PIF = PI.toFloat()
    private fun sinf(x: Float) = sin(x.toDouble()).toFloat()
    private fun cosf(x: Float) = kotlin.math.cos(x.toDouble()).toFloat()
    private fun absf(x: Float) = kotlin.math.abs(x)
}
