package org.droidhubworld.timeline.ui.editor

import org.droidhubworld.timeline.model.*

/**
 * Popup khula rehte timeline bhi chalti hai (kinara kaatna, khiskana). Isliye popup ka maan hamesha abhi wali soochi par lagta hai:
 * `on` wali cheezon par `put`; baaki par `back` (kholte waqt wala maan, "Apply to all" hatane par).
 */
internal fun <T> List<T>.live(before: List<T>, on: (Int) -> Boolean, back: (T, T) -> T, put: (T) -> T): List<T> =
    mapIndexed { k, x -> if (on(k)) put(x) else before.getOrNull(k)?.takeIf { before.size == size }?.let { back(x, it) } ?: x }

/**
 * Speed: lambai har baar kholte waqt wali clip se ginti hai (baar-baar badalne par ghis na jaye).
 * Beech me timeline par kinara kata ho to wahi clip, purani raftaar par, nayi shuruaat ban jati hai.
 */
internal class PaceBook {
    private var opened: Timeline? = null
    private var from = Timeline()
    private var known = Timeline()

    fun from(base: Timeline, now: Timeline): Timeline {
        if (opened !== base) { opened = base; from = base; known = base }
        if (now == known) return from
        val clips = now.clips.mapIndexed { k, c ->
            val was = base.clips.getOrNull(k); val seen = known.clips.getOrNull(k); val old = from.clips.getOrNull(k)
            if (was == null || seen == null || old == null || now.clips.size != base.clips.size) c
            // nayi file (Smooth) bani: ginti wahi rahe
            else if (c == seen || c.source != seen.source || c.remade != seen.remade) old
            else if (was.curve.isEmpty()) TimelineModel.withSpeed(c, was.speed) else TimelineModel.withCurve(c, was.curve)
        }
        val overlays = now.overlays.mapIndexed { k, o ->
            val was = base.overlays.getOrNull(k); val seen = known.overlays.getOrNull(k); val old = from.overlays.getOrNull(k)
            if (was == null || seen == null || old == null || now.overlays.size != base.overlays.size) o
            else if (o == seen || o.source != seen.source || o.remade != seen.remade) old
            else if (was.curve.isEmpty()) TimelineModel.withSpeed(o, was.speed) else TimelineModel.withCurve(o, was.curve)
        }
        // Velocity ke jhatke nayi ginti me phir se bante hain
        from = Velocity.clear(now) { k -> base.clips.getOrNull(k)?.curve != now.clips[k].curve }.copy(clips = clips, overlays = overlays)
        known = now
        return from
    }
    /** Popup ne khud ye banaya: ise timeline ka badlav mat samjho. */
    fun made(t: Timeline): Timeline { known = t; return t }
}
