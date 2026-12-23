package org.droidhubworld.timeline.model

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * "Follow the face": frame insaan ke saath khisakta hai. `Clip.follow` = "file ka naam|second,x,y;..." jahan second source video ka hai
 * (trim, split, speed se kuchh nahi badalna padta) aur x, y tasveer me chehre ki jagah (0..1).
 * File badli (Reverse, Replace) to naam nahi milta aur asar ruk jata hai. makereel.py me yahi likhavat padhi jaati hai.
 */
object Follow {
    class Point(val t: Double, val x: Double, val y: Double)

    /** Chehra frame ke beech se thoda upar. */
    const val HIGH = .1

    private fun name(source: String) = source.substringAfterLast('/').substringAfterLast('\\').replace('|', '_')
    private fun Double.short() = (this * 1000).roundToInt() / 1000.0
    fun write(source: String, points: List<Point>) = if (points.isEmpty()) "" else name(source) + "|" + points.joinToString(";") { "${it.t.short()},${it.x.short()},${it.y.short()}" }

    /** Kata, ghuma, khiska ya chhota kiya clip apni jagah par rehta hai. */
    fun fits(c: Clip) = c.rotate == 0 && c.crop == null && c.place.isEmpty() && c.zoom >= 1

    fun of(c: Clip): List<Point> = if (c.follow.isEmpty() || !fits(c)) emptyList() else read(c.follow, c.source)
    fun read(text: String, source: String): List<Point> = if (text.substringBeforeLast('|') != name(source)) emptyList() else text.substringAfterLast('|').split(';').mapNotNull { p ->
        p.split(',').mapNotNull { it.toDoubleOrNull() }.takeIf { it.size == 3 }?.let { Point(it[0], it[1], it[2]) }
    }

    fun at(points: List<Point>, t: Double): Point {
        val i = points.indexOfFirst { it.t > t }
        if (i < 0) return points.last()
        if (i == 0) return points.first()
        val a = points[i - 1]; val b = points[i]; val p = (t - a.t) / (b.t - a.t)
        return Point(t, a.x + (b.x - a.x) * p, a.y + (b.y - a.y) * p)
    }

    /** `at` ko beech me lane wala pan (0..1). `width`, `height` = frame, `shape` = tasveer ki chaudai / unchai. */
    fun pan(at: Point, shape: Float, width: Float, height: Float, zoom: Double): Pair<Double, Double> {
        val (mw, mh) = Framing.media(width, height, shape)
        fun one(size: Double, frame: Double, v: Double) = if (size - frame < frame * .001) .5 else ((v * size - frame / 2) / (size - frame)).coerceIn(0.0, 1.0)
        return one(mw * zoom, width.toDouble(), at.x) to one(mh * zoom, height.toDouble(), at.y + HIGH * height / (mh * zoom))
    }

    /** Clip is pal (`local` = clip ke andar ka second) jis pan par dikhegi. */
    fun panned(c: Clip, local: Double, shape: Float?, width: Float, height: Float): Clip {
        val points = of(c)
        if (points.isEmpty() || shape == null) return c
        val (x, y) = pan(at(points, TimelineModel.sourceTime(c, local)), shape, width, height, c.zoom)
        return c.copy(panX = x, panY = y)
    }

    /** Insaan ke mask (0..255) me chehre ki jagah: sabse upar wale hisse ka beech. null = koi nahi. */
    fun head(alpha: IntArray, w: Int, h: Int): Pair<Double, Double>? {
        val rows = IntArray(h) { y -> (0 until w).count { alpha[y * w + it] > 127 } }
        if (rows.sum() < w * h / 200) return null
        val solid = maxOf(2, w / 50)
        val top = rows.indexOfFirst { it >= solid }; val bottom = rows.indexOfLast { it >= solid }
        if (top < 0) return null
        val tall = maxOf(2, minOf((bottom - top) * 22 / 100, w / 3))
        var sum = 0.0; var n = 0
        for (y in top..minOf(h - 1, top + tall)) for (x in 0 until w) if (alpha[y * w + x] > 127) { sum += x + .5; n++ }
        return if (n == 0) null else sum / n / w to (top + tall / 2.0) / h
    }

    /** Hilta-dulta raasta -> camera jaisi narm chaal, kam se kam bindu. */
    fun smooth(raw: List<Point>): List<Point> {
        if (raw.size < 3) return raw
        // ek-do galat pal (haath upar) ka asar na ho: pehle beech wala maan, phir ausat
        fun mid(v: (Point) -> Double) = raw.indices.map { i -> raw.subList(maxOf(0, i - 2), minOf(raw.size, i + 3)).map(v).sorted().let { it[it.size / 2] } }
        val mx = mid { it.x }; val my = mid { it.y }
        fun soft(m: List<Double>, i: Int) = raw.indices.filter { abs(raw[it].t - raw[i].t) <= .8 }.map { m[it] }.average()
        val even = raw.indices.map { Point(raw[it].t, soft(mx, it), soft(my, it)) }
        return slim(even, .012)
    }

    /** Seedhi rekha par pade bindu hatao (chhoot `by`). */
    private fun slim(list: List<Point>, by: Double): List<Point> {
        if (list.size < 3) return list
        val ends = listOf(list.first(), list.last())
        val far = (1 until list.lastIndex).maxByOrNull { off(ends, list[it]) }!!
        return if (off(ends, list[far]) <= by) ends else slim(list.subList(0, far + 1), by).dropLast(1) + slim(list.subList(far, list.size), by)
    }
    private fun off(ends: List<Point>, p: Point) = at(ends, p.t).let { hypot(it.x - p.x, it.y - p.y) }
}
