package org.droidhubworld.timeline.ui.desktop.inspector

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import org.droidhubworld.timeline.ui.desktop.library.SwitchRow
import kotlin.math.ln
import kotlin.math.pow

/** Speed: ek jaisi, ya curve (clip ke andar badalti hui). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColumnScope.SpeedTab(it: Subject, edits: Edits, run: DeskCommands) {
    val s = LocalEditorLabels.current
    if (it.photo) return Note(s.prop(Prop.ONLY_VIDEO))
    var tab by remember(it.id) { mutableStateOf(if (it.curve.isEmpty()) 0 else 1) }
    SegmentTabs(listOf(s.speedNormal, s.speedCurve), tab) { k -> tab = k }
    if (tab == 0) {
        SlideRow(s.prop(Prop.TIMES), it.speed, SpeedCurve.SLOWEST..SpeedCurve.FASTEST, edits, "x", 2, rest = 1.0, log = true) { v -> it.speed(v) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0.2, 0.5, 1.0, 2.0, 3.0, 5.0, 10.0).forEach { v -> Pick("${plain(v, 1)}x", it.curve.isEmpty() && kotlin.math.abs(it.speed - v) < 0.005) { edits.once(it.speed(v)) } }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Name(s.prop(Prop.LENGTH))
            Text(timecode(it.span) + "  →", Modifier.weight(0.66f), color = Ed.Dim, fontSize = 11.sp, lineHeight = 15.sp, maxLines = 1)
            NumberBox(it.duration, it.span / SpeedCurve.FASTEST..it.span / SpeedCurve.SLOWEST, "s", Modifier.width(66.dp), 2, 0.1) { v -> if (v > 0) edits.once(it.speed((it.span / v).coerceIn(SpeedCurve.SLOWEST, SpeedCurve.FASTEST))) }
        }
        Rule()
        CheckRow(s.prop(Prop.PITCH), !SoundTune.parse(it.tune).tape, Ed.Accent) { keep -> edits.once(it.tape(!keep)) }
        CheckRow(s.prop(Prop.REVERSE), it.reversed, Ed.Accent) { run.reverse() }
        CheckRow(s.prop(Prop.SMOOTH), Remake.has(it.remade, Remake.SMOOTH), Ed.Accent) { _ -> run.remake(Remake.SMOOTH, Remake.smooth(it.speed)) }
        SwitchRow(s.prop(Prop.RAMP), it.curve.isNotEmpty()) { on -> if (on) { tab = 1; edits.once(it.curve("montage")) } else edits.once(it.speed(1.0)) }
    } else {
        Head(s.prop(Prop.RAMP_PRESETS))
        val id = SpeedCurve.id(it.curve)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Pick(s.keyNone, it.curve.isEmpty()) { edits.once(it.curve("")) }
            Pick(s.prop(Prop.CUSTOM), id == "custom") { edits.once(it.curve(SpeedCurve.custom(SpeedCurve.points(it.curve)))) }
            SpeedCurve.PRESETS.keys.forEachIndexed { k, one -> Pick(s.curveNames.getOrElse(k) { one }, id == one) { edits.once(it.curve(one)) } }
        }
        Head(s.prop(Prop.RAMP_GRAPH))
        Ramp(it, edits)
        Text("${timecode(it.span)}  →  ${timecode(it.duration)}   ·   ${plain(it.speed, 2)}x", color = Ed.Dim, fontSize = 11.sp, lineHeight = 15.sp)
        Note(s.prop(Prop.CURVE_NOTE))
    }
    Rule()
    Chip(s.applyAll.replace('\n', ' '), border = true) { edits.once(it.speedToAll()); run.say(s.prop(Prop.DONE_ALL)) }
}

/** Speed ki oonchai 0..1 (log): 1x beech ke upar. */
private fun level(speed: Double) = (ln(speed / SpeedCurve.SLOWEST) / ln(SpeedCurve.FASTEST / SpeedCurve.SLOWEST)).toFloat()
private fun speedOf(level: Float) = SpeedCurve.SLOWEST * (SpeedCurve.FASTEST / SpeedCurve.SLOWEST).pow(level.toDouble())

/** Raftaar ka graph: aada = video ka samay, khada = speed. Bindu khincho; bane-banaye par bhi khincho to apni curve ban jati hai. */
@Composable
private fun Ramp(it: Subject, edits: Edits) {
    val pen = rememberTextMeasurer()
    // apni curve ke bindu; bane-banaye ke apne barabar bindu
    val points = remember(it.curve) { if (it.curve.isEmpty()) listOf(SpeedCurve.Point(0.0, 1.0), SpeedCurve.Point(1.0, 1.0)) else SpeedCurve.points(it.curve, SpeedCurve.PRESETS[SpeedCurve.id(it.curve)]?.size ?: 5) }
    val live = rememberLive(points)
    fun put(list: List<SpeedCurve.Point>) { live.now = list; edits.slide(it.curve(SpeedCurve.custom(list))) }
    fun tenth(v: Double) = kotlin.math.round(v * 10) / 10
    DotPad(points.map { p -> Offset(p.u.toFloat(), 1 - level(p.speed)) }, Modifier.fillMaxWidth().height(170.dp).clip(BOX).background(Ed.Deep).border(1.dp, EDGE, BOX), inset = 14.dp, onBegin = edits::begin,
        onAdd = { at ->
            val list = live.now; val k = list.indexOfFirst { p -> p.u > at.x }.coerceAtLeast(1)
            if (list.size >= SpeedCurve.MAX_POINTS) -1 else { put(list.toMutableList().also { l -> l.add(k, SpeedCurve.Point(at.x.toDouble(), tenth(speedOf(1 - at.y)))) }); k }
        },
        onMove = { k, at ->
            val list = live.now
            if (k in list.indices) {
                val u = if (k == 0 || k == list.lastIndex) list[k].u else at.x.toDouble().coerceIn(list[k - 1].u + .02, maxOf(list[k - 1].u + .02, list[k + 1].u - .02))
                put(list.toMutableList().also { l -> l[k] = SpeedCurve.Point(u, tenth(speedOf(1 - at.y)).coerceAtLeast(SpeedCurve.SLOWEST)) })
            }
        },
        onRemove = { k -> if (k in 1 until live.now.lastIndex) { edits.begin(); put(live.now.filterIndexed { j, _ -> j != k }) } },
    ) { picked ->
        fun y(speed: Double) = size.height * (1 - level(speed))
        listOf(5.0, 2.0, 1.0, 0.5, 0.2, 0.1).forEach { v ->
            drawLine(if (v == 1.0) Color(0x4DFFFFFF) else Color(0x1FFFFFFF), Offset(0f, y(v)), Offset(size.width, y(v)), 1f)
            drawText(pen, "${plain(v, 1)}x", Offset(1.dp.toPx(), y(v) - 11.dp.toPx()), TextStyle(Ed.Dim, 8.sp))
        }
        for (k in 1..3) drawLine(Color(0x1FFFFFFF), Offset(size.width * k / 4, 0f), Offset(size.width * k / 4, size.height), 1f)
        val line = Path()
        for (k in 0..80) { val u = k / 80.0; val at = Offset(size.width * u.toFloat(), y(SpeedCurve.at(it.curve, u))); if (k == 0) line.moveTo(at.x, at.y) else line.lineTo(at.x, at.y) }
        val fill = Path().apply { addPath(line); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
        drawPath(fill, Brush.verticalGradient(listOf(Ed.Accent.copy(alpha = .28f), Color.Transparent)))
        drawPath(line, Ed.Accent, style = Stroke(2.dp.toPx()))
        // playhead kahan hai
        val u = if (it.duration > 0) SpeedCurve.source(it.curve, it.local / it.duration).toFloat() else 0f
        if (it.inside) drawLine(Ed.Head, Offset(size.width * u, 0f), Offset(size.width * u, size.height), 1.dp.toPx())
        points.forEachIndexed { k, p -> val at = Offset(size.width * p.u.toFloat(), y(p.speed)); drawCircle(if (k == picked) Color.White else Ed.Accent, 5.dp.toPx(), at); drawCircle(Ed.Deep, 5.dp.toPx(), at, style = Stroke(1.dp.toPx())) }
        // chuna bindu, warna sabse tez aur sabse dheema: "2.2s: 4.0x"
        val told = if (picked in points.indices) listOf(picked) else listOf(points.indices.maxBy { k -> points[k].speed }, points.indices.minBy { k -> points[k].speed }).distinct()
        if (it.curve.isNotEmpty()) told.forEach { k ->
            val p = points[k]
            val text = pen.measure("${plain(p.u * it.span, 1)}s: ${plain(p.speed, 1)}x", TextStyle(Ed.Text, 9.sp))
            val w = text.size.width + 8.dp.toPx(); val h = text.size.height + 4.dp.toPx()
            val x = (size.width * p.u.toFloat() - w / 2).coerceIn(0f, maxOf(0f, size.width - w)); val top = (y(p.speed) - h - 8.dp.toPx()).let { t -> if (t < 0) y(p.speed) + 8.dp.toPx() else t }
            drawRoundRect(Color(0xE62A2A33), Offset(x, top), Size(w, h), CornerRadius(3.dp.toPx())); drawText(text, topLeft = Offset(x + 4.dp.toPx(), top + 2.dp.toPx()))
        }
    }
}
