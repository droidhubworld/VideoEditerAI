package org.droidhubworld.timeline.model

import kotlin.math.*

/** Tedhi tasveer ka jhukav: kinaron (kshitij, deewar) ki dishaon me se jo 0° / 90° ke paas sabse zyada ho. */
object AutoLevel {
    const val MOST = 15.0

    /** `light` = w*h chamak (0..1). Seedha karne ke liye tasveer kitne degree ghumani hai; pata na chale to null. */
    fun turn(light: FloatArray, w: Int, h: Int): Double? {
        val bins = 121; val half = bins / 2; val step = MOST / half
        val count = DoubleArray(bins); var total = 0.0
        for (y in 1 until h - 1) for (x in 1 until w - 1) {
            fun p(dx: Int, dy: Int) = light[(y + dy) * w + x + dx]
            val gx = (p(1, -1) + 2 * p(1, 0) + p(1, 1) - p(-1, -1) - 2 * p(-1, 0) - p(-1, 1)).toDouble()
            val gy = (p(-1, 1) + 2 * p(0, 1) + p(1, 1) - p(-1, -1) - 2 * p(0, -1) - p(1, -1)).toDouble()
            val power = hypot(gx, gy)
            if (power < .25) continue
            total += power
            // kinare ki disha 90° ke khaane me: -45..45
            var a = atan2(gy, gx) * 180 / PI % 90
            if (a > 45) a -= 90; if (a < -45) a += 90
            val k = (a / step).roundToInt() + half
            if (k in 0 until bins) count[k] += power
        }
        if (total <= 0) return null
        val soft = DoubleArray(bins) { k -> (-3..3).sumOf { d -> (count.getOrNull(k + d) ?: 0.0) * exp(-d * d / 4.0) } }
        val best = soft.indices.maxBy { soft[it] }
        // saaf choti na ho (sab taraf barabar) to andaaza na lagao
        if (soft[best] < 3 * soft.average() || soft[best] < total * .03) return null
        val tilt = (best - half) * step
        return if (abs(tilt) < .4) 0.0 else -tilt
    }
}
