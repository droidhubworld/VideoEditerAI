package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.inspector.*
import kotlin.math.roundToInt

/** Draw tool: preview par ungli se banana. */
internal class DrawDesk {
    var open by mutableStateOf(false); private set
    var inks by mutableStateOf<List<Ink>>(emptyList()); private set
    private var past by mutableStateOf<List<List<Ink>>>(emptyList())
    private var next by mutableStateOf<List<List<Ink>>>(emptyList())
    var brush by mutableStateOf("pen")
    var color by mutableStateOf("#FFFFFF")
    var size by mutableStateOf(.02f)     // frame ke chhote kinare ka hissa
    var alpha by mutableStateOf(1f)
    var erase by mutableStateOf(false)
    var inside by mutableStateOf(false)
    var tab by mutableStateOf(0)         // Basic, Pattern, Shapes
    var shape by mutableStateOf("line")
    var custom by mutableStateOf(false)
    var dropping by mutableStateOf(false)
    var busy by mutableStateOf(false)
    /** Purani drawing badal rahe hain: kaunsi overlay, aur wo pehle frame me kahan bani thi. */
    var editing = -1; private set
    var was: CropRect? = null; private set
    var base: History? = null; private set

    fun begin(history: History, at: Int = -1, saved: Drawing.Saved? = null) {
        inks = saved?.inks.orEmpty(); past = emptyList(); next = emptyList(); inside = saved?.inside == true; erase = false; custom = false; dropping = false; busy = false
        editing = at; was = saved?.box; base = history; open = true
    }
    fun close() { open = false; base = null; dropping = false; custom = false; busy = false }

    private fun set(to: List<Ink>) { past = (past + listOf(inks)).takeLast(60); next = emptyList(); inks = to }
    fun clear() { if (inks.isNotEmpty()) set(emptyList()) }
    val canUndo get() = past.isNotEmpty(); val canRedo get() = next.isNotEmpty()
    fun undo() { val last = past.lastOrNull() ?: return; next = next + listOf(inks); past = past.dropLast(1); inks = last }
    fun redo() { val last = next.lastOrNull() ?: return; past = past + listOf(inks); next = next.dropLast(1); inks = last }
    /** Ungli ki lakeer (0..1) -> bani lakeerein; Shapes me sirf shuru aur ant. */
    fun inks(points: FloatArray, wide: Float, high: Float): List<Ink> = if (erase || tab != 2) listOf(ink(points)) else {
        val n = points.size
        if (kotlin.math.hypot((points[n - 2] - points[0]) * wide, (points[n - 1] - points[1]) * high) < minOf(wide, high) * .02f) emptyList()   // sirf chhua
        else Drawing.shape(shape, points[0], points[1], points[n - 2], points[n - 1], wide, high).map(::ink)
    }
    fun add(more: List<Ink>) { if (more.isNotEmpty()) set(inks + more) }
    fun ink(points: FloatArray) = Ink(brush, color, if (erase) size * 1.6f else size, if (erase) 1f else alpha, points, erase)
}

private const val THIN = .005f; private const val THICK = .22f
/** Ruler 0..1 <-> motai: patli ki taraf bareeki zyada. */
private fun thick(at: Float) = THIN + (THICK - THIN) * at * at
private fun place(size: Float) = kotlin.math.sqrt(((size - THIN) / (THICK - THIN)).coerceIn(0f, 1f))

@Composable
internal fun PhoneDrawSheet(desk: DrawDesk, host: TimelineHost, onCancel: () -> Unit, onDone: () -> Unit) {
    val s = LocalEditorLabels.current
    val names = s.prop(Prop.DRAW_NAMES).split(',')
    fun pick(hex: String) { desk.color = hex; desk.erase = false }
    ToolSheet(names[0], onCancel, onDone, extra = {
        Step(Icon.Undo, desk.canUndo, desk::undo); Step(Icon.Redo, desk.canRedo, desk::redo); Step(Icon.Trash, desk.inks.isNotEmpty(), desk::clear)
    }) {
        Column(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.SpaceEvenly) {
            if (desk.custom) {
                org.droidhubworld.timeline.preview.PanelBackHandler(true) { desk.custom = false }
                var hsv by remember { mutableStateOf(hsvOf(desk.color)) }
                if (hexOf(Color.hsv(hsv.first, hsv.second, hsv.third)) != desk.color) hsv = hsvOf(desk.color)
                fun put(h: Float, a: Float, v: Float) { hsv = Triple(h, a, v); pick(hexOf(Color.hsv(h, a, v))) }
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaneIcon(Icon.Back) { rememberColor(host, desk.color); desk.custom = false }
                    Spacer(Modifier.weight(1f)); PaneHex(desk.color) { pick(it); rememberColor(host, it) }; Spacer(Modifier.width(6.dp))
                }
                ColorSquare(hsv, Modifier.fillMaxWidth().padding(horizontal = 14.dp).weight(1f).clip(RoundedCornerShape(10.dp)), {}) { a, v -> put(hsv.first, a, v) }
                Rail(hsv.first / 360, Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp), rail = HUE_RAIL, onBegin = {}, onEnd = { rememberColor(host, desk.color) }) { put(it * 359.9f, hsv.second, hsv.third) }
            } else {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (desk.tab == 2) Drawing.SHAPES.forEach { id ->
                        val on = !desk.erase && desk.shape == id; val shape = RoundedCornerShape(10.dp)
                        Canvas(Modifier.size(52.dp).clip(shape).background(PaneFill).border(if (on) 2.dp else 1.dp, if (on) Mo.Pick else PaneEdge, shape).clickable { desk.shape = id; desk.erase = false }) {
                            inks(Drawing.shape(id, .24f, .24f, .76f, .76f, 1f, 1f).map { Ink("pen", if (on) "#FFD60A" else "#FFFFFF", .06f, 1f, it) })
                        }
                    }
                    else (if (desk.tab == 1) Drawing.PATTERN else Drawing.BASIC).forEach { id ->
                        val on = !desk.erase && desk.brush == id; val shape = RoundedCornerShape(10.dp)
                        Canvas(Modifier.size(52.dp).clip(shape).background(PaneFill).border(if (on) 2.dp else 1.dp, if (on) Mo.Pick else PaneEdge, shape).clickable { desk.brush = id; desk.erase = false }) {
                            val gap = 9.dp.toPx()
                            withTransform({ translate(gap, gap); scale(34f / 52, 34f / 52, Offset.Zero) }) { inks(listOf(sample(id))) }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(30.dp).clip(CircleShape).background(if (desk.dropping) Mo.Pick else PaneFill).clickable { desk.dropping = !desk.dropping }, contentAlignment = Alignment.Center) { EdIcon(Icon.Pencil, 15.dp, if (desk.dropping) Color.Black else Mo.Text) }
                    Box(Modifier.size(30.dp).clip(CircleShape).background(Brush.sweepGradient(HUE_RAIL)).clickable { desk.custom = true; desk.dropping = false })
                    (Drawing.COLORS + recentColors(host).take(4)).distinct().forEach { c -> PaneSwatch(inkOf(c), !desk.erase && c.equals(desk.color, true)) { pick(c); desk.dropping = false } }
                }
                SheetAmount(names[3], "${(place(desk.size) * 100).roundToInt()}", place(desk.size), { desk.size = thick(it) })
                SheetAmount(names[4], "${(desk.alpha * 100).roundToInt()}%", desk.alpha, { desk.alpha = maxOf(.05f, it) }, enabled = !desk.erase)
            }
        }
        PopupTabs(names.subList(1, 3) + names[9], if (desk.erase) -1 else desk.tab, { desk.tab = it; desk.erase = false; desk.custom = false; desk.brush = (if (it == 1) Drawing.PATTERN else Drawing.BASIC).let { all -> desk.brush.takeIf { b -> b in all } ?: all[0] } }, null, {}) {
            PaneChip(names[5], desk.erase) { desk.erase = !desk.erase }
            PaneChip(names[6], desk.inside) { desk.inside = !desk.inside }
        }
    }
}

private fun sample(id: String): Ink {
    val p = FloatArray(2 * 13) { k -> val i = k / 2 / 12f; if (k % 2 == 0) i else .5f - .38f * kotlin.math.sin(i * 6.283f) }
    return Ink(id, if (id in listOf("neon", "outline")) "#FF2D87" else "#FFFFFF", if (id in Drawing.PATTERN) .2f else if (id == "marker") .22f else .13f, 1f, p)
}

@Composable
private fun Step(icon: Icon, on: Boolean, onClick: () -> Unit) =
    Box(Modifier.size(32.dp).clip(CircleShape).clickable(enabled = on, onClick = onClick), contentAlignment = Alignment.Center) { EdIcon(icon, 18.dp, if (on) Mo.Text else Mo.Dim) }

/** Preview ke upar: ungli se banao. `picture` = neeche ka frame (ungli ki jagah bada dikhane ko). */
@Composable
internal fun BoxScope.DrawStage(desk: DrawDesk, timeline: Timeline, picture: ImageBitmap?) {
    if (!desk.open) return
    val ratio = if (timeline.format == "16:9") 16f / 9f else 9f / 16f
    val outer = ExportSettings.parse(timeline.export).shape(timeline.format)
    var line by remember { mutableStateOf<List<Offset>>(emptyList()) }
    Box(Modifier.matchParentSize().zIndex(.5f), contentAlignment = Alignment.Center) {
        // preview jaisa hi: bahar ka anupaat, uske andar project ka frame
        Box(Modifier.aspectRatio(outer), contentAlignment = Alignment.Center) { Canvas(Modifier.aspectRatio(ratio).clipToBounds().pointerInput(Unit) {
            awaitEachGesture {
                var change = awaitFirstDown(); line = listOf(change.position); change.consume()
                while (true) {
                    val event = awaitPointerEvent(); change = event.changes.firstOrNull { it.id == change.id } ?: break
                    if (!change.pressed) break
                    // har chhoti hil-dul bindu nahi banati
                    if ((change.position - line.last()).getDistance() > 1.5.dp.toPx()) line = line + change.position
                    event.changes.forEach { it.consume() }
                }
                if (!desk.busy) desk.add(desk.inks(points(line, size.width.toFloat(), size.height.toFloat()), size.width.toFloat(), size.height.toFloat()))
                line = emptyList()
            }
        }) {
            val now = if (line.isEmpty()) desk.inks else desk.inks + desk.inks(points(line, size.width, size.height), size.width, size.height)
            fun DrawScope.art() {
                if (!desk.inside) return inks(now)
                drawContext.canvas.saveLayer(Rect(Offset.Zero, size), Paint()); drawRect(Color.Black)
                drawContext.canvas.saveLayer(Rect(Offset.Zero, size), Paint().apply { blendMode = BlendMode.DstOut }); inks(now); drawContext.canvas.restore(); drawContext.canvas.restore()
            }
            art()
            val at = line.lastOrNull() ?: return@Canvas
            val r = desk.ink(floatArrayOf(0f, 0f)).size * minOf(size.width, size.height) / 2
            drawCircle(Color.White, maxOf(r, 3.dp.toPx()), at, style = Stroke(1.5.dp.toPx()))
            // ungli ke neeche ka hissa bada karke, ungli se door kone me
            val side = minOf(110.dp.toPx(), size.width * .42f); val gap = 8.dp.toPx(); val big = 2f
            val corner = Offset(if (at.x < size.width / 2) size.width - side - gap else gap, if (at.y < size.height / 2) size.height - side - gap else gap)
            val frame = Path().apply { addRoundRect(RoundRect(corner.x, corner.y, corner.x + side, corner.y + side, CornerRadius(12.dp.toPx()))) }
            clipPath(frame) {
                drawRect(Color(0xFF202028))
                withTransform({ translate(corner.x + side / 2 - at.x * big, corner.y + side / 2 - at.y * big); scale(big, big, Offset.Zero) }) {
                    if (picture != null) { val k = maxOf(size.width / picture.width, size.height / picture.height); val w = picture.width * k; val h = picture.height * k
                        drawImage(picture, IntOffset.Zero, IntSize(picture.width, picture.height), IntOffset(((size.width - w) / 2).toInt(), ((size.height - h) / 2).toInt()), IntSize(w.toInt(), h.toInt())) }
                    art()
                    drawCircle(Color.White, maxOf(r, 1.5.dp.toPx()), at, style = Stroke(1.dp.toPx()))
                }
            }
            drawPath(frame, Color.White, style = Stroke(2.dp.toPx()))
        } }
    }
}

private fun points(line: List<Offset>, w: Float, h: Float) = FloatArray(line.size * 2) { k -> line[k / 2].let { if (k % 2 == 0) it.x / w else it.y / h } }

/** Animation ki tile: taara usi tarah banta hua. */
@Composable
internal fun OrderThumb(id: String, tab: Int, clock: State<Float>) = Canvas(Modifier.size(34.dp)) {
    val t = clock.value; val p = if (tab == 1) (1f - (t - .4f) / 1.2f).coerceIn(0f, 1f) else (t / 1.3f).coerceIn(0f, 1f)
    val path = Path().apply { for (k in 0..10) { val a = -kotlin.math.PI / 2 + k * kotlin.math.PI / 5; val q = size.width / 2 * if (k % 2 == 0) .95f else .42f; val x = size.width / 2 + (kotlin.math.cos(a) * q).toFloat(); val y = size.height / 2 + (kotlin.math.sin(a) * q).toFloat(); if (k == 0) moveTo(x, y) else lineTo(x, y) } }
    val measure = PathMeasure().apply { setPath(path, false) }; val part = Path()
    val back = (id == Drawing.BACK) != (tab == 1)
    if (back) measure.getSegment(measure.length * (1 - p), measure.length, part, true) else measure.getSegment(0f, measure.length * p, part, true)
    drawPath(part, Color.White, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}
