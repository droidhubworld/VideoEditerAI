package org.droidhubworld.timeline.model

import kotlin.math.*

/** Tasveer ka kaun sa hissa dikhe. `x`,`y` beech (tasveer ka hissa 0..1); `w`,`h` naap (chhoti bhuja ka guna);
 * `turn` degree; `feather` 0..1 naram kinara; `reverse` = ulta; `round` 0..1 kone kitne gol (sirf `CORNERS` wale aakar).
 * Apna aakar (Pen): `shape` me hi bindu, "pen~<u>x<v>_<u>x<v>..", ikaai naap me; isliye khiskana, ghumana, keyframe aur export sab wahi chalte hain. 3 se kam bindu = abhi poori tasveer.
 * String: "shape:x,y,w,h,turn,feather,reverse[,round]"; `round` sirf tab jab apne aakar ke shuru wale maan se alag ho. */
data class Mask(val shape: String, val x: Double = .5, val y: Double = .5, val w: Double = .6, val h: Double = .6,
                val turn: Double = 0.0, val feather: Double = 0.0, val reverse: Boolean = false, val round: Double = corner(shape)) {

    fun write() = "$shape:${r(x)},${r(y)},${r(w)},${r(h)},${r(turn)},${r(feather)},${if (reverse) 1 else 0}" + if (round == corner(shape)) "" else ",${r(round)}"

    /** Doosra aakar, baaki sab wahi; kone badle hue na hon to naye aakar ke apne. */
    fun to(id: String) = copy(shape = id, round = if (round == corner(shape)) corner(id) else round)

    /** Aakar ke kone, ikaai naap me (-1..1); line aur mirror dono taraf bahut door tak. */
    fun unit() = if (pen) nodes.takeIf { it.size > 2 }?.let { rounded(it) }.orEmpty() else if (shape !in CORNERS || round == corner(shape)) sharp() else rounded(sharp0())

    val pen get() = shape.startsWith(PEN)
    /** Pen ke bindu, ikaai naap me. */
    val nodes: List<Pair<Double, Double>> by lazy { if (!pen) emptyList() else shape.substring(PEN.length).split('_').mapNotNull { p -> val u = p.substringBefore('x').toDoubleOrNull(); val v = p.substringAfter('x', "").toDoubleOrNull(); if (u == null || v == null) null else u to v } }
    /** Tasveer ke pixel me Pen ke bindu (gol kiye bina), aur ulta: pixel -> ikaai naap. */
    fun nodesAt(width: Double, height: Double) = nodes.map { (u, v) -> place(u, v, width, height) }
    fun nodeOf(px: Double, py: Double, width: Double, height: Double): Pair<Double, Double> {
        val m = min(width, height); val a = turn * PI / 180; val dx = px - x * width; val dy = py - y * height
        return (dx * cos(a) + dy * sin(a)) / (max(w, .01) * m / 2) to (dy * cos(a) - dx * sin(a)) / (max(h, .01) * m / 2)
    }
    private fun place(ux: Double, uy: Double, width: Double, height: Double): Pair<Double, Double> {
        val m = min(width, height); val a = turn * PI / 180; val px = ux * w * m / 2; val py = uy * h * m / 2
        return x * width + px * cos(a) - py * sin(a) to y * height + px * sin(a) + py * cos(a)
    }
    /** Naye bindu. `fit` = beech aur naap bhi unhi ke hisaab se (tasveer par kuchh nahi hilta); keyframe hon to nahi, warna baaki keyframe khisak jate. */
    fun with(list: List<Pair<Double, Double>>, width: Double, height: Double, fit: Boolean = true): Mask {
        fun named(l: List<Pair<Double, Double>>) = PEN + l.joinToString("_") { "${r(it.first)}x${r(it.second)}" }
        val u0 = list.minOfOrNull { it.first } ?: 0.0; val u1 = list.maxOfOrNull { it.first } ?: 0.0; val v0 = list.minOfOrNull { it.second } ?: 0.0; val v1 = list.maxOfOrNull { it.second } ?: 0.0
        val sx = (u1 - u0) / 2; val sy = (v1 - v0) / 2
        if (!fit || list.size < 3 || sx * w < .02 || sy * h < .02) return copy(shape = named(list))
        val mu = (u0 + u1) / 2; val mv = (v0 + v1) / 2; val (cx, cy) = place(mu, mv, width, height)
        return copy(shape = named(list.map { (it.first - mu) / sx to (it.second - mv) / sy }), x = cx / width, y = cy / height, w = w * sx, h = h * sy)
    }

    private fun sharp0() = if (shape == "rounded") copy(shape = "rectangle").sharp() else sharp()

    /** Har kona gol: ek kone se katne wali lambai = `round` x (paas ki chhoti bhuja ka aadha). Asli naap me, taaki lambe dabbe ke kone bhi gol rahein, andakaar nahi. */
    private fun rounded(p: List<Pair<Double, Double>>): List<Pair<Double, Double>> {
        if (round <= 0 || w < TINY || h < TINY) return p
        val q = p.map { it.first * w to it.second * h }
        return q.indices.flatMap { i ->
            val (px, py) = q[i]; val (ax, ay) = q[(i + q.size - 1) % q.size]; val (bx, by) = q[(i + 1) % q.size]
            val la = hypot(ax - px, ay - py).coerceAtLeast(TINY); val lb = hypot(bx - px, by - py).coerceAtLeast(TINY)
            val cut = round.coerceAtMost(1.0) * min(la, lb) / 2
            val sx = px + (ax - px) / la * cut; val sy = py + (ay - py) / la * cut
            val ex = px + (bx - px) / lb * cut; val ey = py + (by - py) / lb * cut
            // kone ka aadha kon -> gol chaap (rational bezier)
            val weight = sqrt(((1 - ((ax - px) * (bx - px) + (ay - py) * (by - py)) / (la * lb)) / 2).coerceIn(0.0, 1.0))
            (0..8).map { k ->
                val s = k / 8.0; val a = (1 - s) * (1 - s); val b = 2 * weight * s * (1 - s); val c = s * s; val all = a + b + c
                (a * sx + b * px + c * ex) / all / w to (a * sy + b * py + c * ey) / all / h
            }
        }
    }

    private fun sharp(): List<Pair<Double, Double>> {
        fun ring(n: Int, start: Double = -PI / 2, radius: (Int) -> Double = { 1.0 }) =
            (0 until n).map { val a = start + 2 * PI * it / n; cos(a) * radius(it) to sin(a) * radius(it) }
        return when (shape) {
            "line" -> listOf(-50.0 to -50.0, 50.0 to -50.0, 50.0 to 0.0, -50.0 to 0.0)
            "mirror" -> listOf(-50.0 to -1.0, 50.0 to -1.0, 50.0 to 1.0, -50.0 to 1.0)
            "circle" -> ring(48)
            "rectangle" -> listOf(-1.0 to -1.0, 1.0 to -1.0, 1.0 to 1.0, -1.0 to 1.0)
            "rounded" -> listOf(Triple(.65, -.65, -90), Triple(.65, .65, 0), Triple(-.65, .65, 90), Triple(-.65, -.65, 180)).flatMap { (cx, cy, from) ->
                (0..6).map { val a = (from + it * 15) * PI / 180; cx + .35 * cos(a) to cy + .35 * sin(a) }
            }
            "heart" -> (0 until 48).map {
                val t = 2 * PI * it / 48
                16 * sin(t).pow(3) / 17 to -(13 * cos(t) - 5 * cos(2 * t) - 2 * cos(3 * t) - cos(4 * t) + 2.5) / 15
            }
            "star" -> ring(10) { if (it % 2 == 0) 1.0 else .45 }
            "diamond" -> ring(4)
            "triangle" -> ring(3)
            "hexagon" -> ring(6, 0.0)
            "cross" -> listOf(-.35 to -1.0, .35 to -1.0, .35 to -.35, 1.0 to -.35, 1.0 to .35, .35 to .35, .35 to 1.0, -.35 to 1.0, -.35 to .35, -1.0 to .35, -1.0 to -.35, -.35 to -.35)
            "flower" -> (0 until 60).map { val a = 2 * PI * it / 60; val d = .72 + .28 * cos(6 * a); cos(a) * d to sin(a) * d }
            else -> emptyList()
        }
    }

    /** Kone tasveer ke pixel me. */
    fun points(width: Double, height: Double): List<Pair<Double, Double>> {
        val m = min(width, height)
        val a = turn * PI / 180; val c = cos(a); val s = sin(a)
        // patti / aadhe parde ki lambai naap se nahi badalti
        val w = if (shape in OPEN) .6 else w; val h = if (shape == "line") .6 else h
        return unit().map { (ux, uy) ->
            val px = ux * w * m / 2; val py = uy * h * m / 2
            x * width + px * c - py * s to y * height + px * s + py * c
        }
    }

    /** Beech se kinare tak sabse chhoti doori, tasveer ki chhoti bhuja ka hissa; `null` = ek taraf khatm hi nahi hota (line). */
    val half: Double? get() = when (shape) { "line" -> null; "mirror" -> h / 2; else -> min(w, h) / 2 }

    /** Har pixel ka alpha 0..255 (kinare se doori par). Naap 0 = poora band (`reverse` me poora khula). */
    fun alphas(width: Int, height: Int): IntArray {
        val p = points(width.toDouble(), height.toDouble())
        // chhote aakar me naram kinara bhi chhota, warna 0 par bhi beech me halki patti bachti hai
        val room = half?.let { it * min(width, height) } ?: Double.MAX_VALUE
        val soft = max(.75, min(feather * min(width, height) * .25, 2 * room))
        val full = min(1.0, 2 * room)   // ek pixel se patla: utna hi halka
        val out = IntArray(width * height)
        if (p.isEmpty()) return out.also { it.fill(255) }
        for (j in 0 until height) for (i in 0 until width) {
            val px = i + .5; val py = j + .5
            var inside = false
            var best = Double.MAX_VALUE
            var k = p.size - 1
            for (n in p.indices) {
                val (x1, y1) = p[k]; val (x2, y2) = p[n]
                if ((y1 > py) != (y2 > py) && px < (x2 - x1) * (py - y1) / (y2 - y1) + x1) inside = !inside
                val ex = x2 - x1; val ey = y2 - y1
                val u = (((px - x1) * ex + (py - y1) * ey) / max(1e-9, ex * ex + ey * ey)).coerceIn(0.0, 1.0)
                val dx = px - x1 - u * ex; val dy = py - y1 - u * ey
                best = min(best, dx * dx + dy * dy)
                k = n
            }
            val d = if (inside) -sqrt(best) else sqrt(best)
            val v = (.5 - d / (2 * soft)).coerceIn(0.0, 1.0) * full
            out[j * width + i] = ((if (reverse) 1 - v else v) * 255).roundToInt()
        }
        return out
    }

    companion object {
        val SHAPES = listOf("line", "mirror", "circle", "rectangle", "rounded", "heart", "star", "diamond", "triangle", "hexagon", "cross", "flower")
        /** Jinke kone gol ho sakte hain. */
        val CORNERS = setOf("rectangle", "rounded", "diamond", "triangle", "hexagon", "star", "cross")
        const val PEN = "pen~"
        /** Kone gol ho sakte hain? */
        fun bends(shape: String) = shape in CORNERS || shape.startsWith(PEN)
        private val OPEN = setOf("line", "mirror")
        private const val TINY = 1e-6
        /** Aakar ka apna `round`. */
        fun corner(shape: String) = if (shape == "rounded") .35 else 0.0
        private fun r(v: Double) = round(v * 10000) / 10000

        /** Aakar chunte hi shuru ka naap. */
        fun start(shape: String) = Mask(shape, w = .6, h = if (shape == "mirror") .4 else .6)

        fun parse(text: String): Mask? {
            val shape = text.substringBefore(':')
            val n = text.substringAfter(':', "").substringBefore('|').split(',').mapNotNull(String::toDoubleOrNull)
            return if (shape !in SHAPES && !shape.startsWith(PEN) || n.size < 7) null else Mask(shape, n[0], n[1], n[2], n[3], n[4], n[5], n[6] > 0, n.getOrNull(7)?.coerceIn(0.0, 1.0) ?: corner(shape))
        }
    }
}
