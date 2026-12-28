package org.droidhubworld.timeline.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.Beats
import org.droidhubworld.timeline.model.HandBeats
import org.droidhubworld.timeline.model.Timeline
import org.droidhubworld.timeline.model.Voice

/** Har gaane ke beat ek hi baar nikalte hain. */
internal object BeatCache {
    private val found = mutableStateMapOf<String, List<Double>>()
    private val heard = HashMap<String, List<Float>>()   // gaane ke bass level: sensitivity badalne par aawaz dobara na padhni pade
    private val running = HashSet<String>()

    /** 0..1; 0.5 = aam. Badalte hi saare gaano ke beat dobara nikalte hain. */
    var sensitivity by mutableStateOf(0.5f)
        private set

    fun tune(to: Float) {
        val next = to.coerceIn(0f, 1f)
        if (next == sensitivity) return
        sensitivity = next
        heard.forEach { (path, levels) -> found[path] = Beats.find(levels, next) }
    }

    /** Apni record ki hui aawaz (voiceover) me beat nahi dhoondhte. */
    fun path(host: TimelineHost, timeline: Timeline, source: String) =
        if (source.substringAfterLast('/').startsWith("voice-")) null else host.resolve(timeline, source)

    /** 1 = saare beat, 4 = mukhya (har chautha). Desktop ka Audio Inspector badalta hai. */
    var every by mutableStateOf(1)

    /** Is gaane ke mile hue saare beat. */
    fun raw(path: String?): List<Double> = path?.let { found[it] }.orEmpty()
    /** Dikhane aur chipakne wale beat. */
    fun of(path: String?): List<Double> = raw(path).let { all -> if (every <= 1) all else all.filterIndexed { i, _ -> i % every == 0 } }

    /** `v` ke apne beat: uski sensitivity, aur haath se jode / hataye. Voiceover (`path` null) me sirf haath wale. */
    fun of(path: String?, v: Voice): List<Double> {
        val hand = HandBeats.parse(v.beats)
        return hand.of(if (!hand.auto) emptyList() else if (hand.sense == null) of(path) else tuned(path, hand.sense))
    }
    private val memo = HashMap<Pair<String, Float>, List<Double>>()
    private fun tuned(path: String?, sense: Float): List<Double> {
        val all = raw(path)   // yahi padhna: aawaz padhte hi patti dobara bane
        val levels = path?.let { heard[it] } ?: return all
        return memo.getOrPut(path to sense) { Beats.find(levels, sense) }
    }

    fun forget(path: String) { found.remove(path); heard.remove(path); memo.keys.removeAll { it.first == path } }

    suspend fun load(host: TimelineHost, path: String) {
        if (path in found || !running.add(path)) return
        try { keep(path, host.beatLevels(path)) } finally { running.remove(path) }
    }

    private fun keep(path: String, levels: List<Float>) { heard[path] = levels; found[path] = Beats.find(levels, sensitivity) }

    /** Beat abhi chahiye (nishan lagane ko): yaad hon to wahi, warna aawaz padho. */
    suspend fun now(host: TimelineHost, path: String): List<Double> {
        if (raw(path).isEmpty()) keep(path, host.beatLevels(path))
        return raw(path)
    }
    suspend fun now(host: TimelineHost, path: String, v: Voice): List<Double> { now(host, path); return of(path, v.takeIf { it.beats.isNotEmpty() } ?: return raw(path)) }

    /** Timeline ki saari (chalu) aawazon ke beat, timeline ke second me. */
    fun all(host: TimelineHost, timeline: Timeline) =
        timeline.voices.filter { !it.muted }.flatMap { Beats.onTimeline(it, of(path(host, timeline, it.source), it)) }
}
