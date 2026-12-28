package org.droidhubworld.timeline.model

/** Kai clip mila kar ek (compound): unki apni chhoti project ban kar ek video ban jati hai. Kholne par wahi clips laut aati hain. */
object Compound {
    const val FOLDER = "compound"
    fun isOne(source: String) = "/$FOLDER/" in source

    /** Clips `range` aur unke samay ke andar poori aane wali tasveerein; 0 se shuru. Awaaz ki pattiyan aur caption bahar hi. */
    fun inner(t: Timeline, range: IntRange): Timeline {
        val from = TimelineModel.starts(t)[range.first]; val seconds = range.sumOf { t.clips[it].duration }
        val s = ExportSettings.parse(t.export)
        return t.copy(clips = range.map { t.clips[it] }.mapIndexed { i, c -> if (i == 0) c.copy(transition = "") else c },
            overlays = t.overlays.filter { within(it, from, seconds) }.map { it.copy(start = it.start - from) },
            captions = emptyList(), words = emptyList(), voices = emptyList(), music = null, markers = emptyList(), markerNames = emptyMap(), hiddenRows = "",
            export = s.copy(watermark = false, kind = "mp4", codec = "h264", audio = true, gpu = false).encode())
    }
    private fun within(o: Overlay, from: Double, seconds: Double) = o.start >= from - .05 && o.start + o.duration <= from + seconds + .05

    fun fold(t: Timeline, range: IntRange, video: String): Timeline {
        val from = TimelineModel.starts(t)[range.first]; val seconds = range.sumOf { t.clips[it].duration }; val first = t.clips[range.first]
        return t.copy(clips = t.clips.take(range.first) + Clip(video, duration = seconds, motion = "none", transition = first.transition, transitionSeconds = first.transitionSeconds) + t.clips.drop(range.last + 1),
            overlays = t.overlays.filterNot { within(it, from, seconds) })
    }

    /** Clip `i` ki jagah uske andar ki clips; compound kaata gaya ho to bhi poori lautti hain. */
    fun unfold(t: Timeline, i: Int, inner: Timeline): Timeline {
        val c = t.clips.getOrNull(i) ?: return t
        val from = TimelineModel.starts(t)[i]; val more = inner.totalSeconds - c.duration
        return t.copy(clips = t.clips.take(i) + inner.clips.mapIndexed { k, x -> if (k == 0) x.copy(transition = c.transition, transitionSeconds = c.transitionSeconds) else x } + t.clips.drop(i + 1),
            overlays = t.overlays.map { if (t.linked && it.start >= from + c.duration - 1e-6) it.copy(start = it.start + more) else it } + inner.overlays.map { it.copy(start = it.start + from) },
            voices = t.voices.map { if (t.linked && it.start >= from + c.duration - 1e-6) it.copy(start = it.start + more) else it })
    }
}
