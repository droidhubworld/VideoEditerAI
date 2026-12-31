package org.droidhubworld.timeline.model

import kotlin.math.*

/**
 * "Video dekhkar banao": kisi bani hui reel ko chhote frame (`W` x `H`) me dekhkar nikalna ki usme kaun se hisse hain, har ek kaisa hai.
 * Yahan sirf hisaab; frame dena platform ka kaam (`Engine.smallFrames`). User ki cheezein in hisson me bharna: `Casting`.
 */
object Blueprint {
    const val W = 48; const val H = 84; const val FPS = 12

    /** Reel me insaan kitna bada: chehre ki unchai se (`person`). */
    enum class Person { NONE, FAR, MID, CLOSE }
    /** Camera ki chaal. */
    enum class Move { STILL, LEFT, RIGHT, UP, DOWN, IN, OUT, SHAKY }
    /** Pichhle hisse se is me aana. */
    enum class Join { CUT, DISSOLVE, BLACK, WHITE, WHIP, /** Ek kinare se khulna: `Shot.way`. */ WIPE, /** Badla to hai, par kaise ye nahi pata. */ OTHER }
    data class Shot(val start: Double, val seconds: Double, val photo: Boolean, val move: Move, val join: Join, /** 0..255 */ val light: Double, /** 0..1 */ val colour: Double,
        /** Beech me kitni baar chamak. */ val flashes: Int = 0, val person: Person = Person.NONE, /** `WIPE`: hamare transition ki id. */ val way: String = "", /** Hisse ke beech rang badal gaya. */ val recolour: Boolean = false) { val end get() = start + seconds; val middle get() = start + seconds / 2 }

    fun person(face: Double) = when { face <= 0 -> Person.NONE; face < .1 -> Person.FAR; face < .24 -> Person.MID; else -> Person.CLOSE }

    /** Ek chhota frame, padhne layak. `rgb` = W*H, 0xRRGGBB. */
    class Frame(val t: Double, val rgb: IntArray) {
        val grey = FloatArray(W * H) { val p = rgb[it]; .299f * (p shr 16 and 255) + .587f * (p shr 8 and 255) + .114f * (p and 255) }
        val hist = SceneCuts.histogram(rgb); val light = grey.average()
        val colour = rgb.sumOf { p -> val r = p shr 16 and 255; val g = p shr 8 and 255; val b = p and 255; (maxOf(r, g, b) - minOf(r, g, b)).toDouble() } / (255.0 * rgb.size)
        /** Kitna saaf (dhundhla ho to chhota). */
        val sharp: Double by lazy { var s = 0.0; for (y in 1 until H - 1) for (x in 1 until W - 1) { val i = y * W + x; s += abs(4 * grey[i] - grey[i - 1] - grey[i + 1] - grey[i - W] - grey[i + W]) }; s / ((W - 2) * (H - 2)) }
    }

    /** Kisi editing app ki screen lagti hai? Neeche sapaat gehri patti (timeline, button), ya poori screen hi sapaat (home, keyboard). */
    fun screen(f: Frame): Boolean { var dark = 0; var low = 0; var flat = 0
        for (y in 0 until H - 1) for (x in 0 until W - 1) { val i = y * W + x; val even = abs(f.grey[i] - f.grey[i + 1]) < 2 && abs(f.grey[i] - f.grey[i + W]) < 2; if (even) flat++
            if (y in H / 2 until H - 4 && x in 8 until W - 8) { low++; if (even && f.grey[i] < 62) dark++ } }
        val all = flat.toDouble() / ((W - 1) * (H - 1)); return dark > low * .2 && all > .2 || all > .42 }

    /** Editing sikhane wala video (screen recording)? `made` = usme bana hua video kahan dikhta hai (frame ki ginti); null = poori screen par kahin nahi. */
    /** Itne hisse me app ki screen ho to video tutorial hai. */
    const val LESSON = .45
    class Lesson(val yes: Boolean, val made: IntRange? = null)
    fun lesson(f: List<Frame>): Lesson {
        if (f.size < 4 * FPS) return Lesson(false)
        val raw = f.map(::screen); val on = raw.indices.map { i -> (maxOf(0, i - 5)..minOf(f.size - 1, i + 5)).let { r -> r.count { raw[it] } * 2 > r.count() } }
        if (on.count { it } < f.size * LESSON) return Lesson(false)
        val runs = ArrayList<IntRange>(); var i = 0; while (i < f.size) { if (on[i]) { i++; continue }; var j = i; while (j < f.size && !on[j]) j++; if (j - i >= 1.5 * FPS) runs += i until j; i = j }
        // nateeja shuru ya aakhir me dikhate hain; beech ke saaf tukde aksar khali canvas ya photo hote hain; lagbhag poora video app ki screen ho to aakhir me aksar sikhane wala khud
        val best = runs.firstOrNull { it.first < 3 * FPS } ?: runs.filter { on.count { a -> a } < f.size * .8 && it.last >= f.size - 5 * FPS }.maxByOrNull { it.last - it.first } ?: return Lesson(true)
        // usi tukde ke andar aakhri kataav ke baad app ki jhalak bachi ho to hatao
        val part = f.subList(best.first, best.last + 1); val shots = read(part); var end = part.size
        for (s in shots.drop(1).reversed()) { val a = (s.start * FPS).roundToInt(); if (part.subList(a.coerceAtMost(end - 1), end).count(::screen) * 3 > end - a || s.seconds < .8 && end - a < FPS) end = a else break }
        return if (end < 1.2 * FPS) Lesson(true) else Lesson(true, best.first until best.first + end) }

    /** Tutorial ki screen me player ka video kahan hai (0..1). `top`..`foot` = `TutorialSteps.stage` ka andaza; uske andar jahan tasveer sach me badalti ya ujli hai. null = kuchh saaf nahi. */
    fun player(f: List<Frame>, top: Double, foot: Double): CropRect? {
        val app = f.filter(::screen).let { l -> if (l.size < 2 * FPS) return null else l.filterIndexed { i, _ -> i % 4 == 0 } }
        val y0 = (top * H).roundToInt().coerceIn(0, H - 8); val y1 = (foot * H).roundToInt().coerceIn(y0 + 4, H); val live = BooleanArray(W * H)
        for (y in y0 until y1) for (x in 0 until W) { val i = y * W + x; val v = app.map { it.grey[i].toDouble() }; val mid = v.average(); live[i] = sqrt(v.sumOf { (it - mid) * (it - mid) } / v.size) > 16 }
        fun span(n: IntRange, share: (Int) -> Double): IntRange? { val on = n.filter { share(it) > .3 }; return if (on.isEmpty()) null else on.first()..on.last() }
        val rows = span(y0 until y1) { y -> (0 until W).count { live[y * W + it] } / W.toDouble() } ?: return null
        val cols = span(0 until W) { x -> rows.count { live[it * W + x] } / (rows.last - rows.first + 1.0) } ?: return null
        val w = cols.last - cols.first + 1; val h = rows.last - rows.first + 1; return if (w < W / 4 || h < 8) null else CropRect(cols.first / W.toDouble(), rows.first / H.toDouble(), w / W.toDouble(), h / H.toDouble()) }

    /** Frame ka sirf `box` wala hissa, phir se poore naap ka. */
    fun inside(f: Frame, box: CropRect): Frame = Frame(f.t, IntArray(W * H) { i ->
        val u = (box.x + (i % W + .5) / W * box.w) * W - .5; val v = (box.y + (i / W + .5) / H * box.h) * H - .5; val x = u.toInt().coerceIn(0, W - 2); val y = v.toInt().coerceIn(0, H - 2); val a = (u - x).coerceIn(0.0, 1.0); val b = (v - y).coerceIn(0.0, 1.0)
        fun c(s: Int): Int { fun p(k: Int): Double { return (f.rgb[k] shr s and 255).toDouble() }; val k = y * W + x; return ((p(k) * (1 - a) + p(k + 1) * a) * (1 - b) + (p(k + W) * (1 - a) + p(k + W + 1) * a) * b).roundToInt() shl s }
        c(16) or c(8) or c(0) })

    /** Tutorial shuru se hi app ki screen: pehle bana hua project player me chalakar dikhate hain, phir naya project (player ke neeche sab ek jhatke me badalta hai). Us pehle hisse ke frame. */
    fun opening(f: List<Frame>, box: CropRect): IntRange? { val from = ((box.y + box.h) * H).roundToInt().coerceIn(0, H - 8) * W
        fun jump(i: Int): Double { var s = 0f; for (k in from until W * H) s += abs(f[i].grey[k] - f[i - 1].grey[k]); return s.toDouble() / (W * H - from) }
        val end = (FPS until minOf(f.size, 15 * FPS)).firstOrNull { jump(it) > 7 } ?: return null
        val part = (0 until end).map { inside(f[it], box) }; val alive = part.zipWithNext().count { (a, b) -> apart(a, b) > .8 }
        return if (end < 1.5 * FPS || alive < end * .25) null else 0 until end }

    fun apart(a: Frame, b: Frame): Double { var s = 0f; for (i in a.grey.indices) s += abs(a.grey[i] - b.grey[i]); return s.toDouble() / a.grey.size }
    /** `m` = a aur b ke theek beech ki milawat ho to 0 ke paas. */
    private fun blend(a: Frame, m: Frame, b: Frame): Double { var s = 0f; for (i in a.grey.indices) s += abs(m.grey[i] - (a.grey[i] + b.grey[i]) / 2); return s.toDouble() / a.grey.size }

    /** a se b tak tasveer kitni khiski (frame ka hissa), kitni badi hui, aur us ke baad bhi kitna farak bacha (0..255). */
    class Shift(val x: Double, val y: Double, val zoom: Double, val rest: Double)
    fun shift(a: Frame, b: Frame): Shift {
        fun miss(dx: Int, dy: Int, z: Double): Double {
            var s = 0.0; var n = 0; val cx = (W - 1) / 2.0; val cy = (H - 1) / 2.0; var y = 1
            while (y < H - 1) { var x = 1; while (x < W - 1) {
                val u = (x - cx) * z + cx + dx; val v = (y - cy) * z + cy + dy
                if (u >= 0 && v >= 0 && u < W - 1 && v < H - 1) { val i = u.toInt(); val j = v.toInt(); val f = u - i; val g = v - j; val k = j * W + i
                    s += abs(a.grey[y * W + x] - ((b.grey[k] * (1 - f) + b.grey[k + 1] * f) * (1 - g) + (b.grey[k + W] * (1 - f) + b.grey[k + W + 1] * f) * g)); n++ }
                x += 2 }; y += 2 }
            return if (n < W * H / 8) 1e9 else s / n
        }
        var best = 1e9; var bx = 0; var by = 0; var bz = 1.0
        for (z in ZOOMS) for (dy in -6..6) for (dx in -8..8) { val m = miss(dx, dy, z) + (abs(dx) + abs(dy)) * .01 + abs(z - 1) * .5; if (m < best) { best = m; bx = dx; by = dy; bz = z } }
        /** Do padosi ke beech ka asli tala (parabola). */
        fun fine(l: Double, c: Double, r: Double): Double { val d = l - 2 * c + r; return if (l > 1e8 || r > 1e8 || d < 1e-6) 0.0 else ((l - r) / (2 * d)).coerceIn(-.5, .5) }
        val c = miss(bx, by, bz); val zs = .025; val zl = miss(bx, by, bz - zs); val zr = miss(bx, by, bz + zs)
        return Shift((bx + fine(miss(bx - 1, by, bz), c, miss(bx + 1, by, bz))) / W, (by + fine(miss(bx, by - 1, bz), c, miss(bx, by + 1, bz))) / H, bz + zs * fine(zl, c, zr), c)
    }
    private val ZOOMS = listOf(1.0, .95, 1.05, .9, 1.1)

    /** a se b ke beech ka frame `m`: naya hissa kis taraf se aa raha hai (hamare transition ki id), "" = pata nahi. */
    private fun wipe(a: Frame, m: Frame, b: Frame): String {
        fun part(on: (Int, Int) -> Boolean): Double { var s = 0.0; var n = 0; for (y in 0 until H) for (x in 0 until W) if (on(x, y)) { val i = y * W + x; if (abs(a.grey[i] - b.grey[i]) > 14) { val p = abs(m.grey[i] - a.grey[i]); val q = abs(m.grey[i] - b.grey[i]); s += p / (p + q + .01f); n++ } }; return if (n < 40) .5 else s / n }
        val l = part { x, _ -> x < W / 3 }; val r = part { x, _ -> x >= W * 2 / 3 }; val t = part { _, y -> y < H / 3 }; val d = part { _, y -> y >= H * 2 / 3 }
        val c = part { x, y -> hypot((x - W / 2.0) / W, (y - H / 2.0) / H) < .18 }; val e = part { x, y -> hypot((x - W / 2.0) / W, (y - H / 2.0) / H) > .5 }
        val best = listOf("wiperight" to l - r, "wipe" to r - l, "wipedown" to t - d, "wipeup" to d - t, "circle" to c - e).maxBy { it.second }; return if (best.second > .55) best.first else "" }

    private class Edge(val at: Int, val join: Join, val way: String = "")

    /** Kahan-kahan hissa badla, aur beech me kahan chamak (index). */
    private fun edges(f: List<Frame>): Pair<List<Edge>, List<Int>> {
        val n = f.size; val d = DoubleArray(n) { if (it == 0) 0.0 else apart(f[it - 1], f[it]) }; val out = ArrayList<Edge>(); val flash = ArrayList<Int>()
        // kaale / safed parde se hokar
        fun veil(join: Join, on: (Frame) -> Boolean) { var i = 0; while (i < n) { if (!on(f[i])) { i++; continue }; var j = i; while (j < n && on(f[j])) j++
            if (i > 1 && j < n - 1) { if (join == Join.WHITE && j - i <= 3 && apart(f[i - 1], f[minOf(n - 1, j + 1)]) < 14) flash += i else out += Edge((i + j) / 2, join) }; i = j } }
        veil(Join.BLACK) { it.light < 9 && it.sharp < 3 }; veil(Join.WHITE) { it.light > 236 }
        val rest = HashMap<Int, Shift>(); fun step(i: Int) = rest.getOrPut(i) { shift(f[i - 1], f[i]) }
        fun left(i: Int) = if (i < 1 || i >= n) 0.0 else step(i).rest
        /** Itni tez chaal ki sab dhundhla ho jaye. */
        fun rush(i: Int) = i in 1 until n && d[i] > 13 && step(i).let { abs(it.x) + abs(it.y) } > .07
        fun near(i: Int, by: Int = 4) = out.any { abs(it.at - i) <= if (it.join == Join.BLACK || it.join == Join.WHITE) maxOf(by, 8) else if (it.join != Join.CUT && it.join != Join.WHIP) maxOf(by, 6) else by } || flash.any { i - it in -1..4 }
        // ek dusre me ghulna: beech wala frame dono ka aadha-aadha (kataav me aisa nahi hota, isliye kataav se pehle: frame ka samay asamaan ho to ghulne ka ek kadam kataav lagta hai)
        val soft = ArrayList<Pair<Double, Int>>()
        /** Ghulne ke bahar tasveer thahri hai, ya sirf camera chal raha hai. */
        fun calm(a: Frame, b: Frame, far: Double) = apart(a, b).let { it < far * .35 || it < far * .8 && shift(a, b).rest < far * .3 }
        for (len in listOf(4, 6, 8, 12)) for (k in 0 until n - len) {
            val a = f[k]; val b = f[k + len]; val far = apart(a, b); if (far < 20 || near(k + len / 2, len)) continue
            if (blend(a, f[k + len / 2], b) < far * .3 && (blend(a, f[k + len / 2], b) < far * .24 || SceneCuts.difference(a.hist, b.hist) > .2) && calm(a, f[maxOf(0, k - 2)], far) && calm(b, f[minOf(n - 1, k + len + 2)], far)) soft += far - blend(a, f[k + len / 2], b) to k + len / 2
        }
        for ((_, at) in soft.sortedByDescending { it.first }) if (!near(at, 8)) out += Edge(at, Join.DISSOLVE)
        // dheere badla par ghula nahi: kinare se khula (wipe), ya koi aur transition jo hum nahi pehchante
        val odd = ArrayList<Triple<Double, Int, Int>>()
        for (len in listOf(4, 6, 8, 12)) for (k in 0 until n - len) {
            val a = f[k]; val b = f[k + len]; if (near(k + len / 2, len)) continue; val far = apart(a, b); if (far < 28 || SceneCuts.difference(a.hist, b.hist) < .15) continue
            if ((k + 1..k + len).maxOf { d[it] } < far * .62 && apart(a, f[maxOf(0, k - 2)]) < far * .3 && apart(b, f[minOf(n - 1, k + len + 2)]) < far * .3 && shift(a, b).rest > far * .6) odd += Triple(far / (1 + len * .03), k, len)
        }
        for ((_, k, len) in odd.sortedByDescending { it.first }) if (!near(k + len / 2, 8)) wipe(f[k], f[k + len / 2], f[k + len]).let { out += Edge(k + len / 2, if (it.isEmpty()) Join.OTHER else Join.WIPE, it) }
        // seedha kataav: akela bada uchhaal
        var i = 1
        while (i < n) {
            val around = (maxOf(1, i - 6)..minOf(n - 1, i + 6)).filter { abs(it - i) > 1 }.map { d[it] }.sorted(); val usual = around.getOrElse(around.size / 2) { 0.0 }
            val hue = SceneCuts.difference(f[i - 1].hist, f[i].hist); val lone = d[i] > 11 && d[i] > 2.4 * usual + 5 && (hue > .1 || d[i] > 26)
            // chalta camera ya bareek cheezein (patthar, patte): khiskakar milane ke baad jo farak bache wahi dekho
            if (!near(i) && (lone || d[i] > 18 && hue > .1 && left(i) > 18 && left(i) > 2 * maxOf(left(i - 1), left(i + 1)))) {
                // jhat se wapas wahi tasveer = chamak, kataav nahi
                val back = (i + 1..minOf(n - 1, i + 3)).firstOrNull { apart(f[i - 1], f[it]) < minOf(9.0, d[i] * .4) }
                if (back != null) { flash += i; i = back + 1; continue }
                val before = (maxOf(1, i - 3) until i).count(::rush); val after = (i + 1..minOf(n - 1, i + 3)).count(::rush)   // hilta phone sirf ek taraf
                out += Edge(i, if (before > 0 && after > 0 && before + after >= 3) Join.WHIP else Join.CUT); i += 2; continue
            }
            i++
        }
        return out.sortedBy { it.at } to flash.sorted()
    }

    /** Ek hisse ki chaal, aur wo tasveer hai ya video. `per` = itne second me ek naap. */
    fun moves(f: List<Frame>, per: Double = .5): Pair<Move, Boolean> {
        if (f.size < 2) return Move.STILL to true
        val step = (per * FPS).roundToInt().coerceIn(1, f.size - 1); val spots = (0 until f.size - step step step).toList().let { l -> if (l.size <= 6) l else List(6) { l[it * l.size / 6] } }; val all = spots.map { shift(f[it], f[it + step]) to f[it + step].t - f[it].t }; val raw = spots.map { apart(f[it], f[it + step]) }.average(); val rest = all.map { it.first.rest }.average()
        fun rate(v: (Shift) -> Double) = all.sumOf { v(it.first) } / all.sumOf { it.second }.coerceAtLeast(1e-3)
        val x = rate { it.x }; val y = rate { it.y }; val z = rate { it.zoom - 1 }
        // itni tez chaal ki aadhe second me khoj ki had se bahar: chhote kadam se
        if (step > 2 && rest > raw * .6 && raw > 6) { val near = moves(f, per / 2); if (near.first in listOf(Move.LEFT, Move.RIGHT, Move.UP, Move.DOWN) && (0 until f.size - 2).step(maxOf(1, f.size / 5)).map { shift(f[it], f[it + 2]) }.let { g -> hypot(g.sumOf { it.x }, g.sumOf { it.y }) / g.size * FPS / 2 > .2 }) return near }
        // tez kaampna aadhe second ke naap me chhup jata hai: paas-paas ke frame bhi dekho
        val quick = List(minOf(6, f.size - 1)) { it * (f.size - 1) / minOf(6, f.size - 1) }.map { shift(f[it], f[it + 1]) }; val shiver = quick.sumOf { abs(it.x) + abs(it.y) } * FPS / quick.size
        val busy = all.sumOf { abs(it.first.x) + abs(it.first.y) } / all.sumOf { it.second }.coerceAtLeast(1e-3);
        val move = when {
            busy > .16 && hypot(x, y) < busy * .35 || shiver > .55 && hypot(x, y) < shiver * .4 -> Move.SHAKY
            abs(z) > .035 && abs(z) * 1.6 > hypot(x, y) -> if (z > 0) Move.IN else Move.OUT
            abs(x) > .035 && abs(x) >= abs(y) -> if (x < 0) Move.RIGHT else Move.LEFT      // tasveer baayen gayi = camera daayen
            abs(y) > .035 -> if (y < 0) Move.DOWN else Move.UP
            else -> Move.STILL
        }
        // tasveer: bilkul thahri, ya poora badlav sirf khiskane / bada karne se samajh aa jaye
        val photo = move != Move.SHAKY && (rest < 2.6 || rest < raw * .42 && f.last().t - f[0].t > .45)
        // pal bhar ke hisse me chaal ka andaaza sirf shor hota hai
        return (if (f.last().t - f[0].t < .45) Move.STILL else move) to photo
    }

    /** Roshni / rang alag, par cheezein wahi? (kinaron ka milaan) */
    private fun alike(a: Frame, b: Frame): Boolean { val x = a.light; val y = b.light; var ab = 0.0; var aa = 0.0; var bb = 0.0; for (i in a.grey.indices) { val p = a.grey[i] - x; val q = b.grey[i] - y; ab += p * q; aa += p * p; bb += q * q }; return ab / sqrt(aa * bb + 1) > .85 }

    /** Poori reel ke hisse. `shortest` se chhota tukda apne pichhle me mil jata hai. */
    fun read(f: List<Frame>, shortest: Double = .25): List<Shot> {
        if (f.size < 3) return emptyList()
        val (edges, flash) = edges(f); val end = f.last().t + 1.0 / FPS; val at = ArrayList<Edge>(); at += Edge(0, Join.CUT)
        for (e in edges) if (f[e.at].t - f[at.last().at].t >= shortest && end - f[e.at].t >= shortest) at += e
        return at.mapIndexed { k, e -> val to = at.getOrNull(k + 1)?.at ?: f.size; val part = f.subList(e.at, to)
            // jod ke paas ke frame chhodkar (ghulne me dono tasveerein hoti hain)
            fun trim(j: Join?) = (if (j == null || j == Join.CUT) 1 else 5).coerceAtMost((part.size - 2) / 3).coerceAtLeast(0)
            val clean = part.subList(trim(e.join), part.size - trim(at.getOrNull(k + 1)?.join)); val (move, photo) = moves(clean)
            Shot(f[e.at].t - f[0].t, (at.getOrNull(k + 1)?.let { f[it.at].t } ?: end) - f[e.at].t, photo, move, e.join, clean.map { it.light }.average(), clean.map { it.colour }.average(), flash.count { it in e.at until to }, way = e.way,
                recolour = clean.size > 8 && SceneCuts.difference(clean[1].hist, clean[clean.size - 2].hist) > .3 && shift(clean[1], clean[clean.size - 2]).let { abs(it.x) + abs(it.y) < .05 } && alike(clean[1], clean[clean.size - 2])) }
    }
}

/** Reference ke hisse jaisa dikhane ke liye apne app ka kaun sa option: `ids` seedhe `Clip` me lagte hain. */
object Ideas {
    enum class Kind { MOTION, JOIN, EFFECT, FILTER, /** Clip ka aana. */ ANIM }
    data class Idea(val kind: Kind, val id: String)

    fun of(s: Blueprint.Shot): List<Idea> = listOfNotNull(
        when (s.join) { Blueprint.Join.DISSOLVE -> "dissolve"; Blueprint.Join.BLACK -> "fade"; Blueprint.Join.WHITE -> "fadewhite"; Blueprint.Join.WHIP -> "whippan"; Blueprint.Join.WIPE -> s.way; Blueprint.Join.CUT, Blueprint.Join.OTHER -> null }?.takeIf { s.start > 0 }?.let { Idea(Kind.JOIN, it) },
        // tasveer khud nahi hilti, isliye chaal app se; video ki chaal shoot karte waqt aati hai
        if (s.flashes > 0) Idea(Kind.EFFECT, if (s.flashes > 1) "flashbeat" else "whiteflash") else if (s.move == Blueprint.Move.SHAKY) Idea(Kind.EFFECT, "shake") else null,
        if (s.photo && s.flashes == 0) when (s.move) { Blueprint.Move.IN -> "in"; Blueprint.Move.OUT -> "out"; Blueprint.Move.LEFT -> "left"; Blueprint.Move.RIGHT -> "right"; Blueprint.Move.UP -> "up"; Blueprint.Move.DOWN -> "down"; else -> null }?.let { Idea(Kind.MOTION, it) } else null,
        if (s.colour < .03) Idea(Kind.FILTER, "bw") else null)

    fun put(c: Clip, ideas: List<Idea>): Clip = ideas.fold(c) { a, i -> when (i.kind) {
        Kind.JOIN -> a.copy(transition = i.id, transitionSeconds = if (i.id == "whippan") .3 else .5); Kind.MOTION, Kind.EFFECT -> a.copy(motion = i.id); Kind.FILTER -> a.copy(filter = i.id); Kind.ANIM -> a.copy(animIn = i.id, animSeconds = minOf(.6, a.duration / 2)) } }

    /** Doosri app me naam alag, cheez wahi (`docs/app-options.md` ki "doosre naam"): chhote akshar -> hamara option. */
    val SAME = mapOf("wave reflection" to Idea(Kind.EFFECT, "waterfloor"), "player 3" to Idea(Kind.EFFECT, "wall3d"), "cross dissolve" to Idea(Kind.JOIN, "dissolve"), "mix" to Idea(Kind.JOIN, "dissolve"), "fade to black" to Idea(Kind.JOIN, "fade"),
        "whip" to Idea(Kind.JOIN, "whippan"), "ken burns" to Idea(Kind.MOTION, "in"), "black and white" to Idea(Kind.FILTER, "bw"), "earthquake" to Idea(Kind.EFFECT, "quake"), "camera shake" to Idea(Kind.EFFECT, "shake"), "typing" to Idea(Kind.ANIM, "stepstrip"), "blur" to Idea(Kind.EFFECT, "blur"),
        "diary frame" to Idea(Kind.EFFECT, "p_retro_photo_frame"), "camcorder 2" to Idea(Kind.EFFECT, "camcorder"), "camcorder 3" to Idea(Kind.EFFECT, "camcorder"), "annular rolling" to Idea(Kind.ANIM, "a_annular"))
}
