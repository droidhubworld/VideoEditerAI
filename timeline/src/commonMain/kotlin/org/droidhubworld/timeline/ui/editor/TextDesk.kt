package org.droidhubworld.timeline.ui.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.droidhubworld.timeline.host.Shelf
import org.droidhubworld.timeline.host.shelf
import org.droidhubworld.timeline.model.*

/** Phone par khula text: `word` = `Timeline.words` me kaunsa (-1 = abhi bana nahi: Titles ka namuna chunte hi banega `span` par); `base` = khulte waqt ki halat. */
internal data class TextJob(val word: Int, val base: History, val titles: Boolean, val tab: Int = TEXT_ALL, val span: Pair<Double, Double> = 0.0 to 3.0) {
    /** Popup khula hai? (warna text sirf chuna hua hai, uske tool neeche ki patti me) */
    val popup get() = tab != TEXT_PICKED
}
internal const val TEXT_ALL = -1      // likhna aur saare tab ek saath
internal const val TEXT_PICKED = -2   // koi popup nahi; 0.. = `TX_TABS` ka sirf wahi ek tab

/** Phone: text (design M1–M16, M151–M157) ka haal aur kaam; dikhna `PhoneWriteSheet` me. Har text apni patti par (`Words`). `free` = clip, overlay, aawaz... jo bhi chuna ho use chhodo. */
internal class TextDesk(link: DeskLink, private val free: () -> Unit) : Desk(link) {
    var writing by mutableStateOf<TextJob?>(null)
    var writeAll by mutableStateOf(false)   // "Apply to All"
    var dragged0 by mutableStateOf<Timeline?>(null)   // preview par khinchna shuru hote waqt
    val yourText get() = s.shelf(Shelf.YOUR_TEXT)
    fun newText(at: Double = .5) = TextItem(yourText, "#FFFFFF", "fade", look = TextLook(x = .5, y = at).write())
    /** Khula ya chuna hua text. */
    val item: TextItem? get() = writing?.let { timeline.words.getOrNull(it.word)?.item }

    private fun put(next: Timeline) { val open = writing ?: return; onHistory(if (next == open.base.present) open.base else open.base.push(next)) }
    /** `from` ka roop (jagah chhod kar) `to` par. */
    private fun sameLook(from: TextItem, to: TextItem) = to.copy(color = from.color, size = from.size, anim = from.anim,
        look = to.style.let { at -> from.style.copy(x = at.x, y = at.y, turn = at.turn, from = at.from, till = at.till, under = at.under).write() })
    private fun spread(t: Timeline, item: TextItem) = t.copy(words = t.words.map { it.copy(item = sameLook(item, it.item)) },
        clips = t.clips.map { c -> c.copy(texts = c.texts.map { if (it.text.isEmpty()) it else sameLook(item, it) }) })

    /** Khula text badlo; na ho to naya banao. */
    fun editText(change: (TextItem) -> TextItem) {
        val open = writing ?: return
        val t = current.present
        val at = open.word.takeIf { it in t.words.indices }
        val item = change(at?.let { t.words[it].item } ?: newText())
        var next = if (at != null) Words.set(t, at) { it.copy(item = item) } else Words.add(t, item, open.span.first, open.span.second)
        if (writeAll) next = spread(next, item)
        writing = open.copy(word = at ?: next.words.lastIndex)
        put(next)
    }
    /** "Apply to All" band ho to baaki text khulne se pehle jaise. */
    fun writeEverywhere(all: Boolean) {
        val open = writing ?: return
        writeAll = all
        val t = current.present
        val now = t.words.getOrNull(open.word) ?: return
        put(if (all) spread(t, now.item) else t.copy(clips = open.base.present.clips, words = t.words.mapIndexed { i, w -> if (i == open.word) now else open.base.present.words.getOrNull(i) ?: w }))
    }
    /** Ek aur text: usi samay, thoda neeche. */
    fun addLine() {
        val open = writing ?: return
        val t = current.present
        val y = .5 + .09 * (t.words.count { it.shows(open.span.first + .01) } % 5)
        val next = Words.add(t, newText(y), open.span.first, open.span.second)
        writing = open.copy(word = next.words.lastIndex)
        put(next)
    }
    /** Namuna: khule text par uska roop (matn apna rahe); kai line wala ho to baaki lines usi samay ke naye text. */
    fun useTemplate(style: TitleStyle, words: List<String>) {
        val open = writing ?: return
        val t = current.present
        val old = t.words.getOrNull(open.word)
        val mine = old?.item?.text?.takeIf { it.isNotBlank() && it != yourText }
        val lines = TextRich.pin(if (style.lines.size == 1) listOf(style.lines[0].copy(text = mine ?: words.first())) else style.lines.zip(words) { line, text -> line.copy(text = text) }, t.format).filter { it.text.isNotBlank() }
        // pichhle namune ki baaki lines (isi popup me judi) hatao: do namune ek saath na dikhein
        val kept = t.copy(words = t.words.filterIndexed { i, _ -> i < open.base.present.words.size || i == open.word })
        val at = if (old == null) -1 else kept.words.indexOf(old)
        var next = if (at >= 0) Words.set(kept, at) { it.copy(item = lines[0]) } else Words.add(kept, lines[0], open.span.first, open.span.second)
        val first = if (at >= 0) at else next.words.lastIndex
        lines.drop(1).forEach { next = Words.add(next, it, next.words[first].start, next.words[first].duration) }
        writing = open.copy(word = first)
        put(next)
    }
    fun resetText() {
        val open = writing ?: return
        onHistory(open.base)
        if (open.word !in open.base.present.words.indices) writing = open.copy(word = -1)
    }
    /** Popup band (`keep` = badlav rakho); text bacha ho to chuna hua rahta hai. Popup khula hi na ho to chunav bhi hata. */
    fun closeText(keep: Boolean) {
        val open = writing ?: return
        if (!open.popup) { writing = null; return }
        val t = current.present
        if (!keep) onHistory(open.base)
        else if (t.words.getOrNull(open.word)?.item?.text?.isBlank() == true) put(Words.remove(t, open.word))   // saara matn mita diya
        val left = if (keep) t else open.base.present
        writing = open.copy(tab = TEXT_PICKED, titles = false).takeIf { left.words.getOrNull(open.word)?.item?.text?.isNotBlank() == true }
    }
    /** Badlav rakh kar text poori tarah chhodo. */
    fun leave() { if (writing?.popup == true) closeText(true); writing = null }

    /** Chuna hua text (popup band). */
    val picked get() = writing?.takeIf { !it.popup && it.word in timeline.words.indices }

    /** Timeline par text dabaya: chuno; wahi dobara = chhodo. Playhead nahi hilta. */
    fun pick(i: Int) {
        val same = picked?.word == i
        free()
        writing = timeline.words.getOrNull(i)?.takeIf { !same }?.let { TextJob(i, current, false, TEXT_PICKED, it.start to it.duration) }
    }
    /** Purana, clip ke andar ka text dabaya: apni patti par lao aur chuno (roop aur samay wahi, isliye Undo ka kadam nahi). */
    fun pickIn(clip: Int) {
        val next = Words.free(timeline, clip); if (next == timeline) return
        val i = timeline.words.size
        onHistory(current.copy(present = next)); free()
        writing = next.words.getOrNull(i)?.let { TextJob(i, current.copy(present = next), false, TEXT_PICKED, it.start to it.duration) }
    }
    /** Chune hue text ka ek popup. */
    fun openTab(tab: Int) {
        val open = picked ?: return
        if (playing) onPlay()
        val w = timeline.words[open.word]
        enter(time, w.start, w.duration)?.let { onSeek(it) }
        writeAll = false
        writing = open.copy(base = current, tab = tab, span = w.start to w.duration)
    }
    private fun change(edit: (Timeline, Int) -> Timeline) { val open = picked ?: return; onHistory(current.push(edit(timeline, open.word))) }
    fun remove() { change(Words::remove); writing = null }
    /** Nakal thoda neeche, wahi chuni hui. */
    fun copyLine() {
        val at = timeline.words.size
        change { t, i -> Words.settle(t.copy(words = t.words + t.words[i].let { w -> w.copy(item = w.item.styled { it.copy(y = ((it.y ?: .5) + .08).let { y -> if (y > .95) .1 else y }) }) })) }
        writing = writing?.copy(word = at)
    }
    /** Overlay ke peechhe <-> upar. */
    fun flipUnder() = change { t, i -> Words.set(t, i) { it.copy(item = it.item.styled { l -> l.copy(under = !l.under) }) } }
    val under get() = item?.style?.under == true
    fun canSplit(at: Double) = picked?.let { Words.canSplit(timeline, it.word, at) } == true
    fun split(at: Double) = change { t, i -> Words.split(t, i, at) }

    /** Naya text playhead par. `titles` = Titles ka popup: `clip` (chuni hui, warna playhead wali) ke text par, na ho to poori clip jitna naya. */
    fun openText(titles: Boolean, clip: Int = selected.takeIf { it >= 0 } ?: TimelineModel.sceneAt(timeline, time)) {
        if (clip !in timeline.clips.indices) return
        if (playing) onPlay()
        free()   // text apni cheez hai: uski clip nahi chuni jati
        writeAll = false
        if (!titles) { writing = TextJob(-1, current, false, span = minOf(time, maxOf(0.0, timeline.totalSeconds - TimelineModel.MIN)) to 3.0); return addLine() }
        val next = Words.free(timeline, clip); if (next != timeline) onHistory(current.copy(present = next))
        val from = TimelineModel.starts(next)[clip]; val long = next.clips[clip].duration
        enter(time, from, long)?.let { onSeek(it) }
        val at = next.words.indexOfFirst { it.start < from + long - .01 && it.end > from + .01 }
        writing = TextJob(at, current.copy(present = next), true, span = from to long)
    }

    // ---- preview par khinchna: har pal ka hisaab uthate waqt wali halat se ----
    fun grab() { writing = writing?.let { it.copy(base = if (it.popup) it.base else current) }; dragged0 = current.present }
    fun dragText(dx: Double, dy: Double, grow: Double, turn: Double) {
        val open = writing ?: return
        val t = dragged0 ?: return
        if (open.word !in t.words.indices) return
        put(Words.set(t, open.word) { w -> w.copy(item = w.item.copy(size = (w.item.size * grow).toInt().coerceIn(24, 320)).styled {
            it.copy(x = ((it.x ?: .5) + dx).coerceIn(-.2, 1.2), y = ((it.y ?: .5) + dy).coerceIn(-.2, 1.2), turn = it.turn + turn) }) })
    }
}
