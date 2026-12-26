package org.droidhubworld.timeline.model

/**
 * Effects ki apni patti ka ek effect: `id` = `Effects` ka naam (insaan wale `BODY` nahi), samay timeline ka.
 * `all` = main video ke saath overlay aur titles par bhi; false = sirf main video par.
 */
data class Fx(val id: String, val start: Double = 0.0, val duration: Double = 3.0, val strength: Double = 1.0, val all: Boolean = false) {
    fun shows(t: Double) = t >= start - 1e-6 && t < start + duration - 1e-6
}

object FxTrack {
    /** Ek nishane par ek saath itne hi effect (preview ki parat pehle se bani rehti hain). */
    const val DEPTH = 6
    val IDS = Effects.IDS - "none" - Effects.PENDING.toSet() + Effects.MORE

    private fun clash(a: Fx, b: Fx) = a.start < b.start + b.duration - 1e-6 && b.start < a.start + a.duration - 1e-6
    /** Kaunsa kis patti par (0 = neeche): pehle wala neeche, takraye to upar. Isi kram me lagte hain. */
    fun rows(list: List<Fx>): List<Int> {
        val out = IntArray(list.size)
        list.forEachIndexed { i, f -> var row = 0; while ((0 until i).any { out[it] == row && clash(list[it], f) }) row++; out[i] = row }
        return out.toList()
    }
    /** `t` par lagne wale, lagne ke kram me. */
    fun live(list: List<Fx>, t: Double, all: Boolean) = list.filter { it.all == all && it.shows(t) && it.id in IDS }.take(DEPTH)

    private fun Timeline.with(list: List<Fx>) = copy(fx = list)
    /** Playhead par naya, 3 second ya jitna bacha ho; ant ke paas ho to thoda pehle se. */
    fun add(t: Timeline, id: String, at: Double, all: Boolean = false): Timeline {
        val total = t.totalSeconds
        if (total < TimelineModel.MIN) return t
        val start = TimelineModel.round1(kotlin.math.floor(at.coerceIn(0.0, total - TimelineModel.MIN) * 10 + 1e-6) / 10)
        return t.with(t.fx + Fx(id, start, minOf(3.0, total - start), all = all))
    }
    fun set(t: Timeline, i: Int, change: (Fx) -> Fx) = t.with(t.fx.mapIndexed { k, f -> if (k == i) change(f) else f })
    fun remove(t: Timeline, i: Int) = t.with(t.fx.filterIndexed { k, _ -> k != i })
    fun duplicate(t: Timeline, i: Int) = t.fx.getOrNull(i)?.let { t.with(t.fx + it) } ?: t
    fun move(t: Timeline, i: Int, start: Double) = set(t, i) { it.copy(start = start.coerceIn(0.0, maxOf(0.0, t.totalSeconds - it.duration))) }
    /** Kinara `to` second par. */
    fun trim(t: Timeline, i: Int, left: Boolean, to: Double) = set(t, i) { f ->
        val end = f.start + f.duration
        if (left) to.coerceIn(0.0, maxOf(0.0, end - TimelineModel.MIN)).let { f.copy(start = it, duration = end - it) }
        else f.copy(duration = to.coerceIn(f.start + TimelineModel.MIN, maxOf(f.start + TimelineModel.MIN, t.totalSeconds)) - f.start)
    }
    fun canSplit(t: Timeline, i: Int, at: Double) = t.fx.getOrNull(i)?.let { at - it.start >= TimelineModel.MIN && it.start + it.duration - at >= TimelineModel.MIN } == true
    fun split(t: Timeline, i: Int, at: Double) = if (!canSplit(t, i, at)) t else t.fx[i].let { f ->
        t.with(t.fx.toMutableList().also { it[i] = f.copy(duration = at - f.start); it.add(i + 1, f.copy(start = at, duration = f.start + f.duration - at)) }) }
}

/**
 * Ek effect ka ek pal, shader ke liye taiyar: preview aur Android export dono yahi chalate hain. `kind` 1..19 = `Effects.SPATIAL`, 22.. = `Effects.MORE`,
 * 20 = rang (`more` = 3x3 + 3 jod), 21 = camera (`more` = zoom, x, y).
 */
class FxPass(val kind: Int, val seconds: Float, val mix: Float, val more: FloatArray = FloatArray(12)) {
    companion object {
        const val COLOR = 20
        const val CAMERA = 21
        /** null = is pal kuchh nahi badalta. */
        fun of(f: Fx, t: Double): FxPass? {
            val local = (t - f.start).coerceAtLeast(0.0)
            Effects.kind(f.id).takeIf { it > 0 }?.let { return FxPass(it, local.toFloat(), f.strength.toFloat()) }
            if (f.id in Effects.MOTION) return Effects.camera(f.id, (local / f.duration).coerceIn(0.0, 1.0), local, strength = f.strength).let { (z, x, y) ->
                FxPass(CAMERA, local.toFloat(), 1f, FloatArray(12).also { it[0] = z.toFloat(); it[1] = x.toFloat(); it[2] = y.toFloat() }) }
            return Effects.color(null, f.id, local, f.strength)?.let { FxPass(COLOR, local.toFloat(), 1f, it) }
        }
    }
}
