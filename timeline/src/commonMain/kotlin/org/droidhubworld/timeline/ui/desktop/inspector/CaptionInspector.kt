package org.droidhubworld.timeline.ui.desktop.inspector

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.*
import org.droidhubworld.timeline.ui.desktop.library.*

/** Captions ka bada editor (D44): saari lines, roop aur shabdon ki chaal. */
@Composable
internal fun CaptionInspector(host: TimelineHost, state: DeskState, run: DeskCommands) {
    val s = LocalEditorLabels.current
    val timeline = state.timeline
    var tab by remember { mutableStateOf(DeskLayout.captionTab) }
    val edits = rememberEdits(state, run, "captions")
    fun lines(change: (List<Caption>) -> List<Caption>) = edits.once { t -> t.copy(captions = change(t.captions), captionStyle = t.captionStyle.ifEmpty { Captions.styles.first().id }) }
    DeskInspector(s.prop(Prop.CAP_EDITOR), { DeskLayout.captions = false }, null, listOf(Prop.CAP_LINES, Prop.CAP_STYLE, Prop.CAP_ANIM).mapIndexed { i, name -> DeskTab(s.prop(name), tab == i) { tab = i; DeskLayout.captionTab = i } }) {
        DeskBody {
            when (tab) {
                0 -> Lines(state, run, edits, ::lines)
                1 -> {
                    Looks(timeline, Captions.styles, edits, Captions::keepMode)
                    Rule()
                    OwnLook(timeline, edits)
                }
                else -> {
                    listOf(Prop.CAP_WHOLE to { c: CaptionStyle -> !c.word && !c.typing }, Prop.CAP_WORD to { c: CaptionStyle -> c.word }, Prop.CAP_TYPING to { c: CaptionStyle -> c.typing }).forEach { (name, kind) ->
                        Head(s.prop(name))
                        Looks(timeline, Captions.styles.filter(kind), edits, Captions::keepAnims)
                    }
                    Rule()
                    val none = s.prop(Prop.CP_OUTS).substringBefore(',')
                    val slots = s.prop(Prop.LY_ANIM_TABS).split(',')
                    Moves(slots[0], listOf(none) + s.prop(Prop.CP_ANIMS).split(',').drop(Captions.MODES.size), Captions.IN, CaptionAnim.IN, timeline, edits)
                    Moves(slots[1], s.prop(Prop.CP_OUTS).split(','), Captions.OUT, CaptionAnim.OUT, timeline, edits)
                    Moves(slots[2], s.prop(Prop.CP_LOOPS).split(','), Captions.LOOP, CaptionAnim.LOOP, timeline, edits)
                }
            }
        }
    }
}

/** Aane, jaane ya chalte rehne ki chaal; pehla naam = koi nahi. */
@Composable
private fun Moves(title: String, names: List<String>, slot: String, ids: List<String>, timeline: Timeline, edits: Edits) {
    Head(title)
    val on = ids.indexOf(Captions.anim(timeline.captionStyle, slot)) + 1
    Cards(names) { i, name, modifier ->
        Pick(name, i == on, modifier) { edits.once { it.copy(captionStyle = Captions.withAnim(it.captionStyle.ifEmpty { Captions.styles.first().id }, slot, ids.getOrElse(i - 1) { "" })) } }
    }
}

/** Apna font, size aur rang; chune hue style ke upar. */
@Composable
private fun OwnLook(timeline: Timeline, edits: Edits) {
    val s = LocalEditorLabels.current
    val style = timeline.captionStyle.ifEmpty { Captions.styles.first().id }
    val look = Captions.style(style)
    fun set(change: (CaptionOwn) -> CaptionOwn): (Timeline) -> Timeline = { it.copy(captionStyle = Captions.withOwn(it.captionStyle.ifEmpty { style }, change)) }
    fun ink(c: Long) = "#" + (c and 0xFFFFFF).toString(16).padStart(6, '0').uppercase()
    Head(s.prop(Prop.CP_OWN)) { if (Captions.own(style) != CaptionOwn()) Pick(s.reset, false) { edits.once(set { CaptionOwn() }) } }
    val names = s.fontNames(CaptionOwn.FONTS)
    PickBox(names[CaptionOwn.FONTS.indexOf(look.font).coerceAtLeast(0)], CaptionOwn.FONTS.mapIndexed { i, id -> MenuEntry(names[i], checked = id == look.font) { edits.once(set { it.copy(font = id) }) } })
    SlideRow(s.prop(Prop.SIZE), look.size * 100, CaptionOwn.SMALL * 100..CaptionOwn.BIG * 100, edits, "%", rest = 100.0) { v -> set { it.copy(size = v / 100) } }
    ColorRow(s.prop(Prop.TEXT_COLOR), ink(look.color), TEXT_INKS, edits) { c -> set { it.copy(color = c) } }
    @Composable fun part(name: Prop, now: Long?, first: String, put: CaptionOwn.(String) -> CaptionOwn) {
        SwitchRow(s.prop(name), now != null) { on -> edits.once(set { it.put(if (on) first else CaptionOwn.NONE) }) }
        if (now != null) ColorRow(s.prop(Prop.COLOR), ink(now), TEXT_INKS, edits) { c -> set { it.put(c) } }
    }
    part(Prop.CAP_HIGHLIGHT, look.activeBg ?: look.active, "#FFD60A") { copy(active = it) }
    part(Prop.CAP_OUTLINE, look.outline, "#000000") { copy(outline = it) }
    part(Prop.PLATE, look.bg, "#111111") { copy(bg = it) }
    SwitchRow(s.prop(Prop.CAP_SHADOW), look.shadow) { on -> edits.once(set { it.copy(shadow = on) }) }
}

/** Bane hue roop, naam ke bajaye jhalak. */
@Composable
private fun Looks(timeline: Timeline, looks: List<CaptionStyle>, edits: Edits, keep: (String, String) -> String) {
    val s = LocalEditorLabels.current
    Cards(looks) { _, look, modifier ->
        val on = Captions.base(timeline.captionStyle) == look.id
        Box(modifier.height(40.dp).clip(BOX).background(Ed.Deep).border(if (on) 1.5.dp else 1.dp, if (on) Ed.Accent else EDGE, BOX).clickable { edits.once { it.copy(captionStyle = keep(look.id, it.captionStyle)) } }) {
            CaptionLayer(Captions.frame(listOf(Caption(0.0, 2.0, s.captions)), look, 1.0), look, Modifier.fillMaxSize(), size = with(LocalDensity.current) { 11.dp.toPx() }, center = 0.5f)
        }
    }
}

@Composable
private fun ColumnScope.Lines(state: DeskState, run: DeskCommands, edits: Edits, lines: ((List<Caption>) -> List<Caption>) -> Unit) {
    val s = LocalEditorLabels.current
    val timeline = state.timeline
    val list = timeline.captions
    var find by remember { mutableStateOf("") }
    var with by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        DarkInput(find, { find = it }, Modifier.weight(1f), hint = s.prop(Prop.CAP_FIND))
        DarkInput(with, { with = it }, Modifier.weight(1f), hint = s.prop(Prop.CAP_WITH))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Pick(s.prop(Prop.CAP_ALL), false) {
            val (next, count) = CaptionLines.replace(run.now().captions, find, with)
            if (count > 0) lines { next }
            run.say("${s.prop(Prop.CAP_CHANGED)}: $count")
        }
        Spacer(Modifier.weight(1f))
        Pick(s.prop(Prop.CAP_SRT), false) {
            val save = state.project?.save
            if (list.isEmpty() || save == null) run.soon() else scope.launch {
                val path = save("captions.srt", CaptionLines.srt(run.now().captions))
                run.say(if (path == null) s.prop(Prop.SNAP_FAILED) else "${s.prop(Prop.SNAP_SAVED)}: $path")
            }
        }
    }
    OutlineButton(s.prop(Prop.CAP_ADD), icon = Icon.Plus) {
        val next = CaptionLines.add(run.now().captions, state.time, run.now().totalSeconds, s.captions)
        if (next == null) run.say(s.prop(Prop.CAP_NO_ROOM)) else lines { next }
    }
    list.forEachIndexed { i, line ->
        val on = state.time >= line.start && state.time < line.end
        Column(Modifier.fillMaxWidth().clip(BOX).background(Ed.Field).border(1.dp, if (on) Ed.Accent else EDGE, BOX).padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(true, false).forEach { start ->
                    if (!start) Text("–", color = Ed.Dim, fontSize = 10.sp)
                    Step("‹") { lines { CaptionLines.nudge(it, i, start, -0.1, timeline.totalSeconds) } }
                    Text(tenths(if (start) line.start else line.end), Modifier.clickable { run.tracks.seek(if (start) line.start else maxOf(line.start, line.end - 0.05)) },
                        color = if (on) Ed.Accent else Ed.Dim, fontSize = 10.sp, maxLines = 1)
                    Step("›") { lines { CaptionLines.nudge(it, i, start, 0.1, timeline.totalSeconds) } }
                }
                Spacer(Modifier.weight(1f))
                Tip(s.prop(Prop.CAP_SPLIT)) { IconBtn(Icon.Scissors, { lines { CaptionLines.split(it, i) } }, size = 12.dp, tint = Ed.Dim) }
                Tip(s.prop(Prop.CAP_JOIN)) { IconBtn(Icon.Link, { lines { CaptionLines.join(it, i) } }, i < list.lastIndex, size = 12.dp, tint = Ed.Dim) }
                Tip(s.remove) { IconBtn(Icon.Trash, { lines { now -> now.filterIndexed { k, _ -> k != i } } }, size = 12.dp, tint = Ed.Dim) }
            }
            DarkInput(line.text, { text -> edits.type { t -> t.copy(captions = t.captions.mapIndexed { k, c -> if (k == i) c.copy(text = text) else c }) } }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun Step(mark: String, onClick: () -> Unit) =
    Text(mark, Modifier.clip(BOX).background(Ed.Bg).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 1.dp), color = Ed.Text, fontSize = 12.sp)
