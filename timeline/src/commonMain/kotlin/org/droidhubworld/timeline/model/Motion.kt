package org.droidhubworld.timeline.model

import kotlin.math.*

/** Ek keyframe: `t` clip ke shuru se second; `x`/`y` frame ke hisse me khiskav, `scale` guna, `turn` degree, `alpha` guna.
 * `ease` = is se agle keyframe tak ki chaal (`Ease.IDS`; "" = ek jaisi). */
data class Key(val t: Double, val x: Double = 0.0, val y: Double = 0.0, val scale: Double = 1.0, val turn: Double = 0.0, val alpha: Double = 1.0, val ease: String = "")

/** Keyframe curves. */
object Ease {
    val IDS = listOf("", "quadin", "quadout", "quadinout", "cubein", "cubeout", "cubeinout", "back", "overshoot", "elastic", "bounce",
        "sinein", "sineout", "sineinout", "expoin", "expoout")
    /** Phone ke Graphs me aur (desktop ki grid me abhi nahi): gol, pichhe / aage nikal kar lautna, aur lehar. */
    val MORE = listOf("circular", "reboundin", "reboundout", "flow1", "flow2", "flow3", "flow4")

    /** Apni curve: "b:x1:y1:x2:y2", do haindal (samay 0..1, badlav; 1 se bahar bhi). */
    fun custom(h: List<Double>) = "b:" + h.joinToString(":") { "${round(it * 1000) / 1000}" }

    /** Graph ke do haindal [x1, y1, x2, y2]; back / elastic / bounce jaisi curve do haindal se nahi banti: null. */
    fun handles(id: String): List<Double>? = when (id) {
        "" -> listOf(1 / 3.0, 1 / 3.0, 2 / 3.0, 2 / 3.0)
        "quadin" -> listOf(1 / 3.0, 0.0, 2 / 3.0, 1 / 3.0)
        "quadout" -> listOf(1 / 3.0, 2 / 3.0, 2 / 3.0, 1.0)
        "quadinout" -> listOf(.45, 0.0, .55, 1.0)
        "cubein" -> listOf(1 / 3.0, 0.0, 2 / 3.0, 0.0)
        "cubeout" -> listOf(1 / 3.0, 1.0, 2 / 3.0, 1.0)
        "cubeinout" -> listOf(.65, 0.0, .35, 1.0)
        "sinein" -> listOf(.12, 0.0, .39, 0.0)
        "sineout" -> listOf(.61, 1.0, .88, 1.0)
        "sineinout" -> listOf(.37, 0.0, .63, 1.0)
        else -> if (!id.startsWith("b:")) null else id.drop(2).split(':').mapNotNull(String::toDoubleOrNull).takeIf { it.size == 4 }
    }

    /** `n` barabar seedhiyan, har ek apne aap me dheere shuru aur dheere khatm. */
    private fun steps(p: Double, n: Int): Double { val k = (p * n).toInt().coerceIn(0, n - 1); val q = p * n - k; return (k + q * q * (3 - 2 * q)) / n }

    fun at(id: String, p: Double): Double = when (id) {
        "quadin" -> p * p
        "quadout" -> 1 - (1 - p) * (1 - p)
        "quadinout" -> if (p < .5) 2 * p * p else 1 - 2 * (1 - p) * (1 - p)
        "cubein" -> p * p * p
        "cubeout" -> 1 - (1 - p).pow(3)
        "cubeinout" -> if (p < .5) 4 * p * p * p else 1 - 4 * (1 - p).pow(3)
        "back" -> p * p * (2.7 * p - 1.7)                                   // pehle peechhe khinchta hai
        "overshoot" -> 1 + 2.7 * (p - 1).pow(3) + 1.7 * (p - 1).pow(2)      // aage nikal kar lautta hai
        "elastic" -> if (p <= 0.0) 0.0 else if (p >= 1.0) 1.0 else 2.0.pow(-10 * p) * sin((p * 10 - .75) * 2 * PI / 3) + 1
        "bounce" -> when {
            p < 1 / 2.75 -> 7.5625 * p * p
            p < 2 / 2.75 -> (p - 1.5 / 2.75).let { 7.5625 * it * it + .75 }
            p < 2.5 / 2.75 -> (p - 2.25 / 2.75).let { 7.5625 * it * it + .9375 }
            else -> (p - 2.625 / 2.75).let { 7.5625 * it * it + .984375 }
        }
        "sinein" -> 1 - cos(p * PI / 2)
        "sineout" -> sin(p * PI / 2)
        "sineinout" -> (1 - cos(p * PI)) / 2
        "expoin" -> if (p <= 0.0) 0.0 else 2.0.pow(10 * p - 10)
        "expoout" -> if (p >= 1.0) 1.0 else 1 - 2.0.pow(-10 * p)
        "circular" -> if (p < .5) (1 - sqrt(1 - 4 * p * p)) / 2 else (sqrt(maxOf(0.0, 1 - 4 * (1 - p) * (1 - p))) + 1) / 2
        "reboundin" -> p * p * (3.6 * p - 2.6)                              // pehle ~20% ulti taraf
        "reboundout" -> 1 - at("reboundin", 1 - p)                          // ~20% aage nikal kar lautna
        "flow1" -> p + .26 * sin(2 * PI * p)                                // aage, thoda wapas, phir aage
        "flow2" -> .5 + 4 * (p - .5).pow(3)                                 // tez, beech me thehraav, tez
        "flow3" -> steps(p, 2)                                              // do kadam
        "flow4" -> steps(p, 3)                                              // teen kadam
        else -> if (!id.startsWith("b:")) p else handles(id)?.let { (x1, y1, x2, y2) -> TextAnim.bezier(x1.toFloat(), y1.toFloat(), x2.toFloat(), y2.toFloat(), p.toFloat()).toDouble() } ?: p
    }
}

/** Keyframes ki list ek string me: "t,x,y,scale,turn,alpha,ease;..." */
object Keys {
    /** Itne paas wala keyframe "isi pal ka" mana jata hai. */
    const val NEAR = 0.1

    fun parse(keys: String): List<Key> = if (keys.isEmpty()) emptyList() else keys.split(';').mapNotNull { item ->
        val p = item.split(',')
        val n = p.take(6).mapNotNull(String::toDoubleOrNull)
        if (n.size < 6) null else Key(n[0], n[1], n[2], n[3], n[4], n[5], p.getOrElse(6) { "" })
    }.sortedBy { it.t }

    private fun r(v: Double) = round(v * 10000) / 10000
    fun write(list: List<Key>) = list.sortedBy { it.t }.joinToString(";") { "${r(it.t)},${r(it.x)},${r(it.y)},${r(it.scale)},${r(it.turn)},${r(it.alpha)},${it.ease}" }

    /** Is pal ki haalat (`t` par); keyframe na hon to kuch nahi badalta. */
    fun value(list: List<Key>, t: Double): Key {
        val first = list.firstOrNull() ?: return Key(t)
        if (t <= first.t) return first.copy(t = t)
        val i = list.indexOfLast { it.t <= t }
        val a = list[i]
        val b = list.getOrNull(i + 1) ?: return a.copy(t = t)
        val p = Ease.at(a.ease, (t - a.t) / (b.t - a.t))
        fun mix(u: Double, v: Double) = u + (v - u) * p
        return Key(t, mix(a.x, b.x), mix(a.y, b.y), mix(a.scale, b.scale), mix(a.turn, b.turn), mix(a.alpha, b.alpha), a.ease)
    }

    /** Animation In/Out aur keyframes dono milakar (preview aur render yahi). `moving` false = animation chhodo. */
    fun pose(animIn: String, animOut: String, keys: String, t: Double, duration: Double, moving: Boolean = true, animSeconds: Double = ClipAnim.SECONDS): AnimPose {
        val anim = if (moving) ClipAnim.pose(animIn, animOut, t, duration, animSeconds) else AnimPose()
        if (keys.isEmpty()) return anim
        val k = value(parse(keys), t)
        return AnimPose((anim.alpha * k.alpha).toFloat().coerceIn(0f, 1f), (anim.scale * k.scale).toFloat().coerceAtLeast(0.01f),
            (anim.dx + k.x).toFloat(), (anim.dy + k.y).toFloat(), (anim.turn + k.turn).toFloat())
    }

    /** `t` par keyframe ka number; nahi to -1. */
    fun at(keys: String, t: Double) = parse(keys).indexOfFirst { abs(it.t - t) <= NEAR }

    /** `t` wala keyframe badlo, na ho to (us pal ki haalat se) banao. */
    fun set(keys: String, t: Double, change: (Key) -> Key): String {
        val list = parse(keys).toMutableList()
        val i = list.indexOfFirst { abs(it.t - t) <= NEAR }
        if (i >= 0) list[i] = change(list[i])
        else list += change(value(list, t).copy(t = t, ease = list.lastOrNull { it.t < t }?.ease ?: ""))
        return write(list)
    }

    /**
     * `t` par dikhne wali opacity = `value`. Cheez ki apni opacity (`base`) keyframe me ghul jati hai aur 1 ho jati hai:
     * warna base kam hone par (1.2% tak dekha gaya) keyframe use kabhi upar nahi la sakta tha. Baaki pal jaise dikhte the waise hi. Lautata hai (keys, nayi base).
     */
    fun opacity(keys: String, base: Double, t: Double, value: Double): Pair<String, Double> {
        val whole = if (base >= 1.0) keys else write(parse(keys).map { it.copy(alpha = it.alpha * base) })
        return set(whole, t) { it.copy(alpha = value.coerceIn(0.0, 1.0)) } to 1.0
    }

    /** ◆ button: ho to hatao, warna jodo. */
    fun toggle(keys: String, t: Double): String {
        val list = parse(keys)
        val i = list.indexOfFirst { abs(it.t - t) <= NEAR }
        return if (i >= 0) write(list.filterIndexed { k, _ -> k != i }) else set(keys, t) { it }
    }

    /** `t` jin do keyframes ke beech hai unme se pehle wale ka number; nahi to -1. */
    fun between(keys: String, t: Double): Int {
        val list = parse(keys)
        val i = list.indexOfLast { it.t <= t + 1e-6 }
        return if (i >= 0 && i < list.lastIndex) i else -1
    }

    fun ease(keys: String, index: Int, ease: String) = write(parse(keys).mapIndexed { i, k -> if (i == index) k.copy(ease = ease) else k })

    /** Clip ka `from`..`to` wala hissa (kaatne aur baayen trim ke liye); samay 0 se. */
    fun slice(keys: String, from: Double, to: Double): String {
        if (keys.isEmpty()) return ""
        val list = parse(keys)
        val inside = list.filter { it.t > from + NEAR && it.t < to - NEAR }.map { it.copy(t = it.t - from) }
        val head = value(list, from).copy(t = 0.0)
        val tail = value(list, to).copy(t = to - from)
        return write(listOf(head) + inside + tail)
    }

    /** Speed badalne par keyframe usi nisbat se. */
    fun stretch(keys: String, factor: Double) = if (keys.isEmpty()) "" else write(parse(keys).map { it.copy(t = it.t * factor) })

    /** Baayen trim: keyframe video ke usi pal par rahein. */
    fun shift(keys: String, by: Double) = if (keys.isEmpty() || by == 0.0) keys else write(parse(keys).map { it.copy(t = it.t - by) })

    /** makereel.py ke liye: har kadam [t, scale, turn, x, y, alpha]; beech me seedhi rekha. */
    fun track(keys: String, duration: Double): List<List<Double>> {
        val list = parse(keys)
        if (list.isEmpty()) return emptyList()
        val steps = (48 / maxOf(1, list.size - 1)).coerceIn(2, 12)
        val times = listOf(0.0) + list.zipWithNext().flatMap { (a, b) -> (0 until (if (a.ease.isEmpty()) 1 else steps)).map { a.t + (b.t - a.t) * it / (if (a.ease.isEmpty()) 1 else steps) } } + list.last().t + duration
        return times.filter { it >= 0.0 && it <= duration }.distinct().sorted().map { t ->
            value(list, t).let { listOf(r(t), r(it.scale), r(it.turn), r(it.x), r(it.y), r(it.alpha)) }
        }
    }
}

/** Nishana kis kism ka: 0 = clip, 1 = overlay, ye = apni patti wala text. */
const val AIM_WORD = 3
/** Us nishane ke keyframe aur mask. */
fun Timeline.keysOf(at: Pair<Int, Int>?) = when (at?.first) { null -> null; AIM_WORD -> words.getOrNull(at.second)?.keys; 1 -> overlays.getOrNull(at.second)?.keys; else -> clips.getOrNull(at.second)?.keys }.orEmpty()
fun Timeline.maskOf(at: Pair<Int, Int>?) = when (at?.first) { null -> null; AIM_WORD -> words.getOrNull(at.second)?.mask; 1 -> overlays.getOrNull(at.second)?.mask; else -> clips.getOrNull(at.second)?.mask }.orEmpty()

/** `at` = (1 = overlay, 0 = clip), kaunsa: uske keyframes badlo. */
fun Timeline.withKeys(at: Pair<Int, Int>, change: (String) -> String) =
    if (at.first == AIM_WORD) Words.keyed(this, at.second, change)
    else if (at.first == 1) copy(overlays = overlays.mapIndexed { k, o -> if (k == at.second) o.copy(keys = change(o.keys)) else o })
    else copy(clips = clips.mapIndexed { k, c -> if (k == at.second) c.copy(keys = change(c.keys)) else c })

/** `at` ki opacity; keyframe hon to badlav sirf `local` (us cheez ke andar ka samay) wale keyframe me. */
fun Timeline.withOpacity(at: Pair<Int, Int>, value: Double, local: Double): Timeline {
    val overlay = at.first == 1
    val (keys, now) = (if (overlay) overlays.getOrNull(at.second)?.let { it.keys to it.opacity } else clips.getOrNull(at.second)?.let { it.keys to it.opacity }) ?: return this
    if (keys.isNotEmpty()) { val (k, base) = Keys.opacity(keys, now, local, value)
        return if (overlay) copy(overlays = overlays.mapIndexed { i, o -> if (i == at.second) o.copy(keys = k, opacity = base) else o })
            else copy(clips = clips.mapIndexed { i, c -> if (i == at.second) c.copy(keys = k, opacity = base) else c }) }
    return if (overlay) copy(overlays = overlays.mapIndexed { i, o -> if (i == at.second) o.copy(opacity = value) else o })
    else copy(clips = clips.mapIndexed { i, c -> if (i == at.second) c.copy(opacity = value) else c })
}

/** `at` kab se kab tak: (shuru, lambai). */
fun Timeline.span(at: Pair<Int, Int>): Pair<Double, Double>? =
    if (at.first == AIM_WORD) words.getOrNull(at.second)?.let { it.start to it.duration } else
    if (at.first == 1) overlays.getOrNull(at.second)?.let { it.start to it.duration }
    else clips.getOrNull(at.second)?.let { TimelineModel.starts(this)[at.second] to it.duration }

/**
 * Kisi cheez ki sheet kholte waqt playhead kahan jaye taaki wo cheez dikhe; null = jahan hai wahin. Bahar ho to shuru par.
 * Theek ant par (aakhri keyframe) shuru par nahi, aakhri frame par: us pal agli clip shuru ho chuki hoti hai, isliye zara sa peeche.
 */
fun enter(time: Double, start: Double, length: Double): Double? {
    val end = start + length
    return when {
        time < start || time > end + 1e-6 -> start
        time > end - 1e-6 -> maxOf(start, end - 0.02)
        else -> null
    }
}
