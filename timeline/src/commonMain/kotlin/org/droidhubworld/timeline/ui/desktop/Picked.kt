package org.droidhubworld.timeline.ui.desktop

import org.droidhubworld.timeline.model.*

/** Clip / overlay par lagi hui wo cheez jo khud chuni ja sakti hai aur jiska apna Inspector hai. */
internal enum class Part { TEXT, EFFECT, TRANSITION, PRESET }

/**
 * `DeskLayout.part`: kis clip (ya overlay) par kya chuna hai; `line` = kaun sa text. Iske saath koi clip chuni nahi rehti.
 * Transition clip `clip` se theek pehle wale jod par hai.
 */
internal data class Picked(val part: Part, val clip: Int = -1, val overlay: Int = -1, val line: Int = 0) {
    /** Undo ke baad ho sakta hai wo cheez ho hi nahi. Khali jod bhi chuna ja sakta hai (library usi par lagati hai). */
    fun on(t: Timeline): Boolean {
        val c = t.clips.getOrNull(clip); val o = t.overlays.getOrNull(overlay)
        return when (part) {
            Part.TEXT -> c != null && line in c.texts.indices
            Part.TRANSITION -> c != null && clip > 0
            Part.EFFECT -> (o?.motion ?: c?.motion).let { !it.isNullOrEmpty() && it != "none" }
            Part.PRESET -> if (o != null) o.preset.isNotEmpty() || o.filter.isNotEmpty() else c != null && (c.preset.isNotEmpty() || c.filter.isNotEmpty())
        }
    }

    /** Kuchh hai jise hataya ja sake (khali jod par nahi). */
    fun full(t: Timeline) = on(t) && (part != Part.TRANSITION || t.clips[clip].transition.isNotEmpty())

    fun put(change: (Clip) -> Clip = { it }, over: (Overlay) -> Overlay = { it }): (Timeline) -> Timeline = { t ->
        if (overlay >= 0) t.copy(overlays = t.overlays.mapIndexed { k, o -> if (k == overlay) over(o) else o })
        else t.clips.getOrNull(clip)?.let { TimelineModel.update(t, clip, change(it)) } ?: t
    }

    fun remove(): (Timeline) -> Timeline = when (part) {
        Part.TEXT -> put({ c -> c.copy(texts = c.texts.filterIndexed { k, _ -> k != line }) })
        Part.EFFECT -> put({ it.copy(motion = "none", strength = 1.0, rest = Rest.set(it.rest, Rest.EFFECT, false)) }, { it.copy(motion = "", strength = 1.0, rest = Rest.set(it.rest, Rest.EFFECT, false)) })
        Part.TRANSITION -> put({ it.copy(transition = "", transitionSeconds = Transitions.SECONDS, ease = "", rest = Rest.set(it.rest, Rest.TRANSITION, false)) })
        Part.PRESET -> put(PresetMark::strip, PresetMark::strip)
    }
}
