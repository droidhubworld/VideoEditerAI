package org.droidhubworld.timeline.model

import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

/** Caption ka ek pal: `dx`/`dy` akshar ke naap me, `turn` degree, `glow` 0..1. Poora caption apne beech se hilta hai. */
data class CaptionPose(val alpha: Float = 1f, val scale: Float = 1f, val dx: Float = 0f, val dy: Float = 0f, val turn: Float = 0f, val glow: Float = 0f) {
    val still get() = this == REST
    companion object { val REST = CaptionPose() }
}

/**
 * Captions ka aana, jaana aur chalte rehna. Sutra sirf yahan: preview aur phone ka export `pose` lete hain, makereel.py ko
 * reel.json me `table` milti hai (`ReelAdapter`), taaki wahan dobara na likhna pade.
 */
object CaptionAnim {
    val IN = listOf("fade", "pop", "slide", "bounce", "zoom")
    val OUT = listOf("fade", "pop", "slide", "zoom")
    val LOOP = listOf("pulse", "shake", "wave", "glow")
    /** Table ki kitni rekhayen. */
    const val STEPS = 40
    const val OUT_SECONDS = 0.2
    fun inSeconds(id: String) = if (id == "bounce") 0.45 else 0.25
    fun loopSeconds(id: String) = if (id == "wave" || id == "glow") 1.2 else 1.0

    /** `p` 0 = abhi shuru, 1 = apni jagah. */
    fun enter(id: String, p: Double): CaptionPose {
        val e = 1 - (1 - p).pow(3)
        return when (id) {
            "fade" -> pose(alpha = p)
            "pop" -> pose(alpha = p * 3, scale = .4 + .6 * Ease.at("overshoot", p))
            "slide" -> pose(alpha = e, dy = 1 - e)
            "bounce" -> pose(alpha = p * 4, dy = -1.2 * (1 - Ease.at("bounce", p)))
            "zoom" -> pose(alpha = e, scale = 1 + .6 * (1 - e))
            else -> CaptionPose.REST
        }
    }

    /** `q` 0 = apni jagah, 1 = gaya. */
    fun exit(id: String, q: Double): CaptionPose = when (id) {
        "fade" -> pose(alpha = 1 - q)
        "pop" -> pose(alpha = 1 - q * q, scale = 1 - .6 * q * q)
        "slide" -> pose(alpha = 1 - q, dy = q * q)
        "zoom" -> pose(alpha = 1 - q, scale = 1 + .6 * q)
        else -> CaptionPose.REST
    }

    /** `u` = ek chakkar ka hissa 0..1; shuru aur ant ek jaise. */
    fun loop(id: String, u: Double): CaptionPose {
        fun wave(times: Int, ahead: Double = 0.0) = sin(2 * PI * times * u + ahead)
        return when (id) {
            "pulse" -> pose(scale = 1 + .06 * wave(1))
            "shake" -> pose(dx = .06 * wave(6), dy = .05 * wave(5, 1.0))
            "wave" -> pose(dy = .12 * wave(1), turn = 2 * wave(1, 1.0))
            "glow" -> pose(glow = .5 + .5 * wave(1, -PI / 2))
            else -> CaptionPose.REST
        }
    }

    /** `unit` = jo abhi aaya (shabd ya poori line), `line` = poori line; dono (shuru, khatm). */
    fun pose(style: CaptionStyle, unit: Pair<Double, Double>, line: Pair<Double, Double>, t: Double): CaptionPose {
        if (style.enter.isEmpty() && style.exit.isEmpty() && style.loop.isEmpty()) return CaptionPose.REST
        val coming = minOf(inSeconds(style.enter), (unit.second - unit.first) / 2)
        val going = minOf(OUT_SECONDS, (line.second - line.first) * .4)
        val a = enter(style.enter, ((t - unit.first) / coming).coerceIn(0.0, 1.0))
        val b = exit(style.exit, ((t - line.second + going) / going).coerceIn(0.0, 1.0))
        val c = loop(style.loop, (t - line.first) / loopSeconds(style.loop) % 1.0)
        return CaptionPose(a.alpha * b.alpha, a.scale * b.scale * c.scale, c.dx, a.dy + b.dy + c.dy, c.turn, c.glow)
    }

    /** makereel.py ke liye: har kadam [alpha, scale, dx, dy, turn, glow]; beech me seedhi rekha. */
    fun table(at: (Double) -> CaptionPose): List<List<Double>> = (0..STEPS).map { k ->
        at(k.toDouble() / STEPS).let { listOf(it.alpha, it.scale, it.dx, it.dy, it.turn, it.glow) }.map { kotlin.math.round(it * 10000.0) / 10000 }
    }

    private fun pose(alpha: Double = 1.0, scale: Double = 1.0, dx: Double = 0.0, dy: Double = 0.0, turn: Double = 0.0, glow: Double = 0.0) =
        CaptionPose(alpha.coerceIn(0.0, 1.0).toFloat(), scale.toFloat(), dx.toFloat(), dy.toFloat(), turn.toFloat(), glow.toFloat())
}
