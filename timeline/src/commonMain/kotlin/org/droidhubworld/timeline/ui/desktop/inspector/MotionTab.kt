package org.droidhubworld.timeline.ui.desktop.inspector

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.*
import org.droidhubworld.timeline.ui.desktop.library.CheckRow
import org.droidhubworld.timeline.ui.desktop.library.SegmentTabs
import org.droidhubworld.timeline.ui.mobile.AnimThumb
import kotlin.math.abs

private val NAMED = listOf("", "cubein", "cubeout", "cubeinout", "bounce")

/** Keyframes, unki chaal ka graph, aur clip ke aane-jaane ki animation. */
@Composable
internal fun ColumnScope.MotionTab(it: Subject, picture: ImageBitmap?, edits: Edits, run: DeskCommands) {
    val s = LocalEditorLabels.current
    val n = s.deskItems.split(',')
    val names = listOf(n[21], n[22], n[23], n[24], s.opacity.replace('\n', ' '))
    var track by remember { mutableStateOf(Track.SCALE) }
    var graph by remember { mutableStateOf(true) }
    val mark = KeyMark(it.onKey, it.inside) { edits.once(it.toggleKey()) }
    Shade(it.off) {
        Head(s.prop(Prop.KEYS)) {
            // pichhla, jodo / hatao, agla
            val before = it.list.lastOrNull { k -> k.t < it.local - 0.02 }; val after = it.list.firstOrNull { k -> k.t > it.local + 0.02 }
            Tip(s.prop(Prop.PREV_KEY)) { IconBtn(Icon.Prev, { before?.let { k -> run.tracks.seek(it.start + k.t) } }, before != null, 15.dp) }
            KeyButton(mark)
            Tip(s.prop(Prop.NEXT_KEY)) { IconBtn(Icon.Next, { after?.let { k -> run.tracks.seek(it.start + k.t) } }, after != null, 15.dp) }
        }
        if (it.moving && !it.inside) Note(s.prop(Prop.KEY_AWAY))
        val key = Keys.value(it.list, it.local)
        val ranges = listOf(it.scales.start * 100..it.scales.endInclusive * 100, -1.5 * it.pixels.first..1.5 * it.pixels.first, -1.5 * it.pixels.second..1.5 * it.pixels.second, -3600.0..3600.0, 0.0..100.0)
        fun set(t: Track, v: Double) = when (t) {
            Track.SCALE -> it.scale(v / 100); Track.X -> it.move(v / it.pixels.first, null); Track.Y -> it.move(null, v / it.pixels.second); Track.TURN -> it.turn(v); Track.ALPHA -> it.opacity(v / 100)
        }
        Track.entries.forEach { t ->
            Row(Modifier.fillMaxWidth().clip(BOX).background(if (t == track) Ed.Field else Color.Transparent).clickable { track = t }.padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Diamond(it.moving, size = 9.dp, color = if (it.moving) Ed.Accent else Ed.Dim)
                Text(names[t.ordinal], Modifier.weight(1f), color = if (t == track) Ed.Text else Ed.Dim, fontSize = 12.sp, lineHeight = 15.sp, maxLines = 1)
                NumberBox(it.read(t, key), ranges[t.ordinal], t.unit, Modifier.width(72.dp), if (t == Track.TURN) 1 else 0) { v -> if (it.ready) edits.once(set(t, v)) }
                KeyButton(mark)
            }
        }
        GraphCard(it, track, names[track.ordinal], graph, { on -> graph = on }, edits)
    }
    Rule()
    Shade(it.off) { Anims(it, picture, edits, run) }
    if (it.animIn.isNotEmpty() || it.animOut.isNotEmpty()) SlideRow(s.prop(Prop.LENGTH), it.animSeconds, ClipAnim.RANGE.start..ClipAnim.RANGE.endInclusive, edits, "s", 1, rest = ClipAnim.SECONDS) { v -> it.animSeconds(v) }
    if (it.clip != null && !it.photo) {
        SlideRow(s.prop(Prop.MOTION_BLUR), (it.adjust["motionBlur"] ?: 0.0) * 100, 0.0..100.0, edits, "%", rest = 0.0) { v -> it.adjust("motionBlur", v / 100) }
        Note(s.prop(Prop.BLUR_NOTE))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GraphCard(it: Subject, track: Track, name: String, open: Boolean, onOpen: (Boolean) -> Unit, edits: Edits) {
    val s = LocalEditorLabels.current
    val shape = RoundedCornerShape(8.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(Ed.Field).border(1.5.dp, Ed.Head, shape).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Head("${s.prop(Prop.GRAPH)} — $name")
        CheckRow(s.prop(Prop.SHOW_GRAPH), open, Ed.Accent, onChange = onOpen)
        val at = it.segment
        if (at < 0) return@Column Note(s.prop(Prop.GRAPH_NOTE))
        val ease = it.list[at].ease
        if (open) Graph(it, track, at, edits)
        fun put(id: String) = edits.once(it.keys { k -> Keys.ease(k, at, id) })
        var more by remember { mutableStateOf(false) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            NAMED.forEachIndexed { k, id -> Pick(s.prop(Prop.LINEAR, 5)[k], ease == id) { put(id) } }
            if (ease.startsWith("b:")) Pick(s.prop(Prop.CUSTOM), true) { }
            Pick(s.prop(Prop.OTHER) + if (more) " ▴" else " ▾", ease !in NAMED && !ease.startsWith("b:")) { more = !more }
        }
        // baaki curves apni shakl se
        if (more) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Ease.IDS.filter { id -> id !in NAMED }.forEach { id ->
                Canvas(Modifier.size(46.dp, 34.dp).clip(BOX).background(Ed.Deep).border(1.dp, if (ease == id) Ed.Accent else EDGE, BOX).clickable { put(id) }.padding(7.dp)) {
                    val path = Path()
                    for (k in 0..32) { val y = size.height * (1 - .78f * Ease.at(id, k / 32.0).toFloat() - .1f); if (k == 0) path.moveTo(0f, y) else path.lineTo(size.width * k / 32, y) }
                    drawPath(path, if (ease == id) Ed.Accent else Ed.Text, style = Stroke(1.5.dp.toPx()))
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("${timecode(it.start + it.list[at].t)} → ${timecode(it.start + it.list[at + 1].t)}", Modifier.weight(1f), color = Ed.Dim, fontSize = 10.sp, lineHeight = 14.sp, maxLines = 1)
            Chip(s.prop(Prop.RESET_CURVE), border = true) { put("") }
        }
    }
}

/** Aada = clip ka samay, khada = chuni cheez ka maan. ◆ khincho = samay aur maan; cyan haindal = is hisse ki chaal. */
@Composable
private fun Graph(it: Subject, track: Track, at: Int, edits: Edits) {
    val pen = rememberTextMeasurer()
    val list = it.list
    val values = List(97) { k -> it.read(track, Keys.value(list, it.duration * k / 96)) } + list.map { k -> it.read(track, k) }
    val fresh = values.min().let { low -> val high = values.max(); val room = maxOf((high - low) * .25, if (track == Track.X || track == Track.Y) 60.0 else 12.0); low - room to high + room }
    var frozen by remember { mutableStateOf<Pair<Double, Double>?>(null) }   // khinchte waqt paimana na hile
    val (low, high) = frozen ?: fresh
    val a = list[at]; val b = list[at + 1]
    val va = it.read(track, a); val vb = it.read(track, b)
    fun up(v: Double) = (1 - (v - low) / (high - low)).toFloat()
    fun over(t: Double) = (t / it.duration).toFloat()
    val hands = Ease.handles(a.ease)
    val dots = list.map { k -> Offset(over(k.t), up(it.read(track, k))) } + (hands?.let { (x1, y1, x2, y2) ->
        listOf(Offset(over(a.t + (b.t - a.t) * x1), up(va + (vb - va) * y1)), Offset(over(a.t + (b.t - a.t) * x2), up(va + (vb - va) * y2)))
    } ?: emptyList())
    DotPad(dots, Modifier.fillMaxWidth().height(180.dp).clip(BOX).background(Ed.Deep).border(1.dp, EDGE, BOX), inset = 12.dp, reach = 11.dp, onBegin = { edits.begin(); frozen = low to high }, onEnd = { frozen = null },
        onMove = { k, p ->
            val t = p.x * it.duration; val v = low + (1 - p.y) * (high - low)
            if (k < list.size) {
                val from = if (k == 0) 0.0 else list[k - 1].t + 2 * Keys.NEAR; val to = if (k == list.lastIndex) it.duration else list[k + 1].t - 2 * Keys.NEAR
                val moved = it.write(track, list[k], v).copy(t = if (to > from) t.coerceIn(from, to) else list[k].t)
                edits.slide(it.keys { Keys.write(list.mapIndexed { j, o -> if (j == k) moved else o }) })
            } else if (hands != null) {
                val x = ((t - a.t) / (b.t - a.t)).coerceIn(0.0, 1.0)
                // dono sire barabar hon to oopar-neeche ka matlab nahi
                val y = if (abs(vb - va) < 1e-6) hands[(k - list.size) * 2 + 1] else ((v - va) / (vb - va)).coerceIn(-0.5, 1.5)
                val next = if (k == list.size) listOf(x, y, hands[2], hands[3]) else listOf(hands[0], hands[1], x, y)
                edits.slide(it.keys { now -> Keys.ease(now, at, Ease.custom(next)) })
            }
        }) { picked ->
        grid(4, 4)
        fun p(k: Int) = Offset(dots[k].x * size.width, dots[k].y * size.height)
        for (k in 0..2) drawText(pen, plain(high - (high - low) * k / 2, 0) + track.unit, Offset(1.dp.toPx(), (size.height * k / 2 - (if (k == 0) 0.dp else if (k == 1) 11.dp else 12.dp).toPx())), TextStyle(Ed.Dim, 8.sp))
        val path = Path()
        for (k in 0..160) { val t = it.duration * k / 160; val x = size.width * k / 160; val y = size.height * up(it.read(track, Keys.value(list, t))); if (k == 0) path.moveTo(x, y) else path.lineTo(x, y) }
        drawPath(path, Ed.Accent.copy(alpha = .22f), style = Stroke(6.dp.toPx())); drawPath(path, Ed.Accent, style = Stroke(2.dp.toPx()))
        if (it.inside) drawLine(Ed.Head.copy(alpha = .7f), Offset(size.width * over(it.local), 0f), Offset(size.width * over(it.local), size.height), 1.dp.toPx())
        if (hands != null) {
            val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))
            listOf(at to list.size, at + 1 to list.size + 1).forEach { (from, to) ->
                drawLine(Ed.Head, p(from), p(to), 1.2.dp.toPx(), pathEffect = dash)
                drawCircle(if (picked == to) Ed.Head else Ed.Deep, 4.dp.toPx(), p(to)); drawCircle(Ed.Head, 4.dp.toPx(), p(to), style = Stroke(1.5.dp.toPx()))
            }
        }
        list.indices.forEach { k -> diamond(p(k), 6.dp.toPx(), true, if (k == at || k == at + 1) Ed.Accent else Ed.Accent.copy(alpha = .55f)) }
    }
}

/** Aane, jaane aur poori clip ki animation: chalte hue namune. */
@Composable
private fun ColumnScope.Anims(it: Subject, picture: ImageBitmap?, edits: Edits, run: DeskCommands) {
    val s = LocalEditorLabels.current
    val both = it.animIn.startsWith("c_")
    var tab by remember(it.id) { mutableStateOf(if (both) 2 else if (it.animIn.isEmpty() && it.animOut.isNotEmpty()) 1 else 0) }
    val seconds = rememberInfiniteTransition().animateFloat(0f, 2f, infiniteRepeatable(tween(2000, easing = LinearEasing)))
    val picked = when (tab) { 0 -> if (both) "" else it.animIn; 1 -> it.animOut; else -> if (both) it.animIn else "" }
    Head(s.prop(Prop.CLIP_ANIM)) { SegmentTabs(listOf(s.tabIn, s.tabOut, s.tabCombo), tab) { k -> tab = k } }
    fun choose(id: String) {
        edits.once(when (tab) { 0 -> it.anims(id, if (both) "" else it.animOut); 1 -> it.anims(if (both) "" else it.animIn, id); else -> it.anims(id, "") })
        val end = it.start + it.duration
        val from = if (tab == 1) maxOf(it.start, end - ClipAnim.seconds(it.duration, it.animSeconds) - 0.3) else it.start
        if (id.isNotEmpty()) run.replay(from, minOf(from + if (tab == 2) 2.0 else 1.0, end - 0.02))
    }
    key(tab) {
        LazyVerticalGrid(GridCells.Adaptive(58.dp), Modifier.fillMaxWidth().height(196.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(listOf("") + if (tab == 2) ClipAnim.COMBO else ClipAnim.IN_OUT) { id ->
                Box(Modifier.aspectRatio(1f).clip(BOX).background(Ed.Field).border(if (id == picked) 1.5.dp else 1.dp, if (id == picked) Ed.Accent else EDGE, BOX).clickable { choose(id) }.padding(3.dp).clipToBounds(), contentAlignment = Alignment.Center) {
                    if (id.isEmpty()) Canvas(Modifier.size(18.dp)) { drawCircle(Ed.Dim, size.width / 2 - 1.dp.toPx(), style = Stroke(1.6.dp.toPx())); drawLine(Ed.Dim, Offset(size.width * .22f, size.height * .22f), Offset(size.width * .78f, size.height * .78f), 1.6.dp.toPx()) }
                    else if (picture != null) AnimThumb(picture, id, tab, seconds)
                }
            }
        }
    }
}
