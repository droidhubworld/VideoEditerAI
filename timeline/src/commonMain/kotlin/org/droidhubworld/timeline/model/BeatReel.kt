package org.droidhubworld.timeline.model

import kotlin.math.*

/**
 * Raw video / photo + gaane ka chuna hua hissa -> taiyar timeline: kataav beat par, zor wali beat par transition ya effect, poori reel par ek rang.
 * Hisse chunna `Casting` ka kaam; yahan kab kaatna hai aur kya sajana hai. `seed` badlo to doosra mel ("phir se banao").
 */
object BeatReel {
    enum class Style { FAST, CINEMATIC, WEDDING, TRAVEL, PLAIN }
    /** `power` = is hisse me ye beat kitni zor ki (0..1), `energy` = us jagah gaana kitna bhara (0..1). Samay file ke second me. */
    class Beat(val t: Double, val power: Double, val energy: Double)
    /** `clear` = taal saaf mili; nahi to barabar tukde. */
    class Found(val beats: List<Beat>, val clear: Boolean)
    /** Reel ka ek tukda (samay reel ke shuru se); `power` = jis beat par ye shuru hua. */
    class Piece(val at: Double, val seconds: Double, val power: Double, val energy: Double)

    /** `Timeline.made`. */
    const val MADE = "beat"
    const val LEAST = 5.0; const val MOST = 90.0
    /** Itne zor ki beat par hi sajavat. */
    private const val STRONG = .68
    private fun cents(v: Double) = round(v * 100) / 100

    private fun level(l: List<Float>, a: Double, b: Double): Double { val i = (a / Beats.HOP).toInt().coerceIn(0, l.size); val j = (b / Beats.HOP).toInt().coerceIn(i, l.size); return if (j <= i) 0.0 else l.subList(i, j).average() }

    fun beats(levels: List<Float>, from: Double, to: Double): Found {
        val all = Beats.find(levels).filter { it >= from - .02 && it < to - .15 }; val gaps = all.zipWithNext { a, b -> b - a }.sorted(); val gap = gaps.getOrNull(gaps.size / 2) ?: 0.0
        val clear = all.size >= maxOf(4.0, (to - from) / 3) && gap > 0; val step = if (clear) gap else .6
        // beech me chhooti beat (halki thi): usi taal par bhar do
        val t = ArrayList<Double>(); if (!clear) { var x = from; while (x < to - .15) { t += x; x += step } } else {
            var x = all.first(); while (x - step > from) { x -= step; t.add(0, x) }
            all.forEachIndexed { i, b -> t += b; val next = all.getOrNull(i + 1) ?: to; val n = ((next - b) / step).roundToInt(); if (n in 2..64) for (k in 1 until n) { val y = b + (next - b) * k / n; if (y < to - .15) t += y } } }
        val hit = t.map { level(levels, it, it + .1) }; val sorted = hit.sorted(); val full = t.map { level(levels, maxOf(from, it - 1.2), minOf(to, it + 1.2)) }; val low = full.minOrNull() ?: 0.0; val high = full.maxOrNull() ?: 1.0
        val real = all.toHashSet()
        val weak = sorted.getOrElse(sorted.size / 5) { 0.0 }; val top = sorted.getOrElse((sorted.size * .95).toInt()) { sorted.lastOrNull() ?: 0.0 }; val flat = !clear || top - weak < top * .15   // sab beat ek si: har chauthi ko zor wali maano
        return Found(t.mapIndexed { i, x -> val rank = if (flat) (if (i % 4 == 0) .9 else .3) else ((hit[i] - weak) / (top - weak)).coerceIn(0.0, 1.0)
            Beat(x, if (clear && x !in real) minOf(rank, .5) else rank, if (high - low < high * .15) .5 else (full[i] - low) / (high - low)) }, clear)
    }

    /** Gaane ka sabse bhara hissa: (kahan se, kahan tak), dono beat par. */
    fun loudest(levels: List<Float>, song: Double, seconds: Double = 15.0): Pair<Double, Double> {
        if (song <= seconds + 1) return 0.0 to song
        val beat = Beats.find(levels); val starts = beat.filter { it + seconds <= song }.ifEmpty { listOf(0.0) }; val a = starts.maxBy { level(levels, it, it + seconds) - it * 1e-7 }; return a to snapEnd(beat, a, a + seconds, song)
    }
    private fun snapEnd(beat: List<Double>, a: Double, b: Double, song: Double) = beat.filter { it > a + LEAST && it <= song }.minByOrNull { abs(it - b) }?.takeIf { abs(it - b) < 1.0 } ?: minOf(b, song)
    /** Sira khiskane par paas ki beat. */
    fun snap(beat: List<Double>, t: Double) = beat.minByOrNull { abs(it - t) }?.takeIf { abs(it - t) < .35 } ?: t

    /** Ek tukda kitni beat ka: (bhara hissa, beech ka, dheema). */
    private class Pace(val fast: Int, val mid: Int, val slow: Int, val shortest: Double, val longest: Double)
    private fun pace(s: Style) = when (s) { Style.FAST -> Pace(1, 2, 3, .4, 1.8); Style.CINEMATIC -> Pace(4, 6, 8, 1.6, 4.2); Style.WEDDING -> Pace(3, 4, 6, 1.2, 3.2); Style.TRAVEL -> Pace(2, 4, 4, .8, 3.0); Style.PLAIN -> Pace(2, 4, 4, 1.0, 3.5) }

    fun pieces(found: Found, from: Double, to: Double, style: Style): List<Piece> {
        val p = pace(style); val b = found.beats; val cuts = ArrayList<Beat>(); cuts += Beat(from, 1.0, b.firstOrNull()?.energy ?: .5); var i = b.indexOfFirst { it.t > from + p.shortest }.let { if (it < 0) b.size else it }
        while (i < b.size) { val last = cuts.last(); val e = last.energy; val n = if (e > .62) p.fast else if (e > .3) p.mid else p.slow
            // agli jagah: ginti ki beat, uske aas-paas zor wali ho to wo
            var k = b.indexOfFirst { it.t > last.t + 1e-6 }.let { if (it < 0) b.size else it } + n - 1; while (k < b.size && b[k].t - last.t < p.shortest) k++
            if (k >= b.size) break
            if (n >= 3) listOf(k - 1, k + 1).filter { it in b.indices && b[it].power > b[k].power + .25 && b[it].t - last.t in p.shortest..p.longest }.maxByOrNull { b[it].power }?.let { k = it }
            while (k > 0 && b[k].t - last.t > p.longest && b[k - 1].t - last.t >= p.shortest) k--
            if (to - b[k].t < p.shortest) break
            cuts += b[k]; i = k + 1 }
        return cuts.mapIndexed { n, c -> val end = cuts.getOrNull(n + 1)?.t ?: to; Piece(cents(c.t - from), 0.0, c.power, c.energy) to cents(end - from) }.map { (x, end) -> Piece(x.at, cents(end - x.at), x.power, x.energy) }
    }

    /** Har style ka saaman; har soochi me se ek ke baad ek, wahi do baar lagataar nahi. */
    private class Kit(val looks: List<Pair<String, Map<String, Double>>>, val joins: List<String>, val hits: List<String>, /** Pehli aur aakhri kuchh second par. */ val air: List<String> = emptyList(), /** Har kitne zor wale kataav me ek par transition. */ val every: Int = 1, val join: Double = .4)
    private fun kit(s: Style) = when (s) {
        Style.FAST -> Kit(listOf("" to mapOf("contrast" to .14, "saturation" to .16, "sharpen" to .2), "tealorange" to mapOf(Filters.MIX to -.45), "f_crisp" to mapOf(Filters.MIX to -.3)), listOf("whippan", "shakeflash", "j_flash_zoom_in", "whippanleft", "snapback", "j_rgb_zoom", "tunnelzoom"), listOf("zoombeat", "whiteflash", "chromatic", "jitter"), join = .32)
        Style.CINEMATIC -> Kit(listOf("tealorange" to mapOf(Filters.MIX to -.2), "moodyfall" to mapOf(Filters.MIX to -.35), "film" to mapOf(Filters.MIX to -.2)), listOf("dissolve", "j_film_burn_warm", "blurfocus", "fade", "j_camera_flare"), listOf("p_soft_white_flash"), every = 1, join = .7)
        Style.WEDDING -> Kit(listOf("glam" to mapOf(Filters.MIX to -.35), "golden" to mapOf(Filters.MIX to -.5), "redlips" to mapOf(Filters.MIX to -.6)), listOf("dissolve", "j_bokeh_dissolve", "j_sweet_memory", "j_glow_merge_white", "j_light_leak_warm"), listOf("p_soft_white_flash"), listOf("twinkle", "dotsnow"), join = .7)
        Style.TRAVEL -> Kit(listOf("bluesky" to mapOf(Filters.MIX to -.4), "sunset" to mapOf(Filters.MIX to -.5), "" to mapOf("saturation" to .18, "contrast" to .08, "clarity" to .15)), listOf("whippan", "tunnelzoom", "j_light_leak_warm", "slideup", "blurshock", "whippanleft"), listOf("zoombeat"), join = .42)
        Style.PLAIN -> Kit(listOf("" to emptyMap()), listOf("dissolve"), emptyList(), every = 3, join = .4)
    }
    /** Style me lagne wali saari id (jaanch ke liye). */
    internal fun ids(s: Style): Triple<List<String>, List<String>, List<String>> = kit(s).let { k -> Triple(k.looks.map { it.first }.filter { it.isNotEmpty() }, k.joins, k.hits + k.air) }

    /** Gaane se style: tez taal aur bhara hua = tez, dheema = cinematic, beech ka = safar. */
    fun suggest(found: Found): Style { val b = found.beats; if (!found.clear || b.size < 4) return Style.PLAIN; val per = 60 / ((b.last().t - b.first().t) / (b.size - 1)); return if (per >= 118) Style.FAST else if (per < 88) Style.CINEMATIC else Style.TRAVEL }

    /** Har tukde me kaisi cheez chahiye: photo utni hi jitni di hain, video beech-beech me; insaan kabhi paas kabhi door. */
    fun needs(pieces: List<Piece>, videos: Int, photos: Int): List<Casting.Need> {
        val still = if (videos == 0) pieces.size else if (photos == 0) 0 else minOf(photos, pieces.size / 2); val who = listOf(Blueprint.Person.MID, Blueprint.Person.CLOSE, Blueprint.Person.MID, Blueprint.Person.FAR)
        return pieces.mapIndexed { i, p -> val photo = still > 0 && (i + 1) * still / pieces.size > i * still / pieces.size
            Casting.Need(Blueprint.Shot(p.at, p.seconds, photo, Blueprint.Move.STILL, Blueprint.Join.CUT, 125.0, .3, person = who[i % who.size]), photo, emptyList()) }
    }

    /** Ek hi photo lagataar do baar na aaye: kisi door wali photo se badal lo (video ke alag pal hote hain, unhe nahi). */
    fun apart(picks: List<Casting.Pick>): List<Casting.Pick> { val p = picks.toMutableList(); fun clash(i: Int) = i in p.indices && p[i].photo && (p.getOrNull(i - 1)?.source == p[i].source || p.getOrNull(i + 1)?.source == p[i].source)
        for (i in p.indices) if (clash(i)) for (j in p.indices) { if (!p[j].photo || p[j].source == p[i].source) continue; val x = p[i]; p[i] = p[j]; p[j] = x; if (!clash(i) && !clash(j)) break; p[j] = p[i]; p[i] = x }
        return p }

    /** `song` = file aur uski poori lambai; `from` = gaana file ke kis second se. */
    fun build(pieces: List<Piece>, picks: List<Casting.Pick>, found: Found, from: Double, style: Style, seed: Int, format: String, song: Pair<String, Double>, /** User ki di hui saari cheezein: jo na lagi wo bhi project media me rahe, Replace me kaam aaye. */ given: List<String> = emptyList()): Timeline {
        val k = kit(style); val (filter, tune) = k.looks[seed.mod(k.looks.size)]; val adjust = if (filter.isEmpty()) tune - Filters.MIX else tune; val total = pieces.sumOf { it.seconds }
        // har gaane me zor alag: kataavon ka itna hissa hamesha saje
        val bar = pieces.drop(1).map { it.power }.sortedDescending().let { l -> minOf(STRONG, l.getOrElse((l.size * (if (style == Style.FAST) .5 else .4)).toInt()) { STRONG }.coerceAtLeast(.25)) }
        var j = seed; var h = seed; var strong = 0; val fx = ArrayList<Fx>(); val pans = listOf("in", "left", "out", "right"); var lastJoin = -9
        val clips = pieces.mapIndexed { i, p -> val pick = picks[i]
            // pichhle tukde ke theek baad wale par nahi (Tez me chhodkar): saans lene ki jagah
            val big = i > 0 && p.power >= bar && strong++ % k.every == 0 && (style == Style.FAST || i - lastJoin > 1)
            val id = if (big && (style != Style.FAST || i % 2 == 0)) { lastJoin = i; k.joins[(j++).mod(k.joins.size)] } else ""
            if (id.isEmpty() && i > 0 && p.power >= bar && k.hits.isNotEmpty()) fx += Fx(k.hits[(h++).mod(k.hits.size)], cents(p.at), minOf(Velocity.HIT, p.seconds), .75, all = true)
            val room = if (i == 0) 0.0 else minOf(p.seconds, pieces[i - 1].seconds) * .7
            Clip(pick.source, pick.from, if (pick.photo) 1.0 else pick.speed, if (pick.photo) pans[(i + seed).mod(pans.size)] else "none", p.seconds, volume = 0.0, preMute = 1.0, filter = filter, adjust = adjust,
                transition = id, transitionSeconds = if (id.isEmpty()) .5 else cents(minOf(k.join, room).coerceAtLeast(Transitions.MIN_SECONDS)),
                animIn = if (i == 0 && style != Style.FAST && style != Style.PLAIN) "fade" else "", animOut = if (i == pieces.lastIndex && style != Style.FAST) "fade" else "", animSeconds = minOf(.6, p.seconds / 2)) }
        // lambe tukde ke beech ki zor wali beat (Tez me): halka jhatka
        if (style == Style.FAST) for (b in found.beats) { val at = b.t - from; val p = pieces.lastOrNull { it.at <= at + 1e-6 } ?: continue; if (b.power > .85 && at - p.at > .5 && p.at + p.seconds - at > .3) fx += Fx("zoombeat", cents(at), .3, .5, all = true) }
        if (k.air.isNotEmpty() && total > 6) { fx += Fx(k.air[seed.mod(k.air.size)], 0.0, 2.5, .6); fx += Fx(k.air[(seed + 1).mod(k.air.size)], cents(total - 2.5), 2.5, .6) }
        val voice = Voice(song.first, 0.0, cents(total), from = cents(from), total = song.second, fadeOut = if (from + total > song.second - .3) 0.0 else .8, fadeIn = if (from > .3) .15 else 0.0)
        return Timeline(format, clips = clips, voices = listOf(voice), shelf = given.associateWith { "media" } + (song.first to "music"), fx = fx.sortedBy { it.start }, made = MADE)
    }

    /** Raw video lambi ho to kai jagah se namoone: (kahan se, kitne second). */
    fun spans(length: Double) = if (length <= 60) listOf(0.0 to length) else { val n = minOf(12, (length / 20).toInt() + 2); List(n) { it * (length - 6) / (n - 1) to 6.0 } }
}
