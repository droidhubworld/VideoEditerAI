package org.droidhubworld.timeline.model

import kotlin.math.*

/** Tasveer me ek nishaan ka peechha: pehle frame ka tukda har agle frame me dhoondho. Sab naap 0..1 (tasveer ke hisse) me. */
object Track {
    class Gray(val px: FloatArray, val w: Int, val h: Int) {
        fun at(x: Double, y: Double): Float {
            val a = x.coerceIn(0.0, w - 1.001); val b = y.coerceIn(0.0, h - 1.001); val i = a.toInt(); val j = b.toInt()
            val u = (a - i).toFloat(); val v = (b - j).toFloat(); val k = j * w + i
            return (px[k] * (1 - u) + px[k + 1] * u) * (1 - v) + (px[k + w] * (1 - u) + px[k + w + 1] * u) * v
        }
    }

    private const val SIDE = 15          // tukda SIDE x SIDE bindu
    private const val ENOUGH = .55       // isse kam milta-julta = kho gaya

    class Follower(first: Gray, var x: Double, var y: Double, size: Double = .16) {
        private val step = size * first.w / SIDE   // bindu ke beech pixel
        private val seed = patch(first, x * first.w, y * first.h, 1.0)
        private var now = seed
        /** Shuru se kitna bada hua. */
        var scale = 1.0
            private set
        /** Nishaan saada (ek rang ka) ho to peechha nahi ho sakta. */
        val clear = spread(seed) > .02f

        private fun patch(g: Gray, cx: Double, cy: Double, k: Double) = FloatArray(SIDE * SIDE) { i -> g.at(cx + (i % SIDE - SIDE / 2) * step * k, cy + (i / SIDE - SIDE / 2) * step * k) }
        private fun spread(p: FloatArray): Float { val m = p.average().toFloat(); return sqrt(p.fold(0f) { a, v -> a + (v - m) * (v - m) } / p.size) }
        /** -1..1: chamak badalne se farq nahi. */
        private fun alike(a: FloatArray, b: FloatArray): Double {
            val ma = a.average(); val mb = b.average(); var ab = 0.0; var aa = 1e-9; var bb = 1e-9
            for (i in a.indices) { val p = a[i] - ma; val q = b[i] - mb; ab += p * q; aa += p * p; bb += q * q }
            return ab / sqrt(aa * bb)
        }

        /** Agle frame me nishaan; kho jaye to false (jagah purani hi). */
        fun next(g: Gray): Boolean {
            var bx = x * g.w; var by = y * g.h; var bk = scale; var best = -1.0
            fun look(x: Double, y: Double, k: Double) {
                val p = patch(g, x, y, k)
                // haal ka roop zyada, pehla roop thoda: dheere badalta bhi chale, aur nishaan khiske nahi
                val v = .6 * alike(p, now) + .4 * alike(p, seed) - hypot(x - this.x * g.w, y - this.y * g.h) / g.w * .15
                if (v > best) { best = v; bx = x; by = y; bk = k }
            }
            var reach = g.w * .14; var hop = max(2.0, step * 1.4)
            while (hop >= .5) {
                val cx = bx; val cy = by; val n = ceil(reach / hop).toInt()
                for (j in -n..n) for (i in -n..n) look(cx + i * hop, cy + j * hop, bk)
                reach = hop; hop /= 2
            }
            for (k in listOf(.94, .97, 1.03, 1.06)) look(bx, by, scale * k)
            if (best < ENOUGH || bx < 0 || by < 0 || bx >= g.w || by >= g.h) return false
            x = bx / g.w; y = by / g.h; scale = bk
            val p = patch(g, bx, by, bk)
            now = FloatArray(now.size) { now[it] * .8f + p[it] * .2f }
            return true
        }
    }

    /** `path` = (clip ke andar ka second, frame me jagah x, y, kitna bada). Overlay ke `t` se aage ke keyframe inhi se; pehle wale waise hi. */
    fun keys(o: Overlay, path: List<Spot>, resize: Boolean) = if (path.isEmpty()) o else o.copy(keys = keys(o.keys, path, resize), animIn = "", animOut = "")
    /** Wahi, sirf keyframe ki likhavat par (text ke liye bhi). */
    fun keys(was: String, path: List<Spot>, resize: Boolean): String {
        val first = path.firstOrNull() ?: return was
        val old = Keys.parse(was); val base = Keys.value(old, first.t)
        val list = path.map { p -> base.copy(t = p.t, x = base.x + p.x - first.x, y = base.y + p.y - first.y, scale = base.scale * (if (resize) p.scale / first.scale else 1.0), ease = "") }
        // seedhi rekha par pade keyframe hatao: timeline saaf, chaal wahi
        val slim = list.filterIndexed { i, k -> i == 0 || i == list.lastIndex || run {
            val a = list[i - 1]; val b = list[i + 1]; val p = (k.t - a.t) / (b.t - a.t)
            hypot(a.x + (b.x - a.x) * p - k.x, a.y + (b.y - a.y) * p - k.y) > .0015 || abs(a.scale + (b.scale - a.scale) * p - k.scale) > .004 } }
        return Keys.write(old.filter { it.t < first.t - 1e-6 } + slim)
    }
    class Spot(val t: Double, val x: Double, val y: Double, val scale: Double = 1.0)
}
