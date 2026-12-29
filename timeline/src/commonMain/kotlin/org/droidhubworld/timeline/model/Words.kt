package org.droidhubworld.timeline.model

import kotlin.math.floor

/** Text apni patti par: samay timeline ka, kisi clip se bandha nahi. (Purane text `Clip.texts` me; phone par chhute hi yahan aa jate hain: `Words.free`.) */
data class TextBlock(val item: TextItem, val start: Double = 0.0, val duration: Double = 3.0, val lane: Int = 0,
    /** Ek template ki panktiyan: naam ek jaisa ho to sab ek hi patti hain (saath khiskein, katein, hatein); "" = akela. */
    val group: String = "",
    /** `Keys` aur `Mask`, overlay jaise hi; samay is text ke shuru se. Dhuri / mask ka beech = `Words.pivot`. */
    val keys: String = "", val mask: String = "",
    /** `Blend`: neeche ki tasveer se kaise mile; "" = seedha upar. */
    val blend: String = "") {
    val end get() = start + duration
    fun shows(t: Double) = t >= start - 1e-6 && t < end - 1e-6
}

object Words {
    private fun clash(a: TextBlock, b: TextBlock) = a.start < b.end - 1e-6 && b.start < a.end - 1e-6
    private fun tidy(v: Double) = kotlin.math.round(v * 1000) / 1000
    private fun Timeline.with(list: List<TextBlock>) = copy(words = list)

    /** Clip ke andar ke text pehli patti par hain: unki jagah chhodo. */
    private fun taken(t: Timeline): List<TextBlock> = TimelineModel.starts(t).mapIndexedNotNull { i, s -> t.clips[i].takeIf { it.texts.isNotEmpty() }?.let { TextBlock(TextItem(), s, it.duration) } }

    /** Is text ke saathi (khud samet); akela ho to sirf khud. */
    fun mates(t: Timeline, i: Int): List<Int> = t.words.getOrNull(i)?.group.orEmpty().let { g -> if (g.isEmpty()) listOf(i) else t.words.indices.filter { t.words[it].group == g } }
    /** Timeline par iski patti isi naam se dikhti hai (samooh me sabse pehla). */
    fun leads(t: Timeline, i: Int) = t.words[i].group.let { g -> g.isEmpty() || t.words.indexOfFirst { it.group == g } == i }
    /** Text (poore samooh) ka beech, frame ke hisse me: keyframe isi ke gird ghumata / bada karta hai, mask ka beech bhi yahi. */
    fun pivot(t: Timeline, i: Int): Pair<Double, Double> { val m = mates(t, i).map { t.words[it].item.style }; val x = m.map { it.x ?: .5 }; val y = m.map { it.y ?: .5 }; return (x.min() + x.max()) / 2 to (y.min() + y.max()) / 2 }
    /** Is pal (`at` = text ke shuru se second) keyframe lagne ke baad text kaisa: jagah, naap, ghumav. Sirf preview ke gole / chaukhate ke liye. */
    fun posed(t: Timeline, i: Int, at: Double): TextItem {
        val w = t.words[i]; if (w.keys.isEmpty()) return w.item
        val k = Keys.value(Keys.parse(w.keys), at); val (px, py) = pivot(t, i); val wide = TextRich.wide(t.format); val high = TextRich.high(t.format)
        val a = k.turn * kotlin.math.PI / 180; val c = kotlin.math.cos(a) * k.scale; val s = kotlin.math.sin(a) * k.scale
        return w.item.copy(size = maxOf(1, kotlin.math.round(w.item.size * k.scale).toInt())).styled {
            val x = ((it.x ?: .5) - px) * wide; val y = ((it.y ?: .5) - py) * high
            it.copy(x = px + k.x + (x * c - y * s) / wide, y = py + k.y + (x * s + y * c) / high, turn = it.turn + k.turn, free = it.free || k.scale != 1.0) }
    }
    /** Keyframe / mask poore samooh par ek saath. */
    fun keyed(t: Timeline, i: Int, change: (String) -> String) = each(t, i) { it.copy(keys = change(it.keys)) }
    fun blended(t: Timeline, i: Int, blend: String) = each(t, i) { it.copy(blend = blend) }
    fun masked(t: Timeline, i: Int, mask: String) = each(t, i) { it.copy(mask = mask) }
    fun newGroup() = List(8) { "abcdefghijklmnopqrstuvwxyz0123456789".random() }.joinToString("")
    private fun each(t: Timeline, i: Int, change: (TextBlock) -> TextBlock) = mates(t, i).toSet().let { m -> t.with(t.words.mapIndexed { k, w -> if (k in m) change(w) else w }) }

    /** Kaunsa kis patti par (0 = neeche): maangi hui, takraye to upar. Samooh ki ek hi patti. */
    fun lanes(t: Timeline): List<Int> {
        val old = taken(t); val placed = ArrayList<Pair<TextBlock, Int>>(); val seen = HashMap<String, Int>()
        return t.words.map { w -> seen[w.group]?.takeIf { w.group.isNotEmpty() }?.let { return@map it }
            var k = w.lane.coerceAtLeast(0)
            while (k == 0 && old.any { clash(it, w) } || placed.any { (o, l) -> l == k && clash(o, w) }) k++
            k.also { placed += w to it; if (w.group.isNotEmpty()) seen[w.group] = it } }
    }
    /** Khali pattiyan hata kar pakki. */
    fun settle(t: Timeline): Timeline {
        val all = lanes(t); val base = if (taken(t).isEmpty()) emptyList() else listOf(0)
        val used = (all + base).distinct().sorted(); return t.with(t.words.mapIndexed { i, w -> w.copy(lane = used.indexOf(all[i])) })
    }

    /** `at` par naya: 3 second, ya jitna video bacha ho (kam se kam `MIN`). */
    fun add(t: Timeline, item: TextItem, at: Double, seconds: Double = 3.0): Timeline {
        val total = t.totalSeconds
        val start = tidy(floor(at.coerceIn(0.0, maxOf(0.0, total - TimelineModel.MIN)) * 10 + 1e-6) / 10)
        return settle(t.with(t.words + TextBlock(item, start, tidy(minOf(seconds, maxOf(TimelineModel.MIN, total - start))))))
    }
    fun set(t: Timeline, i: Int, change: (TextBlock) -> TextBlock) = t.with(t.words.mapIndexed { k, w -> if (k == i) change(w) else w })
    fun remove(t: Timeline, i: Int) = mates(t, i).toSet().let { m -> settle(t.with(t.words.filterIndexed { k, _ -> k !in m })) }
    /** Nakal usi jagah (Paste jaisi); nayi patti ka number bhi. */
    fun copy(t: Timeline, i: Int): Pair<Timeline, Int> { val m = mates(t, i); val g = if (m.size > 1 || t.words[i].group.isNotEmpty()) newGroup() else ""
        val at = t.words.size; return settle(t.with(t.words + m.map { k -> t.words[k].let { w -> w.copy(group = g) } })) to at + m.indexOf(i) }
    fun move(t: Timeline, i: Int, start: Double, up: Int = 0): Timeline { val lane = lanes(t).getOrNull(i) ?: return t; return each(t, i) { it.copy(start = tidy(maxOf(0.0, start)), lane = maxOf(0, lane + up)) } }
    fun trim(t: Timeline, i: Int, left: Boolean, to: Double) = each(t, i) { w ->
        if (left) to.coerceIn(0.0, maxOf(0.0, w.end - TimelineModel.OVER_MIN)).let { w.copy(start = tidy(it), duration = tidy(w.end - it), keys = Keys.shift(w.keys, tidy(it) - w.start), mask = MaskKeys.shift(w.mask, tidy(it) - w.start)) }
        else w.copy(duration = tidy(maxOf(TimelineModel.OVER_MIN, to - w.start)))
    }
    /** Sabse upar; pehle se upar ho to sabse neeche. Nayi jagah bhi. */
    fun restack(t: Timeline, i: Int): Pair<Timeline, Int> = mates(t, i).let { m -> if (i !in t.words.indices) return t to i
        val mine = m.map { t.words[it] }; val rest = t.words.filterIndexed { k, _ -> k !in m }; val at = m.indexOf(i)
        if (m.last() == t.words.lastIndex) t.with(mine + rest) to at else t.with(rest + mine) to rest.size + at }
    fun canSplit(t: Timeline, i: Int, at: Double) = t.words.getOrNull(i)?.let { at - it.start >= .2 && it.end - at >= .2 } == true
    /** Doosra tukda bina aane wali harkat ke, pehla bina jaane wali ke: beech me kuchh jhatka na dikhe. */
    fun split(t: Timeline, i: Int, at: Double): Timeline {
        if (!canSplit(t, i, at)) return t
        val m = mates(t, i); val g = if (t.words[i].group.isEmpty()) "" else newGroup()
        val first = t.words.mapIndexed { k, w -> if (k in m) w.copy(item = w.item.styled { l -> l.copy(out = "") }, duration = tidy(at - w.start), keys = Keys.slice(w.keys, 0.0, at - w.start), mask = MaskKeys.slice(w.mask, 0.0, at - w.start)) else w }
        val second = m.map { k -> t.words[k].let { w -> w.copy(item = w.item.copy(anim = "none").styled { l -> l.copy(wait = 0.0, deco = TextDeco.still(l.deco)) }, start = tidy(at), duration = tidy(w.end - at), group = g, keys = Keys.slice(w.keys, at - w.start, w.duration), mask = MaskKeys.slice(w.mask, at - w.start, w.duration)) } }
        return t.with(first.take(m.last() + 1) + second + first.drop(m.last() + 1))
    }

    /** Clip `i` ke andar ke likhe text apni patti par: wahi jagah, wahi samay. Sunehri lakeer (khali line) aur beech ki kataar bhi pakki jagah par. */
    fun free(t: Timeline, i: Int): Timeline {
        val c = t.clips.getOrNull(i)?.takeIf { c -> c.texts.any { it.text.isNotBlank() } } ?: return t
        val start = TimelineModel.starts(t)[i]
        val out = TextRich.pin(c.texts, t.format).filter { it.text.isNotBlank() }.map { o ->
            val from = o.style.from; val till = o.style.till.takeIf { it > 0 } ?: c.duration
            TextBlock(o.styled { it.copy(from = 0.0, till = 0.0) }, tidy(start + from), tidy(maxOf(TimelineModel.MIN, till - from))) }
        return settle(TimelineModel.update(t, i, c.copy(texts = emptyList())).let { it.with(it.words + out) })
    }
}

/**
 * Overlay ya text main video ke ant se aage jaye to peechhe apne aap ek khali (kaala) hissa: poora video utna lamba rahe.
 * Wo ek aam photo clip hai (`FILE`), isliye preview aur export me kuchh alag nahi. Zaroorat na rahe to hat jata hai.
 */
object Ending {
    const val FILE = "blank-end.png"
    fun isBlank(source: String) = source.substringAfterLast('/') == FILE
    /** Bina khali hisse ke video kitna lamba. */
    fun real(t: Timeline) = t.clips.dropLastWhile { isBlank(it.source) }.sumOf { it.duration }
    /** Kheenchne ki had: isse aage overlay / text nahi jata. */
    const val ROOM = 60.0

    /** `picture` = khali tasveer ka path (null = ye host nahi bana sakta: jaisa hai waisa). */
    fun fit(t: Timeline, picture: String?): Timeline {
        val main = t.clips.dropLastWhile { isBlank(it.source) }
        if (main.isEmpty() || picture == null && main.size == t.clips.size) return t
        val long = main.sumOf { it.duration }
        val need = maxOf(t.overlays.maxOfOrNull { it.start + it.duration } ?: 0.0, t.words.maxOfOrNull { it.end } ?: 0.0)
        val more = kotlin.math.ceil((need - long) * 10 - 1e-6) / 10
        val last = t.clips.last().takeIf { t.clips.size == main.size + 1 }
        if (more < .05 || picture == null) return if (main.size == t.clips.size) t else t.copy(clips = main)
        if (last != null && kotlin.math.abs(last.duration - more) < 1e-6) return t
        return t.copy(clips = main + (last ?: Clip(picture, motion = "none", volume = 0.0)).copy(duration = more))
    }
}
