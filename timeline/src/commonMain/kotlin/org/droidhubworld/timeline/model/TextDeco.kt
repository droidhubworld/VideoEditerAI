package org.droidhubworld.timeline.model

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Ek text ki sajavat (`TextLook.deco`): peechhe ki patti, brush, rekha, kone, nishan. Text ke dabbe se naapi jati hai, isliye lamba naam likhne par khud lambi hoti hai.
 * Tukde "/" se alag, neeche se upar: `<kism>,<rang>,<kaise aaye>,<kitni der baad>,<ank...>`; ank akshar ki unchai ka hazaarwan. Rang `TextArt` jaisa.
 *   r dabba · s tirchi patti · b brush · t phata kaagaz · e gola · g dhamaka · m bolne wala dabba · z ribbon · h dil : baayen, upar, daayen, neeche kinara, (golai / tirchhapan)
 *   f chaukhata · c kone · o ghera : wahi chaar kinare, rekha ki motai, (golai / kone ki lambai)
 *   u neeche ki rekha · v upar ki rekha : doori, motai, baayen aage, daayen aage     w baayen ki khadi patti · y daayen ki : doori, motai, upar aage, neeche aage
 *   k nishan : kaunsa (`ICONS`), jagah (0 baayen, 1 daayen, 2 upar, 3 neeche, 4 beech), naap, dx, dy
 * Kaise aaye: 0 pehle se, 1 baayen se, 2 daayen se, 3 beech se chaudi, 4 neeche se, 5 uchhal kar, 6 dheere dikhe, 7 upar se.
 * Preview `TextPaint.kt`, phone `CardRenderer`, desktop `Tools/textanim/rich.js` (wahan iski nakal: badlo to dono).
 */
object TextDeco {
    class Piece(val kind: Char, val ink: TextArt.Ink, val come: Int, val wait: Float, val n: List<Float>) { fun v(i: Int, or: Float = 0f) = n.getOrElse(i) { or } }
    /** Bana hua aakar: `line` > 0 = sirf rekha; `open` = band nahi; `up`..`low` = rang ki dhalaan. */
    class Form(val dots: FloatArray, val ink: TextArt.Ink, val up: Float, val low: Float, val alpha: Float = 1f, val line: Float = 0f, val open: Boolean = false)

    const val LONG = .42f    // aane ka samay
    private const val KINDS = "rsbtegmzhfcouvwyk"
    private var last: Pair<String, List<Piece>> = "" to emptyList()
    fun parse(deco: String): List<Piece> {
        if (deco.isEmpty()) return emptyList()
        last.let { if (it.first == deco) return it.second }
        val out = deco.split('/').mapNotNull { one ->
            val p = one.split(','); val kind = p[0].singleOrNull()?.takeIf { it in KINDS } ?: return@mapNotNull null
            Piece(kind, TextArt.ink(p.getOrNull(1).orEmpty()) ?: return@mapNotNull null, p.getOrNull(2)?.toIntOrNull() ?: 0, p.getOrNull(3)?.toFloatOrNull() ?: 0f, p.drop(4).map { it.toFloatOrNull() ?: 0f })
        }
        last = deco to out
        return out
    }
    /** Wahi sajavat, bina aane ki harkat ke (katne ke baad doosra tukda). */
    fun still(deco: String) = if (deco.isEmpty()) "" else deco.split('/').joinToString("/") { val p = it.split(',').toMutableList(); if (p.size > 3) { p[2] = "0"; p[3] = "0" }; p.joinToString(",") }
    fun clean(deco: String) = parse(deco).size == deco.count { it == '/' } + 1

    /** Kitna aaya (0..1; 5 = thoda aage nikal kar lautta). `since` = text shuru hue kitne second, `left` = jaane me kitne bache (jaane ki harkat ho tabhi). */
    fun come(p: Piece, since: Float, left: Float): Float {
        fun soft(x: Float) = x.coerceIn(0f, 1f).let { 1 - (1 - it) * (1 - it) * (1 - it) }
        val a = if (p.come == 0) 1f else (since - p.wait) / LONG
        val b = if (p.come == 0) 1f else soft(left / .3f)
        val q = if (p.come == 5) a.coerceIn(0f, 1f).let { x -> if (x <= 0f) 0f else 1 + 2.7f * (x - 1) * (x - 1) * (x - 1) + 1.7f * (x - 1) * (x - 1) } else soft(a)
        return min(q, b.let { if (it >= 1f) 9f else it })
    }
    /** Sab tukde poore aa chuke (second). */
    fun ready(deco: String): Float = parse(deco).maxOfOrNull { if (it.come == 0) 0f else it.wait + LONG } ?: 0f

    private fun rect(a: Float, b: Float, c: Float, d: Float, round: Float): FloatArray {
        val r = min(round, min(c - a, d - b) / 2); if (r < .5f) return floatArrayOf(a, b, c, b, c, d, a, d)
        val out = FloatArray(72); var i = 0
        for ((k, m) in listOf(c - r to b + r, c - r to d - r, a + r to d - r, a + r to b + r).withIndex()) for (j in 0..8) { val t = (-90 + k * 90 + j * 11.25) * PI / 180; out[i++] = (m.first + r * cos(t)).toFloat(); out[i++] = (m.second + r * sin(t)).toFloat() }
        return out
    }
    private fun around(n: Int, cx: Float, cy: Float, f: (Int) -> Triple<Float, Float, Double>) = FloatArray(2 * n) { i -> val (rx, ry, t) = f(i / 2); if (i % 2 == 0) (cx + rx * cos(t)).toFloat() else (cy + ry * sin(t)).toFloat() }

    /** Text ke beech (0, 0) se; `w`, `h` = text ka dabba, `s` = akshar ki unchai. */
    fun forms(deco: String, w: Float, h: Float, s: Float, since: Float, left: Float): List<Form> {
        val out = ArrayList<Form>()
        parse(deco).forEachIndexed { index, p ->
            val q = come(p, since, left); if (q <= .003f) return@forEachIndexed
            val e = s / 1000; val alpha = if (p.come == 6) q.coerceIn(0f, 1f) else 1f
            var a = -w / 2 - p.v(0) * e; var b = -h / 2 - p.v(1) * e; var c = w / 2 + p.v(2) * e; var d = h / 2 + p.v(3) * e
            when (p.kind) {
                'u' -> { a = -w / 2 - p.v(2) * e; c = w / 2 + p.v(3) * e; b = h / 2 + p.v(0) * e; d = b + p.v(1) * e }
                'v' -> { a = -w / 2 - p.v(2) * e; c = w / 2 + p.v(3) * e; d = -h / 2 - p.v(0) * e; b = d - p.v(1) * e }
                'w' -> { c = -w / 2 - p.v(0) * e; a = c - p.v(1) * e; b = -h / 2 - p.v(2) * e; d = h / 2 + p.v(3) * e }
                'y' -> { a = w / 2 + p.v(0) * e; c = a + p.v(1) * e; b = -h / 2 - p.v(2) * e; d = h / 2 + p.v(3) * e }
                'k' -> { val r = p.v(2) * e / 2; val cx = when (p.v(1).toInt()) { 0 -> -w / 2; 1 -> w / 2; else -> 0f } + p.v(3) * e; val cy = when (p.v(1).toInt()) { 2 -> -h / 2; 3 -> h / 2; else -> 0f } + p.v(4) * e; a = cx - r; c = cx + r; b = cy - r; d = cy + r }
            }
            val up = b; val low = d
            when (p.come) { 1 -> c = a + (c - a) * q; 2 -> a = c - (c - a) * q; 4 -> b = d - (d - b) * q; 7 -> d = b + (d - b) * q
                3 -> { val m = (a + c) / 2; val k = (c - a) / 2 * q; a = m - k; c = m + k }
                5 -> { val m = (a + c) / 2; val n = (b + d) / 2; val k = (c - a) / 2 * q; val j = (d - b) / 2 * q; a = m - k; c = m + k; b = n - j; d = n + j } }
            val cx = (a + c) / 2; val cy = (b + d) / 2; val rx = (c - a) / 2; val ry = (d - b) / 2
            fun put(dots: FloatArray, line: Float = 0f, open: Boolean = false) { out += Form(dots, p.ink, up, low, alpha, line, open) }
            when (p.kind) {
                'r' -> put(rect(a, b, c, d, p.v(4) * e))
                'u', 'v', 'w', 'y' -> put(rect(a, b, c, d, p.v(4) * e))
                's' -> { val k = p.v(4, 200f) * e; put(floatArrayOf(a + k, b, c + k, b, c - k, d, a - k, d)) }
                'b', 't' -> { val l = TextArt.Layer('p', 0f, p.ink, listOf(if (p.kind == 'b') 1f else 2f)); put(TextArt.plate(l, c - a, d - b).dots.let { o -> FloatArray(o.size) { i -> o[i] + if (i % 2 == 0) cx else cy } }) }
                'e' -> put(around(48, cx, cy) { Triple(rx, ry, 2 * PI * it / 48) })
                'g' -> { val n = p.v(4, 14f).toInt().coerceIn(5, 40); put(around(2 * n, cx, cy) { i -> val k = if (i % 2 == 0) 1f else p.v(5, 780f) / 1000; Triple(rx * k, ry * k, PI * i / n - PI / 2) }) }
                'h' -> put(icon(1, cx, cy, min(rx, ry)))
                'm' -> { put(rect(a, b, c, d, p.v(4, 150f) * e)); val k = min(rx * .5f, .5f * s); put(floatArrayOf(cx - k, d - 1, cx - k * 1.2f, d + .28f * s * min(1f, q), cx - k * .4f, d - 1)) }
                'z' -> { val k = min(.35f * (d - b), rx * .4f); put(floatArrayOf(a - k, b, c + k, b, c + k * .3f, cy, c + k, d, a - k, d, a - k * .3f, cy)) }
                'f' -> put(rect(a, b, c, d, p.v(5) * e), max(1f, p.v(4, 30f) * e))
                'o' -> put(around(56, cx, cy) { Triple(rx, ry, 2 * PI * it / 56) }, max(1f, p.v(4, 30f) * e))
                'c' -> { val k = min(p.v(5, 300f) * e, min(rx, ry) * .9f); val t = max(1f, p.v(4, 40f) * e)
                    put(floatArrayOf(a, b + k, a, b, a + k, b), t, true); put(floatArrayOf(c - k, b, c, b, c, b + k), t, true); put(floatArrayOf(c, d - k, c, d, c - k, d), t, true); put(floatArrayOf(a + k, d, a, d, a, d - k), t, true) }
                'k' -> icons(p.v(0).toInt(), cx, cy, min(rx, ry)).forEach { put(it) }
            }
        }
        return out
    }

    /** Nishan ke naam (`k` ka pehla ank). */
    val ICONS = listOf("chamak", "dil", "taara", "play", "sahi", "teer", "pin", "sur", "phool", "baraf", "diya", "mukut", "patti", "uddharan", "suraj", "ghanti", "aag", "bindiyan")
    private fun icon(id: Int, x: Float, y: Float, r: Float) = icons(id, x, y, r).first()
    private fun move(x: Float, y: Float, r: Float, vararg p: Float) = FloatArray(p.size) { if (it % 2 == 0) x + p[it] * r else y + p[it] * r }
    /** Ek nishan ke tukde (kabhi do-teen). */
    fun icons(id: Int, x: Float, y: Float, r: Float): List<FloatArray> = when (id) {
        0 -> listOf(around(8, x, y) { val k = if (it % 2 == 0) r else r * .22f; Triple(k, k, PI * it / 4) })
        1 -> listOf(FloatArray(80) { i -> val t = 2 * PI * (i / 2) / 40; if (i % 2 == 0) (x + r * sin(t) * sin(t) * sin(t)).toFloat() else (y - r * (.8125 * cos(t) - .3125 * cos(2 * t) - .125 * cos(3 * t) - .0625 * cos(4 * t))).toFloat() })
        2 -> listOf(around(10, x, y) { val k = if (it % 2 == 0) r else r * .42f; Triple(k, k, PI * it / 5 - PI / 2) })
        3 -> listOf(move(x, y, r, -.6f, -.85f, .9f, 0f, -.6f, .85f))
        4 -> listOf(move(x, y, r, -.95f, .05f, -.65f, -.25f, -.25f, .15f, .7f, -.75f, 1f, -.45f, -.25f, .75f))
        5 -> listOf(move(x, y, r, -1f, -.22f, .2f, -.22f, .2f, -.65f, 1f, 0f, .2f, .65f, .2f, .22f, -1f, .22f))
        6 -> listOf(FloatArray(52) { i -> val k = i / 2; if (k == 25) { if (i % 2 == 0) x else y + r } else { val t = (150 + 240.0 * k / 24) * PI / 180; if (i % 2 == 0) (x + r * .68f * cos(t)).toFloat() else (y - r * .32f + r * .68f * sin(t)).toFloat() } })
        7 -> listOf(around(20, x - r * .35f, y + r * .65f) { Triple(r * .4f, r * .3f, 2 * PI * it / 20) }, move(x, y, r, -.08f, .65f, -.08f, -1f, .75f, -.6f, .75f, -.2f, .08f, -.6f, .08f, .65f))
        8 -> List(6) { k -> val t = PI * k / 3; around(16, (x + r * .55f * cos(t)).toFloat(), (y + r * .55f * sin(t)).toFloat()) { Triple(r * .4f, r * .4f, 2 * PI * it / 16) } }
        9 -> List(3) { k -> val t = PI * k / 3; val c = cos(t).toFloat(); val z = sin(t).toFloat(); val e = .09f; floatArrayOf(x + r * (c - e * z), y + r * (z + e * c), x + r * (c + e * z), y + r * (z - e * c), x - r * (c - e * z), y - r * (z + e * c), x - r * (c + e * z), y - r * (z - e * c)) }
        10 -> listOf(FloatArray(40) { i -> val t = PI * (i / 2) / 19; if (i % 2 == 0) (x + r * cos(t)).toFloat() else (y + r * .25f + r * .7f * sin(t)).toFloat() }, move(x, y, r, 0f, -1f, .24f, -.35f, .12f, .05f, -.12f, .05f, -.24f, -.35f))
        11 -> listOf(move(x, y, r, -1f, -.45f, -.5f, .05f, 0f, -.8f, .5f, .05f, 1f, -.45f, .8f, .75f, -.8f, .75f))
        12 -> listOf(FloatArray(44) { i -> val k = i / 2; val u = if (k < 11) k / 10f else (21 - k) / 10f; val v = (if (k < 11) -1 else 1) * .42f * sin(PI * u).toFloat(); val px = -1 + 2 * u; if (i % 2 == 0) x + r * (px * .8f + v * .6f) else y + r * (-px * .6f + v * .8f) })
        13 -> List(2) { k -> move(x + (k * 1.05f - .55f) * r, y, r, -.4f, .7f, -.4f, -.1f, .15f, -.75f, .32f, -.6f, .05f, -.1f, .4f, -.1f, .4f, .7f) }
        14 -> listOf(around(32, x, y) { val k = if (it % 2 == 0) r else r * .66f; Triple(k, k, PI * it / 16) })
        15 -> listOf(move(x, y, r, -.75f, .5f, -.55f, .2f, -.5f, -.4f, -.2f, -.8f, .2f, -.8f, .5f, -.4f, .55f, .2f, .75f, .5f), around(12, x, y + r * .72f) { Triple(r * .2f, r * .2f, 2 * PI * it / 12) })
        16 -> listOf(move(x, y, r, 0f, -1f, .5f, -.35f, .45f, -.05f, .65f, -.25f, .75f, .35f, .4f, .9f, -.4f, .9f, -.75f, .35f, -.55f, -.2f, -.3f, .05f))
        else -> List(3) { k -> around(14, x + (k - 1) * r * .75f, y) { Triple(r * .26f, r * .26f, 2 * PI * it / 14) } }
    }
}
