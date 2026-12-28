package org.droidhubworld.timeline.model

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Khulne wali animation (In / Out): tasveer hilti nahi, hisson me dikhti / chhupti hai. Har id ka ek hi sutra: `order` batata hai kaunsa hissa
 * kab khulega (0 pehle, 1 aakhir), `soft` = kinara kitna naram. Preview, Android export aur makereel.py (`REVEAL`) yahi maante hain.
 */
object Reveal {
    val IDS = listOf("stepstrip", "typestrip", "wavestrip", "dropstrip", "risestrip", "midstrip", "randstrip", "blinds",
        "crossopen", "eyeopen", "beamopen", "smoothopen", "triplewipe", "scrub", "diamondopen", "dooropen",
        "smoke", "inkysmoke", "inkdrop", "mistspread", "throughclouds",
        "wiperight", "wipeleft", "wipedown", "wipeup", "softright", "softleft")
    /** Dhuaan / syahi wale. */
    val SMOKE = listOf("smoke", "inkysmoke", "inkdrop", "mistspread", "throughclouds")
    /** Mask itna chauda-uncha banta hai, phir tasveer par khinchta hai. */
    const val SIDE = 200
    private const val STRIPS = 10
    private val MIXED = intArrayOf(3, 7, 0, 5, 9, 2, 6, 1, 8, 4)

    private fun soft(id: String) = when (id) { "stepstrip" -> .12f; "typestrip" -> .01f; "midstrip", "randstrip" -> .15f; "blinds" -> .08f; "beamopen" -> .12f
        "smoothopen" -> .35f; "eyeopen" -> .05f; "dooropen" -> .06f; "triplewipe", "scrub" -> .03f
        "smoke" -> .3f; "inkysmoke" -> .12f; "mistspread" -> .4f; "throughclouds" -> .35f; "softright", "softleft" -> .4f; else -> .04f }

    /** Dhuen jaisi lehar, 0..1 (bina random ke, taaki har jagah ek si bane). */
    private fun cloud(u: Float, v: Float) = .5f + (sin(u * 9 + 2.1f * sin(v * 7 + 1)) + sin(v * 11 + 1.7f * sin(u * 8 + 2)) + .5f * sin((u + v) * 19 + 2 * sin(u * 13))) / 5

    private fun order(id: String, u: Float, v: Float): Float {
        val k = (u * STRIPS).toInt().coerceIn(0, STRIPS - 1); val x = abs(2 * u - 1); val y = abs(2 * v - 1)
        return when (id) {
            "stepstrip", "typestrip" -> k / STRIPS.toFloat()
            "wavestrip" -> k / STRIPS.toFloat() * .6f + v * .4f
            "dropstrip" -> if (k % 2 == 0) v else 1 - v
            "risestrip" -> k / STRIPS.toFloat() * .5f + (1 - v) * .5f
            "midstrip" -> abs(2 * k + 1 - STRIPS) / STRIPS.toFloat()
            "randstrip" -> MIXED[k] / STRIPS.toFloat()
            "blinds" -> v * 8 % 1f
            "crossopen" -> minOf(x, y)
            "eyeopen" -> y * .7f + x * x * .3f
            "beamopen" -> x
            "smoothopen" -> hypot(x, y) / 1.4142f
            "triplewipe" -> (v * 3).toInt().coerceAtMost(2).let { b -> b * .15f + (if (b == 1) 1 - u else u) * .7f }
            "scrub" -> (v * 6).toInt().coerceAtMost(5).let { b -> (b + (if (b % 2 == 1) 1 - u else u)) / 6f }
            "diamondopen" -> (x + y) / 2
            "smoke" -> .75f * cloud(u, v) + .25f * (1 - v)
            "inkysmoke" -> .55f * hypot(x, y) / 1.4142f + .45f * cloud(u, v)
            "inkdrop" -> .8f * hypot(u - .5f, v - .35f) / .8201f + .2f * cloud(u, v)
            "mistspread" -> .7f * u + .3f * cloud(u, v)
            "wiperight", "softright" -> u
            "wipeleft", "softleft" -> 1 - u
            "wipedown" -> v
            "wipeup" -> 1 - v
            "throughclouds" -> .6f * x + .4f * cloud(u, v)
            else -> y
        }
    }
    private val orders = IDS.associateWith { id -> lazy { FloatArray(SIDE * SIDE) { order(id, (it % SIDE + .5f) / SIDE, (it / SIDE + .5f) / SIDE) } } }

    /** Is pal kaunsi animation kitni khuli (0..1); poori khuli ho to khali. `p` 1/60 ke kadam me, taaki ek hi mask baar-baar na bane. */
    fun at(animIn: String, animOut: String, t: Double, duration: Double, animSeconds: Double = ClipAnim.SECONDS): List<Pair<String, Float>> {
        if (animIn !in IDS && animOut !in IDS) return emptyList()
        val long = ClipAnim.seconds(duration, animSeconds).coerceAtLeast(.01); val steps = (long * 60).toInt().coerceAtLeast(1)
        fun step(x: Double) = (x / long * steps).toInt().coerceIn(0, steps) / steps.toFloat()
        return listOfNotNull(if (animIn in IDS && t < long) animIn to step(t) else null, if (animOut in IDS && duration - t < long) animOut to step(duration - t) else null)
    }

    /** `SIDE` x `SIDE`, 0..255. */
    fun alphas(now: List<Pair<String, Float>>): IntArray {
        val all = now.map { orders.getValue(it.first).value }
        return IntArray(SIDE * SIDE) { i ->
            var a = 1f
            now.forEachIndexed { n, (id, p) -> val s = soft(id); a *= ((p * (1 + s) - all[n][i]) / s).coerceIn(0f, 1f) }
            (a * 255 + .5f).toInt()
        }
    }
}
