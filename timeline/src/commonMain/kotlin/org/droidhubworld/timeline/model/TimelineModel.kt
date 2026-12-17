package org.droidhubworld.timeline.model

import kotlin.math.roundToInt

/**
 * timeline.json -> timeline. Koi alag format nahi: har scene pichhle ke khatam hote hi shuru hota hai, isliye
 * shuru ka samay = pehle walon ki duration ka jod. Har kaam ek naya [Timeline] lautata hai (purana nahi badalta).
 */
object TimelineModel {
    const val MIN = 0.5
    const val MAX = 60.0

    /** Dasve hisse tak (timeline.json me 2.9999999 na jaye). */
    fun round1(v: Double) = (v * 10).roundToInt() / 10.0

    fun starts(r: Timeline): List<Double> {
        var t = 0.0
        return r.clips.map { val s = t; t += it.duration; s }
    }

    /** `t` second par kaun sa scene; aakhir ke baad aakhri. Clip na hon to -1. */
    fun sceneAt(r: Timeline, t: Double): Int {
        var end = 0.0
        r.clips.forEachIndexed { i, s -> end += s.duration; if (t < end - 1e-6) return i }
        return r.clips.lastIndex
    }

    /** Clip ke andar `local` second par video ka kaun sa second dikhta hai. */
    fun sourceTime(s: Clip, local: Double) = s.start + local * s.speed

    fun update(r: Timeline, i: Int, s: Clip) = if (i !in r.clips.indices) r else r.copy(clips = r.clips.toMutableList().also { it[i] = s })

    /** Daayan kinara: lambai badlo. */
    fun setDuration(r: Timeline, i: Int, d: Double): Timeline {
        val s = r.clips.getOrNull(i) ?: return r
        return update(r, i, s.copy(duration = round1(d.coerceIn(MIN, MAX))))
    }

    /** Baayan kinara: `delta` second (timeline par) aage = video der se shuru, scene utna chhota. Video ke 0 se peeche nahi. */
    fun trimStart(r: Timeline, i: Int, delta: Double): Timeline {
        val s = r.clips.getOrNull(i) ?: return r
        val d = delta.coerceIn(maxOf(-s.start / s.speed, s.duration - MAX), s.duration - MIN)
        return update(r, i, s.copy(start = round1(maxOf(0.0, s.start + d * s.speed)), duration = round1(s.duration - d)))
    }

    fun move(r: Timeline, from: Int, to: Int): Timeline {
        if (from !in r.clips.indices || to !in r.clips.indices || from == to) return r
        return r.copy(clips = r.clips.toMutableList().also { it.add(to, it.removeAt(from)) })
    }

    /** Clip ko `shift` second khiskaya: uska naya beech jahan pade, wahi uski nayi jagah. */
    fun dropIndex(r: Timeline, i: Int, shift: Double): Int {
        val s = r.clips.getOrNull(i) ?: return i
        val centre = starts(r)[i] + s.duration / 2 + shift
        var t = 0.0; var index = 0
        r.clips.forEachIndexed { k, o -> if (k != i) { if (centre > t + o.duration / 2) index++; t += o.duration } }
        return index
    }

    fun canSplit(r: Timeline, t: Double): Boolean {
        val i = sceneAt(r, t); if (i < 0) return false
        val local = t - starts(r)[i]
        return local >= MIN - 1e-6 && r.clips[i].duration - local >= MIN - 1e-6
    }

    /** Playhead par kaato: text pehle tukde me rehta hai, doosra wahi video aage se chalata hai. */
    fun split(r: Timeline, t: Double): Timeline {
        if (!canSplit(r, t)) return r
        val i = sceneAt(r, t); val s = r.clips[i]
        val local = round1(t - starts(r)[i])
        val a = s.copy(duration = local)
        val b = s.copy(start = round1(sourceTime(s, local)), duration = round1(s.duration - local), texts = emptyList(), transition = "")
        return r.copy(clips = r.clips.toMutableList().also { it[i] = a; it.add(i + 1, b) })
    }

    /** Aakhir me nayi clips. */
    fun append(r: Timeline, added: List<Clip>) = if (added.isEmpty()) r else r.copy(clips = r.clips + added)

    fun delete(r: Timeline, i: Int) = if (i !in r.clips.indices) r else r.copy(clips = r.clips.filterIndexed { k, _ -> k != i })

    fun duplicate(r: Timeline, i: Int): Timeline {
        val s = r.clips.getOrNull(i) ?: return r
        return r.copy(clips = r.clips.toMutableList().also { it.add(i + 1, s) })
    }
}

/** Undo / redo. `push` sirf asli badlav par. */
data class History(val present: Timeline, val past: List<Timeline> = emptyList(), val future: List<Timeline> = emptyList(), val saved: Timeline = present) {
    val dirty get() = present != saved
    fun push(r: Timeline) = if (r == present) this else copy(present = r, past = (past + present).takeLast(100), future = emptyList())
    fun undo() = if (past.isEmpty()) this else copy(present = past.last(), past = past.dropLast(1), future = listOf(present) + future)
    fun redo() = if (future.isEmpty()) this else copy(present = future.first(), past = past + present, future = future.drop(1))
}
