package org.droidhubworld.timeline.model

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Ek chhoti tasveer (`rgb` = 0xRRGGBB, line dar line). */
class Shot(val w: Int, val h: Int, val rgb: IntArray) {
    /** Lambi bhuja `side` par (ausat lekar); pehle se chhoti ho to wahi. */
    fun small(side: Int): Shot {
        val k = side.toFloat() / max(w, h)
        return if (k >= 1f) this else sized(max(1, (w * k).roundToInt()), max(1, (h * k).roundToInt()))
    }

    /** Theek is naap par (chhota, ausat lekar). */
    fun sized(nw: Int, nh: Int): Shot {
        if (nw == w && nh == h) return this
        return Shot(nw, nh, IntArray(nw * nh) { i ->
            val x0 = i % nw * w / nw; val x1 = max(x0 + 1, (i % nw + 1) * w / nw); val y0 = i / nw * h / nh; val y1 = max(y0 + 1, (i / nw + 1) * h / nh)
            var r = 0; var g = 0; var b = 0
            for (y in y0 until y1) for (x in x0 until x1) rgb[y * w + x].let { r += it shr 16 and 255; g += it shr 8 and 255; b += it and 255 }
            val n = (x1 - x0) * (y1 - y0)
            (r / n shl 16) or (g / n shl 8) or (b / n)
        })
    }
}

/** Kisi pal par brush se chuna hua hissa (`on`, `w` x `h`); `index` = `Cutout.index`. */
class Marked(val index: Int, val w: Int, val h: Int, val on: BooleanArray) {
    fun sized(nw: Int, nh: Int) = if (nw == w && nh == h) on else BooleanArray(nw * nh) { on[(it / nw * h / nh) * w + it % nw * w / nw] }
}

/**
 * Custom background hatana: brush se chuni cheez ka poora aakar (`grow`) aur agle frame me wahi cheez (`follow`).
 * Rang ki ginti + kinare par sabse sasta kaat (min-cut). Koi AI model nahi, isliye har cheez (gaadi, janwar, bottle) par chalta hai.
 */
object ObjectCut {
    /** Itni lambi bhuja par kaam hota hai. */
    const val SIDE = 256
    private const val EDGE = 22.0      // kinara kaatne ka daam
    private const val BAND = 8         // agle frame me kinara zyada se zyada itna sarak sakta hai (motion ke baad)

    /**
     * `seeds` (brush) se judi poori cheez. `base` = ab tak chuna hua (wo bana rehta hai), `never` = jo nahi chahiye.
     */
    fun grow(shot: Shot, seeds: BooleanArray, base: BooleanArray?, never: BooleanArray?): BooleanArray {
        val w = shot.w; val h = shot.h; val n = w * h
        if (seeds.none { it }) return base ?: BooleanArray(n)
        val far = distance(w, h, seeds)
        val reach = max(w, h).toFloat()
        // peechhe ka pehla andaza: brush se door wale pixel
        var back = BooleanArray(n) { far[it] > reach * .22f || never?.get(it) == true }
        if (back.count { it } < n / 20) back = BooleanArray(n) { far[it] > reach * .08f }
        var on = seeds
        repeat(4) { round ->
            val front = histogram(shot, on); val behind = histogram(shot, back)
            val lean = FloatArray(n) { i ->
                when {
                    never?.get(i) == true -> -1e6f
                    seeds[i] -> 1e6f
                    else -> score(front, behind, shot.rgb[i]) - far[i] / reach * 3.2f
                }
            }
            val cut = minCut(shot, lean, null)
            on = joined(w, h, cut, seeds)
            back = BooleanArray(n) { !on[it] && far[it] > round }
        }
        val whole = filled(w, h, trimmed(w, h, on, seeds))
        return BooleanArray(n) { (whole[it] || base?.get(it) == true) && never?.get(it) != true }
    }

    /**
     * Quick brush: mota rango, chunav cheez ke asli kinare par baithe. Rang ke bahar jo hai use peechhe ka maano, jagah-jagah alag
     * (sir ke paas deewar, pair ke paas ret), aur range hisse ke andar se wahi hata do; kinare se zara sa chhoota hissa jod lo.
     * `r` = brush ka aadha vyas; `known` = pehle se chuna hissa (peechhe ka nahi, cheez ka hi). Kuchh saaf na mile (ek sa rang) to jitna ranga utna hi.
     */
    fun tighten(shot: Shot, paint: BooleanArray, r: Float, known: BooleanArray? = null): BooleanArray {
        val w = shot.w; val h = shot.h; val n = w * h
        if (paint.none { it }) return paint
        val inside = distance(w, h, BooleanArray(n) { !paint[it] }); val outside = distance(w, h, paint)
        val give = (r * .5f).coerceIn(2f, 14f)
        val band = BooleanArray(n) { outside[it] <= give }
        val deep = inside.max(); val core = FloatArray(n) { if (paint[it]) (inside[it] / min(deep, r)).coerceIn(.15f, 1f) else 0f }
        var on = paint; var weight = core
        val behind = Local(shot, FloatArray(n) { if (outside[it] > 1.5f && known?.get(it) != true) 1f else 0f })
        repeat(5) { round ->
            val front = Local(shot, if (known == null) weight else FloatArray(n) { if (known[it]) 1f else weight[it] }, .35f)   // cheez ke rang poori cheez se bhi: chehre ka rang haath-pair me kaam aaye
            // pehle daur me range hisse me peechhe ka rang bhi mila hai: jo rang bahar bhi khoob hai use cheez ka saboot mat maano
            val doubt = if (round == 0) 1.1f else if (round == 1) .4f else 0f
            val lean = FloatArray(n) { i -> if (!band[i]) -1e6f else {
                val near = ln((front.at(i) + 3e-5f) / (behind.at(i) + 3e-5f)).coerceIn(-4f, 4f) - doubt
                near + (if (paint[i]) .35f + .5f * min(1f, inside[i] / r) else -.5f - 1.2f * outside[i] / give) } }
            val cut = minCut(shot, lean, band)
            if (cut.count { it } < paint.count { it } / 8) return smooth(w, h, on)
            on = cut; weight = FloatArray(n) { if (on[it]) 1f else 0f }
        }
        return smooth(w, h, clean(w, h, on, 150))
    }

    /**
     * Quick brush, jab is pal ke insaan ka mask (`person`, AI Cutout wala) bhi pata ho: ranga hissa zyadatar insaan par ho to insaan ka utna hissa jitna ranga
     * (haath-pair bhi), saath me haath me pakdi cheez jo rang se pakdi gayi. Cheez par ranga ho (gaadi, joota) to `person` se koi matlab nahi.
     */
    fun tighten(shot: Shot, paint: BooleanArray, r: Float, person: BooleanArray?, known: BooleanArray?): BooleanArray {
        val own = tighten(shot, paint, r, known)
        if (person == null || person.size != paint.size) return own
        var both = 0; var all = 0; for (i in paint.indices) if (paint[i]) { all++; if (person[i]) both++ }
        if (both < all * .4f) return own
        val outside = distance(shot.w, shot.h, paint); val give = (r * .5f).coerceIn(2f, 14f)
        return smooth(shot.w, shot.h, BooleanArray(paint.size) { person[it] && outside[it] <= give || own[it] })
    }

    /** Rang ka khana ujaas aur rangat se: halke rang (twacha, ret, mitti) bhi alag pehchane jate hain. */
    private fun tone(c: Int): Int {
        val r = c shr 16 and 255; val g = c shr 8 and 255; val b = c and 255; val y = (r * 77 + g * 150 + b * 29) shr 8
        val u = (((b - y) * 9 / 16 + 40) / 5).coerceIn(0, 15); val v = (((r - y) * 11 / 16 + 40) / 5).coerceIn(0, 15)
        return ((y shr 4) * BINS + u) * BINS + v
    }

    /** Rang ki ginti jagah ke hisaab se: tasveer par khane, har khane ka apna hisaab, beech me milakar. Khaali khane me poori tasveer wala. */
    private class Local(private val shot: Shot, weight: FloatArray, share: Float = 0f) {
        private val tones = IntArray(shot.rgb.size) { tone(shot.rgb[it]) }
        private val cell = 20; private val reach = 34; private val cw = (shot.w + cell - 1) / cell + 1; private val ch = (shot.h + cell - 1) / cell + 1
        private val all: FloatArray = count(weight, 0, 0, shot.w, shot.h).first
        private val parts = Array(cw * ch) { k -> val x = k % cw * cell; val y = k / cw * cell
            val (own, much) = count(weight, max(0, x - reach), max(0, y - reach), min(shot.w, x + reach), min(shot.h, y + reach))
            val trust = much / (much + 250f) * (1 - share); FloatArray(own.size) { own[it] * trust + all[it] * (1 - trust) } }
        private fun count(weight: FloatArray, x0: Int, y0: Int, x1: Int, y1: Int): Pair<FloatArray, Float> {
            val h = FloatArray(BINS * BINS * BINS); var sum = 0f
            for (y in y0 until y1) for (x in x0 until x1) { val i = y * shot.w + x; val v = weight[i]; if (v > 0) { h[tones[i]] += v; sum += v } }
            val s = blurred(h); for (i in s.indices) s[i] /= max(1f, sum); return s to sum
        }
        fun at(i: Int): Float {
            val gx = i % shot.w / cell.toFloat(); val gy = i / shot.w / cell.toFloat(); val x = gx.toInt(); val y = gy.toInt(); val fx = gx - x; val fy = gy - y; val b = tones[i]
            fun p(u: Int, v: Int) = parts[min(ch - 1, v) * cw + min(cw - 1, u)][b]
            return (p(x, y) * (1 - fx) + p(x + 1, y) * fx) * (1 - fy) + (p(x, y + 1) * (1 - fx) + p(x + 1, y + 1) * fx) * fy
        }
    }

    /** Parde par dikhane ke liye 0..255: kinara naram, seedhiyan nahi. */
    fun veil(m: Marked): IntArray = box(FloatArray(m.on.size) { if (m.on[it]) 1f else 0f }, m.w, m.h, 1).let { b -> IntArray(b.size) { (b[it] * 255).toInt() } }

    /** Kinare ke daant ghiso (5x5 ka bahumat). */
    fun smooth(w: Int, h: Int, on: BooleanArray): BooleanArray = box(FloatArray(w * h) { if (on[it]) 1f else 0f }, w, h, 2).let { b -> BooleanArray(w * h) { b[it] >= .5f } }

    /** `mask` wali cheez `from` se `to` frame me. */
    fun follow(from: Shot, mask: BooleanArray, to: Shot): BooleanArray {
        // sirf cheez ke aas-paas wala dabba: baaki tasveer par hisaab bekaar hai
        val w = to.w; val h = to.h; var l = w; var t = h; var r = -1; var b = -1
        for (i in mask.indices) if (mask[i]) { val x = i % w; val y = i / w; if (x < l) l = x; if (x > r) r = x; if (y < t) t = y; if (y > b) b = y }
        if (r < 0) return mask
        val pad = max(w, h) / 9 + 24
        l = max(0, l - pad) / 8 * 8; t = max(0, t - pad) / 8 * 8; val cw = min(w, r + 1 + pad) - l; val ch = min(h, b + 1 + pad) - t
        if (cw * ch > w * h * 9 / 10) return followAll(from, mask, to)
        fun part(s: Shot) = Shot(cw, ch, IntArray(cw * ch) { s.rgb[(t + it / cw) * w + l + it % cw] })
        val on = followAll(part(from), BooleanArray(cw * ch) { mask[(t + it / cw) * w + l + it % cw] }, part(to), max(w, h) / 9)
        return BooleanArray(w * h).also { out -> for (i in on.indices) if (on[i]) out[(t + i / cw) * w + l + i % cw] = true }
    }

    private fun followAll(from: Shot, mask: BooleanArray, to: Shot, reach: Int = max(to.w, to.h) / 9): BooleanArray {
        val w = to.w; val h = to.h; val n = w * h
        val moved = warp(from, mask, to, reach)
        if (moved.none { it }) return moved
        val inside = distance(w, h, BooleanArray(n) { !moved[it] }); val outside = distance(w, h, moved)
        val band = BooleanArray(n) { inside[it] <= BAND && outside[it] <= BAND }
        // rang dono frame se: pichhle ka pakka, naye ka taza
        val front = histogram(to, BooleanArray(n) { inside[it] > 2 }).also { add(it, histogram(from, mask)) }
        val near = BooleanArray(n) { outside[it] > 2 && outside[it] < 40 }
        val behind = histogram(to, near).also { add(it, histogram(from, BooleanArray(n) { !mask[it] })) }
        val lean = FloatArray(n) { i ->
            when {
                !band[i] -> if (moved[i]) 1e6f else -1e6f
                else -> score(front, behind, to.rgb[i]) * .6f + (if (moved[i]) inside[i] else -outside[i]) * .55f
            }
        }
        return clean(w, h, minCut(to, lean, band))
    }

    /** Ek kaam: `mark` se `to` tak (dono samet) ek hi disha me. */
    class Walk(val mark: Marked, val to: Int)
    /** Har `marks` se dono taraf, do ke beech aadhe raaste tak: ye tukde ek saath (alag thread par) chal sakte hain. Mark wala frame pehle tukde me. */
    fun walks(count: Int, marks: List<Marked>): List<Walk> {
        val order = marks.distinctBy { it.index }.sortedBy { it.index }
        return order.flatMapIndexed { k, m ->
            val low = order.getOrNull(k - 1)?.let { (it.index + m.index) / 2 + 1 } ?: 0; val high = order.getOrNull(k + 1)?.let { (m.index + it.index) / 2 } ?: (count - 1)
            listOfNotNull(Walk(m, high), Walk(m, low).takeIf { low < m.index })
        }
    }
    /** `shot` = frame (ek-ek karke maange jate hain), `done` = is number ka mask taiyar. Ulti disha me mark wala frame dobara nahi deta. */
    fun walk(way: Walk, shot: (Int) -> Shot, done: (Int, Shot, BooleanArray) -> Unit) {
        val step = if (way.to < way.mark.index) -1 else 1; var i = way.mark.index
        var now = shot(i); var on = way.mark.sized(now.w, now.h)
        if (step > 0) done(i, now, on)
        while (i != way.to) { i += step; val next = shot(i); on = follow(now, on, next); now = next; done(i, now, on) }
    }

    /** Naram kinara, `full` tasveer ke naap par (0..255): kinara asli rang ki lakeer se chipakta hai (guided filter). */
    fun soft(full: Shot, mask: BooleanArray, mw: Int, mh: Int): ByteArray =
        soft(ByteArray(full.w * full.h) { full.rgb[it].let { c -> ((c shr 16 and 255) * 77 + (c shr 8 and 255) * 150 + (c and 255) * 29 shr 8).toByte() } }, full.w, full.h, mask, mw, mh)

    /** `grey` = tasveer ki ujaas (`w` x `h`). Hisaab sirf cheez ke aas-paas wale dabbe me. */
    fun soft(grey: ByteArray, w: Int, h: Int, mask: BooleanArray, mw: Int, mh: Int): ByteArray {
        val out = ByteArray(w * h)
        var l = mw; var t = mh; var rr = -1; var bb = -1
        for (i in mask.indices) if (mask[i]) { val x = i % mw; val y = i / mw; if (x < l) l = x; if (x > rr) rr = x; if (y < t) t = y; if (y > bb) bb = y }
        if (rr < 0) return out
        val r = max(2, max(w, h) / 110); val pad = r * 3 + 2
        val x0 = max(0, l * w / mw - pad); val y0 = max(0, t * h / mh - pad); val cw = min(w, (rr + 1) * w / mw + pad) - x0; val ch = min(h, (bb + 1) * h / mh + pad) - y0; val n = cw * ch
        val g = FloatArray(n) { (grey[(y0 + it / cw) * w + x0 + it % cw].toInt() and 255) / 255f }
        val hard = FloatArray(n) { i ->
            val x = (x0 + i % cw + .5f) * mw / w - .5f; val y = (y0 + i / cw + .5f) * mh / h - .5f
            val u0 = x.toInt().coerceIn(0, mw - 1); val v0 = y.toInt().coerceIn(0, mh - 1); val u1 = min(mw - 1, u0 + 1); val v1 = min(mh - 1, v0 + 1)
            val fx = (x - u0).coerceIn(0f, 1f); val fy = (y - v0).coerceIn(0f, 1f)
            fun v(a: Int, b: Int) = if (mask[b * mw + a]) 1f else 0f
            (v(u0, v0) * (1 - fx) + v(u1, v0) * fx) * (1 - fy) + (v(u0, v1) * (1 - fx) + v(u1, v1) * fx) * fy
        }
        val mi = box(g, cw, ch, r); val mp = box(hard, cw, ch, r)
        val ip = box(FloatArray(n) { g[it] * hard[it] }, cw, ch, r); val ii = box(FloatArray(n) { g[it] * g[it] }, cw, ch, r)
        val a = FloatArray(n) { (ip[it] - mi[it] * mp[it]) / (ii[it] - mi[it] * mi[it] + .0008f) }
        val ma = box(a, cw, ch, r); val mb = box(FloatArray(n) { mp[it] - a[it] * mi[it] }, cw, ch, r)
        for (i in 0 until n) out[(y0 + i / cw) * w + x0 + i % cw] = (((ma[i] * g[i] + mb[i] - .5f) * 1.7f + .5f).coerceIn(0f, 1f) * 255).toInt().toByte()
        return out
    }

    /* ------------------------------------------------------------------------------------------------ rang */

    private const val BINS = 16
    private fun bin(c: Int) = ((c shr 20 and 15) * BINS + (c shr 12 and 15)) * BINS + (c shr 4 and 15)

    /** Rang ki ginti (jod 1), paas ke rang me thodi faili hui. */
    private fun histogram(shot: Shot, on: BooleanArray): FloatArray {
        val all = FloatArray(BINS * BINS * BINS); var n = 0
        for (i in on.indices) if (on[i]) { all[bin(shot.rgb[i])] += 1f; n++ }
        return blurred(all).also { for (i in it.indices) it[i] /= max(1, n) }
    }
    private fun blurred(from: FloatArray): FloatArray {
        var all = from
        for (step in intArrayOf(1, BINS, BINS * BINS)) {
            val out = FloatArray(all.size)
            for (i in all.indices) {
                val at = i / step % BINS
                out[i] = all[i] * .5f + (if (at > 0) all[i - step] else all[i]) * .25f + (if (at < BINS - 1) all[i + step] else all[i]) * .25f
            }
            all = out
        }
        return all
    }
    private fun add(a: FloatArray, b: FloatArray) { for (i in a.indices) a[i] = (a[i] + b[i]) / 2 }
    /** + = cheez ka rang, - = peechhe ka. */
    private fun score(front: FloatArray, back: FloatArray, c: Int): Float = bin(c).let { ln((front[it] + 2e-5f) / (back[it] + 2e-5f)).coerceIn(-5f, 5f) }

    /* ------------------------------------------------------------------------------------------------ harkat */

    /** `4x4` ausat wala chhota roop (ujaas, laal - neela): motion ki moti khoj ispar. */
    private class Tiny(val w: Int, val h: Int, val y: IntArray, val c: IntArray)
    private fun tiny(s: Shot): Tiny {
        val w = max(1, s.w / 4); val h = max(1, s.h / 4); val l = IntArray(w * h); val k = IntArray(w * h)
        for (y in 0 until h) for (x in 0 until w) { var p = 0; var q = 0; var t = 0
            for (v in 0..3) for (u in 0..3) { val c = s.rgb[min(s.h - 1, y * 4 + v) * s.w + min(s.w - 1, x * 4 + u)]; p += c shr 16 and 255; q += c shr 8 and 255; t += c and 255 }
            val i = y * w + x; l[i] = (p + 2 * q + t) shr 5; k[i] = (p - t) shr 4 }
        return Tiny(w, h, l, k)
    }

    /** `mask` ko `to` frame par le jao: har khane ke liye `from` me sabse milti jagah. Pehle chhoti tasveer par moti khoj, phir uske aas-paas bareek. Sirf kinare wale khane: poora andar ya poora bahar ho to natija waise bhi wahi. */
    private fun warp(from: Shot, mask: BooleanArray, to: Shot, reach: Int): BooleanArray {
        val w = to.w; val h = to.h; val cell = 8; val cw = (w + cell - 1) / cell; val ch = (h + cell - 1) / cell
        var fx = FloatArray(cw * ch); var fy = FloatArray(cw * ch)
        val near = reach / 4 + 1; val room = reach / cell + 1
        val some = IntArray(cw * ch); val size = IntArray(cw * ch); for (i in mask.indices) { val k = i / w / cell * cw + i % w / cell; size[k]++; if (mask[i]) some[k]++ }
        val a = tiny(from); val b = tiny(to); val rgbA = from.rgb; val rgbB = to.rgb
        for (cy in 0 until ch) for (cx in 0 until cw) {
            var on = false; var off = false
            for (y in max(0, cy - room)..min(ch - 1, cy + room)) for (x in max(0, cx - room)..min(cw - 1, cx + room)) { val k = y * cw + x; if (some[k] > 0) on = true; if (some[k] < size[k]) off = true }
            if (!on || !off) continue
            val mx = cx * cell + cell / 2; val my = cy * cell + cell / 2; val sx = mx / 4; val sy = my / 4
            var best = Int.MAX_VALUE; var bx = 0; var by = 0
            for (turn in -1..(near * 2 + 1) * (near * 2 + 1) - 1) {   // pehle "hila hi nahi"
                val dx = if (turn < 0) 0 else turn % (near * 2 + 1) - near; val dy = if (turn < 0) 0 else turn / (near * 2 + 1) - near
                var sum = (abs(dx) + abs(dy)) * 9; var y = -2
                while (y <= 2 && sum < best) {
                    val p = (sy + y).coerceIn(0, b.h - 1) * b.w; val q = (sy + y + dy).coerceIn(0, a.h - 1) * a.w
                    for (x in -2..2) { val i = p + (sx + x).coerceIn(0, b.w - 1); val k = q + (sx + x + dx).coerceIn(0, a.w - 1); sum += abs(b.y[i] - a.y[k]) * 2 + abs(b.c[i] - a.c[k]) }
                    y++
                }
                if (sum < best) { best = sum; bx = dx; by = dy }
            }
            val ox = bx * 4; val oy = by * 4; best = Int.MAX_VALUE
            for (turn in -1..48) {
                val dx = if (turn < 0) 0 else ox + turn % 7 - 3; val dy = if (turn < 0) 0 else oy + turn / 7 - 3
                var sum = (abs(dx) + abs(dy)) * 10; var y = -6
                while (y <= 6 && sum < best) {
                    val p = (my + y).coerceIn(0, h - 1) * w; val q = (my + y + dy).coerceIn(0, h - 1) * w
                    for (t in -2..2) { val e = rgbB[p + (mx + t * 3).coerceIn(0, w - 1)]; val f = rgbA[q + (mx + t * 3 + dx).coerceIn(0, w - 1)]
                        sum += abs((e shr 16 and 255) - (f shr 16 and 255)) + abs((e shr 8 and 255) - (f shr 8 and 255)) + abs((e and 255) - (f and 255)) }
                    y += 3
                }
                if (sum < best) { best = sum; bx = dx; by = dy }
            }
            fx[cy * cw + cx] = bx.toFloat(); fy[cy * cw + cx] = by.toFloat()
        }
        fx = middle(fx, cw, ch); fy = middle(fy, cw, ch)
        fun at(f: FloatArray, x: Float, y: Float): Float {
            val x0 = x.toInt().coerceIn(0, cw - 1); val y0 = y.toInt().coerceIn(0, ch - 1); val x1 = min(cw - 1, x0 + 1); val y1 = min(ch - 1, y0 + 1)
            val p = (x - x0).coerceIn(0f, 1f); val q = (y - y0).coerceIn(0f, 1f)
            return (f[y0 * cw + x0] * (1 - p) + f[y0 * cw + x1] * p) * (1 - q) + (f[y1 * cw + x0] * (1 - p) + f[y1 * cw + x1] * p) * q
        }
        return BooleanArray(w * h) { i ->
            val x = i % w; val y = i / w
            val gx = (x + .5f) / cell - .5f; val gy = (y + .5f) / cell - .5f
            mask[(y + at(fy, gx, gy)).roundToInt().coerceIn(0, h - 1) * w + (x + at(fx, gx, gy)).roundToInt().coerceIn(0, w - 1)]
        }
    }

    /** 3x3 ka beech wala maan: akela galat khana hat jata hai. */
    private fun middle(f: FloatArray, w: Int, h: Int) = FloatArray(f.size) { i ->
        val x = i % w; val y = i / w; val list = FloatArray(9); var n = 0
        for (b in -1..1) for (a in -1..1) list[n++] = f[(y + b).coerceIn(0, h - 1) * w + (x + a).coerceIn(0, w - 1)]
        list.sort(); list[4]
    }

    /* ------------------------------------------------------------------------------------------------ aakar */

    /** `on` ke sabse paas wale pixel ki doori (`on` par 0). */
    private fun distance(w: Int, h: Int, on: BooleanArray): FloatArray {
        val d = FloatArray(w * h) { if (on[it]) 0f else 1e5f }; val s = 1.4142f
        for (y in 0 until h) for (x in 0 until w) { val i = y * w + x
            if (x > 0) d[i] = min(d[i], d[i - 1] + 1)
            if (y > 0) { d[i] = min(d[i], d[i - w] + 1); if (x > 0) d[i] = min(d[i], d[i - w - 1] + s); if (x < w - 1) d[i] = min(d[i], d[i - w + 1] + s) } }
        for (y in h - 1 downTo 0) for (x in w - 1 downTo 0) { val i = y * w + x
            if (x < w - 1) d[i] = min(d[i], d[i + 1] + 1)
            if (y < h - 1) { d[i] = min(d[i], d[i + w] + 1); if (x > 0) d[i] = min(d[i], d[i + w - 1] + s); if (x < w - 1) d[i] = min(d[i], d[i + w + 1] + s) } }
        return d
    }

    /** Sirf wo tukde jinme `seeds` ka koi pixel ho. */
    private fun joined(w: Int, h: Int, on: BooleanArray, seeds: BooleanArray): BooleanArray {
        val out = BooleanArray(w * h); val queue = IntArray(w * h); var tail = 0; var head = 0
        for (i in on.indices) if (seeds[i] && on[i]) { out[i] = true; queue[tail++] = i }
        while (head < tail) { val i = queue[head++]; val x = i % w
            fun go(j: Int) { if (on[j] && !out[j]) { out[j] = true; queue[tail++] = j } }
            if (x > 0) go(i - 1); if (x < w - 1) go(i + 1); if (i >= w) go(i - w); if (i < w * (h - 1)) go(i + w) }
        return out
    }

    /** Patli poonchh (patri, taar) hatao jo cheez se chipki reh gayi: andar sikodo, phir utna hi failao. Brush ke paas ka hissa nahi hatta. */
    private fun trimmed(w: Int, h: Int, on: BooleanArray, seeds: BooleanArray): BooleanArray {
        val r = max(w, h) * .016f
        val inside = distance(w, h, BooleanArray(on.size) { !on[it] }); val near = distance(w, h, seeds)
        val core = joined(w, h, BooleanArray(on.size) { inside[it] > r || on[it] && near[it] <= r * 2 }, seeds)
        val out = distance(w, h, core)
        return BooleanArray(on.size) { on[it] && out[it] <= r * 1.5f }
    }

    /** Alag-alag tukde: (har pixel ka tukda, har tukde ka naap, kinare ko chhoota hai?). */
    private fun parts(w: Int, h: Int, on: BooleanArray): Triple<IntArray, List<Int>, List<Boolean>> {
        val tag = IntArray(w * h) { -1 }; val sizes = ArrayList<Int>(); val edges = ArrayList<Boolean>(); val queue = IntArray(w * h)
        for (start in on.indices) if (on[start] && tag[start] < 0) {
            var head = 0; var tail = 0; var edge = false; val id = sizes.size
            tag[start] = id; queue[tail++] = start
            while (head < tail) { val i = queue[head++]; val x = i % w
                fun go(j: Int) { if (on[j] && tag[j] < 0) { tag[j] = id; queue[tail++] = j } }
                if (x == 0 || x == w - 1 || i < w || i >= w * (h - 1)) edge = true
                if (x > 0) go(i - 1); if (x < w - 1) go(i + 1); if (i >= w) go(i - w); if (i < w * (h - 1)) go(i + w) }
            sizes += tail; edges += edge
        }
        return Triple(tag, sizes, edges)
    }

    /** Andar ke chhote chhed bhar do (khidki, chamak). */
    private fun filled(w: Int, h: Int, on: BooleanArray): BooleanArray {
        val (tag, sizes, edges) = parts(w, h, BooleanArray(on.size) { !on[it] }); val limit = max(12, on.count { it } / 12)
        return BooleanArray(on.size) { on[it] || tag[it].let { t -> !edges[t] && sizes[t] <= limit } }
    }

    /** Chhed bhare, aur sabse bade ke 1/`share` se chhote chhitke hataye. */
    private fun clean(w: Int, h: Int, on: BooleanArray, share: Int = 25): BooleanArray {
        val full = filled(w, h, on); val (tag, sizes, _) = parts(w, h, full); val least = (sizes.maxOrNull() ?: 0) / share
        return BooleanArray(on.size) { full[it] && sizes[tag[it]] >= least }
    }

    internal fun box(v: FloatArray, w: Int, h: Int, r: Int): FloatArray {
        val a = FloatArray(v.size); val out = FloatArray(v.size)
        for (y in 0 until h) { var sum = 0f; var n = 0
            for (x in 0 until min(r, w)) { sum += v[y * w + x]; n++ }
            for (x in 0 until w) { if (x + r < w) { sum += v[y * w + x + r]; n++ }; if (x - r - 1 >= 0) { sum -= v[y * w + x - r - 1]; n-- }; a[y * w + x] = sum / n } }
        for (x in 0 until w) { var sum = 0f; var n = 0
            for (y in 0 until min(r, h)) { sum += a[y * w + x]; n++ }
            for (y in 0 until h) { if (y + r < h) { sum += a[(y + r) * w + x]; n++ }; if (y - r - 1 >= 0) { sum -= a[(y - r - 1) * w + x]; n-- }; out[y * w + x] = sum / n } }
        return out
    }

    /* ------------------------------------------------------------------------------------------------ min-cut */

    /**
     * `lean` (+ = cheez, - = peechhe) aur rang ke kinaron se sabse sasta kaat (Dinic). `band` ho to hisaab sirf usme; bahar `lean` ka nishaan hi,
     * aur bahar wale padosi ka asar seedhe `left` me jud jata hai (wahi natija, bahut kam pixel).
     */
    private fun minCut(shot: Shot, lean: FloatArray, band: BooleanArray?): BooleanArray {
        val w = shot.w; val h = shot.h; val n = w * h; val c = shot.rgb
        fun gap(a: Int, b: Int): Int { val r = (a shr 16 and 255) - (b shr 16 and 255); val g = (a shr 8 and 255) - (b shr 8 and 255); val l = (a and 255) - (b and 255); return r * r + g * g + l * l }
        var count = 0; for (i in 0 until n) if (band == null || band[i]) count++
        val spot = IntArray(count); val id = IntArray(n) { -1 }; var m = 0
        for (i in 0 until n) if (band == null || band[i]) { id[i] = m; spot[m++] = i }
        var sum = 0.0; var pairs = 0
        for (i in 0 until n step 2) { if (i % w < w - 1) { sum += gap(c[i], c[i + 1]); pairs++ }; if (i + w < n) { sum += gap(c[i], c[i + w]); pairs++ } }
        // exp ki jagah chhoti soochi
        val beta = 1.0 / (2 * max(1.0, sum / max(1, pairs))); val scale = 100
        val price = IntArray(1024) { (EDGE / 10 * exp(-beta * it * 191) * scale).toInt() }   // 195075 / 1021
        val sx = intArrayOf(1, -1, 0, 0, 1, -1, -1, 1); val sy = intArrayOf(0, 0, 1, -1, 1, -1, 1, -1)   // d aur d xor 1 ulte
        val cap = IntArray(count * 8); val to = IntArray(count * 8) { -1 }; val left = IntArray(count)   // left: + = source se bacha, - = sink tak bacha
        for (k in 0 until count) {
            val i = spot[k]; val x = i % w; val y = i / w; var own = (lean[i].coerceIn(-1e4f, 1e4f) * scale).toInt()
            for (d in 0 until 8) { val u = x + sx[d]; val v = y + sy[d]; if (u < 0 || u >= w || v < 0 || v >= h) continue
                val j = v * w + u; val e = price[gap(c[i], c[j]) / 191].let { if (d < 4) it else it * 181 shr 8 } + 2
                if (id[j] >= 0) { to[k * 8 + d] = id[j]; cap[k * 8 + d] = e } else own += if (lean[j] > 0) e else -e }
            left[k] = own
        }
        val level = IntArray(count); val next = IntArray(count); val queue = IntArray(count); val trail = IntArray(count + 1)
        while (true) {
            level.fill(-1); var head = 0; var tail = 0; var reached = false
            for (i in 0 until count) if (left[i] > 0) { level[i] = 0; queue[tail++] = i }
            while (head < tail) { val i = queue[head++]
                if (left[i] < 0) { reached = true; continue }
                val e = i * 8; val l = level[i] + 1
                for (d in e until e + 8) if (cap[d] > 0) { val j = to[d]; if (level[j] < 0) { level[j] = l; queue[tail++] = j } } }
            if (!reached) break
            next.fill(0)
            for (root in 0 until count) while (left[root] > 0) {
                var i = root; var depth = 0; var push = 0
                while (true) {
                    if (left[i] < 0) { push = min(left[root], -left[i]); for (k in 0 until depth) push = min(push, cap[trail[k]]); break }
                    var moved = false; val l = level[i] + 1
                    while (next[i] < 8) { val e = i * 8 + next[i]
                        if (cap[e] > 0 && level[to[e]] == l) { trail[depth++] = e; i = to[e]; moved = true; break }
                        next[i]++ }
                    if (moved) continue
                    if (depth == 0) break
                    level[i] = -1; i = trail[--depth] / 8; next[i]++
                }
                if (push == 0) break
                for (k in 0 until depth) { val e = trail[k]; cap[e] -= push; cap[to[e] * 8 + (e % 8 xor 1)] += push }
                left[root] -= push; left[i] += push
            }
        }
        return BooleanArray(n) { val k = id[it]; if (k >= 0) level[k] >= 0 else lean[it] > 0 }
    }
}
