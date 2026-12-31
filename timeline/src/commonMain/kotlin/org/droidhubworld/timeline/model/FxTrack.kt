package org.droidhubworld.timeline.model

/**
 * Effects ki apni patti ka ek effect: `id` = `Effects` ka naam (insaan wale `BODY` nahi), samay timeline ka.
 * `all` = main video ke saath overlay aur titles par bhi; false = sirf main video par.
 */
data class Fx(val id: String, val start: Double = 0.0, val duration: Double = 3.0, val strength: Double = 1.0, val all: Boolean = false,
    /** Sirf rang wali patti par (`isLook`): Adjust ke maan (`FxTrack.TUNES`). */
    val adjust: Map<String, Double> = emptyMap(),
    /** `all` na ho tab: main video ke saath overlay ki kitni neeche wali pattiyan bhi (`lane` < `level`); 0 = sirf main video. "Arrange layers" isi se effect ko overlay ke neeche rakhta hai. */
    val level: Int = 0,
    /** `FxKeys`: samay ke saath kitna. */
    val keys: String = "") {
    /** Filter / Adjust ki patti: `id` = "look:" + filter ("look:" akela = sirf Adjust). */
    val isLook get() = id.startsWith(FxTrack.LOOK)
    val filter get() = if (isLook) id.removePrefix(FxTrack.LOOK) else ""
    fun shows(t: Double) = t >= start - 1e-6 && t < start + duration - 1e-6
}

object FxTrack {
    /** Ek nishane par ek saath itne hi effect (preview ki parat pehle se bani rehti hain). */
    const val DEPTH = 6
    val IDS = Effects.IDS - "none" - Effects.PENDING.toSet() + Effects.MORE + Pro.IDS

    const val LOOK = "look:"
    /** Rang wali patti par chalne wale sudhaar: jo ek hi rang-matrix me aate hain (blur, sharpen, vignette, HSL sirf clip par). */
    val TUNES = Adjust.PHONE - Adjust.DETAIL
    private val KNOWN by lazy { IDS.toHashSet() }; private val FILTERS by lazy { Filters.ALL.toHashSet() }
    fun known(id: String) = if (id.startsWith(LOOK)) id.removePrefix(LOOK) in FILTERS else id in KNOWN
    /** Patti ka rang-matrix (12 ank), gehrai samet; null = kuchh nahi badalta. */
    fun look(f: Fx): FloatArray? = Filters.look(f.filter, tuned(f))
    /** Wahi, `much` hissa hi (0 = asli rang). */
    fun look(f: Fx, much: Double): FloatArray? = look(f)?.let { m -> if (much >= 1) m else if (much <= 0) null else { val k = much.toFloat(); FloatArray(12) { i -> (if (i < 9 && i % 4 == 0) 1 - k else 0f) + m[i] * k } } }
    fun tuned(f: Fx) = f.adjust + (Filters.MIX to f.strength - 1)

    private fun clash(a: Fx, b: Fx) = a.start < b.start + b.duration - 1e-6 && b.start < a.start + a.duration - 1e-6
    /** Kaunsa kis patti par (0 = neeche): pehle wala neeche, takraye to upar. Isi kram me lagte hain. */
    fun rows(list: List<Fx>): List<Int> {
        val out = IntArray(list.size)
        /** Effects pehle, filter / Adjust ki pattiyan unke baad apni alag qataar me. */
        fun put(look: Boolean, from: Int) = list.forEachIndexed { i, f -> if (f.isLook == look) { var row = from; while ((0 until i).any { list[it].isLook == look && out[it] == row && clash(list[it], f) }) row++; out[i] = row } }
        put(false, 0); put(true, (list.indices.filter { !list[it].isLook }.maxOfOrNull { out[it] } ?: -1) + 1)
        return out.toList()
    }
    /** `t` par lagne wale, lagne ke kram me. */
    fun live(list: List<Fx>, t: Double, all: Boolean, level: Int = 0) = list.filter { it.all == all && (all || it.level == level) && it.shows(t) && known(it.id) }.take(DEPTH)
    /** Overlay ki pattiyon ke beech jahan-jahan effect hai (`Fx.level`), neeche se upar. Samay nahi dekhte: chalte waqt parat badle to video player naya ban jata. */
    fun levels(list: List<Fx>) = list.filter { !it.all && it.level > 0 }.map { it.level }.distinct().sorted()

    private fun Timeline.with(list: List<Fx>) = copy(fx = list)
    /** Playhead par naya, 3 second ya jitna bacha ho; ant ke paas ho to thoda pehle se. */
    fun add(t: Timeline, id: String, at: Double, all: Boolean = false): Timeline {
        val total = t.totalSeconds
        if (total < TimelineModel.MIN) return t
        val start = TimelineModel.round1(kotlin.math.floor(at.coerceIn(0.0, total - TimelineModel.MIN) * 10 + 1e-6) / 10)
        return t.with(t.fx + Fx(id, start, minOf(3.0, total - start), all = all))
    }
    /** Filter / Adjust ki patti: playhead se us clip ke ant tak (kam se kam 3 second). */
    fun addLook(t: Timeline, filter: String, at: Double, all: Boolean = false, adjust: Map<String, Double> = emptyMap()): Timeline {
        val next = add(t, LOOK + filter, at, all); val i = next.fx.lastIndex; if (next === t || i < 0) return t
        val f = next.fx[i]; val clip = TimelineModel.sceneAt(t, f.start); val end = TimelineModel.starts(t).getOrElse(clip) { 0.0 } + (t.clips.getOrNull(clip)?.duration ?: 0.0)
        return set(next, i) { it.copy(duration = maxOf(it.duration, end - f.start), adjust = adjust) }
    }
    fun set(t: Timeline, i: Int, change: (Fx) -> Fx) = t.with(t.fx.mapIndexed { k, f -> if (k == i) change(f) else f })
    fun remove(t: Timeline, i: Int) = t.with(t.fx.filterIndexed { k, _ -> k != i })
    fun duplicate(t: Timeline, i: Int) = t.fx.getOrNull(i)?.let { t.with(t.fx + it) } ?: t
    /** Sabse upar lao (aakhir me lage); pehle se upar ho to sabse neeche. Naya number bhi. */
    fun restack(t: Timeline, i: Int): Pair<Timeline, Int> = t.fx.getOrNull(i)?.let { f -> val rest = t.fx.filterIndexed { k, _ -> k != i }
        if (i == t.fx.lastIndex) t.with(listOf(f) + rest) to 0 else t.with(rest + f) to rest.size } ?: (t to i)
    fun move(t: Timeline, i: Int, start: Double) = set(t, i) { it.copy(start = start.coerceIn(0.0, maxOf(0.0, t.totalSeconds - it.duration))) }
    /** Kinara `to` second par. */
    fun trim(t: Timeline, i: Int, left: Boolean, to: Double) = set(t, i) { f ->
        val end = f.start + f.duration
        if (left) to.coerceIn(0.0, maxOf(0.0, end - TimelineModel.MIN)).let { f.copy(start = it, duration = end - it, keys = FxKeys.shift(f.keys, it - f.start)) }
        else f.copy(duration = to.coerceIn(f.start + TimelineModel.MIN, maxOf(f.start + TimelineModel.MIN, t.totalSeconds)) - f.start)
    }
    fun canSplit(t: Timeline, i: Int, at: Double) = t.fx.getOrNull(i)?.let { at - it.start >= TimelineModel.MIN && it.start + it.duration - at >= TimelineModel.MIN } == true
    fun split(t: Timeline, i: Int, at: Double) = if (!canSplit(t, i, at)) t else t.fx[i].let { f ->
        t.with(t.fx.toMutableList().also { it[i] = f.copy(duration = at - f.start); it.add(i + 1, f.copy(start = at, duration = f.start + f.duration - at, keys = FxKeys.shift(f.keys, at - f.start))) }) }
}

/**
 * Ek effect ka ek pal, shader ke liye taiyar: preview aur Android export dono yahi chalate hain. `kind` 1..19 = `Effects.SPATIAL`, 22.. = `Effects.MORE`,
 * 20 = rang (`more` = 3x3 + 3 jod), 21 = camera (`more` = zoom, x, y).
 */
class FxPass(val kind: Int, val seconds: Float, val mix: Float, val more: FloatArray = FloatArray(12),
    /** Tasveer frame ke kis hisse me hai (0..1): asar usi me chale, bahar kuchh na badle. null = poora frame. */
    val box: CropRect? = null,
    /** Effect khatam hone me kitne second (sirf `Pro`). */
    val left: Float = 99f,
    /** Overlay par: khaali jagah kaali nahi, paardarshi (sirf `Pro`). */
    val clear: Boolean = false) {
    fun within(box: CropRect?) = if (box == null) this else FxPass(kind, seconds, mix, more, box, left, clear)
    /** Shader ka `uKind`: premium me number shader chunta hai, isliye wahan bacha hua samay jata hai. */
    val code: Float get() = if (kind >= org.droidhubworld.timeline.preview.PRO_FIRST) left + (if (clear) CLEAR else 0f) else kind.toFloat()
    companion object {
        const val COLOR = 20
        const val CAMERA = 21
        /** `code` me itna juda ho to `clear`. */
        const val CLEAR = 1000f
        /**
         * Clip ya overlay ke apne `motion` ka pixel effect is pal; na ho to null. `clear` = overlay par. Ruke hue bilkul shuru par khulne wale effect nahi (`playing` false):
         * warna cheez hi nahi dikhti.
         */
        fun on(motion: String, local: Double, duration: Double, strength: Double, clear: Boolean = false, playing: Boolean = true): FxPass? {
            val kind = Effects.kind(motion); if (kind == 0 || strength <= 0) return null
            if (!playing && local <= .001 && Pro.opens(motion)) return null
            val t = local.coerceAtLeast(0.0)
            return Pro.pass(motion, t, duration - t, strength, clear) ?: FxPass(kind, t.toFloat(), strength.toFloat())
        }
        /** null = is pal kuchh nahi badalta. */
        fun of(f: Fx, t: Double): FxPass? {
            val real = (t - f.start).coerceAtLeast(0.0); val much = if (f.keys.isEmpty()) 1.0 else FxKeys.at(f, real); if (much <= .001) return null
            if (f.isLook) return FxTrack.look(f, much)?.let { FxPass(COLOR, real.toFloat(), 1f, it) }
            val local = real * FxTune.speed(f); val strength = f.strength * much
            Pro.pass(f.id, local, f.start + f.duration - t, strength)?.let { return it }
            Effects.kind(f.id).takeIf { it > 0 }?.let { return FxPass(it, local.toFloat(), strength.toFloat(), FxTune.row(f) ?: FloatArray(12)) }
            if (f.id in Effects.MOTION) return Effects.camera(f.id, (local / f.duration).coerceIn(0.0, 1.0), local, strength = strength).let { (z, x, y) ->
                FxPass(CAMERA, local.toFloat(), 1f, FloatArray(12).also { it[0] = z.toFloat(); it[1] = x.toFloat(); it[2] = y.toFloat() }) }
            return Effects.color(null, f.id, local, strength)?.let { FxPass(COLOR, local.toFloat(), 1f, it) }
        }
    }
}
