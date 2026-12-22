package org.droidhubworld.timeline.model

import kotlin.math.abs
import kotlin.math.roundToInt

private fun tenth(v: Double) = (v * 10).roundToInt() / 10.0

/** YouTube jaisi chapter soochi: "0:00 Naam". Pehla chapter 0 se (YouTube ki shart). */
object Chapters {
    fun key(t: Double) = "${(t * 1000).roundToInt()}"

    fun clock(t: Double): String {
        val s = t.toInt()
        val tail = "${(s / 60 % 60).toString().padStart(if (s >= 3600) 2 else 1, '0')}:${(s % 60).toString().padStart(2, '0')}"
        return if (s >= 3600) "${s / 3600}:$tail" else tail
    }

    fun text(t: Timeline, unnamed: (Int) -> String): String {
        val marks = (listOf(0.0) + t.markers.filter { it >= 1.0 && it < t.totalSeconds }).sorted()
        return marks.mapIndexed { i, at -> "${clock(at)} ${t.markerNames[key(at)]?.takeIf { it.isNotBlank() } ?: unnamed(i + 1)}" }.joinToString("\n")
    }

    /** Har `every`-vi beat par nishaan (pehle wale bane rehte hain, 0.2s ke andar doosra nahi). */
    fun onBeats(t: Timeline, beats: List<Double>, every: Int): Timeline {
        var marks = t.markers
        beats.sorted().filterIndexed { i, _ -> i % every.coerceAtLeast(1) == 0 }.forEach { b ->
            if (b > 0.0 && b < t.totalSeconds && marks.none { abs(it - b) < 0.2 }) marks = marks + (b * 1000).roundToInt() / 1000.0
        }
        return t.copy(markers = marks.sorted())
    }
}

/** Jahan bolna ho wahan music dheema: music ke tukde karke unki awaaz kam (preview aur export dono me apne aap). */
object Ducking {
    const val FADE = 0.2

    fun isMusic(t: Timeline, v: Voice) = t.shelf[v.file] == "music"

    /** Bolne wale hisse: record ki hui awaaz (music / sfx nahi) aur captions; paas-paas wale ek. */
    fun speech(t: Timeline): List<Pair<Double, Double>> {
        val raw = (t.voices.filter { t.shelf[it.file] != "music" && t.shelf[it.file] != "sfx" && !it.muted && it.volume > 0 }.map { it.start to it.start + it.duration } +
            t.captions.map { it.start to it.end }).sortedBy { it.first }
        val out = mutableListOf<Pair<Double, Double>>()
        for (r in raw) {
            val last = out.lastOrNull()
            if (last != null && r.first <= last.second + 0.6) out[out.lastIndex] = last.first to maxOf(last.second, r.second) else out += r
        }
        return out
    }

    /** Pehle ke ducking wale tukde wapas ek (sabse oonchi awaaz). */
    fun restore(t: Timeline): Timeline {
        val (music, other) = t.voices.partition { isMusic(t, it) }
        val out = mutableListOf<Voice>()
        for (v in music.sortedWith(compareBy({ it.lane }, { it.start }))) {
            val a = out.lastOrNull()
            if (a != null && a.lane == v.lane && a.source == v.source && abs(a.start + a.duration - v.start) < 0.05 && abs(a.from + a.duration - v.from) < 0.05)
                out[out.lastIndex] = a.copy(duration = tenth(v.start + v.duration - a.start), volume = maxOf(a.volume, v.volume), fadeOut = v.fadeOut)
            else out += v
        }
        return t.copy(voices = other + out)
    }

    /** `level` = bolte waqt music ki awaaz ka hissa (0..1). Music ya bolna na ho to timeline waisi hi. */
    fun apply(t: Timeline, level: Double): Timeline {
        val base = restore(t)
        val speech = speech(base)
        if (speech.isEmpty() || base.voices.none { isMusic(base, it) }) return t
        val voices = base.voices.flatMap { v ->
            if (!isMusic(base, v)) return@flatMap listOf(v)
            val end = v.start + v.duration
            val cuts = (listOf(v.start, end) + speech.flatMap { listOf(it.first, it.second) }.filter { it > v.start + 0.2 && it < end - 0.2 }).map(::tenth).distinct().sorted()
            val parts = cuts.zipWithNext()
            parts.mapIndexed { i, (a, b) ->
                val talking = speech.any { (a + b) / 2 in it.first..it.second }
                v.copy(start = a, duration = tenth(b - a), from = tenth(v.from + (a - v.start)), total = v.length, volume = if (talking) v.volume * level else v.volume,
                    fadeIn = if (i == 0) v.fadeIn else minOf(FADE, (b - a) / 2), fadeOut = if (i == parts.lastIndex) v.fadeOut else minOf(FADE, (b - a) / 2))
            }
        }
        return base.copy(voices = voices)
    }
}

/** Timeline ka `from`..`to` hissa poori tarah hatao (text se editing). */
object Ripple {
    fun cut(t: Timeline, from: Double, to: Double): Timeline {
        val a = from.coerceIn(0.0, t.totalSeconds); val b = to.coerceIn(a, t.totalSeconds)
        if (b - a < TimelineModel.MIN) return t
        var now = TimelineModel.split(TimelineModel.split(t, b), a)
        val starts = TimelineModel.starts(now)
        val inside = now.clips.indices.filter { val mid = starts[it] + now.clips[it].duration / 2; mid > a && mid < b }
        if (inside.isEmpty() || inside.size == now.clips.size) return t
        val length = inside.sumOf { now.clips[it].duration }
        for (i in inside.reversed()) now = TimelineModel.delete(now, i)
        // captions aur nishaan bhi utne peeche
        fun moved(x: Double) = if (x <= a) x else maxOf(a, x - length)
        return now.copy(
            captions = now.captions.mapNotNull { c -> val s = moved(c.start); val e = moved(c.end); if (e - s < 0.15) null else c.copy(start = s, end = e) },
            markers = now.markers.filterNot { it > a && it < b }.map(::moved),
        )
    }
}

/** Do frame kitne alag (0..1): har rang ke 16 khaano ki ginti ka antar. */
object SceneCuts {
    fun histogram(pixels: IntArray): FloatArray {
        val out = FloatArray(48)
        for (p in pixels) { out[(p shr 16 and 255) / 16] += 1f; out[16 + (p shr 8 and 255) / 16] += 1f; out[32 + (p and 255) / 16] += 1f }
        val n = pixels.size.coerceAtLeast(1)
        for (i in out.indices) out[i] /= n
        return out
    }

    fun difference(a: FloatArray, b: FloatArray): Float {
        var sum = 0f
        for (i in a.indices) sum += abs(a[i] - b[i])
        return sum / 6f
    }

    /** `sensitivity` 0..1 (zyada = zyada cut) se kitne antar par cut maane. */
    fun threshold(sensitivity: Float) = 0.65f - 0.55f * sensitivity.coerceIn(0f, 1f)
}

/** Mixer ki pattiyan. */
object Mix {
    enum class Track { VIDEO, VOICE, MUSIC, SFX, OVERLAY }

    private fun track(t: Timeline, v: Voice) = when (t.shelf[v.file]) { "music" -> Track.MUSIC; "sfx" -> Track.SFX; else -> Track.VOICE }

    fun used(t: Timeline, track: Track) = when (track) {
        Track.VIDEO -> t.clips.isNotEmpty(); Track.OVERLAY -> t.overlays.isNotEmpty(); else -> t.voices.any { track(t, it) == track }
    }

    /** Patti ki sabse oonchi awaaz (0..1). */
    fun volume(t: Timeline, track: Track): Double = when (track) {
        Track.VIDEO -> t.clips.maxOfOrNull { it.volume }; Track.OVERLAY -> t.overlays.maxOfOrNull { it.volume }
        else -> t.voices.filter { track(t, it) == track }.maxOfOrNull { it.volume }
    } ?: 0.0

    /** Poori patti ki awaaz; tukdon ka aapsi anupaat bana rehta hai. */
    fun set(t: Timeline, track: Track, to: Double): Timeline {
        val top = volume(t, track)
        fun next(v: Double) = if (top <= 0.0) to else (v / top * to).coerceIn(0.0, 1.0)
        return when (track) {
            Track.VIDEO -> t.copy(clips = t.clips.map { it.copy(volume = next(it.volume)) })
            Track.OVERLAY -> t.copy(overlays = t.overlays.map { it.copy(volume = next(it.volume)) })
            else -> t.copy(voices = t.voices.map { if (track(t, it) == track) it.copy(volume = next(it.volume)) else it })
        }
    }
}
