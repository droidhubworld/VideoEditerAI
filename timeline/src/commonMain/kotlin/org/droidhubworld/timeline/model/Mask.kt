package org.droidhubworld.timeline.model

import kotlin.math.*

/** Tasveer ka kaun sa hissa dikhe. `x`,`y` beech (tasveer ka hissa 0..1); `w`,`h` naap (chhoti bhuja ka guna);
 * `turn` degree; `feather` 0..1 naram kinara; `reverse` = ulta. String: "shape:x,y,w,h,turn,feather,reverse". */
data class Mask(val shape: String, val x: Double = .5, val y: Double = .5, val w: Double = .6, val h: Double = .6,
                val turn: Double = 0.0, val feather: Double = 0.0, val reverse: Boolean = false) {

    fun write() = "$shape:${r(x)},${r(y)},${r(w)},${r(h)},${r(turn)},${r(feather)},${if (reverse) 1 else 0}"

    /** Aakar ke kone, ikaai naap me (-1..1); line aur mirror dono taraf bahut door tak. */
    fun unit(): List<Pair<Double, Double>> {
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
        return unit().map { (ux, uy) ->
            val px = ux * w * m / 2; val py = uy * h * m / 2
            x * width + px * c - py * s to y * height + px * s + py * c
        }
    }

    /** Har pixel ka alpha 0..255 (kinare se doori par). */
    fun alphas(width: Int, height: Int): IntArray {
        val p = points(width.toDouble(), height.toDouble())
        val soft = max(.75, feather * min(width, height) * .25)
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
            val v = (.5 - d / (2 * soft)).coerceIn(0.0, 1.0)
            out[j * width + i] = ((if (reverse) 1 - v else v) * 255).roundToInt()
        }
        return out
    }

    companion object {
        val SHAPES = listOf("line", "mirror", "circle", "rectangle", "rounded", "heart", "star", "diamond", "triangle", "hexagon", "cross", "flower")
        private fun r(v: Double) = round(v * 10000) / 10000

        /** Aakar chunte hi shuru ka naap. */
        fun start(shape: String) = Mask(shape, w = .6, h = if (shape == "mirror") .4 else .6)

        fun parse(text: String): Mask? {
            val shape = text.substringBefore(':')
            val n = text.substringAfter(':', "").split(',').mapNotNull(String::toDoubleOrNull)
            return if (shape !in SHAPES || n.size < 7) null else Mask(shape, n[0], n[1], n[2], n[3], n[4], n[5], n[6] > 0)
        }
    }
}
