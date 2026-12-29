package org.droidhubworld.timeline.ui.desktop.inspector

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.*
import org.droidhubworld.timeline.ui.desktop.library.OutlineButton
import org.droidhubworld.timeline.ui.desktop.library.PickBox
import org.droidhubworld.timeline.ui.desktop.library.SegmentTabs

private val LIGHT = listOf("warmth", "tint", "brightness", "contrast", "highlights", "shadows", "whitePoint", "blackPoint", "saturation", "skinTone", "blueTone")
private val RAILS = mapOf(
    "warmth" to listOf(Color(0xFF3D8BFF), Color(0xFFB9C4D6), Color(0xFFFF9A2E)), "tint" to listOf(Color(0xFF2ED14B), Color(0xFFB4B4BC), Color(0xFFE23CE0)),
    "saturation" to listOf(Color(0xFF6E6E78), Color(0xFFB08A6A), Color(0xFFFF4B3E)), "blueTone" to listOf(Color(0xFF6E6E78), Color(0xFF3D8BFF)), "skinTone" to listOf(Color(0xFF7A6A60), Color(0xFFF0B08A)),
)
private val INKS = listOf(Color(0xFFE4E4EA), Color(0xFFFF5A52), Color(0xFF3FD565), Color(0xFF4C8DFF))

/** Rang: Color (sliders, filter), Curves, Wheels. */
@Composable
internal fun ColumnScope.ColorTab(it: Subject, picture: ImageBitmap?, edits: Edits, run: DeskCommands) {
    val s = LocalEditorLabels.current
    val part = DeskLayout.color
    Shade(it.off) {
        SegmentTabs(s.prop(Prop.COLOR, 3), part) { k -> DeskLayout.color = k }
        when {
            part == 0 -> Sliders(it, picture, edits, run)
            it.clip == null -> Note(s.prop(Prop.MAIN_ONLY))
            part == 1 -> CurveEditor(it, edits)
            else -> Wheels(it, edits)
        }
    }
}

@Composable
private fun ColumnScope.Sliders(it: Subject, picture: ImageBitmap?, edits: Edits, run: DeskCommands) {
    val s = LocalEditorLabels.current
    fun name(id: String) = s.adjustNames[Adjust.IDS.indexOf(id)]
    OutlineButton(s.prop(Prop.AUTO), icon = Icon.Sparkle, iconColor = Ed.Accent) { if (picture != null) edits.once(it.adjust { now -> Adjust.auto(sample(picture), now) }) }
    Rule()
    val filters = Filters.IDS
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(s.filterLabel.replace('\n', ' '), Modifier.weight(0.34f), color = Ed.Dim, fontSize = 12.sp, lineHeight = 15.sp, maxLines = 1)
        PickBox(s.filterNames.getOrElse(filters.indexOf(it.filter).coerceAtLeast(0)) { "" }, filters.mapIndexed { i, id -> MenuEntry(s.filterNames.getOrElse(i) { id }, checked = id == it.filter) { edits.once(it.filter(id)) } }, Modifier.weight(0.66f))
    }
    if (it.clip != null) LutRows(it, edits, run)
    Rule()
    Head(s.prop(Prop.LIGHT))
    val less = if (it.over != null) Adjust.DETAIL else emptySet()   // overlay par ye chaar abhi nahi lagte
    @Composable
    fun row(id: String) = SlideRow(name(id), (it.adjust[id] ?: 0.0) * 100, if (id in Adjust.ONE_SIDED) 0.0..100.0 else -100.0..100.0, edits, rest = 0.0, rail = RAILS[id]) { v -> it.adjust(id, v / 100) }
    LIGHT.filter { id -> id !in less }.forEach { id -> row(id) }
    if (it.over == null) {
        Rule()
        Head(s.prop(Prop.DETAILS))
        listOf("sharpen", "softness", "glow", "grain", "vignette").forEach { id -> row(id) }
    }
    Rule()
    Chip(s.applyAll.replace('\n', ' '), border = true) { edits.once(it.colorToAll()); run.say(s.prop(Prop.DONE_ALL)) }
}

/** Tasveer ke ~1500 pixel. */
internal fun sample(picture: ImageBitmap): FloatArray {
    val map = picture.toPixelMap()
    val step = maxOf(1, kotlin.math.sqrt(map.width * map.height / 1500.0).toInt())
    val out = ArrayList<Float>()
    for (y in 0 until map.height step step) for (x in 0 until map.width step step) { val c = map[x, y]; out += c.red; out += c.green; out += c.blue }
    return out.toFloatArray()
}

@Composable
internal fun ColumnScope.CurveEditor(it: Subject, edits: Edits, shape: Float = 1.25f) {
    val s = LocalEditorLabels.current
    var line by remember { mutableStateOf(0) }   // 0 = sab, 1..3 = laal, hara, neela
    var picked by remember(line) { mutableStateOf(-1) }
    SegmentTabs(s.prop(Prop.RGB, 4), line, strong = false) { k -> line = k }
    val dots = it.grade.curves[line].ifEmpty { Grade.ENDS }
    val live = rememberLive(dots)
    fun put(list: List<Dot>) { live.now = list; edits.slide(it.grade { g -> g.withCurve(line, if (list == Grade.ENDS) emptyList() else list) }) }
    DotPad(dots.map { d -> Offset(d.x.toFloat(), 1 - d.y.toFloat()) }, Modifier.fillMaxWidth().aspectRatio(shape).clip(BOX).background(Ed.Deep).border(1.dp, EDGE, BOX), onBegin = edits::begin,
        onAdd = { at ->
            val list = live.now
            val k = list.indexOfFirst { d -> d.x > at.x }.coerceIn(1, list.lastIndex)
            if (list.size >= Grade.MAX_DOTS || at.x - list[k - 1].x < 0.02 || list[k].x - at.x < 0.02) -1
            else { put(list.toMutableList().also { l -> l.add(k, Dot(at.x.toDouble(), 1.0 - at.y)) }); picked = k; k }
        },
        onMove = { k, at ->
            val list = live.now
            if (k in list.indices) {
                picked = k
                val low = if (k == 0) 0.0 else list[k - 1].x + 0.02; val high = if (k == list.lastIndex) 1.0 else list[k + 1].x - 0.02
                put(list.toMutableList().also { l -> l[k] = Dot(at.x.toDouble().coerceIn(low, maxOf(low, high)), 1.0 - at.y) })
            }
        },
        onRemove = { k -> if (k in 1 until live.now.lastIndex) { edits.begin(); put(live.now.filterIndexed { j, _ -> j != k }); picked = -1 } },
    ) { _ ->
        grid(4, 4)
        drawLine(Color(0x33FFFFFF), Offset(0f, size.height), Offset(size.width, 0f), 1.dp.toPx())
        // baaki rang halke, chuna hua upar
        it.grade.curves.forEachIndexed { k, c -> if (k != line && c.isNotEmpty()) trace(Grade.Line(c), INKS[k].copy(alpha = 0.35f)) }
        trace(Grade.Line(dots), INKS[line])
        dots.forEachIndexed { k, d ->
            val at = Offset(size.width * d.x.toFloat(), size.height * (1 - d.y.toFloat()))
            drawCircle(if (k == picked) INKS[line] else Ed.Deep, 4.5.dp.toPx(), at); drawCircle(INKS[line], 4.5.dp.toPx(), at, style = Stroke(1.5.dp.toPx()))
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        val d = dots.getOrNull(picked)
        Text(if (d == null) "" else "In ${(d.x * 255).toInt()}   Out ${(d.y * 255).toInt()}", Modifier.weight(1f), color = Ed.Dim, fontSize = 11.sp, lineHeight = 14.sp)
        Chip(s.prop(Prop.RESET_CURVE), border = true) { picked = -1; edits.once(it.grade { g -> g.withCurve(line, emptyList()) }) }
    }
    SlideRow(s.intensity, it.grade.mix * 100, 0.0..100.0, edits, "%", rest = 100.0) { v -> it.grade { g -> g.copy(mix = v / 100) } }
    Note(s.prop(Prop.CURVE_NOTE))
}

internal fun DrawScope.trace(line: Grade.Line, color: Color, edge: Float = 0f) {
    val path = Path(); val wide = size.width - 2 * edge; val tall = size.height - 2 * edge
    for (k in 0..64) { val x = k / 64.0; val at = Offset(edge + wide * x.toFloat(), edge + tall * (1 - line.at(x).toFloat())); if (k == 0) path.moveTo(at.x, at.y) else path.lineTo(at.x, at.y) }
    drawPath(path, color, style = Stroke(2.dp.toPx()))
}

@Composable
internal fun ColumnScope.Wheels(it: Subject, edits: Edits) {
    val s = LocalEditorLabels.current
    val names = s.prop(Prop.DARKS, 3)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        it.grade.wheels.forEachIndexed { k, w ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(names[k], color = Ed.Text, fontSize = 11.sp, lineHeight = 14.sp, textAlign = TextAlign.Center, maxLines = 1)
                DotPad(listOf(Offset(.5f + w.x.toFloat() / 2, .5f + w.y.toFloat() / 2)), Modifier.fillMaxWidth().aspectRatio(1f), inset = 7.dp, onBegin = edits::begin,
                    onAdd = { at -> edits.slide(it.grade { g -> g.withWheel(k, g.wheels[k].copy(x = at.x * 2.0 - 1, y = at.y * 2.0 - 1)) }); 0 },
                    onMove = { _, at -> edits.slide(it.grade { g -> g.withWheel(k, g.wheels[k].copy(x = at.x * 2.0 - 1, y = at.y * 2.0 - 1)) }) },
                    onRemove = { _ -> edits.once(it.grade { g -> g.withWheel(k, g.wheels[k].copy(x = 0.0, y = 0.0)) }) }) { _ -> pad(w) }
                Rail((w.lum.toFloat() + 1) / 2, Modifier.fillMaxWidth(), .5f, listOf(Color(0xFF101014), Color(0xFF8A8A92), Color(0xFFF4F4F8)), onBegin = edits::begin) { v ->
                    val lum = (v * 2.0 - 1).let { l -> if (kotlin.math.abs(l) < 0.03) 0.0 else l }
                    edits.slide(it.grade { g -> g.withWheel(k, g.wheels[k].copy(lum = lum)) })
                }
                Text("${s.prop(Prop.LUM)}  ${(w.lum * 100).toInt()}", color = Ed.Dim, fontSize = 10.sp, lineHeight = 13.sp)
            }
        }
    }
    Rule()
    SlideRow(s.prop(Prop.ALL_SAT), (it.adjust["saturation"] ?: 0.0) * 100, -100.0..100.0, edits, rest = 0.0, rail = RAILS["saturation"]) { v -> it.adjust("saturation", v / 100) }
}

/** Rang ka ghera: laal upar, wahan se ulti ghadi (peela, hara, cyan, neela, magenta), beech saada; bindu = kidhar khincha. */
internal fun DrawScope.pad(w: Wheel) {
    val r = size.minDimension / 2
    // sweep daayen se ghadi ki disha me chalta hai
    val ring = List(13) { k -> Color.hsv(((270 - k * 30) % 360 + 360) % 360f, .85f, .95f) }
    drawCircle(Color(0xFF24242C), r)
    drawCircle(Brush.sweepGradient(ring.map { it.copy(alpha = .45f) }, center), r)
    drawCircle(Brush.radialGradient(listOf(Color(0xFF2A2A33), Color(0x002A2A33)), center, r), r)
    drawCircle(Brush.sweepGradient(ring, center), r - 1.5.dp.toPx(), style = Stroke(3.dp.toPx()))
    drawLine(Color(0x33FFFFFF), center - Offset(r * .8f, 0f), center + Offset(r * .8f, 0f), 1f); drawLine(Color(0x33FFFFFF), center - Offset(0f, r * .8f), center + Offset(0f, r * .8f), 1f)
    val at = center + Offset(w.x.toFloat() * r, w.y.toFloat() * r)
    if (w.x != 0.0 || w.y != 0.0) drawLine(Color(0x99FFFFFF), center, at, 1.dp.toPx())
    drawCircle(Color.White, 4.5.dp.toPx(), at); drawCircle(Ed.Deep, 4.5.dp.toPx(), at, style = Stroke(1.dp.toPx()))
}
