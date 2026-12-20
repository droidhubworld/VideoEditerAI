package org.droidhubworld.timeline.ui

import androidx.compose.runtime.mutableStateMapOf
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.Beats
import org.droidhubworld.timeline.model.Timeline

/** Har gaane ke beat ek hi baar nikalte hain. */
internal object BeatCache {
    private val found = mutableStateMapOf<String, List<Double>>()
    private val running = HashSet<String>()

    /** Apni record ki hui aawaz (voiceover) me beat nahi dhoondhte. */
    fun path(host: TimelineHost, timeline: Timeline, source: String) =
        if (source.substringAfterLast('/').startsWith("voice-")) null else host.resolve(timeline, source)

    fun of(path: String?): List<Double> = path?.let { found[it] }.orEmpty()

    suspend fun load(host: TimelineHost, path: String) {
        if (path in found || !running.add(path)) return
        try { found[path] = host.beats(path) } finally { running.remove(path) }
    }

    /** Timeline ki saari (chalu) aawazon ke beat, timeline ke second me. */
    fun all(host: TimelineHost, timeline: Timeline) =
        timeline.voices.filter { !it.muted }.flatMap { Beats.onTimeline(it, of(path(host, timeline, it.source))) }
}
