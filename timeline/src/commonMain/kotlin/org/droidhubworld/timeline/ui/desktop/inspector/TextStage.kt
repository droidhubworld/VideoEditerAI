package org.droidhubworld.timeline.ui.desktop.inspector

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.*
import kotlin.math.*

/** Preview par ek text kahan hai: ghume hue dabbe ka beech aur naap (pixel). */
private class Box2(val line: Int, val middle: Offset, val size: Size, val turn: Double, val fit: Float) {
    /** Frame ka bindu -> dabbe ke apne (bina ghume) naap me, beech se. */
    fun local(p: Offset): Offset { val a = -turn * PI / 180; val d = p - middle; return Offset((d.x * cos(a) - d.y * sin(a)).toFloat(), (d.x * sin(a) + d.y * cos(a)).toFloat()) }
    fun has(p: Offset) = local(p).let { abs(it.x) <= size.width / 2 && abs(it.y) <= size.height / 2 }
}

/** `w`x`h` me beech me baitha `ratio` wala dabba. */
private fun fit(box: Rect, ratio: Float): Rect {
    val w = min(box.width, box.height * ratio); val h = w / ratio
    return Rect(Offset(box.center.x - w / 2, box.center.y - h / 2), Size(w, h))
}

/**
 * Preview ke chaaron taraf: text par dabao = chuno, khincho = khiskao, kone = chhota / bada, neeche ka gola = ghumao, do click = likho.
 * Mouse pehle yahan aata hai; text par na ho to `stage` ko waisa hi milta hai. Lage hue effect / transition / preset ka naam upar.
 */
@Composable
internal fun BoxScope.TextStage(host: TimelineHost, state: DeskState, run: DeskCommands, stage: @Composable BoxScope.() -> Unit) {
    val s = LocalEditorLabels.current
    val timeline = state.timeline
    var room by remember { mutableStateOf(Size.Zero) }
    val i = TimelineModel.sceneAt(timeline, state.time)
    val clip = timeline.clips.getOrNull(i)
    val local = if (clip == null) 0.0 else state.time - TimelineModel.starts(timeline)[i]
    val ratio = if (timeline.format == "16:9") 16f / 9f else 9f / 16f
    val outer = remember(timeline.export) { ExportSettings.parse(timeline.export).ratio }.takeIf { it.isNotEmpty() }?.split(':')?.let { it[0].toFloat() / it[1].toFloat() } ?: ratio
    val frame = fit(fit(Rect(Offset.Zero, room), outer), ratio)
    // record, bada parda, ya Mask tab khula: mouse unka
    val live = !state.playing && !state.voice && !state.recording && !state.panel && !(state.selected >= 0 && DeskLayout.inspector && DeskLayout.inspect == Inspect.MASK)
    val wide = TextRich.wide(timeline.format)
    val boxes = if (clip == null || !live || room == Size.Zero) emptyList() else {
        val middles = TextRich.middles(clip.texts, timeline.format)
        val px = frame.width / wide.toFloat()
        clip.texts.mapIndexedNotNull { k, item ->
            if (item.text.isEmpty()) return@mapIndexedNotNull null
            val shape = key(k) { rememberTextShape(item, wide, px) }
            val l = shape.look
            if (l.from > 0 && local < l.from - .02 || l.till > 0 && local > l.till + .02) null
            else Box2(k, Offset(frame.left + (l.x ?: .5).toFloat() * frame.width, frame.top + middles[k].toFloat() * frame.height), Size(shape.width + 2 * shape.pad + 12 * px, shape.height + 2 * shape.pad), l.turn, shape.fit)
        }
    }
    // text ke upar jo tasveer / sticker hai, wahan mouse uska
    val covers = if (!live) emptyList() else timeline.overlays.filter { !it.hidden && it.shows(state.time) }.mapNotNull { o ->
        val picture = rememberOverlayPicture(host, timeline, o.source, o.from) ?: return@mapNotNull null
        Framing.spot(o, picture.width.toFloat() / picture.height, frame.width, frame.height, Keys.value(Keys.parse(o.keys), state.time - o.start)).let { Rect(frame.left + it.cx - it.w / 2, frame.top + it.cy - it.h / 2, frame.left + it.cx + it.w / 2, frame.top + it.cy + it.h / 2) }
    }
    val mine = state.part?.takeIf { it.part == Part.TEXT && it.clip == i }?.let { p -> boxes.firstOrNull { it.line == p.line } }
    val edits = rememberEdits(state, run, "stage")
    val now by rememberUpdatedState(Triple(state, boxes, covers)); val held by rememberUpdatedState(mine); val at by rememberUpdatedState(i); val view by rememberUpdatedState(frame); val act by rememberUpdatedState(run)
    var guide by remember { mutableStateOf(0) }   // khinchte waqt beech ki rekhayein: 1 khadi, 2 aadi

    Box(Modifier.matchParentSize().onSizeChanged { room = Size(it.width.toFloat(), it.height.toFloat()) }.pointerInput(Unit) {
        var last = 0L
        awaitPointerEventScope {
            while (true) {
                val e = awaitPointerEvent(PointerEventPass.Initial)
                if (e.type != PointerEventType.Press || e.buttons.isSecondaryPressed) continue
                val from = e.changes.first().position
                val (st, all, over) = now
                val near = 11.dp.toPx()
                val own = held
                val knob = own?.let { Offset(0f, it.size.height / 2 + 22.dp.toPx()) }
                var grip = -1   // 0 khisko, 1 naap, 2 ghumav
                var box = own
                if (own != null) {
                    val p = own.local(from)
                    grip = if ((p - knob!!).getDistance() < near) 2 else if (abs(abs(p.x) - own.size.width / 2) < near && abs(abs(p.y) - own.size.height / 2) < near) 1 else if (own.has(from)) 0 else -1
                }
                if (grip < 0) { box = if (over.any { it.contains(from) }) null else all.lastOrNull { it.has(from) }; if (box != null) grip = 0 }
                if (box == null) { if (st.part?.part == Part.TEXT) act.deselect(); continue }
                e.changes.forEach { it.consume() }
                val time = e.changes.first().uptimeMillis
                if (own?.line == box.line && time - last < 350) DeskLayout.run { textTab = 0; inspector = true; typing++ }
                last = time
                if (own?.line != box.line) act.pick(Picked(Part.TEXT, at, line = box.line))
                val p = TextPick(st.timeline, at, box.line)
                val area = view; val size0 = p.item.size * box.fit
                val angle0 = atan2(from.y - box.middle.y, from.x - box.middle.x)
                var moved = false
                while (true) {
                    val m = awaitPointerEvent(PointerEventPass.Initial)
                    m.changes.forEach { it.consume() }
                    val c = m.changes.first()
                    if (!c.pressed) break
                    val by = c.position - from
                    if (!moved) { if (by.getDistance() < 3.dp.toPx()) continue; moved = true; edits.begin() }
                    when (grip) {
                        0 -> {
                            var x = p.x + by.x / area.width; var y = p.y + by.y / area.height
                            guide = 0
                            if (abs(x - .5) < .012) { x = .5; guide = 1 }
                            if (abs(y - .5) < .012) { y = .5; guide = guide or 2 }
                            edits.slide(p.move(x, y))
                        }
                        1 -> { val k = (c.position - box.middle).getDistance() / max(1f, (from - box.middle).getDistance()); edits.slide(p.item { it.copy(size = (size0 * k).roundToInt().coerceIn(20, 400)) }) }
                        else -> {
                            val turned = Place.wrap(p.look.turn + (atan2(c.position.y - box.middle.y, c.position.x - box.middle.x) - angle0) * 180 / PI)
                            val near90 = round(turned / 90) * 90
                            edits.slide(p.look { it.copy(turn = if (abs(turned - near90) < 3) Place.wrap(near90) else round(turned * 10) / 10) })
                        }
                    }
                }
                guide = 0
            }
        }
    }) {
        stage()
        if (mine != null) Canvas(Modifier.matchParentSize()) {
            val line = 1.6.dp.toPx(); val dot = 9.dp.toPx()
            if (guide and 1 != 0) drawLine(Ed.Head, Offset(frame.center.x, frame.top), Offset(frame.center.x, frame.bottom), 1.dp.toPx())
            if (guide and 2 != 0) drawLine(Ed.Head, Offset(frame.left, frame.center.y), Offset(frame.right, frame.center.y), 1.dp.toPx())
            rotate(mine.turn.toFloat(), mine.middle) {
                val a = mine.middle - Offset(mine.size.width / 2, mine.size.height / 2)
                val end = mine.middle + Offset(0f, mine.size.height / 2)
                drawRect(Ed.Accent, a, mine.size, style = Stroke(line))
                drawLine(Ed.Accent, end, end + Offset(0f, 22.dp.toPx()), line); drawCircle(Ed.Accent, 5.dp.toPx(), end + Offset(0f, 22.dp.toPx()))
                for (x in 0..1) for (y in 0..1) drawRect(Ed.Accent, a + Offset(x * mine.size.width - dot / 2, y * mine.size.height - dot / 2), Size(dot, dot))
            }
        }
        state.part?.takeIf { it.part != Part.TEXT && it.full(timeline) }?.let { p ->
            val c = timeline.clips.getOrNull(p.clip); val o = timeline.overlays.getOrNull(p.overlay)
            val name = when (p.part) { Part.EFFECT -> s.effectName(o?.motion ?: c!!.motion); Part.TRANSITION -> s.transitionName(c!!.transition); else -> s.presetName(o?.preset ?: c!!.preset, o?.filter ?: c!!.filter) }
            Text("$name  [${s.prop(if (state.playing) Prop.PREVIEWING else Prop.APPLIED)}]", Modifier.align(Alignment.TopCenter).padding(top = 8.dp).clip(BOX).background(Color(0xB3000000)).padding(horizontal = 10.dp, vertical = 4.dp),
                color = Ed.Accent, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}
