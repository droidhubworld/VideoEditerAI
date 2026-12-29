package org.droidhubworld.timeline.model

/** Voiceover patti ke kaam: kaatna, nakal, kinare se chhota-bada. Ek patti me record ek dusre par nahi chadhte; jagah na ho to nayi patti (`Voice.lane`). */
object Voices {
    const val SHORTEST = 0.3

    fun canSplit(t: Timeline, i: Int, at: Double) = t.voices.getOrNull(i)?.let { at - it.start >= SHORTEST && it.start + it.duration - at >= SHORTEST } == true

    fun split(t: Timeline, i: Int, at: Double): Timeline {
        if (!canSplit(t, i, at)) return t
        val v = t.voices[i]
        val cut = at - v.start
        val left = v.copy(duration = cut, total = v.length, fadeOut = 0.0, sound = SoundTune.slice(v.sound, 0.0, cut))
        val right = v.copy(fadeIn = 0.0, start = at, from = v.from + cut, duration = v.duration - cut, total = v.length, sound = SoundTune.slice(v.sound, cut, v.duration))
        return t.copy(voices = t.voices.toMutableList().also { it[i] = left; it.add(i + 1, right) })
    }

    /** `preferred` se shuru karke pehli patti jisme `start` se `duration` tak jagah khali ho (na ho to nayi). `except` = khud. */
    fun freeLane(voices: List<Voice>, start: Double, duration: Double, preferred: Int = 0, except: Int = -1): Int {
        fun free(lane: Int) = voices.withIndex().none { (k, o) -> k != except && o.lane == lane && o.start < start + duration - 0.05 && o.start + o.duration > start + 0.05 }
        return if (free(preferred)) preferred else generateSequence(0) { it + 1 }.first(::free)
    }

    /** Nayi aawaz (nikali hui / nakal) khali patti par. */
    fun add(t: Timeline, v: Voice) = t.copy(voices = t.voices + v.copy(lane = freeLane(t.voices, v.start, v.duration, v.lane)))

    /** `start` par le jao; us patti me kisi se takraye to khali patti par. */
    fun move(t: Timeline, i: Int, start: Double): Timeline {
        val v = t.voices.getOrNull(i) ?: return t
        val lane = freeLane(t.voices, start, v.duration, v.lane, i)
        return t.copy(voices = t.voices.mapIndexed { k, o -> if (k == i) o.copy(start = start, lane = lane) else o })
    }

    /** Khali pattiyan hatakar: 0, 1, 2... */
    fun rows(voices: List<Voice>): List<Int> {
        val used = voices.map { it.lane }.distinct().sorted()
        return voices.map { used.indexOf(it.lane) }
    }

    /**
     * Raftaar badalne par bani nayi file: `from`, lambai aur `total` usi anupaat me. Patti me jagah na bache to doosri patti,
     * video ke ant se aage nahi.
     */
    fun retime(t: Timeline, i: Int, from: Double, to: Double, source: String, original: String, effects: String): Timeline {
        val v = t.voices.getOrNull(i) ?: return t
        val k = from / to
        val length = minOf(v.duration * k, maxOf(SHORTEST, t.totalSeconds - v.start))
        val lane = freeLane(t.voices, v.start, length, v.lane, i)
        val next = v.copy(source = source, original = original, effects = effects, from = v.from * k, duration = length, total = if (v.total > 0) v.total * k else v.length * k, lane = lane, sound = SoundTune.stretch(v.sound, k), beats = HandBeats.parse(v.beats).stretch(k).write())
        return t.copy(voices = t.voices.mapIndexed { n, o -> if (n == i) next else o })
    }

    fun delete(t: Timeline, i: Int) = t.copy(voices = t.voices.filterIndexed { k, _ -> k != i })

    /** Nakal asli ke baad ki pehli khali jagah par (jagah kam ho to utni hi lambi); us patti me jagah na ho to doosri patti par. */
    fun duplicate(t: Timeline, i: Int): Timeline? {
        val v = t.voices.getOrNull(i) ?: return null
        val row = t.voices.filter { it.lane == v.lane }
        var at = v.start + v.duration
        for (o in row.sortedBy { it.start }) {
            if (o.start + o.duration <= at + 1e-6) continue
            if (o.start - at >= minOf(v.duration, SHORTEST)) break
            at = o.start + o.duration
        }
        val next = row.filter { it.start >= at - 1e-6 }.minOfOrNull { it.start } ?: t.totalSeconds
        val room = minOf(next, t.totalSeconds) - at
        if (room >= SHORTEST) return t.copy(voices = t.voices + v.copy(start = at, duration = minOf(v.duration, room), total = v.length))
        val length = minOf(v.duration, t.totalSeconds - v.start)
        return if (length < SHORTEST) null else add(t, v.copy(duration = length, total = v.length))
    }

    /** Baayan kinara `by` second khiskao (+ = chhota). Recording ki shuruaat aur pichhle record se aage nahi. */
    fun trimStart(t: Timeline, i: Int, by: Double): Voice? {
        val v = t.voices.getOrNull(i) ?: return null
        val before = t.voices.filterIndexed { k, o -> k != i && o.lane == v.lane && o.start < v.start }.maxOfOrNull { it.start + it.duration } ?: 0.0
        val low = minOf(0.0, maxOf(-v.from, before - v.start, -v.start))
        val d = by.coerceIn(low, maxOf(low, v.duration - SHORTEST))
        return v.copy(start = v.start + d, from = v.from + d, duration = v.duration - d, total = v.length, sound = SoundTune.shift(v.sound, d))
    }

    /** Daayan kinara `by` second (+ = lamba): recording, video aur agle record se aage nahi. `whole` = file asal me kitni lambi (0 = pata nahi, tab `total`): pehle se zyada lambi patti bhi yahin aa jati hai. */
    fun trimEnd(t: Timeline, i: Int, by: Double, whole: Double = 0.0): Voice? {
        val v = t.voices.getOrNull(i) ?: return null
        val next = t.voices.filterIndexed { k, o -> k != i && o.lane == v.lane && o.start > v.start }.minOfOrNull { it.start } ?: t.totalSeconds
        val file = if (whole > v.from + SHORTEST) whole else v.length
        val high = maxOf(minOf(0.0, file - v.from - v.duration), minOf(file - v.from - v.duration, next - v.start - v.duration, t.totalSeconds - v.start - v.duration))
        val d = by.coerceIn(minOf(SHORTEST - v.duration, 0.0), high)
        return v.copy(duration = v.duration + d, total = file)
    }
}
