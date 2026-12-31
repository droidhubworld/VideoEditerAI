package org.droidhubworld.timeline.model

import kotlin.math.*

/** User ki photo / video me se har hisse (`Blueprint.Shot`) ke liye sabse fit pal chunna, kataav gaane ki beat par bithana, aur timeline banana. */
object Casting {
    /** Ek hisse ki zaroorat (user badal sake: `photo`, `ideas`). */
    data class Need(val shot: Blueprint.Shot, val photo: Boolean = shot.photo, val ideas: List<Ideas.Idea> = Ideas.of(shot))
    /** User ki ek cheez. `length` 0 = photo. `faces` = (second, chehre ki unchai 0..1). */
    class Media(val source: String, val length: Double, val frames: List<Blueprint.Frame>, val faces: List<Pair<Double, Double>> = emptyList()) { val photo get() = length <= 0
        /** Do paas ke frame ke beech ki khiskan, `STEP` second par: shuru me ek baar. */
        internal val moves: List<Blueprint.Shift> by lazy { if (photo) emptyList() else frames.zipWithNext { a, b -> Blueprint.shift(a, b) } }
        internal val jumps: List<Boolean> by lazy { frames.zipWithNext { a, b -> b.t - a.t > STEP * 1.6 || SceneCuts.difference(a.hist, b.hist) > .3 && Blueprint.apart(a, b) > 30 } } }
    /** Kis hisse me kya: file, uska kaunsa second, kitni speed (video chhoti ho to dheemi). */
    data class Pick(val source: String, val from: Double, val speed: Double, val photo: Boolean)
    /** Reel me alag-alag kitni cheezein hain: wahi drishya dobara aaye to ek hi number. User ko itni hi deni hain. */
    fun scenes(middles: List<Blueprint.Frame?>): List<Int> { val seen = ArrayList<Blueprint.Frame>()
        return middles.map { f -> if (f == null) { -1 } else { val k = seen.indexOfFirst { Blueprint.apart(it, f) < 24 && SceneCuts.difference(it.hist, f.hist) < .3 }; if (k >= 0) k else { seen += f; seen.lastIndex } } } }
    /** Lambi video poori na padhkar paanch hisse: (kahan se, kitne second). */
    fun spans(length: Double) = if (length <= 45) listOf(0.0 to length) else List(5) { it * (length - 8) / 4 to 8.0 }

    /** User ki video ke namoone itne second par. */
    const val STEP = .5

    private fun face(m: Media, from: Double, to: Double) = m.faces.filter { m.photo || it.first in from - .8..to + .8 }.maxOfOrNull { it.second } ?: 0.0

    /** Har media ke har pal ka apna darja: saaf, sahi roshni, sthir. Sab media ek hi paimane par. */
    private class Scale(all: List<Media>) { private val s = all.flatMap { m -> m.frames.map { ln(1 + it.sharp) } }; val mean = s.average(); val spread = sqrt(s.sumOf { (it - mean).pow(2) } / maxOf(1, s.size)).coerceAtLeast(.05)
        fun of(f: Blueprint.Frame) = ((ln(1 + f.sharp) - mean) / spread).coerceIn(-2.0, 1.5) * .35 - maxOf(0.0, abs(f.light - 125) - 65) / 45 }

    private class Spot(val from: Double, val worth: Double)

    /** `m` me `n` ke liye sabse achha pal; `taken` = pehle se lage hisse. null = jagah nahi. */
    private fun spot(m: Media, n: Need, scale: Scale, taken: List<ClosedFloatingPointRange<Double>>): Spot? {
        val want = n.shot.person; fun person(h: Double): Double { val p = Blueprint.person(h); return if (p == want) .8 else if (p == Blueprint.Person.NONE || want == Blueprint.Person.NONE) -.5 else if (abs(p.ordinal - want.ordinal) == 1) .35 else 0.0 }
        fun light(l: Double) = -abs(l - n.shot.light) / 255 * .5
        if (m.photo) return m.frames.firstOrNull()?.let { Spot(0.0, scale.of(it) + person(face(m, 0.0, 0.0)) + light(it.light) + if (n.photo) .6 else -1.7) }
        val need = minOf(n.shot.seconds, m.length); var best: Spot? = null; val last = m.length - need; var from = 0.0
        while (from <= last + 1e-6) {
            val to = from + need; val a = m.frames.indexOfLast { it.t <= from + 1e-6 }.coerceAtLeast(0); val b = m.frames.indexOfFirst { it.t >= to - 1e-6 }.let { if (it < 0) m.frames.lastIndex else it }
            val lap = taken.sumOf { r -> (minOf(r.endInclusive, to) - maxOf(r.start, from)).coerceAtLeast(0.0) }
            if (lap < need * .15 && m.frames.isNotEmpty()) {
                val part = m.frames.subList(a, maxOf(a + 1, b + 1)); val go = if (b > a) m.moves.subList(a, b) else emptyList(); var w = part.map { scale.of(it) }.average() + person(face(m, from, to)) + light(part.map { it.light }.average()) + if (n.photo) -1.1 else .4
                if (b > a && (a until b).any { m.jumps[it] }) w -= 1.5
                if (go.isNotEmpty()) { val x = go.sumOf { it.x } / need; val y = go.sumOf { it.y } / need; val z = go.sumOf { it.zoom - 1 } / need; val busy = go.sumOf { abs(it.x) + abs(it.y) } / need
                    if (busy > .3 && hypot(x, y) < busy * .4) w -= .8   // hilta phone
                    w += when (n.shot.move) { Blueprint.Move.RIGHT -> if (x < -.03) .4 else 0.0; Blueprint.Move.LEFT -> if (x > .03) .4 else 0.0; Blueprint.Move.DOWN -> if (y < -.03) .4 else 0.0; Blueprint.Move.UP -> if (y > .03) .4 else 0.0
                        Blueprint.Move.IN -> if (z > .03) .4 else 0.0; Blueprint.Move.OUT -> if (z < -.03) .4 else 0.0; Blueprint.Move.STILL -> if (busy < .06) .3 else 0.0; Blueprint.Move.SHAKY -> 0.0 } }
                // record shuru / band karte waqt ka jhatka
                if (from < .3 && last > 1) w -= .25; if (last - from < .3 && last > 1) w -= .25
                if (best == null || w > best.worth) best = Spot(from, w)
            }
            from += STEP / 2
        }
        return best
    }

    /** `m` ke sabse achhe pal (`seconds` lambe, ek doosre par nahi, `taken` se alag), achhe se kam achhe. */
    fun best(m: Media, seconds: Double, most: Int = 8, taken: List<ClosedFloatingPointRange<Double>> = emptyList()): List<Double> {
        if (m.photo || m.frames.isEmpty()) return emptyList(); val scale = Scale(listOf(m)); val busy = taken.toMutableList(); val out = ArrayList<Double>()
        val need = Need(Blueprint.Shot(0.0, seconds, false, Blueprint.Move.STILL, Blueprint.Join.CUT, 125.0, .3, person = Blueprint.Person.MID), false, emptyList())
        while (out.size < most) { val s = spot(m, need, scale, busy) ?: break; if (s.from in out) break; out += s.from; busy += s.from..s.from + seconds }
        return out }

    /** Har `needs` ke liye ek `Pick`. Zyada media ho to achhe wale; kam ho to dobara, par alag pal se. `scenes` (`scenes()`): reel me dobara aaya drishya yahan bhi usi cheez se. */
    fun choose(needs: List<Need>, media: List<Media>, scenes: List<Int> = needs.indices.toList()): List<Pick> {
        if (media.isEmpty()) return emptyList()
        val scale = Scale(media); val out = arrayOfNulls<Pick>(needs.size); val taken = media.map { ArrayList<ClosedFloatingPointRange<Double>>() }; val used = IntArray(media.size)
        val cache = Array(needs.size) { n -> Array(media.size) { m -> spot(media[m], needs[n], scale, emptyList()) } }
        repeat(needs.size) {
            var win = -1; var by = -1; var top = -1e9
            for (n in needs.indices) if (out[n] == null) for (m in media.indices) { val s = cache[n][m] ?: continue
                // paas-paas ek hi cheez na aaye
                val beside = listOf(n - 1, n + 1).any { out.getOrNull(it)?.source == media[m].source }; val same = needs.indices.any { it != n && scenes[it] == scenes[n] && out[it]?.source == media[m].source }; val w = s.worth - if (same) -1.2 else used[m] * 1.4 + if (beside) .6 else 0.0; if (w > top) { top = w; win = n; by = m } }
            if (win < 0) { win = out.indexOfFirst { it == null }; by = media.indices.minBy { used[it] } }
            val m = media[by]; val n = needs[win]; val s = cache[win][by] ?: Spot(0.0, 0.0)
            val speed = if (m.photo) 1.0 else (m.length / n.shot.seconds).coerceIn(.3, 1.0)
            out[win] = Pick(m.source, s.from, speed, m.photo); used[by]++; if (!m.photo) taken[by] += s.from..s.from + n.shot.seconds * speed
            for (k in needs.indices) if (out[k] == null) cache[k][by] = spot(m, needs[k], scale, taken[by]) ?: spot(m, needs[k], scale, emptyList())
        }
        return out.map { it!! }
    }

    /** Hisson ki lambai, gaana file ke kis second se, aur kitne kataav beat par baithe. */
    class Timing(val seconds: List<Double>, val from: Double, val onBeat: Int) { val cuts get() = seconds.size - 1 }
    private const val LEAST = .3
    private fun cents(v: Double) = (v * 100).roundToInt() / 100.0

    /** Kataav `beats` par khiskao (utna hi jitna aankh ko na khatke). Beat saaf na hon to lambai wahi, gaana bas peeche chale. */
    fun onBeats(seconds: List<Double>, beats: List<Double>, song: Double): Timing {
        val plain = Timing(seconds.map(::cents), 0.0, 0); val total = seconds.sum(); val gaps = beats.zipWithNext { a, b -> b - a }.sorted()
        if (gaps.size < 6 || seconds.size < 2) return plain
        val gap = gaps[gaps.size / 2]; if (gaps.count { g -> abs(g / gap - (g / gap).roundToInt()) < .18 } < gaps.size * .6) return plain
        var at = 0.0; val cuts = seconds.dropLast(1).map { at += it; at }
        fun fit(from: Double): Pair<List<Double>, Int> {
            val b = beats.map { it - from }; var last = 0.0; var n = 0
            val moved = cuts.mapIndexed { i, c -> val room = minOf(gap * .55, seconds[i] * .45); val near = b.filter { it > last + LEAST && abs(it - c) <= room }.minByOrNull { abs(it - c) }; if (near != null) n++; val x = near ?: maxOf(c, last + LEAST); last = x; x }
            return moved to n
        }
        // gaana kahan se shuru ho ki sabse zyada kataav apni jagah ke paas hi beat pa jayen
        val starts = listOf(0.0) + beats.take(40).map { it - cuts[0] }.filter { it > .05 && it + total <= song }
        val (from, best) = starts.map { it to fit(it) }.minBy { (s, f) -> f.first.indices.sumOf { abs(f.first[it] - cuts[it]) } / cuts.size + (cuts.size - f.second) * .2 + s * .004 }
        val edges = listOf(0.0) + best.first + maxOf(total, best.first.last() + LEAST)
        return if (best.second == 0) plain else Timing(edges.map(::cents).zipWithNext { a, b -> cents(b - a) }, cents(from), best.second)
    }

    /** `song` = gaane ki file aur lambai. Clip ki apni aawaz gaana ho to band. */
    fun build(needs: List<Need>, picks: List<Pick>, timing: Timing, format: String, song: Pair<String, Double>? = null): Timeline {
        val clips = needs.indices.map { i -> val p = picks[i]; val c = Clip(p.source, p.from, if (p.photo) 1.0 else p.speed, "none", timing.seconds[i], volume = if (song != null) 0.0 else 1.0, preMute = if (song != null) 1.0 else 0.0)
            // video par "in / left" jaisi chaal bhi chalegi: us me camera khud hila ho to nahi maangi gayi
            Ideas.put(c, needs[i].ideas) }
        val total = clips.sumOf { it.duration }; if (song == null || song.second <= 0) return Timeline(format, clips = clips)
        val voices = ArrayList<Voice>(); var at = 0.0; var from = timing.from.coerceIn(0.0, maxOf(0.0, song.second - .5))
        while (total - at > .1 && voices.size < 20) { val d = minOf(total - at, song.second - from); voices += Voice(song.first, cents(at), cents(d), from = from, total = song.second); at += d; from = 0.0 }
        if (voices.isNotEmpty()) voices[voices.lastIndex] = voices.last().let { it.copy(fadeOut = minOf(1.0, it.duration / 3)) }
        return Timeline(format, clips = clips, voices = voices, shelf = mapOf(song.first to "music"))
    }

    /** Reel ki shakl se sabse paas wala naap. */
    fun format(shape: Double) = listOf("9:16" to 9 / 16.0, "4:5" to .8, "1:1" to 1.0, "16:9" to 16 / 9.0).minBy { abs(ln(it.second / shape)) }.first
}
