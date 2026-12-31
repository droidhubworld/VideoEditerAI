package org.droidhubworld.timeline.ui.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.droidhubworld.timeline.host.Shelf
import org.droidhubworld.timeline.host.shelf
import org.droidhubworld.timeline.model.*

/** Phone par khula text: `word` = `Timeline.words` me kaunsa; `base` = khulte waqt ki halat; `type` = khulte hi likhna shuru (keyboard). */
internal data class TextJob(val word: Int, val base: History, val tab: Int = TAB_STYLE, val span: Pair<Double, Double> = 0.0 to 3.0, val type: Boolean = false) {
    /** Popup khula hai? (warna text sirf chuna hua hai, uske tool neeche ki patti me) */
    val popup get() = tab != TEXT_PICKED
}
/** Akshar ki sabse badi unchai (render px): parde se bhi badi. */
internal const val BIGGEST = 2600.0
internal const val TEXT_PICKED = -2   // koi popup nahi
internal const val TAB_STYLE = 0; internal const val TAB_FONT = 1; internal const val TAB_TEMPLATE = 2; internal const val TAB_ART = 3; internal const val TAB_MOTION = 4

/** Phone: text ka haal aur kaam; dikhna `PhoneWriteSheet` me. Har text apni patti par (`Words`). `free` = clip, overlay, aawaz... jo bhi chuna ho use chhodo; `show` = itna hissa ek baar chala kar dikhao (-1 = shuru hone wala bhi roko). */
internal class TextDesk(link: DeskLink, private val free: () -> Unit, private val show: (Double, Double) -> Unit = { _, _ -> }) : Desk(link) {
    /** Text mode: timeline me sirf main video aur text; main menu ka Text isme laata hai, ⌄ bahar. */
    var mode by mutableStateOf(false)
    /** Style ka khula hissa: Text, Border, Background, Shadow, Glow, Align, Position. */
    var part by mutableStateOf(0)
    /** Preview se rang utha rahe hain kis hisse ke liye (`TextReady.TEXT`...), -1 = nahi; aur rang ka chaukor kis ke liye. */
    var drop by mutableStateOf(-1)
    var mix by mutableStateOf(-1); private set
    private var plain: TextItem? = null   // chaukor khulne se pehle ka text
    /** Chalna (ya abhi shuru hone wala dikhana) roko. */
    private fun hush() { show(-1.0, -1.0); if (playing) onPlay() }
    private fun calm() { drop = -1; mix = -1; plain = null }
    var writing by mutableStateOf<TextJob?>(null)
    /** Text to audio ka popup is text (number) par; -1 = band. */
    var speaking by mutableStateOf(-1)
    var writeAll by mutableStateOf(false)   // "Apply to All"
    /** Keyframe ka popup khula: uske khulte waqt ki halat (uske saare khinchne ek hi Undo). null = popup nahi. */
    var posing by mutableStateOf<History?>(null)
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

    /** Khula text (poora samooh) neeche ki tasveer se kaise mile. */
    val blend get() = writing?.let { timeline.words.getOrNull(it.word)?.blend }.orEmpty()
    fun mingle(id: String) { val open = writing ?: return; if (open.word in current.present.words.indices) put(Words.blended(current.present, open.word, id)) }
    fun paint(at: Int, hex: String) = editText { TextReady.paint(it, at, hex) }
    /** Rang ka chaukor kholo; band karo (`keep` = naya rang rakho). */
    fun openMix(at: Int) { drop = -1; plain = item; mix = at; writing = writing?.copy(type = false) }   // lautne par keyboard dobara na khule
    fun closeMix(keep: Boolean) { val was = plain; if (!keep && was != null) editText { was }; calm() }
    /** Jaane ki harkat shuru hone se zara pehle: yahan rukne par text poora dikhta rehta hai. */
    private fun full(w: TextBlock): Double { val l = w.item.style; val out = if (l.out.isEmpty() || l.out == "none") .12 else (l.outSeconds.takeIf { it > 0 } ?: if (TextRich.spelled(l.out)) .6 else .35) + .08; return maxOf(w.start + .1, w.end - out) }
    /** Khule text ka hissa chala kar dikhao: 0 = aana, 1 = jaana, 2 = beech / poora. */
    fun preview(what: Int) {
        val w = timeline.words.getOrNull(writing?.word ?: -1) ?: return
        val l = w.item.style
        when (what) {
            0 -> show(w.start, minOf(w.end, w.start + (l.inSeconds.takeIf { it > 0 } ?: TextRich.inSeconds(w.item.anim)) + .6))
            1 -> show(maxOf(w.start, w.end - (l.outSeconds.takeIf { it > 0 } ?: .35) - .6), w.end)
            else -> show(w.start, full(w))
        }
    }
    /** Kai pankti wale template me agli pankti. */
    private val together get() = writing?.word?.takeIf { it in timeline.words.indices }?.let { Words.mates(timeline, it) }.orEmpty()
    val hasMore get() = together.size > 1
    /** Preview par is pankti ko dabaya. */
    fun toLine(k: Int) { val open = writing ?: return; together.getOrNull(k)?.takeIf { it != open.word }?.let { calm(); writing = open.copy(word = it, type = false) } }
    val lines get() = together
    fun timelineItem(i: Int) = timeline.words[i].item
    fun nextLine() { val open = writing ?: return; val all = together; calm(); writing = open.copy(word = all[(all.indexOf(open.word) + 1) % all.size]) }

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
    private val mine = ArrayList<String?>()   // user ke apne shabd, pankti ke kram se: template badalne par bhi bachein
    /** Khule text par template: panktiyan, sajavat aur harkat template ki, shabd user ke (jo badle hon). */
    fun useTemplate(tpl: TextTemplate?) {
        val open = writing ?: return
        val t = current.present
        val old = together
        old.forEachIndexed { k, i -> while (mine.size <= k) mine += null; t.words[i].item.text.let { x -> if (x.isNotBlank() && x != yourText && !TextTemplates.stock(x)) mine[k] = x } }
        val g = Words.newGroup(); val under = old.firstOrNull()?.let { t.words[it].item.style.under } == true
        val w = old.firstOrNull()?.let { t.words[it] }
        val made = (tpl?.items(t.format) ?: listOf(newText())).mapIndexed { k, it -> TextBlock((mine.getOrNull(k)?.let { x -> it.copy(text = x) } ?: it).styled { l -> l.copy(under = under) }, w?.start ?: open.span.first, w?.duration ?: open.span.second, w?.lane ?: 0, if (tpl == null) "" else g, w?.keys.orEmpty(), w?.mask.orEmpty(), w?.blend.orEmpty()) }
        val at = old.firstOrNull() ?: t.words.size
        val rest = t.words.filterIndexed { i, _ -> i !in old }
        val next = Words.settle(t.copy(words = rest.take(at) + made + rest.drop(at)))
        writing = open.copy(word = at + (tpl?.main ?: 0))
        put(next)
        preview(2)
    }
    /** Popup band (`keep` = badlav rakho); text bacha ho to chuna hua rahta hai. Popup khula hi na ho to chunav bhi hata. */
    fun closeText(keep: Boolean) {
        val open = writing ?: return
        calm()
        if (!open.popup) { writing = null; return }
        val t = current.present
        hush()
        if (!keep) onHistory(open.base)
        else if (open.word in t.words.indices && Words.mates(t, open.word).all { t.words[it].item.text.isBlank() }) put(Words.remove(t, open.word))   // saara matn mita diya
        val left = if (keep) t else open.base.present
        writing = open.copy(tab = TEXT_PICKED, type = false).takeIf { open.word in left.words.indices && Words.mates(left, open.word).any { left.words[it].item.text.isNotBlank() } }
        // ✓ ke baad wahi text shuru se ek baar chal kar dikhe
        if (keep && t != open.base.present) writing?.let { w -> t.words.getOrNull(w.word)?.let { show(it.start, full(it)) } }
    }
    /** Badlav rakh kar text poori tarah chhodo. */
    fun leave() { if (writing?.popup == true) closeText(true); writing = null; mode = false }
    /** Main menu ka Text: mode me aao; pehle se ho to naya text. */
    fun enterMode() { if (mode) return openText(); hush(); writing = null; free(); mode = true }
    /** Back: popup band, phir chunav, phir mode. */
    fun back() { if (mix >= 0) closeMix(false) else if (writing != null) closeText(false) else mode = false }

    /** Chuna hua text (popup band). */
    val picked get() = writing?.takeIf { !it.popup && it.word in timeline.words.indices }

    /** Timeline par text dabaya: chuno; wahi dobara = chhodo. Playhead nahi hilta. */
    fun pick(i: Int) {
        val same = picked?.word == i
        free(); mode = true
        writing = timeline.words.getOrNull(i)?.takeIf { !same }?.let { TextJob(i, current, TEXT_PICKED, it.start to it.duration) }
    }
    /** Purana, clip ke andar ka text dabaya: apni patti par lao aur chuno (roop aur samay wahi, isliye Undo ka kadam nahi). */
    fun pickIn(clip: Int) {
        val next = Words.free(timeline, clip); if (next == timeline) return
        val i = timeline.words.size
        onHistory(current.copy(present = next)); free(); mode = true
        writing = next.words.getOrNull(i)?.let { TextJob(i, current.copy(present = next), TEXT_PICKED, it.start to it.duration) }
    }
    /** Chune hue text ka popup, seedhe is tab par. */
    fun openTab(tab: Int, type: Boolean = false) {
        val open = picked ?: return
        hush()
        val w = timeline.words[open.word]
        enter(time, w.start, w.duration)?.let { onSeek(it) }
        writeAll = false
        mine.clear()
        writing = open.copy(base = current, tab = tab, span = w.start to w.duration, type = type)
    }
    private fun change(edit: (Timeline, Int) -> Timeline) { val open = picked ?: return; onHistory(current.push(edit(timeline, open.word))) }
    fun turnTo(tab: Int) { calm(); writing = writing?.copy(tab = tab, type = false) }
    fun remove() { change(Words::remove); writing = null }
    fun restack() { val open = picked ?: return; val (next, at) = Words.restack(timeline, open.word); onHistory(current.push(next)); writing = open.copy(word = at) }
    fun trim(left: Boolean, at: Double) = change { t, i -> Words.trim(t, i, left, at) }
    /** Nakal thoda neeche, wahi chuni hui. */
    fun copyLine() { val open = picked ?: return; val (next, at) = Words.copy(timeline, open.word); onHistory(current.push(next)); writing = open.copy(word = at) }
    /** Overlay ke peechhe <-> upar. */
    fun flipUnder() = change { t, i -> val now = !t.words[i].item.style.under; Words.mates(t, i).fold(t) { a, k -> Words.set(a, k) { it.copy(item = it.item.styled { l -> l.copy(under = now) }) } } }
    val under get() = item?.style?.under == true
    fun canSplit(at: Double) = picked?.let { Words.canSplit(timeline, it.word, at) } == true
    fun split(at: Double) = change { t, i -> Words.split(t, i, at) }

    /** Naya text playhead par, popup khula; `tab` = Titles seedhe Template par. */
    fun openText(tab: Int = TAB_STYLE) {
        if (timeline.clips.isEmpty()) return
        hush()
        free(); mode = true   // text apni cheez hai: uski clip nahi chuni jati
        writeAll = false; part = 0; calm(); mine.clear()
        writing = TextJob(-1, current, tab, minOf(time, maxOf(0.0, timeline.totalSeconds - TimelineModel.MIN)) to 3.0, type = tab == TAB_STYLE)
        addLine()
    }

    // ---- preview par khinchna: har pal ka hisaab uthate waqt wali halat se ----
    private var fits = emptyList<Float>()   // har pankti frame me samane ko kitni chhoti hui thi
    /** Preview ke ✕ se: text (poora template) hatao; popup khula ho to wo bhi band. Ek hi Undo. */
    fun toss() { val open = writing ?: return; calm(); hush(); put(Words.remove(current.present, open.word)); writing = null }
    fun grab(now: List<Float> = emptyList()) { fits = now; writing = writing?.let { it.copy(base = if (it.popup) it.base else posing ?: current) }; dragged0 = current.present }
    fun dragText(dx: Double, dy: Double, grow: Double, turn: Double) {
        val open = writing ?: return
        val t = dragged0 ?: return
        if (open.word !in t.words.indices) return
        // keyframe wala text: khinchna is pal ka keyframe badalta hai, text ki apni jagah nahi
        val own = t.words[open.word]
        if (!open.popup && (own.keys.isNotEmpty() || posing != null)) {
            val at = (link.time() - own.start).coerceIn(0.0, own.duration); val k = Keys.value(Keys.parse(own.keys), at)
            return put(Words.keyed(t, open.word) { keys -> Keys.set(keys, at) { it.copy(x = k.x + dx, y = k.y + dy, scale = (k.scale * grow).coerceIn(.1, 3.0), turn = k.turn + turn) } })
        }
        // poora samooh ek saath: beech wahi, doori aur akshar ek anupaat me
        val m = Words.mates(t, open.word); val wide = TextRich.wide(t.format); val high = TextRich.high(t.format)
        val xs = m.map { t.words[it].item.style.x ?: .5 }; val ys = m.map { t.words[it].item.style.y ?: .5 }; val cx = (xs.min() + xs.max()) / 2; val cy = (ys.min() + ys.max()) / 2
        val sizes = m.map { t.words[it].item.size }; val k = grow.coerceIn(minOf(1.0, 12.0 / sizes.min()), maxOf(1.0, BIGGEST / sizes.max())); val a = turn * kotlin.math.PI / 180; val c = kotlin.math.cos(a) * k; val s = kotlin.math.sin(a) * k
        put(m.fold(t) { now, i -> Words.set(now, i) { w -> val fit = fits.getOrElse(m.indexOf(i)) { 1f }.toDouble(); val scaled = grow != 1.0
            w.copy(item = w.item.copy(size = kotlin.math.round(w.item.size * k * if (scaled) fit else 1.0).toInt()).styled { l -> if (scaled) l.copy(free = true) else l }.styled {
            val px = ((it.x ?: .5) - cx) * wide; val py = ((it.y ?: .5) - cy) * high; val mx = (cx + dx).coerceIn(-.2, 1.2); val my = (cy + dy).coerceIn(-.2, 1.2)
            it.copy(x = mx + (px * c - py * s) / wide, y = my + (px * s + py * c) / high, turn = it.turn + turn) }) } })
    }
}
