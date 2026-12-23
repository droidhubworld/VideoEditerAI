package org.droidhubworld.timeline.model

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Gaane ke beat (dhamak) dhoondhna: bass ki aawaz me achanak aane wala uchhaal. Samay file ke second me. */
object Beats {
    const val HOP = 0.01          // har itne second ka ek level
    private const val GAP = 0.3   // do beat ke beech kam se kam
    const val SNAP = 0.12         // cut itne second ke andar ho to beat par

    /** Mono PCM tukdon me do; har `HOP` ka bass level banta jata hai (poora PCM yaad me nahi). */
    class Meter(rate: Int) {
        private val size = maxOf(1, (rate * HOP).toInt())
        private val keep = (1.0 - 2 * 3.14159265 * 150 / rate).coerceIn(0.0, 0.999).toFloat()   // ~150 Hz se neeche
        private var low = 0f
        private var sum = 0.0
        private var count = 0
        val levels = ArrayList<Float>()

        fun feed(mono: FloatArray, n: Int) {
            for (i in 0 until n) {
                low = low * keep + mono[i] * (1 - keep)
                sum += (low * low).toDouble()
                if (++count == size) { levels += sqrt(sum / size).toFloat(); sum = 0.0; count = 0 }
            }
        }
    }

    /** `sensitivity` 0..1 (0.5 = aam): zyada par halke beat bhi, kam par sirf zor wale. */
    fun find(levels: List<Float>, sensitivity: Float = 0.5f): List<Double> {
        if (levels.size < 3) return emptyList()
        val k = 1.5f - sensitivity.coerceIn(0f, 1f)
        val loud = FloatArray(levels.size) { ln(1f + 100f * levels[it]) }
        val rise = FloatArray(levels.size) { if (it == 0) 0f else maxOf(0f, loud[it] - loud[it - 1]) }
        val around = (1.0 / HOP).toInt()
        val near = 5
        val out = ArrayList<Double>()
        for (i in rise.indices) {
            val v = rise[i]
            if (v < 0.05f * k) continue
            if ((maxOf(0, i - near)..minOf(rise.lastIndex, i + near)).any { rise[it] > v }) continue
            val from = maxOf(0, i - around); val to = minOf(rise.size, i + around)
            var mean = 0f; for (k in from until to) mean += rise[k]; mean /= (to - from)
            var spread = 0f; for (k in from until to) spread += abs(rise[k] - mean); spread /= (to - from)
            if (v < mean + 2f * k * spread) continue
            val at = i * HOP
            if (out.isEmpty() || at - out.last() >= GAP) out += at
        }
        return out
    }

    /** Aawaz patti ke dikhne wale hisse ke beat, timeline ke second me. */
    fun onTimeline(v: Voice, beats: List<Double>) = beats.filter { it >= v.from && it <= v.from + v.duration }.map { v.start + it - v.from }

    /** `at` ke paas koi beat ho to wahi, warna `at`. */
    fun snap(at: Double, beats: List<Double>) = beats.minByOrNull { abs(it - at) }?.takeIf { abs(it - at) <= SNAP } ?: at

    /** Beat ke beech ke aam gap se BPM; do se kam beat ho to null. */
    fun perMinute(beats: List<Double>): Int? = beats.zipWithNext { a, b -> b - a }.sorted().let { it.getOrNull(it.size / 2) }?.takeIf { it > 0 }?.let { (60 / it).roundToInt() }
}
