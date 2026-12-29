package org.droidhubworld.timeline.model

import kotlin.math.hypot
import kotlin.math.round

/** Curve ka bindu, 0..1 (x = asli chamak, y = nayi). */
data class Dot(val x: Double, val y: Double)

/** Rang ka pahiya: `x`,`y` kendra se (y neeche, ghera 1); laal upar, wahan se ulti ghadi: peela, hara, cyan, neela, magenta. `lum` -1..1. */
data class Wheel(val x: Double = 0.0, val y: Double = 0.0, val lum: Double = 0.0) {
    /** R, G, B me kitna jude (jod shunya, chamak wahi). */
    fun push() = doubleArrayOf(-y, .5 * y - .8660254 * x, .5 * y + .8660254 * x)
    /** Ghere ke andar rakho. */
    fun held(): Wheel { val d = hypot(x, y); return if (d <= 1) this else copy(x = x / d, y = y / d) }
}

/**
 * Inspector ke Curves aur Wheels. `curves` = sab, laal, hara, neela (khali = seedhi rekha); `mix` = curves kitni asar karein;
 * `wheels` = gehre, beech ke, ujle hisse. Preview, makereel.py aur phone ka export teeno `table` ke ank chalate hain.
 * String: "sab|laal|hara|neela|mix|pahiye", bindu "x:y,x:y", pahiye "x:y:lum;..."; "" = kuchh nahi.
 */
data class Grade(val curves: List<List<Dot>> = List(4) { emptyList() }, val mix: Double = 1.0, val wheels: List<Wheel> = List(3) { Wheel() }) {
    val plain get() = curves.all { it.isEmpty() } && wheels.all { it == Wheel() }

    fun write(): String {
        if (plain) return ""
        return curves.joinToString("|") { c -> c.joinToString(",") { "${r(it.x)}:${r(it.y)}" } } + "|${r(mix)}|" + wheels.joinToString(";") { "${r(it.x)}:${r(it.y)}:${r(it.lum)}" }
    }

    fun withCurve(i: Int, dots: List<Dot>) = copy(curves = curves.mapIndexed { k, c -> if (k == i) dots else c })
    fun withWheel(i: Int, w: Wheel) = copy(wheels = wheels.mapIndexed { k, o -> if (k == i) w.held() else o })

    /** R, G, B: har ek ke `size` ank (0..1), barabar doori par. */
    fun table(size: Int): List<FloatArray> {
        val lines = curves.map(::Line)
        return List(3) { c ->
            FloatArray(size) { i ->
                val x = i / (size - 1.0)
                val curved = lines[c + 1].at(lines[0].at(x))
                val v = x + (curved - x) * mix
                val low = (1 - v) * (1 - v); val high = v * v; val mid = 2 * v * (1 - v)
                val add = listOf(low, mid, high).withIndex().sumOf { (k, w) -> w * (wheels[k].push()[c] + wheels[k].lum) }
                (v + STRONG * add).coerceIn(0.0, 1.0).toFloat()
            }
        }
    }

    /** Bindu se hokar jaati narm rekha jo beech me ulti nahi mudti (monotone cubic). */
    class Line(dots: List<Dot>) {
        private val p = dots.sortedBy { it.x }
        private val slope: DoubleArray

        init {
            val d = p.zipWithNext { a, b -> (b.y - a.y) / maxOf(1e-6, b.x - a.x) }
            slope = DoubleArray(p.size) { i -> if (d.isEmpty()) 0.0 else if (i == 0) d.first() else if (i == p.lastIndex) d.last() else if (d[i - 1] * d[i] <= 0) 0.0 else (d[i - 1] + d[i]) / 2 }
            for (i in d.indices) {
                if (d[i] == 0.0) { slope[i] = 0.0; slope[i + 1] = 0.0; continue }
                val s = hypot(slope[i] / d[i], slope[i + 1] / d[i])
                if (s > 3) { slope[i] *= 3 / s; slope[i + 1] *= 3 / s }
            }
        }

        fun at(x: Double): Double {
            if (p.isEmpty()) return x
            if (x <= p.first().x) return p.first().y
            if (x >= p.last().x) return p.last().y
            val i = p.indexOfLast { it.x <= x }.coerceAtMost(p.lastIndex - 1)
            val w = maxOf(1e-6, p[i + 1].x - p[i].x); val t = (x - p[i].x) / w
            val a = 1 - t
            return ((1 + 2 * t) * a * a * p[i].y + t * a * a * w * slope[i] + t * t * (3 - 2 * t) * p[i + 1].y - t * t * a * w * slope[i + 1]).coerceIn(0.0, 1.0)
        }
    }

    /** Color match: `mine` ke rang `like` jaise (R, G, B 0..1 ek ke baad ek). Har channel me ek hi hisse (5%, 25% ...) ke ank milte hain; sab wali rekha aur pahiye waise hi. */
    fun matched(mine: FloatArray, like: FloatArray): Grade {
        if (mine.size < 30 || like.size < 30) return this
        fun parts(p: FloatArray, c: Int) = FloatArray(p.size / 3) { p[it * 3 + c] }.also { it.sort() }.let { v -> MATCH.map { q -> v[((v.size - 1) * q).toInt()].toDouble() } }
        return copy(curves = curves.mapIndexed { i, old -> if (i == 0) old else {
            val a = parts(mine, i - 1); val b = parts(like, i - 1); val dots = ArrayList<Dot>()
            // bahut paas wale bindu chhodo, aur badlav had me: raat ki tasveer din na ban jaye
            a.indices.forEach { k -> val x = a[k]; val y = x + (b[k] - x).coerceIn(-.35, .35); if (x in .02..0.98 && (dots.isEmpty() || x - dots.last().x > .04)) dots += Dot(x, maxOf(y, dots.lastOrNull()?.y ?: 0.0).coerceIn(0.0, 1.0)) }
            if (dots.isEmpty()) old else listOf(Dot(0.0, minOf(dots.first().y, maxOf(0.0, dots.first().y - dots.first().x)))) + dots + Dot(1.0, maxOf(dots.last().y, minOf(1.0, dots.last().y + 1 - dots.last().x)))
        } })
    }

    companion object {
        private val MATCH = listOf(.05, .2, .4, .6, .8, .95)
        const val MAX_DOTS = 10
        /** Pahiya poora khinchne par rang kitna hile. */
        private const val STRONG = 0.25
        /** Seedhi rekha ke sire: khali curve ko yahin se khinchna shuru. */
        val ENDS = listOf(Dot(0.0, 0.0), Dot(1.0, 1.0))
        private fun r(v: Double) = round(v * 10000) / 10000 + 0.0

        fun parse(text: String): Grade {
            val f = text.split('|')
            if (f.size < 6) return Grade()
            val curves = f.take(4).map { c ->
                c.split(',').mapNotNull { one -> one.split(':').mapNotNull(String::toDoubleOrNull).takeIf { it.size == 2 }?.let { Dot(it[0].coerceIn(0.0, 1.0), it[1].coerceIn(0.0, 1.0)) } }.sortedBy { it.x }.takeIf { it.size >= 2 }.orEmpty()
            }
            val wheels = f[5].split(';').map { one -> one.split(':').mapNotNull(String::toDoubleOrNull).takeIf { it.size == 3 }?.let { Wheel(it[0], it[1], it[2].coerceIn(-1.0, 1.0)).held() } ?: Wheel() }
            return Grade(curves, (f[4].toDoubleOrNull() ?: 1.0).coerceIn(0.0, 1.0), List(3) { wheels.getOrElse(it) { Wheel() } })
        }
    }
}
