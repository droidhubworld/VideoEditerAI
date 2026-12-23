package org.droidhubworld.timeline.model

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor

/**
 * Speed curve: clip ke andar speed badalti hai. `Clip.curve` = preset id ya "c:0:1,0.4:2,1:1" (apni: jagah:speed), aur
 * split ke baad "@0.00000-0.43000" (curve ka kaunsa hissa). Video ke hisse ko `PARTS` barabar tukdon me
 * baant kar har tukde ki ek speed; preview, phone export aur makereel.py teeno yahi tukde maante hain.
 * `Clip.speed` = poore clip ki ausat speed, isliye `duration * speed` = video ka hissa, pehle jaisa.
 */
object SpeedCurve {
    const val PARTS = 32
    const val SLOWEST = 0.1
    const val FASTEST = 10.0
    private const val OWN = "c:"

    /** Shuru se ant tak barabar doori par speed. */
    val PRESETS: Map<String, List<Double>> = linkedMapOf(
        "highlight" to listOf(1.0, 2.5, 3.0, 0.5, 0.4, 0.5, 3.0, 2.5, 1.0),
        "montage" to listOf(1.0, 1.5, 3.5, 1.5, 0.4, 0.5, 1.0, 1.0, 1.0),
        "jumpcut" to listOf(0.5, 0.5, 0.5, 1.0, 4.0, 1.0, 0.5, 0.5, 0.5),
        "flashin" to listOf(3.0, 3.0, 3.0, 2.5, 1.5, 1.0, 1.0, 1.0, 1.0),
        "flashout" to listOf(1.0, 1.0, 1.0, 1.0, 1.5, 2.5, 3.0, 3.0, 3.0),
        "hero" to listOf(3.0, 3.0, 2.0, 0.5, 0.3, 0.5, 2.0, 3.0, 3.0),
        "bullet" to listOf(2.0, 2.0, 2.0, 0.2, 0.2, 0.2, 2.0, 2.0, 2.0),
        "pulse" to listOf(0.5, 2.5, 0.5, 2.5, 0.5, 2.5, 0.5, 2.5, 0.5),
        "slowend" to listOf(2.0, 2.0, 2.0, 1.8, 1.4, 1.0, 0.6, 0.4, 0.4),
    )

    /** Curve ka ek bindu: `u` = jagah (0..1). */
    data class Point(val u: Double, val speed: Double)
    const val MAX_POINTS = 12

    private class Part(val name: String, val points: List<Point>, val from: Double, val to: Double)

    private fun parse(curve: String): Part? {
        if (curve.isEmpty()) return null
        val name = curve.substringBefore('@')
        val points = if (name.startsWith(OWN)) name.removePrefix(OWN).split(',').let { items ->
            // purana roop "c:1.0,3.0,0.4" (sirf speed, barabar doori par) bhi chalta hai
            val old = items.map { it.toDoubleOrNull() }
            if (old.size >= 2 && old.none { it == null }) even(old.map { it!!.coerceIn(SLOWEST, FASTEST) })
            else items.mapNotNull { item ->
                val v = item.split(':').mapNotNull { it.toDoubleOrNull() }
                if (v.size == 2) Point(v[0].coerceIn(0.0, 1.0), v[1].coerceIn(SLOWEST, FASTEST)) else null
            }.sortedBy { it.u }.takeIf { it.size >= 2 }
        }
        else PRESETS[name]?.let(::even)
        val range = curve.substringAfter('@', "").split('-').mapNotNull { it.toDoubleOrNull() }
        return Part(name, points ?: return null, range.getOrElse(0) { 0.0 }, range.getOrElse(1) { 1.0 })
    }

    fun exists(curve: String) = parse(curve) != null
    fun id(curve: String) = curve.substringBefore('@').let { if (it.startsWith(OWN)) "custom" else it }
    private fun even(speeds: List<Double>) = speeds.mapIndexed { i, v -> Point(i / (speeds.size - 1.0), v) }
    private fun cut(v: Double) = (v * 1000).toInt() / 1000.0
    fun custom(points: List<Point>) = OWN + points.joinToString(",") { "${cut(it.u)}:${cut(it.speed)}" }
    /** Customize ke bindu: apni curve ke, warna is curve se liye `count` barabar bindu. */
    fun points(curve: String, count: Int = 5): List<Point> =
        parse(curve)?.takeIf { it.name.startsWith(OWN) }?.points ?: List(count) { Point(it / (count - 1.0), at(curve, it / (count - 1.0))) }

    /** Curve par `u` (0..1) ki speed (do bindu ke beech narm mod). */
    fun at(curve: String, u: Double): Double {
        val p = parse(curve)?.points ?: return 1.0
        val x = u.coerceIn(0.0, 1.0)
        val i = p.indexOfLast { it.u <= x + 1e-9 }.coerceIn(0, p.size - 2)
        val gap = p[i + 1].u - p[i].u
        val k = (1 - cos((if (gap > 0) ((x - p[i].u) / gap).coerceIn(0.0, 1.0) else 1.0) * PI)) / 2
        return p[i].speed + (p[i + 1].speed - p[i].speed) * k
    }

    /** Video ke har barabar tukde ki speed; curve na ho to khali. */
    fun speeds(curve: String): List<Double> {
        val p = parse(curve) ?: return emptyList()
        return List(PARTS) { at(p.name, p.from + (p.to - p.from) * (it + 0.5) / PARTS) }
    }

    /** Ausat speed (poora video / poora samay). */
    fun average(curve: String): Double = speeds(curve).let { v -> if (v.isEmpty()) 1.0 else v.size / v.sumOf { 1 / it } }

    /** Samay ka `x` hissa (0..1) -> video ka kaun sa hissa (0..1). */
    fun source(curve: String, x: Double): Double {
        val v = speeds(curve)
        if (v.isEmpty()) return x
        var left = x.coerceIn(0.0, 1.0) * v.sumOf { 1 / it }
        v.forEachIndexed { i, s ->
            if (left <= 1 / s) return (i + left * s) / v.size
            left -= 1 / s
        }
        return 1.0
    }

    /** `source` ka ulta. */
    fun time(curve: String, u: Double): Double {
        val v = speeds(curve)
        if (v.isEmpty()) return u
        val at = u.coerceIn(0.0, 1.0) * v.size
        val i = floor(at).toInt().coerceAtMost(v.size - 1)
        return (v.take(i).sumOf { 1 / it } + (at - i) / v[i]) / v.sumOf { 1 / it }
    }

    /** Samay ke `x` hisse par chal rahi speed. */
    fun speedAt(curve: String, x: Double): Double {
        val v = speeds(curve)
        return if (v.isEmpty()) 1.0 else v[(source(curve, x) * v.size).toInt().coerceIn(0, v.size - 1)]
    }

    /** Curve ka `u0..u1` hissa (split ke liye). */
    fun slice(curve: String, u0: Double, u1: Double): String {
        val p = parse(curve) ?: return ""
        fun r(v: Double) = (v * 100000).toInt() / 100000.0
        return p.name + "@" + r(p.from + (p.to - p.from) * u0) + "-" + r(p.from + (p.to - p.from) * u1)
    }

    /** Barabar speed wale `count` tukde (desktop preview ke liye): (video me shuru, speed, timeline par lambai). */
    fun pieces(start: Double, speed: Double, duration: Double, curve: String, count: Int = 8): List<Triple<Double, Double, Double>> {
        if (!exists(curve)) return listOf(Triple(start, speed, duration))
        val span = duration * speed
        return (0 until count).map { i ->
            val a = source(curve, i.toDouble() / count); val b = source(curve, (i + 1.0) / count)
            Triple(start + span * a, ((b - a) * span / (duration / count)).coerceIn(SLOWEST, FASTEST), duration / count)
        }
    }
}
