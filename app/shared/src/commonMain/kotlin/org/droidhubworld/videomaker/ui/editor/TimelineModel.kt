package org.droidhubworld.videomaker.ui.editor

import org.droidhubworld.videomaker.model.Reel
import org.droidhubworld.videomaker.model.Scene
import kotlin.math.roundToInt

/**
 * reel.json -> timeline. Koi alag format nahi: har scene pichhle ke khatam hote hi shuru hota hai, isliye
 * shuru ka samay = pehle walon ki duration ka jod. Har kaam ek naya [Reel] lautata hai (purana nahi badalta).
 */
object TimelineModel {
    const val MIN = 0.5
    const val MAX = 60.0

    /** Dasve hisse tak (reel.json me 2.9999999 na jaye). */
    fun round1(v: Double) = (v * 10).roundToInt() / 10.0

    fun starts(r: Reel): List<Double> {
        var t = 0.0
        return r.scenes.map { val s = t; t += it.duration; s }
    }

    /** `t` second par kaun sa scene; aakhir ke baad aakhri. Scene na hon to -1. */
    fun sceneAt(r: Reel, t: Double): Int {
        var end = 0.0
        r.scenes.forEachIndexed { i, s -> end += s.duration; if (t < end - 1e-6) return i }
        return r.scenes.lastIndex
    }

    /** Scene ke andar `local` second par video ka kaun sa second dikhta hai. */
    fun sourceTime(s: Scene, local: Double) = s.start + local * s.speed

    fun update(r: Reel, i: Int, s: Scene) = if (i !in r.scenes.indices) r else r.copy(scenes = r.scenes.toMutableList().also { it[i] = s })

    /** Daayan kinara: lambai badlo. */
    fun setDuration(r: Reel, i: Int, d: Double): Reel {
        val s = r.scenes.getOrNull(i) ?: return r
        return update(r, i, s.copy(duration = round1(d.coerceIn(MIN, MAX))))
    }

    /** Baayan kinara: `delta` second (timeline par) aage = video der se shuru, scene utna chhota. Video ke 0 se peeche nahi. */
    fun trimStart(r: Reel, i: Int, delta: Double): Reel {
        val s = r.scenes.getOrNull(i) ?: return r
        val d = delta.coerceIn(maxOf(-s.start / s.speed, s.duration - MAX), s.duration - MIN)
        return update(r, i, s.copy(start = round1(maxOf(0.0, s.start + d * s.speed)), duration = round1(s.duration - d)))
    }

    fun move(r: Reel, from: Int, to: Int): Reel {
        if (from !in r.scenes.indices || to !in r.scenes.indices || from == to) return r
        return r.copy(scenes = r.scenes.toMutableList().also { it.add(to, it.removeAt(from)) })
    }

    /** Clip ko `shift` second khiskaya: uska naya beech jahan pade, wahi uski nayi jagah. */
    fun dropIndex(r: Reel, i: Int, shift: Double): Int {
        val s = r.scenes.getOrNull(i) ?: return i
        val centre = starts(r)[i] + s.duration / 2 + shift
        var t = 0.0; var index = 0
        r.scenes.forEachIndexed { k, o -> if (k != i) { if (centre > t + o.duration / 2) index++; t += o.duration } }
        return index
    }

    fun canSplit(r: Reel, t: Double): Boolean {
        val i = sceneAt(r, t); if (i < 0) return false
        val local = t - starts(r)[i]
        return local >= MIN - 1e-6 && r.scenes[i].duration - local >= MIN - 1e-6
    }

    /** Playhead par kaato: text pehle tukde me rehta hai, doosra wahi video aage se chalata hai. */
    fun split(r: Reel, t: Double): Reel {
        if (!canSplit(r, t)) return r
        val i = sceneAt(r, t); val s = r.scenes[i]
        val local = round1(t - starts(r)[i])
        val a = s.copy(duration = local)
        val b = s.copy(start = round1(sourceTime(s, local)), duration = round1(s.duration - local), lines = emptyList())
        return r.copy(scenes = r.scenes.toMutableList().also { it[i] = a; it.add(i + 1, b) })
    }

    fun delete(r: Reel, i: Int) = if (i !in r.scenes.indices) r else r.copy(scenes = r.scenes.filterIndexed { k, _ -> k != i })

    fun duplicate(r: Reel, i: Int): Reel {
        val s = r.scenes.getOrNull(i) ?: return r
        return r.copy(scenes = r.scenes.toMutableList().also { it.add(i + 1, s) })
    }
}

/** Undo / redo. `push` sirf asli badlav par. */
data class History(val present: Reel, val past: List<Reel> = emptyList(), val future: List<Reel> = emptyList(), val saved: Reel = present) {
    val dirty get() = present != saved
    fun push(r: Reel) = if (r == present) this else copy(present = r, past = (past + present).takeLast(100), future = emptyList())
    fun undo() = if (past.isEmpty()) this else copy(present = past.last(), past = past.dropLast(1), future = listOf(present) + future)
    fun redo() = if (future.isEmpty()) this else copy(present = future.first(), past = past + present, future = future.drop(1))
}
