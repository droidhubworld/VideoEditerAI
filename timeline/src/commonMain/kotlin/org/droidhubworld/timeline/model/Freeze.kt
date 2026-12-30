package org.droidhubworld.timeline.model

/** Freeze frame: playhead wale pal ki tasveer beech me daalo, baaki cheez uske baad se chale. */
object Freeze {
    const val SECONDS = 3.0

    /** (file, us file ka second) jiski tasveer chahiye. `at` = (1 = overlay, 0 = clip), kaunsa. */
    fun moment(t: Timeline, at: Pair<Int, Int>, time: Double): Pair<String, Double>? =
        if (at.first == 1) t.overlays.getOrNull(at.second)?.takeIf { it.isVideo }?.let { it.source to it.sourceAt(time.coerceIn(it.start, it.start + it.duration)) }
        else t.clips.getOrNull(at.second)?.let { it.source to TimelineModel.sourceTime(it, (time - TimelineModel.starts(t)[at.second]).coerceIn(0.0, it.duration)) }

    /** `time` par gallery me rakhne layak (file, second): chuna overlay playhead ke neeche ho to wahi (tasveer bhi), warna main clip. */
    fun photo(t: Timeline, overlay: Int, time: Double): Pair<String, Double>? =
        t.overlays.getOrNull(overlay)?.takeIf { time >= it.start - 1e-6 && time <= it.start + it.duration + 1e-6 && !Stickers.isSticker(it.source) }
            ?.let { it.source to if (it.isVideo) it.sourceAt(time.coerceIn(it.start, it.start + it.duration)) else 0.0 }
            ?: if (t.clips.isEmpty()) null else moment(t, 0 to TimelineModel.sceneAt(t, time), time)

    /** `still` = us pal ki tasveer ki file. Lautata hai (nayi timeline, tasveer ka number); jagah na ho to null. */
    fun put(t: Timeline, at: Pair<Int, Int>, time: Double, still: String): Pair<Timeline, Int>? =
        if (at.first == 1) overlay(t, at.second, time, still) else clip(t, at.second, time, still)

    private fun clip(t: Timeline, i: Int, time: Double, still: String): Pair<Timeline, Int>? {
        val c = t.clips.getOrNull(i) ?: return null
        val local = (time - TimelineModel.starts(t)[i]).coerceIn(0.0, c.duration)
        // kinare ke bahut paas: kaatne ke bajaye pehle ya baad me
        val cut = if (TimelineModel.canSplit(t, time)) TimelineModel.split(t, time) else t
        val index = if (cut === t && local < TimelineModel.MIN) i else i + 1
        val camera = c.motion !in Effects.COLOR && Effects.kind(c.motion) == 0 && c.motion !in Effects.BODY
        // "in" / "out" ka zoom usi pal par ruka rahe
        val (zoom, x, y) = if (camera && c.zoom == 1.0 && c.crop == null) Effects.camera(c.motion, local / c.duration, local, false, c.strength) else Triple(1.0, .5, .5)
        val photo = c.copy(source = still, start = 0.0, speed = 1.0, curve = "", duration = SECONDS, texts = emptyList(), transition = "", original = "", effects = "",
            motion = if (camera) "none" else c.motion, animIn = "", animOut = "", fadeIn = 0.0, fadeOut = 0.0, preMute = 0.0, sound = "",
            zoom = if (x == .5 && y == .5) c.zoom * zoom else c.zoom, keys = held(c.keys, local))
        return TimelineModel.insert(cut, listOf(photo), index) to index
    }

    private fun overlay(t: Timeline, i: Int, time: Double, still: String): Pair<Timeline, Int>? {
        val o = t.overlays.getOrNull(i) ?: return null
        val local = (time - o.start).coerceIn(0.0, o.duration)
        val split = TimelineModel.canSplitOverlay(t, i, time)
        val base = if (split) TimelineModel.splitOverlay(t, i, time) else t
        val early = !split && local < TimelineModel.MIN
        val from = if (split) base.overlays[i + 1].start else if (early) o.start else o.start + o.duration
        val rest = if (split) base.overlays[i + 1] else if (early) o else null   // tasveer ke baad chalne wala
        val length = minOf(SECONDS, maxOf(TimelineModel.MIN, t.totalSeconds - from - (rest?.duration ?: 0.0)))
        if (t.totalSeconds - from - (if (rest == null) 0.0 else length) < TimelineModel.MIN) return null
        val photo = o.copy(source = still, from = 0.0, total = 0.0, speed = 1.0, curve = "", start = from, duration = length, original = "", effects = "",
            motion = if (o.motion in Effects.COLOR || Effects.kind(o.motion) > 0) o.motion else "", animIn = "", animOut = "", fadeIn = 0.0, fadeOut = 0.0, preMute = 0.0, sound = "",
            keys = held(o.keys, local))
        val left = base.copy(overlays = base.overlays.filterIndexed { k, _ -> !(split && k == i + 1 || early && k == i) })
        var made = TimelineModel.pasteOverlay(left, photo)
        val index = made.overlays.lastIndex
        if (rest != null) made = TimelineModel.pasteOverlay(made, rest.copy(start = from + length))
        return made to index
    }

    /** Us pal ki haalat, poori tasveer bhar wahi. */
    private fun held(keys: String, local: Double) = if (keys.isEmpty()) "" else Keys.write(listOf(Keys.value(Keys.parse(keys), local).copy(t = 0.0, ease = "")))
}
