package org.droidhubworld.timeline.ui.mobile.track

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import org.droidhubworld.timeline.host.prop
import org.droidhubworld.timeline.host.Prop
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.mobile.Mo
import org.droidhubworld.timeline.ui.mobile.PhoneFeel

/** ≡ se uthai patti: `order[lane]` = khinchte waqt ka kram, `rise` = kitni uthi (dp, neeche = +). */
internal class LaneLift(val moving: Int?, val rise: Float, private val order: List<Int>) {
    fun slot(lane: Int) = order.indexOf(lane).takeIf { it >= 0 } ?: lane
    /** Patti ka upar wala sira (neeche se duri). */
    fun top(rows: TrackRows, lane: Int) = if (lane == moving) rows.laneTop(lane) - rise else rows.laneTop(slot(lane))
}

internal fun TrackDesk.laneLift(count: Int): LaneLift {
    val row = rowDrag
    val order = (0 until count).toMutableList().also { if (row != null && row.lane in it.indices) it.add(target(row, count), it.removeAt(row.lane)) }
    return LaneLift(row?.lane, row?.let { lift(it, count) } ?: 0f, order)
}

/** Overlay ki pattiyan: `live` = ungli chalte waqt ka nateeja. */
@Composable
internal fun OverlayTracks(desk: TrackDesk, geo: TrackGeo, rows: TrackRows, live: Timeline, lift: LaneLift, overlay: Int, time: () -> Double) {
    if (rows.shown.overlays.isEmpty()) AddRow(geo, rows, rows.laneTop(0), rows.shown.totalSeconds, Icon.Pip, LocalEditorLabels.current.addOverlay) { desk.calls.overlay() }
    val liveLanes = TimelineModel.overlayLanes(live.overlays)
    // har overlay patti ki halki peeth
    for (lane in 0 until rows.count) key("lane" + rows.lanes.indexOf(lane)) {
        val up = lift.moving == lane
        val from by animateFloatAsState(lift.top(rows, lane), if (up) snap() else tween(180))
        Box(Modifier.zIndex(if (up) 1f else 0f).offset(0.dp, rows.yOf(from).dp).wide((geo.width + LEAP).dp).height((ROW - 2f).dp).background(if (up) Color(0xFF3A3A3A) else Color(0x0DFFFFFF)))
    }
    // khinchte waqt: yahan giregi
    desk.bar?.takeIf { it.mode == MOVE }?.let { d -> live.overlays.getOrNull(d.index)?.let { o ->
        val part = geo.strip(geo.x(o.start), geo.wide(o.duration))
        Box(Modifier.offset(part.x.dp, rows.yOf(rows.laneTop(liveLanes[d.index])).dp).wide(part.w.dp).height((ROW - 2f).dp).clip(RoundedCornerShape(6.dp)).background(Color(0x55FBC02D)))
    } }
    // layer ka number "Arrange layers" wala hi: 1 = sabse aage
    val rank = remember(live.overlays) { if (live.overlays.size < 2) emptyMap() else org.droidhubworld.timeline.model.Layers.all(live).withIndex().associate { it.value to it.index + 1 } }
    // chuni wali sabse upar rahe
    live.overlays.indices.sortedBy { if (it == overlay) 1 else 0 }.forEach { i -> key("overlay$i") {
        val d = desk.bar?.takeIf { it.index == i && it.mode == MOVE }
        // uthai hui patti ungli ke saath chalti hai; baaki (aur chhodne par) naram sarak kar jagah par
        val up = lift.moving != null && rows.lanes.getOrNull(i) == lift.moving
        val goal = if (d != null) rows.laneTop(rows.lanes.getOrNull(i) ?: 0) - (d.py / desk.density - (desk.scrolled - d.scroll))
            else if (up) lift.top(rows, lift.moving!!) else rows.laneTop(lift.slot(liveLanes[i]))
        val from by animateFloatAsState(goal, if (d != null || up) snap() else tween(180))
        OverlayBlock(desk, geo, rows.shown, live.overlays[i], i, i == overlay, rows.yOf(from), up || d != null, time, rank[i])
    } }
}

@Composable
private fun OverlayBlock(desk: TrackDesk, geo: TrackGeo, shown: Timeline, o: Overlay, i: Int, on: Boolean, top: Float, lifted: Boolean, time: () -> Double, number: Int? = null) {
    val left = geo.x(o.start)
    val w = geo.wide(o.duration)
    val z = if (lifted) 2f else 0f
    val tall = (ROW - 2f).dp
    val picture = faced(rememberOverlayPicture(desk.host, shown, o.source, o.from), o)
    val part = geo.strip(left, w)
    val shape = if (on) RectangleShape else RoundedCornerShape(7.dp)
    val sticker = Stickers.isSticker(o.source)
    Box(Modifier.zIndex(z).offset(part.x.dp, top.dp).wide(part.w.dp).height(tall).alpha(if (o.hidden) .4f else 1f).lifted(lifted)
        .clip(shape).background(Mo.OverFill).border(1.dp, Mo.OverLine, shape)
        .clickable { desk.calls.pickOverlay(if (desk.overlay == i) -1 else i) }
        .holdMove(i, lift = { PhoneFeel.buzz(desk.host); if (desk.overlay != i) desk.calls.pickOverlay(i); desk.bar = OverlayDrag(i, MOVE, 0f, scroll = desk.scrolled) },
            move = { by -> desk.bar = desk.bar?.copy(px = by.x, py = by.y) }, drop = desk::finishBar, cancel = { desk.bar = null })) {
        // shuru me ek chhoti tasveer, phir naam
        Row(Modifier.fillMaxSize().padding(start = if (on) 5.dp else 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            val thumb = Modifier.size((ROW - 7f).dp).clip(RoundedCornerShape(5.dp))
            if (number != null) Text("$number", Modifier.clip(RoundedCornerShape(4.dp)).background(if (on) Mo.Pick else Color(0x66000000)).padding(horizontal = 4.dp), color = if (on) Color.Black else Color.White, fontSize = 10.sp, lineHeight = 14.sp, maxLines = 1)
            if (picture != null) {
                if (sticker) StickerImage(picture, 0, thumb) else Image(picture, null, thumb, contentScale = ContentScale.Crop)
            }
            Text((if (sticker) LocalEditorLabels.current.sticker else if (Drawing.isDrawing(o.source)) LocalEditorLabels.current.prop(Prop.DRAW_NAMES).substringBefore(',') else o.source.substringAfterLast('/').substringBeforeLast('.')) + if (on) " · ${TimelineModel.round1(o.duration)}s" else "",
                color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (on) Box(Modifier.matchParentSize().border(PICK_EDGE, Mo.Pick))
        VolumeLine(o.sound, geo.pps, o.duration, part.cut)
        if (on) KeyMarks(marksOf(o.keys, o.mask, o.sound), geo.pps, o.start, time, part.cut, desk.calls.graph)
    }
    // video clip jaise hi kinare
    if (on) listOf(LEFT to left - HANDLE, RIGHT to left + w).forEach { (mode, at) -> key(mode) {
        PullEdge(mode == LEFT, at, top.dp, HANDLE, tall, w, i, mode, modifier = Modifier.zIndex(z), start = { desk.bar = OverlayDrag(i, mode, 0f) },
            move = { dx -> desk.bar = desk.bar?.let { it.copy(px = it.px + dx) } }, end = desk::finishBar, cancel = { desk.bar = null }) { held ->
            EdgeGrip(mode == LEFT, held) { Box(Modifier.width(4.dp).height(tall / 2).clip(RoundedCornerShape(2.dp)).background(Mo.Bg)) }
        }
    } }
}

/** Naya overlay chuno to uski patti saamne aaye; khinchte waqt upar / neeche kinare par khud scroll. */
@Composable
internal fun LaneScroll(desk: TrackDesk, rows: TrackRows, overlay: Int, overlays: Int) {
    val now by rememberUpdatedState(rows)
    LaunchedEffect(overlay, overlays, rows.region) {
        val top = rows.laneTop(rows.lanes.getOrNull(overlay) ?: return@LaunchedEffect)
        if (top - desk.vscroll > rows.region - TOP_GAP) desk.vscroll = top - rows.region + TOP_GAP else if (top - ROW < desk.vscroll) desk.vscroll = maxOf(0f, top - ROW)
    }
    fun roll(top: Float, moved: Float) {   // jis taraf le ja rahe ho usi taraf scroll
        if (top < 4f && moved < -8f) desk.vscroll = minOf(desk.vmax, desk.vscroll + 3f)
        else if (top + ROW > now.region - 4f && moved > 8f) desk.vscroll = maxOf(0f, desk.vscroll - 3f)
    }
    LaunchedEffect(desk.bar?.index, desk.bar?.mode) {
        while (desk.bar?.mode == MOVE) {
            withFrameNanos { }
            val d = desk.bar ?: break
            val top = now.region - now.laneTop(now.lanes.getOrNull(d.index) ?: break) + d.scroll
            roll(top + d.py / desk.density, d.py / desk.density)
        }
    }
    LaunchedEffect(desk.rowDrag?.lane) {
        while (true) {
            val d = desk.rowDrag ?: break
            withFrameNanos { }
            roll(now.region - now.laneTop(d.lane) + d.scroll + d.py, d.py)
        }
    }
}
