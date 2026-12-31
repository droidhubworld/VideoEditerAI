package org.droidhubworld.timeline.model

/** Clip ki jagah doosri file, ya usi file ka doosra pal: lambai, jagah, transition, rang aur effect wahi (isliye beat par kataav bhi wahi). */
object Swap {
    /** `length` = nayi file kitni lambi; photo = 0. */
    fun put(t: Timeline, i: Int, source: String, from: Double, length: Double): Timeline {
        val old = t.clips.getOrNull(i) ?: return t; val photo = length <= 0 || Cutout.isPhoto(source); val same = source == old.source
        // jo cheezein purani file se judi thin: saaf ki aawaz, brush ka mask, chehre ka raasta, bani hui copy
        val base = if (same) old else old.copy(source = source, original = "", effects = "", remade = "", follow = "", chroma = if (Cutout.isCustom(old.chroma)) "" else old.chroma)
        if (photo) return TimelineModel.update(t, i, base.copy(start = 0.0, speed = 1.0, curve = "", motion = if (old.motion == "none" && !Cutout.isPhoto(old.source)) "in" else old.motion))
        // chhoti video: clip chhoti nahi hoti, dheemi chalti hai
        val speed = minOf(old.speed, length / old.duration).coerceAtLeast(.25); val need = old.duration * speed
        return TimelineModel.update(t, i, base.copy(start = round3(from.coerceIn(0.0, maxOf(0.0, length - need))), speed = speed, curve = if (speed < old.speed) "" else old.curve, duration = if (need > length + 1e-6) TimelineModel.round1(length / speed) else old.duration,
            motion = if (Cutout.isPhoto(old.source) && !same && old.motion in Effects.MOTION) "none" else old.motion))
    }
    private fun round3(v: Double) = kotlin.math.round(v * 1000) / 1000
    /** Is file ke kaunse hisse reel me pehle se lage hain (clip `but` chhodkar). */
    fun used(t: Timeline, source: String, but: Int): List<ClosedFloatingPointRange<Double>> = t.clips.withIndex().filter { (k, c) -> k != but && c.source == source }.map { (_, c) -> c.start..c.start + c.duration * c.speed }
}
