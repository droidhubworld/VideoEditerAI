package org.droidhubworld.timeline.model

import kotlin.math.abs
import kotlin.math.round

/**
 * Clip / overlay / awaaz ki baareek setting ek string me: "v=0:1,2.5:0.3;p=-30;t=1".
 * `points` = (tukde ke andar ka second, kitni guni awaaz); beech me seedhi rekha, `volume` aur fade ke saath guna.
 * `pan` = -100 (sirf baayan) .. 100 (sirf daayan). `tape` = speed badalne par sur bhi badle (purane tape jaisa).
 */
data class SoundTune(val points: List<Pair<Double, Double>> = emptyList(), val pan: Int = 0, val tape: Boolean = false) {
    fun level(t: Double): Double {
        if (points.isEmpty()) return 1.0
        val i = points.indexOfLast { it.first <= t }
        if (i < 0) return points.first().second
        val a = points[i]; val b = points.getOrNull(i + 1) ?: return a.second
        return a.second + (b.second - a.second) * (t - a.first) / (b.first - a.first)
    }

    val left get() = if (pan > 0) 1 - pan / 100.0 else 1.0
    val right get() = if (pan < 0) 1 + pan / 100.0 else 1.0

    fun at(t: Double) = points.indexOfFirst { abs(it.first - t) <= Keys.NEAR }
    fun set(t: Double, level: Double): SoundTune {
        val i = at(t); val v = level.coerceIn(0.0, Loudness.MAX)
        return copy(points = (if (i >= 0) points.mapIndexed { k, p -> if (k == i) p.first to v else p } else points + (t to v)).sortedBy { it.first })
    }
    fun toggle(t: Double) = at(t).let { i -> if (i >= 0) copy(points = points.filterIndexed { k, _ -> k != i }) else set(t, level(t)) }

    private fun r(v: Double) = round(v * 1000) / 1000
    fun write() = listOfNotNull(
        ("v=" + points.joinToString(",") { "${r(it.first)}:${r(it.second)}" }).takeIf { points.isNotEmpty() },
        "p=$pan".takeIf { pan != 0 }, "t=1".takeIf { tape },
    ).joinToString(";")

    companion object {
        fun parse(text: String): SoundTune {
            if (text.isEmpty()) return SoundTune()
            val part = text.split(';').associate { it.substringBefore('=') to it.substringAfter('=', "") }
            val points = part["v"].orEmpty().split(',').mapNotNull { p ->
                val t = p.substringBefore(':').toDoubleOrNull(); val v = p.substringAfter(':', "").toDoubleOrNull()
                if (t == null || v == null) null else t to v.coerceIn(0.0, Loudness.MAX)
            }.sortedBy { it.first }.distinctBy { it.first }
            return SoundTune(points, part["p"]?.toIntOrNull()?.coerceIn(-100, 100) ?: 0, part["t"] == "1")
        }

        fun edit(text: String, change: (SoundTune) -> SoundTune) = change(parse(text)).write()
        private fun moved(text: String, change: (List<Pair<Double, Double>>) -> List<Pair<Double, Double>>) =
            if ("v=" !in text) text else edit(text) { it.copy(points = change(it.points)) }

        /** `Keys` ke wahi kaam: kaatna, speed, baayan trim. */
        fun slice(text: String, from: Double, to: Double) = if ("v=" !in text) text else edit(text) { x ->
            x.copy(points = (listOf(0.0 to x.level(from)) + x.points.filter { it.first > from && it.first < to }.map { it.first - from to it.second } + (to - from to x.level(to))).distinctBy { it.first })
        }
        fun stretch(text: String, factor: Double) = moved(text) { l -> l.map { it.first * factor to it.second } }
        fun shift(text: String, by: Double) = if (by == 0.0) text else moved(text) { l -> l.map { it.first - by to it.second } }
        /** Do tukde phir ek: doosra `at` second baad shuru. */
        fun join(a: String, b: String, at: Double): String =
            if ("v=" !in a && "v=" !in b) a else edit(a) { x -> val y = parse(b)
                x.copy(points = (x.points.ifEmpty { listOf(0.0 to 1.0, at to 1.0) } + y.points.ifEmpty { listOf(0.0 to 1.0) }.map { it.first + at to it.second }).distinctBy { it.first }.sortedBy { it.first }) }
    }
}

/** `kind`: 0 clip, 1 overlay, 2 awaaz. */
fun Timeline.withTune(kind: Int, index: Int, change: (SoundTune) -> SoundTune): Timeline = when (kind) {
    0 -> copy(clips = clips.mapIndexed { k, c -> if (k == index) c.copy(sound = SoundTune.edit(c.sound, change)) else c })
    1 -> copy(overlays = overlays.mapIndexed { k, o -> if (k == index) o.copy(sound = SoundTune.edit(o.sound, change)) else o })
    else -> copy(voices = voices.mapIndexed { k, v -> if (k == index) v.copy(sound = SoundTune.edit(v.sound, change)) else v })
}

/** Speed ke saath sur bhi badle (`on`) ya wahi rahe. */
fun Clip.tape(on: Boolean) = copy(sound = SoundTune.edit(sound) { it.copy(tape = on) })
fun Overlay.tape(on: Boolean) = copy(sound = SoundTune.edit(sound) { it.copy(tape = on) })
