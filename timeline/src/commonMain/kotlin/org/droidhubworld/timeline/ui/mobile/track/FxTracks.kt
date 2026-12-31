package org.droidhubworld.timeline.ui.mobile.track

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.ui.mobile.fxAim
import org.droidhubworld.timeline.model.TimelineModel
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.inspector.effectName
import org.droidhubworld.timeline.ui.mobile.Mo
import org.droidhubworld.timeline.ui.mobile.PhoneFeel

private val Fill = Color(0xFF5B45E0); private val Line = Color(0xFF8F7BFF)
/** Filter / Adjust ki patti: alag rang, taaki effect se turant alag dikhe. */
private val LookFill = Color(0xFF0E7C86); private val LookLine = Color(0xFF3FC1C9)

/** Effects ki pattiyan: dabao = chuno, dabakar khincho = khiskao, kinare = lambai. */
@Composable
internal fun FxTracks(desk: TrackDesk, geo: TrackGeo, rows: TrackRows) {
    // chuna hua (naya joda) saamne aaye
    LaunchedEffect(desk.fxPick, rows.shown.fx.size, rows.region) {
        val top = rows.fxTop(rows.fxRow.getOrNull(desk.fxPick) ?: return@LaunchedEffect)
        if (rows.only) { val y = rows.yOf(top); if (y < 0f) desk.vscroll = desk.scrolled - y else if (y + AUDIO > rows.region - FLOAT) desk.vscroll = desk.scrolled - (y + AUDIO - rows.region + FLOAT); return@LaunchedEffect }
        if (top - desk.vscroll > rows.region - TOP_GAP) desk.vscroll = top - rows.region + TOP_GAP
    }
    rows.shown.fx.indices.sortedBy { if (it == desk.fxPick) 1 else 0 }.forEach { i -> key("fx$i") { FxBlock(desk, geo, rows, i) } }
}

@Composable
private fun FxBlock(desk: TrackDesk, geo: TrackGeo, rows: TrackRows, i: Int) {
    val s = LocalEditorLabels.current
    val f = rows.shown.fx[i]
    val on = i == desk.fxPick
    val left = geo.x(f.start); val w = geo.wide(f.duration); val top = rows.yOf(rows.fxTop(rows.fxRow[i]))
    if (!on && geo.away(left, w)) return
    val lifted = desk.fxDrag?.let { it.index == i && it.mode == MOVE } == true
    val part = geo.strip(left, w)
    val shape = if (on) RectangleShape else RoundedCornerShape(7.dp)
    Row(Modifier.zIndex(if (lifted) 2f else 0f).offset(part.x.dp, top.dp).wide(part.w.dp).height(AUDIO.dp).lifted(lifted).clip(shape).background(if (f.isLook) LookFill else Fill).border(if (on) PICK_EDGE else 1.dp, if (on) Mo.Pick else if (f.isLook) LookLine else Line, shape)
        .clickable { desk.calls.fx(if (on) -1 else i, true) }
        .holdMove(i, lift = { PhoneFeel.buzz(desk.host); if (desk.fxPick != i) desk.calls.fx(i, false); desk.fxDrag = OverlayDrag(i, MOVE, 0f) },
            move = { by -> desk.fxDrag = desk.fxDrag?.copy(px = by.x) }, drop = desk::finishFx, cancel = { desk.fxDrag = null })
        .padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        // kis par laga hai: chhota sa nishan
        Text(s.fxAim(f), Modifier.clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = .25f)).padding(horizontal = 4.dp), color = Color.White, fontSize = 9.sp, maxLines = 1)
        Text((if (!f.isLook) s.effectName(f.id) else if (f.filter.isEmpty()) s.adjust else org.droidhubworld.timeline.ui.mobile.filterTitle(s, f.filter) + if (f.adjust.isEmpty()) "" else " + " + s.adjust) + if (on) " · ${TimelineModel.round1(f.duration)}s" else "", color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    // keyframe: patti ki neeche wali kinari par ◆
    if (f.keys.isNotEmpty()) org.droidhubworld.timeline.model.FxKeys.parse(f.keys).filter { it.first <= f.duration + 1e-6 }.forEach { (t, _) -> Box(Modifier.zIndex(1f).offset((geo.x(f.start + t) - 4f).dp, (top + AUDIO - 9f).dp).size(8.dp).graphicsLayer { rotationZ = 45f }.background(Color.White)) }
    if (on) listOf(LEFT to left - HANDLE, RIGHT to left + w).forEach { (mode, at) -> key(mode) {
        PullEdge(mode == LEFT, at, top.dp, HANDLE, AUDIO.dp, w, i, mode, start = { desk.fxDrag = OverlayDrag(i, mode, 0f) }, move = { dx -> desk.fxDrag = desk.fxDrag?.let { it.copy(px = it.px + dx) } },
            end = desk::finishFx, cancel = { desk.fxDrag = null }) { held -> EdgeGrip(mode == LEFT, held) { Box(Modifier.width(4.dp).height(AUDIO.dp / 2).clip(RoundedCornerShape(2.dp)).background(Mo.Bg)) } }
    } }
}
