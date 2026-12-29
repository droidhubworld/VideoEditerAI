package org.droidhubworld.timeline.model

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * Saje hue akshar ("Art"): `TextLook.art` me paraton ki soochi, neeche se upar, "/" se alag. Naap akshar ki unchai ka hazaarwan hissa.
 *   s<motai>,<rang>[,dx,dy,dhundhla]   akshar ke bahar rekha (dhundhla > 0 = sirf uski parchhai / chamak)
 *   f0,<rang>[,dx,dy,dhundhla]         bharav; iske turant baad ke `i` aur `t` isi ke andar
 *   x<motai>,<rang>,dx,dy,<kitne>      3D gahrai: (dx,dy) se yahan tak kadam-kadam
 *   i<motai>,<rang>                    akshar ke andar kinare ki rekha
 *   t<kism>,<rang>,p,q                 bharav par banavat: 0 dhaariyan, 1 bindiyan, 2 chamki, 3 neeche ka hissa, 4 tirchi chamak, 5 tirchi dhaariyan, 6 kharonchein
 *   o<motai>,<rang>                    khokhla akshar (neon ki nali): sirf bahar ki rekha, andar aar-paar
 *   b<kinara>,<rang>,<kism>            har akshar ke peechhe: 0 kaagaz, 1 gola, 2 dil, 3 heera
 *   p<kinara>,<rang>,<kism>            poori pankti ke peechhe: 0 dabba, 1 brush, 2 phata kaagaz, 3 film
 *   j<kon>,<upar-neeche>               akshar thode tedhe
 * Rang: "RRGGBB", kai = upar se neeche "A-B-C"; pehle `h` = baayen se daayen, `k` = kade patte, `c` = har akshar ka agla rang.
 * Preview `TextPaint.kt`, phone `CardRenderer`, desktop `Tools/textanim/rich.js` (wahan iski nakal: badlo to dono).
 */
object TextArt {
    class Ink(val kind: Char, val colors: List<Long>) {
        /** (jagah 0..1, rang); ek hi rang ho to do baar. */
        val stops: List<Pair<Float, Long>> = when {
            colors.size == 1 -> listOf(0f to colors[0], 1f to colors[0])
            kind == 'k' -> colors.flatMapIndexed { i, c -> listOf(i.toFloat() / colors.size to c, (i + 1f) / colors.size to c) }
            else -> colors.mapIndexed { i, c -> i / (colors.size - 1f) to c }
        }
        val flat get() = colors.size == 1 || kind == 'c'
        fun at(letter: Int) = if (kind == 'c') colors[letter % colors.size] else colors[0]
    }
    class Layer(val kind: Char, val size: Float, val ink: Ink, val n: List<Float>) { fun v(i: Int, or: Float = 0f) = n.getOrElse(i) { or } }

    private val KINDS = "sfxitobpj"
    private var last: Pair<String, List<Layer>> = "" to emptyList()
    fun parse(art: String): List<Layer> {
        if (art.isEmpty()) return emptyList()
        last.let { if (it.first == art) return it.second }
        val out = art.split('/').mapNotNull { one ->
            val p = one.split(','); val kind = one.firstOrNull()?.takeIf { it in KINDS } ?: return@mapNotNull null
            val size = p[0].drop(1).toFloatOrNull() ?: return@mapNotNull null
            if (kind == 'j') return@mapNotNull Layer(kind, size, Ink('v', listOf(0xFFFFFFFF)), listOf(p.getOrNull(1)?.toFloatOrNull() ?: 0f))
            Layer(kind, size, ink(p.getOrNull(1).orEmpty()) ?: return@mapNotNull null, p.drop(2).map { it.toFloatOrNull() ?: 0f })
        }
        last = art to out
        return out
    }
    /** "RRGGBB", "A-B-C", "hA-B", "kA-B", "cA-B" -> rang; galat ho to null. */
    fun ink(raw: String): Ink? {
        val mode = raw.firstOrNull()?.takeIf { it in "hkc" && raw.length % 7 == 0 } ?: 'v'
        return Ink(mode, (if (mode == 'v') raw else raw.drop(1)).split('-').map { c -> c.takeIf { it.length == 6 }?.toLongOrNull(16)?.or(0xFF000000) ?: return null })
    }
    /** Akshar alag-alag banane padenge? */
    fun loose(art: String) = art.isNotEmpty() && parse(art).any { it.kind == 'b' || it.kind == 'j' || it.ink.kind == 'c' }

    /** Rang akshar ki unchai par yahan se yahan tak (beech se, unchai ka hissa). */
    const val UP = -.42f; const val DOWN = .4f

    fun chance(a: Int, b: Int = 0): Float { val v = sin(a * 12.9898 + b * 78.233) * 43758.5453; return (v - floor(v)).toFloat() }
    /** Akshar `k` ka jhukav (degree) aur upar-neeche (unchai ka hazaarwan). */
    private val SWAY = floatArrayOf(-1f, .6f, -.4f, 1f, -.7f, .3f)
    fun sway(l: Layer, k: Int) = SWAY[k % 6] * l.size to SWAY[(k + 2) % 6] * l.v(0)

    /** Bindu x0,y0,x1,y1...; `round` > 0 = gola (sirf ek bindu). */
    class Bit(val dots: FloatArray, val round: Float = 0f)

    private fun box(x0: Float, y0: Float, x1: Float, y1: Float) = Bit(floatArrayOf(x0, y0, x1, y0, x1, y1, x0, y1))
    /** Bharav ki banavat: pankti ke baayen-beech se, `w` = pankti ki chaudai, `s` = akshar ki unchai. */
    fun grain(l: Layer, w: Float, s: Float): List<Bit> {
        val p = l.v(0); val q = l.v(1); val out = ArrayList<Bit>(); val a = -.1f * s; val b = w + .1f * s; val top = -.55f * s; val low = .6f * s
        when (l.size.toInt()) {
            0 -> { val step = maxOf(.02f, p / 1000) * s; var y = UP * s; var k = 0; while (y < low && k < 60) { val t = ((y / s - UP) / (DOWN - UP)).coerceIn(0f, 1f); out += box(a, y, b, y + step * (.12f + (q / 1000) * t)); y += step; k++ } }
            1 -> { val step = maxOf(.03f, p / 1000) * s; val r = q / 1000 * s; var y = top; var k = 0; while (y < low) { var x = a + (k % 2) * step / 2; while (x < b && out.size < 1500) { out += Bit(floatArrayOf(x, y), r); x += step }; y += step * .87f; k++ } }
            2 -> { val n = minOf(1200, (w / s * p).toInt()); for (k in 0 until n) out += Bit(floatArrayOf(a + (b - a) * chance(k, 1), top + (low - top) * chance(k, 2)), q / 1000 * s * (.4f + chance(k, 3))) }
            3 -> out += box(a, p / 1000 * s, b, low)
            4 -> { val step = maxOf(.2f, p / 1000) * s; val t = q / 1000 * s; var x = a; while (x < b + s) { out += Bit(floatArrayOf(x, top, x + t, top, x + t - .5f * s, low, x - .5f * s, low)); out += Bit(floatArrayOf(x + t * 1.5f, top, x + t * 1.9f, top, x + t * 1.9f - .5f * s, low, x + t * 1.5f - .5f * s, low)); x += step } }
            5 -> { val step = maxOf(.04f, p / 1000) * s; val t = q / 1000 * s; var x = a; while (x < b + 1.2f * s && out.size < 400) { out += Bit(floatArrayOf(x, top, x + t, top, x + t - 1.15f * s, low, x - 1.15f * s, low)); x += step } }
            else -> { val n = minOf(300, (w / s * p).toInt()); for (k in 0 until n) { val x = a + (b - a) * chance(k, 4); val y = top + (low - top) * chance(k, 5); val g = (chance(k, 6) - .5f) * .9f; val r = q / 1000 * s * (.3f + chance(k, 7)); val e = .008f * s
                out += Bit(floatArrayOf(x - r * cos(g), y - r * sin(g), x, y - e, x + r * cos(g), y + r * sin(g), x, y + e)) } }
        }
        return out
    }

    /** Akshar ke peechhe ka aakar; beech se, `w`, `h` = kinare samet. */
    fun tile(l: Layer, k: Int, w: Float, h: Float): Bit = when (l.v(0).toInt()) {
        1 -> Bit(floatArrayOf(0f, 0f), maxOf(w, h * .8f) / 2)
        2 -> { val r = maxOf(w, h * .8f) * .62f; Bit(FloatArray(80) { i -> val t = 2 * PI * (i / 2) / 40; if (i % 2 == 0) (r * sin(t) * sin(t) * sin(t)).toFloat() else (-r * (.8125 * cos(t) - .3125 * cos(2 * t) - .125 * cos(3 * t) - .0625 * cos(4 * t)) + r * .08).toFloat() }) }
        3 -> { val r = maxOf(w, h * .8f) * .72f; Bit(floatArrayOf(0f, -r, r, 0f, 0f, r, -r, 0f)) }
        else -> { val c = FloatArray(9) { n -> (chance(k, n) - .5f) * h * .1f }; Bit(floatArrayOf(-w / 2 + c[1], -h / 2 + c[2], w / 2 + c[3], -h / 2 + c[4], w / 2 + c[5], h / 2 + c[6], -w / 2 + c[7], h / 2 + c[8])) }
    }

    /** Pankti ke peechhe ka aakar; beech se. Film ke chhed alag (`holes`). */
    fun plate(l: Layer, w: Float, h: Float): Bit {
        val kind = l.v(0).toInt(); if (kind == 0 || kind == 3) return box(-w / 2, -h / 2, w / 2, h / 2)
        val n = maxOf(6, (w / h * 5).toInt()); val side = if (kind == 1) 7 else 3; val rough = if (kind == 1) .16f else .05f; val pts = ArrayList<Float>()
        fun put(x: Float, y: Float) { pts.add(x); pts.add(y) }
        for (i in 0..n) put(-w / 2 + w * i / n, -h / 2 + h * rough * (chance(i, 11) - .3f))
        for (i in 1 until side) put(w / 2 + h * (if (kind == 1) .3f else .05f) * (chance(i, 12) - .4f), -h / 2 + h * i / side)
        for (i in n downTo 0) put(-w / 2 + w * i / n, h / 2 - h * rough * (chance(i, 13) - .3f))
        for (i in side - 1 downTo 1) put(-w / 2 - h * (if (kind == 1) .3f else .05f) * (chance(i, 14) - .4f), -h / 2 + h * i / side)
        return Bit(pts.toFloatArray())
    }
    fun holes(l: Layer, w: Float, h: Float): List<Bit> {
        if (l.v(0).toInt() != 3) return emptyList()
        val e = h * .075f; val n = maxOf(4, (w / (e * 2.6f)).toInt()); val out = ArrayList<Bit>()
        for (i in 0 until n) for (y in floatArrayOf(-h / 2 + e * .5f, h / 2 - e * 1.5f)) { val x = -w / 2 + w * (i + .5f) / n; out += box(x - e * .6f, y, x + e * .6f, y + e) }
        return out
    }
    /** Dabba kitna uncha: akshar ki unchai aur kinara. */
    fun tall(l: Layer, s: Float) = .82f * s + 2 * l.size / 1000 * s
    fun clean(art: String) = parse(art).let { it.isNotEmpty() && it.size == art.count { c -> c == '/' } + 1 && it.all { l -> abs(l.size) < 2000 } }
}
