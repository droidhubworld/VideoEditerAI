package org.droidhubworld.timeline.model

import kotlin.math.abs
import kotlin.math.round

/**
 * Mask ke keyframe: jagah, naap, ghumav, naram kinara aur kone samay ke saath badlein (aakar aur `reverse` poore mask ke ek hi).
 * Usi `mask` string me, taaki copy, undo, preset aur project me apne aap saath chale: "<Mask>|t,x,y,w,h,turn,feather,round,ease;..."
 * Keyframe na hon to string bilkul purani jaisi. Samay clip / overlay ke shuru se second.
 */
object MaskKeys {
    class At(val t: Double, val mask: Mask, val ease: String = "")

    private fun r(v: Double) = round(v * 10000) / 10000
    fun moving(mask: String) = '|' in mask

    fun parse(mask: String): List<At> {
        val base = Mask.parse(mask) ?: return emptyList()
        return mask.substringAfter('|', "").split(';').mapNotNull { item ->
            val p = item.split(','); val n = p.take(8).mapNotNull(String::toDoubleOrNull)
            if (n.size < 8) null else At(n[0], base.copy(x = n[1], y = n[2], w = n[3], h = n[4], turn = n[5], feather = n[6], round = n[7]), p.getOrElse(8) { "" })
        }.sortedBy { it.t }
    }

    private fun write(base: Mask, list: List<At>) = base.write() + if (list.isEmpty()) "" else "|" + list.sortedBy { it.t }.joinToString(";") {
        val m = it.mask; (listOf(it.t, m.x, m.y, m.w, m.h, m.turn, m.feather, m.round).map(::r) + it.ease).joinToString(",") }

    /** Ek aur keyframe, jaisa diya waisa (paas wale se milaye bina). */
    fun add(mask: String, t: Double, value: Mask, ease: String = "") = Mask.parse(mask)?.let { write(it, parse(mask) + At(t, value, ease)) } ?: mask

    /** Is pal ka mask. */
    fun at(mask: String, t: Double): Mask? {
        val list = parse(mask)
        if (list.isEmpty()) return Mask.parse(mask)
        val i = list.indexOfLast { it.t <= t }
        if (i < 0) return list.first().mask
        if (i == list.lastIndex) return list[i].mask
        val a = list[i]; val b = list[i + 1]
        val p = Ease.at(a.ease, (t - a.t) / (b.t - a.t))
        fun mix(v: (Mask) -> Double) = v(a.mask) + (v(b.mask) - v(a.mask)) * p
        // Rebound jaisi chaal seema se bahar jati hai: naap aur kinara ulte na hon
        return a.mask.copy(x = mix { it.x }, y = mix { it.y }, w = mix { it.w }.coerceAtLeast(0.0), h = mix { it.h }.coerceAtLeast(0.0), turn = mix { it.turn },
            feather = mix { it.feather }.coerceIn(0.0, 1.0), round = mix { it.round }.coerceIn(0.0, 1.0))
    }

    /** `at` string me; bina keyframe ke jaisa ka waisa. */
    fun now(mask: String, t: Double) = if (moving(mask)) at(mask, t)?.write().orEmpty() else mask

    fun times(mask: String) = parse(mask).map { it.t }

    /**
     * Mask badla (`value` = is pal ka poora naya mask, "" = hatao). Keyframe hon to badlav `t` wale me (na ho to naya banta hai);
     * naya aakar ya ulta poore mask par, chaal waisi hi.
     */
    fun put(mask: String, t: Double, value: String): String {
        val new = Mask.parse(value) ?: return ""
        val list = parse(mask); val old = at(mask, t)
        if (list.isEmpty() || old == null) return new.write()
        if (old.shape != new.shape) return write(new, list.map { At(it.t, it.mask.to(new.shape).copy(reverse = new.reverse), it.ease) })
        if (old.reverse != new.reverse) return write(new, list.map { At(it.t, it.mask.copy(reverse = new.reverse), it.ease) })
        val i = list.indexOfFirst { abs(it.t - t) <= Keys.NEAR }
        return write(list[0].mask, if (i >= 0) list.mapIndexed { k, it -> if (k == i) At(it.t, new, it.ease) else it }
            else list + At(t, new, list.lastOrNull { it.t < t }?.ease.orEmpty()))
    }

    /** ◆ button: ho to hatao (aakhri hate to wahi roop thehra rahe), warna jodo. */
    fun toggle(mask: String, t: Double): String {
        val now = at(mask, t) ?: return mask
        val list = parse(mask)
        val i = list.indexOfFirst { abs(it.t - t) <= Keys.NEAR }
        return if (i < 0) write(now, list + At(t, now, list.lastOrNull { it.t < t }?.ease.orEmpty())) else write(now, list.filterIndexed { k, _ -> k != i })
    }

    /** `t` jin do ke beech hai unme se pehle ka number; -1 = beech me nahi. */
    fun between(mask: String, t: Double): Int { val list = parse(mask); val i = list.indexOfLast { it.t <= t + 1e-6 }; return if (i >= 0 && i < list.lastIndex) i else -1 }
    fun easeAt(mask: String, index: Int) = parse(mask).getOrNull(index)?.ease.orEmpty()
    fun ease(mask: String, index: Int, ease: String) = again(mask) { list -> list.mapIndexed { i, k -> if (i == index) At(k.t, k.mask, ease) else k } }

    private fun again(mask: String, change: (List<At>) -> List<At>): String {
        val base = Mask.parse(mask)
        return if (!moving(mask) || base == null) mask else write(base, change(parse(mask)))
    }
    /** Kaatna, speed aur baayan trim: `Keys` jaise hi. */
    fun slice(mask: String, from: Double, to: Double) = again(mask) { list ->
        listOf(At(0.0, at(mask, from)!!, list.lastOrNull { it.t <= from }?.ease.orEmpty())) + list.filter { it.t > from + Keys.NEAR && it.t < to - Keys.NEAR }.map { At(it.t - from, it.mask, it.ease) } + At(to - from, at(mask, to)!!)
    }
    fun stretch(mask: String, factor: Double) = again(mask) { list -> list.map { At(it.t * factor, it.mask, it.ease) } }
    fun shift(mask: String, by: Double) = if (by == 0.0) mask else again(mask) { list -> list.map { At(it.t - by, it.mask, it.ease) } }

    /** makereel.py ke liye: kuchh pal, beech me seedhi rekha. */
    fun track(mask: String, duration: Double): List<Pair<Double, Mask>> {
        val list = parse(mask)
        if (list.isEmpty()) return emptyList()
        val times = listOf(0.0) + list.zipWithNext().flatMap { (a, b) -> val n = if (a.ease.isEmpty() && a.mask.round == b.mask.round) 1 else 12; (0 until n).map { a.t + (b.t - a.t) * it / n } } + listOfNotNull(list.lastOrNull()?.t) + duration
        return times.filter { it in 0.0..duration }.distinct().sorted().map { r(it) to at(mask, it)!! }
    }
}
