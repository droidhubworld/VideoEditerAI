package org.droidhubworld.timeline.model

/** Cut / copy ki hui cheezein. Overlay aur awaaz ka `start` usi jagah se naapa hai jahan paste hoga. */
data class Pieces(val clips: List<Clip> = emptyList(), val overlays: List<Overlay> = emptyList(), val voices: List<Voice> = emptyList()) {
    val isEmpty get() = clips.isEmpty() && overlays.isEmpty() && voices.isEmpty()

    /**
     * Clips `index` par; overlay aur awaaz `at` second se (saath me clips bhi hon to un clips ke shuru se).
     * Jo cheez video ke ant ke baad padti ho wo chhoot jati hai.
     */
    fun paste(t: Timeline, index: Int, at: Double): Timeline {
        var r = TimelineModel.insert(t, clips, index)
        val from = if (clips.isEmpty()) at else TimelineModel.starts(r)[index]
        for (o in overlays) {
            val start = from + o.start
            if (r.totalSeconds - start < TimelineModel.MIN) continue
            r = TimelineModel.pasteOverlay(r, o.copy(start = start))
        }
        for (v in voices) {
            val start = from + v.start
            val room = r.totalSeconds - start
            if (room >= Voices.SHORTEST) r = Voices.add(r, v.copy(start = start, duration = minOf(v.duration, room), total = v.length))
        }
        return r
    }

    companion object {
        fun clip(t: Timeline, i: Int) = Pieces(clips = listOfNotNull(t.clips.getOrNull(i)))
        fun overlay(t: Timeline, i: Int) = Pieces(overlays = listOfNotNull(t.overlays.getOrNull(i)?.copy(start = 0.0, hidden = false, locked = false)))
        fun voice(t: Timeline, i: Int) = Pieces(voices = listOfNotNull(t.voices.getOrNull(i)?.copy(start = 0.0, locked = false)))
        fun all(t: Timeline) = Pieces(t.clips, t.overlays.map { it.copy(locked = false) }, t.voices.map { it.copy(locked = false) })
    }
}
