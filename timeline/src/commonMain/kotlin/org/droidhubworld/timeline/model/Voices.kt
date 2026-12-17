package org.droidhubworld.timeline.model

/** Voiceover patti ke kaam: kaatna, nakal, kinare se chhota-bada. Ek hi patti hai, isliye record ek dusre par nahi chadhte. */
object Voices {
    const val SHORTEST = 0.3

    fun canSplit(t: Timeline, i: Int, at: Double) = t.voices.getOrNull(i)?.let { at - it.start >= SHORTEST && it.start + it.duration - at >= SHORTEST } == true

    fun split(t: Timeline, i: Int, at: Double): Timeline {
        if (!canSplit(t, i, at)) return t
        val v = t.voices[i]
        val cut = at - v.start
        val left = v.copy(duration = cut, total = v.length)
        val right = v.copy(start = at, from = v.from + cut, duration = v.duration - cut, total = v.length)
        return t.copy(voices = t.voices.toMutableList().also { it[i] = left; it.add(i + 1, right) })
    }

    fun delete(t: Timeline, i: Int) = t.copy(voices = t.voices.filterIndexed { k, _ -> k != i })

    /** Nakal asli ke baad ki pehli khali jagah par (jagah kam ho to utni hi lambi). Jagah na ho to null. */
    fun duplicate(t: Timeline, i: Int): Timeline? {
        val v = t.voices.getOrNull(i) ?: return null
        var at = v.start + v.duration
        for (o in t.voices.sortedBy { it.start }) {
            if (o.start + o.duration <= at + 1e-6) continue
            if (o.start - at >= minOf(v.duration, SHORTEST)) break
            at = o.start + o.duration
        }
        val next = t.voices.filter { it.start >= at - 1e-6 }.minOfOrNull { it.start } ?: t.totalSeconds
        val room = minOf(next, t.totalSeconds) - at
        if (room < SHORTEST) return null
        return t.copy(voices = t.voices + v.copy(start = at, duration = minOf(v.duration, room), total = v.length))
    }

    /** Baayan kinara `by` second khiskao (+ = chhota). Recording ki shuruaat aur pichhle record se aage nahi. */
    fun trimStart(t: Timeline, i: Int, by: Double): Voice? {
        val v = t.voices.getOrNull(i) ?: return null
        val before = t.voices.filterIndexed { k, o -> k != i && o.start < v.start }.maxOfOrNull { it.start + it.duration } ?: 0.0
        val low = minOf(0.0, maxOf(-v.from, before - v.start, -v.start))
        val d = by.coerceIn(low, maxOf(low, v.duration - SHORTEST))
        return v.copy(start = v.start + d, from = v.from + d, duration = v.duration - d, total = v.length)
    }

    /** Daayan kinara `by` second (+ = lamba): recording, video aur agle record se aage nahi. */
    fun trimEnd(t: Timeline, i: Int, by: Double): Voice? {
        val v = t.voices.getOrNull(i) ?: return null
        val next = t.voices.filterIndexed { k, o -> k != i && o.start > v.start }.minOfOrNull { it.start } ?: t.totalSeconds
        val high = maxOf(0.0, minOf(v.length - v.from - v.duration, next - v.start - v.duration, t.totalSeconds - v.start - v.duration))
        val d = by.coerceIn(minOf(SHORTEST - v.duration, 0.0), high)
        return v.copy(duration = v.duration + d, total = v.length)
    }
}
