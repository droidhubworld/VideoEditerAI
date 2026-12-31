package org.droidhubworld.timeline.model

import kotlin.math.max
import kotlin.math.min

/**
 * AI ka mask chhota (384) banta hai aur kinare par background ki halki lakeer rah jati hai. Tasveer ki apni rekhaon se kinara kaso (rang wala guided filter:
 * gunak chhote naap par, lagte bade par), phir halka andar kheencho. `Tools/cutout.py` ka `refine` yahi ganit.
 */
object MatteEdge {
    const val SIDE = 768
    private const val R = 3; private const val EPS = 4e-4f; private const val LOW = .3f; private const val HIGH = .97f

    /** Har khane ka `2R+1` chauda ausat; kinare par kinare wala hi khana dohrata hai. */
    private fun box(a: FloatArray, w: Int, h: Int): FloatArray {
        val n = 2 * R + 1; val t = FloatArray(a.size); val out = FloatArray(a.size)
        for (y in 0 until h) { val o = y * w; var s = 0f; for (k in -R..R) s += a[o + k.coerceIn(0, w - 1)]
            for (x in 0 until w) { t[o + x] = s / n; s += a[o + min(w - 1, x + R + 1)] - a[o + max(0, x - R)] } }
        for (x in 0 until w) { var s = 0f; for (k in -R..R) s += t[k.coerceIn(0, h - 1) * w + x]
            for (y in 0 until h) { out[y * w + x] = s / n; s += t[min(h - 1, y + R + 1) * w + x] - t[max(0, y - R) * w + x] } }
        return out
    }

    /** `small` = mask jitni tasveer (0xRRGGBB, `w` x `h`), `alpha` 0..1; `big` = wahi tasveer `bw` x `bh` par. Lautata hai bade naap ka alpha 0..255. */
    fun refine(small: IntArray, alpha: FloatArray, w: Int, h: Int, big: IntArray, bw: Int, bh: Int): IntArray {
        val n = w * h; val c = List(3) { k -> FloatArray(n) { (small[it] shr (16 - 8 * k) and 255) / 255f } }
        val m = c.map { box(it, w, h) }; val p = box(alpha, w, h)
        val cov = List(3) { k -> box(FloatArray(n) { c[k][it] * alpha[it] }, w, h) }
        fun pair(i: Int, j: Int) = box(FloatArray(n) { c[i][it] * c[j][it] }, w, h)
        val rr = pair(0, 0); val rg = pair(0, 1); val rb = pair(0, 2); val gg = pair(1, 1); val gb = pair(1, 2); val bb = pair(2, 2)
        val ar = FloatArray(n); val ag = FloatArray(n); val ab = FloatArray(n); val b = FloatArray(n)
        for (i in 0 until n) {
            val x = m[0][i]; val y = m[1][i]; val z = m[2][i]
            val a11 = rr[i] - x * x + EPS; val a12 = rg[i] - x * y; val a13 = rb[i] - x * z; val a22 = gg[i] - y * y + EPS; val a23 = gb[i] - y * z; val a33 = bb[i] - z * z + EPS
            val i11 = a22 * a33 - a23 * a23; val i12 = a13 * a23 - a12 * a33; val i13 = a12 * a23 - a13 * a22; val i22 = a11 * a33 - a13 * a13; val i23 = a12 * a13 - a11 * a23; val i33 = a11 * a22 - a12 * a12
            val det = a11 * i11 + a12 * i12 + a13 * i13; val v1 = cov[0][i] - x * p[i]; val v2 = cov[1][i] - y * p[i]; val v3 = cov[2][i] - z * p[i]
            if (det > 1e-14f) { ar[i] = (i11 * v1 + i12 * v2 + i13 * v3) / det; ag[i] = (i12 * v1 + i22 * v2 + i23 * v3) / det; ab[i] = (i13 * v1 + i23 * v2 + i33 * v3) / det }
            b[i] = p[i] - ar[i] * x - ag[i] * y - ab[i] * z
        }
        val s = listOf(ar, ag, ab, b).map { box(it, w, h) }; val (sr, sg, sb, s0) = s
        val out = IntArray(bw * bh); val lx = IntArray(bw); val fx = FloatArray(bw)
        for (x in 0 until bw) { val u = ((x + .5f) * w / bw - .5f).coerceIn(0f, w - 1f); lx[x] = min(u.toInt(), max(0, w - 2)); fx[x] = u - lx[x] }
        for (y in 0 until bh) { val v = ((y + .5f) * h / bh - .5f).coerceIn(0f, h - 1f); val j = min(v.toInt(), max(0, h - 2)); val g = v - j
            for (x in 0 until bw) { val o = j * w + lx[x]; val f = fx[x]; val k00 = (1 - f) * (1 - g); val k10 = f * (1 - g); val k01 = (1 - f) * g; val k11 = f * g
                fun at(a: FloatArray) = a[o] * k00 + a[o + 1] * k10 + a[o + w] * k01 + a[o + w + 1] * k11
                val q = big[y * bw + x]; val e = at(sr) * (q shr 16 and 255) / 255f + at(sg) * (q shr 8 and 255) / 255f + at(sb) * (q and 255) / 255f + at(s0)
                val r = ((e - LOW) / (HIGH - LOW)).coerceIn(0f, 1f); out[y * bw + x] = (r * r * (3 - 2 * r) * 255 + .5f).toInt() } }
        return out
    }
}
