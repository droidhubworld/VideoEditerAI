package org.droidhubworld.timeline.model

import kotlin.math.floor

/** Text apni patti par: samay timeline ka, kisi clip se bandha nahi. (Purane text `Clip.texts` me; phone par chhute hi yahan aa jate hain: `Words.free`.) */
data class TextBlock(val item: TextItem, val start: Double = 0.0, val duration: Double = 3.0, val lane: Int = 0) {
    val end get() = start + duration
    fun shows(t: Double) = t >= start - 1e-6 && t < end - 1e-6
}

object Words {
    private fun clash(a: TextBlock, b: TextBlock) = a.start < b.end - 1e-6 && b.start < a.end - 1e-6
    private fun tidy(v: Double) = kotlin.math.round(v * 1000) / 1000
    private fun Timeline.with(list: List<TextBlock>) = copy(words = list)

    /** Clip ke andar ke text pehli patti par hain: unki jagah chhodo. */
    private fun taken(t: Timeline): List<TextBlock> = TimelineModel.starts(t).mapIndexedNotNull { i, s -> t.clips[i].takeIf { it.texts.isNotEmpty() }?.let { TextBlock(TextItem(), s, it.duration) } }

    /** Kaunsa kis patti par (0 = neeche): maangi hui, takraye to upar. */
    fun lanes(t: Timeline): List<Int> {
        val old = taken(t); val placed = ArrayList<Pair<TextBlock, Int>>()
        return t.words.map { w -> var k = w.lane.coerceAtLeast(0)
            while (k == 0 && old.any { clash(it, w) } || placed.any { (o, l) -> l == k && clash(o, w) }) k++
            k.also { placed += w to it } }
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
    fun remove(t: Timeline, i: Int) = settle(t.with(t.words.filterIndexed { k, _ -> k != i }))
    fun move(t: Timeline, i: Int, start: Double, up: Int = 0): Timeline { val lane = lanes(t).getOrNull(i) ?: return t; return set(t, i) { it.copy(start = tidy(maxOf(0.0, start)), lane = maxOf(0, lane + up)) } }
    fun trim(t: Timeline, i: Int, left: Boolean, to: Double) = set(t, i) { w ->
        if (left) to.coerceIn(0.0, maxOf(0.0, w.end - TimelineModel.MIN)).let { w.copy(start = tidy(it), duration = tidy(w.end - it)) }
        else w.copy(duration = tidy(maxOf(TimelineModel.MIN, to - w.start)))
    }
    fun canSplit(t: Timeline, i: Int, at: Double) = t.words.getOrNull(i)?.let { at - it.start >= .2 && it.end - at >= .2 } == true
    /** Doosra tukda bina aane wali harkat ke, pehla bina jaane wali ke: beech me kuchh jhatka na dikhe. */
    fun split(t: Timeline, i: Int, at: Double) = if (!canSplit(t, i, at)) t else t.words[i].let { w ->
        t.with(t.words.toMutableList().also { it[i] = w.copy(item = w.item.styled { l -> l.copy(out = "") }, duration = tidy(at - w.start)); it.add(i + 1, w.copy(item = w.item.copy(anim = "none"), start = tidy(at), duration = tidy(w.end - at))) }) }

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
