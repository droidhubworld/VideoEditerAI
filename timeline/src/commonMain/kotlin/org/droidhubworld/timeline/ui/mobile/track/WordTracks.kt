package org.droidhubworld.timeline.ui.mobile.track

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.host.Prop
import org.droidhubworld.timeline.host.prop
import org.droidhubworld.timeline.model.TimelineModel
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.mobile.Mo
import org.droidhubworld.timeline.ui.mobile.PhoneFeel

/** Clip ke text aur captions ki pattiyan; text na ho to "Add text" ki jagah. */
@Composable
internal fun WordTracks(desk: TrackDesk, geo: TrackGeo, rows: TrackRows, starts: List<Double>, selected: Int) {
    val calls = desk.calls
    val shown = rows.shown
    if (rows.wordRow && !rows.words) AddRow(geo, rows, rows.textTop(0), shown.totalSeconds, Icon.Letter, LocalEditorLabels.current.prop(Prop.PHONE_ADD_TEXT)) { calls.text(maxOf(0, selected)) }
    shown.clips.forEachIndexed { i, c ->
        val left = geo.x(starts[i])
        val w = geo.wide(c.duration)
        if (!geo.away(left, w) && c.texts.isNotEmpty()) WordBlock(geo, rows, left, w, rows.textTop(0), Icon.Letter, Color.White, c.texts.filter { it.text.isNotBlank() }.joinToString(" · ") { it.text }) { calls.text(i) }
    }
    shown.words.indices.filter { org.droidhubworld.timeline.model.Words.leads(shown, it) }.sortedBy { if (it == desk.wordLead(shown)) 1 else 0 }.forEach { i -> key("word$i") { WordPiece(desk, geo, rows, i) } }
    if (rows.said) shown.captions.forEachIndexed { i, c ->
        val left = geo.x(c.start)
        val w = geo.wide(c.end - c.start)
        if (!geo.away(left, w)) WordBlock(geo, rows, left, w, rows.textTop(rows.textRows), Icon.Captions, Mo.Pick, c.text) { calls.caption(i) }
    }
}

/** Apni patti wala text: dabao = chuno, dabakar khincho = khiskao (upar-neeche = doosri patti), kinare = lambai. */
@Composable
private fun WordPiece(desk: TrackDesk, geo: TrackGeo, rows: TrackRows, i: Int) {
    val w = rows.shown.words[i]; val on = i == desk.wordLead(rows.shown)
    val left = geo.x(w.start); val wide = geo.wide(w.duration)
    if (!on && geo.away(left, wide)) return
    val drag = desk.wordDrag?.takeIf { it.index == i && it.mode == MOVE }
    val top = rows.yOf(rows.textTop(rows.wordLane[i])); val part = geo.strip(left, wide); val shape = if (on) RectangleShape else RoundedCornerShape(7.dp)
    Row(Modifier.zIndex(if (drag != null) 2f else 0f).offset(part.x.dp, top.dp).wide(part.w.dp).height(AUDIO.dp).padding(end = 1.dp).lifted(drag != null).clip(shape).background(Mo.TextFill).border(if (on) PICK_EDGE else 1.dp, if (on) Mo.Pick else Mo.TextLine, shape)
        .clickable { desk.calls.word(i) }
        .holdMove(i, lift = { PhoneFeel.buzz(desk.host); if (!on) desk.calls.word(i); desk.wordDrag = OverlayDrag(i, MOVE, 0f, scroll = desk.scrolled) },
            move = { by -> desk.wordDrag = desk.wordDrag?.copy(px = by.x, py = by.y) }, drop = desk::finishWord, cancel = { desk.wordDrag = null })
        .padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        EdIcon(Icon.Letter, 13.dp, Color.White)
        Text((if (w.group.isEmpty()) w.item.text else org.droidhubworld.timeline.model.Words.mates(rows.shown, i).joinToString(" · ") { rows.shown.words[it].item.text }).replace('\n', ' ') + if (on) " · ${TimelineModel.round1(w.duration)}s" else "", color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    if (on && (w.keys.isNotEmpty() || w.mask.isNotEmpty())) Box(Modifier.zIndex(3f).offset(part.x.dp, top.dp).wide(part.w.dp).height(AUDIO.dp)) { KeyMarks(marksOf(w.keys, w.mask, ""), geo.pps, w.start, desk.clock, part.cut, desk.calls.graph) }
    if (on) listOf(LEFT to left - HANDLE, RIGHT to left + wide).forEach { (mode, at) -> key(mode) {
        PullEdge(mode == LEFT, at, top.dp, HANDLE, AUDIO.dp, wide, i, mode, start = { desk.wordDrag = OverlayDrag(i, mode, 0f) }, move = { dx -> desk.wordDrag = desk.wordDrag?.let { it.copy(px = it.px + dx) } },
            end = desk::finishWord, cancel = { desk.wordDrag = null }) { held -> EdgeGrip(mode == LEFT, held) { Box(Modifier.width(4.dp).height(AUDIO.dp / 2).clip(RoundedCornerShape(2.dp)).background(Mo.Bg)) } }
    } }
}

@Composable
private fun WordBlock(geo: TrackGeo, rows: TrackRows, left: Float, w: Float, top: Float, icon: Icon, tint: Color, text: String, on: Boolean = false, onClick: () -> Unit) {
    val part = geo.strip(left, w)
    TrackBlock(Modifier.offset(part.x.dp, rows.yOf(top).dp).wide(part.w.dp).height(AUDIO.dp).padding(end = 1.dp).then(if (on) Modifier.border(PICK_EDGE, Mo.Pick, RoundedCornerShape(7.dp)) else Modifier).clickable(onClick = onClick), Mo.TextFill, if (on) Mo.Pick else Mo.TextLine) {
        EdIcon(icon, 13.dp, tint)
        Text(text, color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Khali patti: "Add text", "Add overlay", "Add audio" (`lit` = music lagi hai). */
@Composable
internal fun AddRow(geo: TrackGeo, rows: TrackRows, top: Float, total: Double, icon: Icon, text: String, fill: Color = Mo.Surface, line: Color = Color.Transparent, ink: Color = Mo.Dim, onClick: () -> Unit) {
    val whole = geo.strip(geo.x(0.0), maxOf(150f, geo.wide(total)))
    TrackBlock(Modifier.offset(whole.x.dp, rows.yOf(top).dp).wide(whole.w.dp).height(AUDIO.dp).clickable(onClick = onClick), fill, line) {
        EdIcon(icon, 13.dp, ink)
        Text(text, color = ink, fontSize = 11.sp, maxLines = 1)
    }
}
