package org.droidhubworld.timeline.ui.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.droidhubworld.timeline.host.Shelf
import org.droidhubworld.timeline.host.shelf
import org.droidhubworld.timeline.model.*

/** Phone par khula text tool: kis clip ki kaunsi line; `base` = khulte waqt ki halat. */
internal data class TextJob(val clip: Int, val line: Int, val base: History, val titles: Boolean)

/** Phone: text (design M1–M16, M151–M157) ka haal aur kaam; dikhna `PhoneWriteSheet` me. */
internal class TextDesk(link: DeskLink) : Desk(link) {
    var writing by mutableStateOf<TextJob?>(null)
    var writeAll by mutableStateOf(false)   // "Apply to All"
    var dragged0 by mutableStateOf<Timeline?>(null)   // preview par khinchna shuru hote waqt
    val yourText get() = s.shelf(Shelf.YOUR_TEXT)
    fun newText(at: Double = .5) = TextItem(yourText, "#FFFFFF", "fade", look = TextLook(x = .5, y = at).write())
    fun putText(next: Timeline) { val open = writing ?: return; onHistory(if (next == open.base.present) open.base else open.base.push(next)) }
    /** `from` ka roop (jagah chhod kar) `to` par. */
    fun sameLook(from: TextItem, to: TextItem) = to.copy(color = from.color, size = from.size, anim = from.anim,
        look = to.style.let { at -> from.style.copy(x = at.x, y = at.y, turn = at.turn, from = at.from, till = at.till).write() })
    fun spread(t: Timeline, item: TextItem) = t.copy(clips = t.clips.map { c -> c.copy(texts = c.texts.map { if (it.text.isEmpty()) it else sameLook(item, it) }) })
    /** Chuni line badlo; line na ho to nayi banao. */
    fun editText(change: (TextItem) -> TextItem) {
        val open = writing ?: return
        val t = current.present
        val c = t.clips.getOrNull(open.clip) ?: return
        val at = if (open.line in c.texts.indices) open.line else c.texts.size
        val lines = if (open.line in c.texts.indices) c.texts else c.texts + newText()
        val item = change(lines[at])
        var next = TimelineModel.update(t, open.clip, c.copy(texts = lines.mapIndexed { k, o -> if (k == at) item else o }))
        if (writeAll) next = spread(next, item)
        writing = open.copy(line = at)
        putText(next)
    }
    /** "Apply to All" band ho to baaki clips khulne se pehle jaise. */
    fun writeEverywhere(all: Boolean) {
        val open = writing ?: return
        writeAll = all
        val t = current.present
        val c = t.clips.getOrNull(open.clip) ?: return
        val item = c.texts.getOrNull(open.line) ?: return
        putText(if (all) spread(t, item) else TimelineModel.update(open.base.present, open.clip, c))
    }
    fun addLine() {
        val open = writing ?: return
        val t = current.present
        val c = t.clips.getOrNull(open.clip) ?: return
        val y = .5 + .09 * (c.texts.size % 5)
        writing = open.copy(line = c.texts.size)
        putText(TimelineModel.update(t, open.clip, c.copy(texts = TextRich.pin(c.texts, t.format) + newText(y))))
    }
    /** Namuna: chuni line par uska roop (matn apna rahe); kai line wala ho to clip ki saari line wahi. */
    fun useTemplate(style: TitleStyle, words: List<String>) {
        val open = writing ?: return
        val t = current.present
        val c = t.clips.getOrNull(open.clip) ?: return
        val old = c.texts.getOrNull(open.line)
        val mine = old?.text?.takeIf { it.isNotBlank() && it != yourText }
        val lines: List<TextItem>
        val at: Int
        if (style.lines.size == 1) {
            val line = style.lines[0].copy(text = mine ?: words.first())
            at = if (old != null) open.line else c.texts.size
            lines = if (old != null) c.texts.mapIndexed { k, o -> if (k == open.line) line else o } else c.texts + line
        } else {
            lines = style.lines.zip(words) { line, text -> line.copy(text = text) }
            at = 0
        }
        writing = open.copy(line = at)
        putText(TimelineModel.update(t, open.clip, c.copy(texts = lines)))
    }
    fun resetText() {
        val open = writing ?: return
        val was = open.base.present.clips.getOrNull(open.clip) ?: return
        putText(TimelineModel.update(open.base.present, open.clip, was))
        if (open.line !in was.texts.indices) writing = open.copy(line = was.texts.indexOfFirst { it.text.isNotEmpty() })
    }
    fun closeText(keep: Boolean) {
        val open = writing ?: return
        val t = current.present
        val c = t.clips.getOrNull(open.clip)
        if (!keep) onHistory(open.base)
        // saara matn mita diya to wo line bhi nahi (khali line sunehri lakeer banti hai)
        else if (c != null && c.texts.getOrNull(open.line)?.text?.isBlank() == true)
            putText(TimelineModel.update(t, open.clip, c.copy(texts = c.texts.filterIndexed { k, _ -> k != open.line })))
        writing = null
    }
    
    /** `add` = nayi line; warna clip ki pehli likhi line. */
    fun openText(titles: Boolean, add: Boolean, clip: Int = selected.takeIf { it >= 0 } ?: TimelineModel.sceneAt(timeline, time)) {
        val t = current.present
        val c = t.clips.getOrNull(clip) ?: return
        if (playing) onPlay()
        onPicked(clip)
        val start = TimelineModel.starts(t)[clip]
        if (time < start || time >= start + c.duration) onSeek(start)
        val first = c.texts.indexOfFirst { it.text.isNotEmpty() }
        writeAll = false
        writing = TextJob(clip, if (add) -1 else first, current, titles)
        if (add || first < 0 && !titles) addLine()
    }
    // ---- preview par khinchna: har pal ka hisaab uthate waqt wali halat se ----
    fun grab(line: Int) { writing = writing?.copy(line = line); dragged0 = current.present }
    fun dragText(dx: Double, dy: Double, grow: Double, turn: Double) {
        val open = writing ?: return
        val t = dragged0 ?: return
        val was = t.clips.getOrNull(open.clip) ?: return
        if (open.line !in was.texts.indices) return
        val lines = TextRich.pin(was.texts, t.format).mapIndexed { i, o ->
            if (i != open.line) o else o.copy(size = (o.size * grow).toInt().coerceIn(24, 320)).styled {
                it.copy(x = ((it.x ?: .5) + dx).coerceIn(-.2, 1.2), y = ((it.y ?: .5) + dy).coerceIn(-.2, 1.2), turn = it.turn + turn)
            }
        }
        putText(TimelineModel.update(t, open.clip, was.copy(texts = lines)))
    }
}
