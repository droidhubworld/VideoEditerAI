package org.droidhubworld.timeline.ui.mobile

import org.droidhubworld.timeline.ui.editor.PICK_LINE
import org.droidhubworld.timeline.ui.editor.snapGuides
import org.droidhubworld.timeline.ui.editor.Snap
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.ui.graphics.StrokeCap
import org.droidhubworld.timeline.ui.CloseCircle
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.ui.desktop.inspector.alignLines
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import kotlin.math.*

/* Phone ka text: Font, Animation ke tab aur preview par text ka dabba. Popup `TextPopup.kt` me. */

private val Line = Color(0xFF3A3A44)
private val Card = Color(0xFF26262E)

internal val FEW = listOf("#FFFFFF", "#FFD60A", "#FF8A00", "#FF3B30", "#D426D9", "#00D4F0", "#4CD030", "#000000")
internal val GRADIENTS = listOf("#FF8A5C" to "#FF2D87", "#6FD3FF" to "#2D5BFF", "#FF4DB8" to "#35E6FF", "#B6F36A" to "#0F8A4A", "#FF3B30" to "#35E6FF")
/** Sirf akshar: rekha, dabba, chamak sab hata kar halki chhaya. */
private fun TextItem.bare(color: String) = copy(color = color, look = style.copy(second = "", stroke = null, shade = TextShade(), plate = null, glow = null, glitch = false, art = "").write())

/** Text usi tareeke se bana hua jaise video par. */
@Composable
internal fun Sample(item: TextItem, modifier: Modifier = Modifier) = BoxWithConstraints(modifier.clipToBounds()) {
    val wide = 620.0
    val shape = rememberTextShape(item, wide, constraints.maxWidth / wide.toFloat())
    Canvas(Modifier.fillMaxSize()) { drawRichText(shape, center) }
}

/** Font: phone wale aur app ke apne (`Fonts`). */
@Composable
internal fun FontTab(item: TextItem, change: ((TextItem) -> TextItem) -> Unit) {
    val s = LocalEditorLabels.current
    var query by remember { mutableStateOf("") }
    PaneSearch(query, s.prop(Prop.TX_SEARCH)) { query = it }
    fun fits(name: String) = query.isBlank() || name.contains(query.trim(), ignoreCase = true)
    val names = s.fontNames(TextLook.FONTS)
    Text(s.prop(Prop.TX_INSTALLED), Modifier.padding(horizontal = 14.dp, vertical = 4.dp), color = Mo.Sub, fontSize = 11.sp)
    TextLook.FONTS.forEachIndexed { i, id ->
        if (fits(names[i])) Row(Modifier.fillMaxWidth().clickable { change { t -> t.styled { it.copy(font = id) } } }.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            val on = item.style.font == id
            Text(names[i], Modifier.width(96.dp), color = if (on) Mo.Pick else Mo.Text, fontSize = 12.sp, maxLines = 1)
            Text("नमस्ते / Hello", Modifier.weight(1f), color = if (on) Mo.Pick else Mo.Text, fontSize = 16.sp, fontFamily = textFamily(id), maxLines = 1)
            if (on) Text("✓", color = Mo.Pick, fontSize = 14.sp)
        }
    }
}

private val IN_IDS = listOf("none", "fade", "zout", "up", "type", "bounce", "zin", "blur", "fl", "fr") + TextRich.INS.drop(TextRich.INS_OLD.size)

/** Aane / jaane / baar-baar ki harkat. */
@Composable
internal fun MotionTab(item: TextItem, change: ((TextItem) -> TextItem) -> Unit, show: (Int) -> Unit) {
    val s = LocalEditorLabels.current
    var part by remember { mutableStateOf(0) }
    val look = item.style
    SheetChips(listOf(s.tabIn, s.tabOut, s.prop(Prop.LOOP)), part) { part = it }
    val ids = when (part) { 0 -> IN_IDS; 1 -> TextRich.OUTS; else -> TextRich.LOOPS }
    val names = s.textMoves(part)
    val clock = liveClock()
    val on = listOf(item.anim, look.out, look.loop)[part]
    PaneTiles(ids.size, 4) { i, m ->
        val id = ids[i]
        val name = names[(if (part == 0) TextRich.INS else ids).indexOf(id)]
        PaneTile(name, id == on, {
            change { t -> when (part) { 0 -> t.copy(anim = id); 1 -> t.styled { it.copy(out = id) }; else -> t.styled { it.copy(loop = id) } } }
            show(part)
        }, m) {
            if (id == "none" || id.isEmpty()) Text("⊘", color = if (id == on) Mo.Pick else Mo.Text, fontSize = 20.sp)
            else {
                val live = remember(id, part, look.font, look.bold, look.italic) {
                    val plain = TextLook(look.font, look.bold, look.italic, shade = null)
                    val whole = part == 0 && id.startsWith("w_")
                    listOf(TextTemplate.Row(when (part) { 0 -> TextItem(if (whole) "Aa Bb" else "Text", "#FFFFFF", id, 220, look = plain.write()); 1 -> TextItem("Text", "#FFFFFF", "none", 220, look = plain.copy(out = id, outSeconds = .7).write())
                        else -> TextItem("Text", "#FFFFFF", "none", 220, look = plain.copy(loop = id).write()) }, 0.0, 0.0))
                }
                when (part) { 0 -> LiveText(live, clock, TextRich.inSeconds(id).toFloat(), Modifier.fillMaxSize()); 1 -> LiveText(live, clock, 1.4f, Modifier.fillMaxSize(), length = 1.45f, rest = .6f); else -> LiveText(live, clock, 2f, Modifier.fillMaxSize()) }
            }
        }
    }
    if (part < 2 && on != "none" && !(part == 1 && on == "")) {
        val auto = if (part == 0) TextRich.inSeconds(item.anim) else .35
        val now = (if (part == 0) look.inSeconds else look.outSeconds).takeIf { it > 0 } ?: auto
        PaneAmount(s.durationShort, now, TextRich.MIN_SECONDS..TextRich.MAX_SECONDS, "${(now * 10).roundToInt() / 10.0}s") { v ->
            val secs = (v * 10).roundToInt() / 10.0
            change { t -> t.styled { if (part == 0) it.copy(inSeconds = secs) else it.copy(outSeconds = secs) } }
        }
    }
}

/** Kram `TX_FX` jaisa. */
internal val EFFECTS: List<(TextItem) -> TextItem> = listOf(
    { it.bare(if (it.color == "gold") "#FFFFFF" else it.color) },
    { it.bare("#35E6FF").styled { l -> l.copy(shade = null, glow = TextGlow()) } },
    { TextRich.dress("gold", it) },
    { it.bare("#FFFFFF").styled { l -> l.copy(stroke = TextStroke(width = 14.0)) } },
    { TextRich.dress("comic", it) },
    { it.bare("#FFFFFF").styled { l -> l.copy(shade = null, glitch = true) } },
)
/** Preview me frame kahan hai (beech me, `shape` = chaudai / unchai). */
internal fun fitted(area: Size, shape: Float): Size = if (area.width / area.height > shape) Size(area.height * shape, area.height) else Size(area.width, area.width / shape)

/**
 * Preview par text ka neela dabba: andar khincho = jagah, kone = aakaar, upar ka gola = ghumav, do ungli = dono.
 * `onChange` ko khinchav shuru ke haal se poora badlav milta hai (frame ke hisse me, guna, degree).
 */
@Composable
internal fun TextHandles(
    texts: List<TextItem>, line: Int, format: String, outer: Float, modifier: Modifier,
    onStart: (Int, List<Float>) -> Unit, onChange: (Double, Double, Double, Double) -> Unit, onOutside: () -> Unit, onRemove: () -> Unit, /** ✎ (popup band ho tabhi). */ onEdit: (() -> Unit)?,
    /** Kai pankti ka template: ek hi bada dabba, andar chuni pankti ka toota hua ghera. */
    whole: Boolean = false,
) {
    val ratio = if (format == "16:9") 16f / 9f else 9f / 16f
    val wide = TextRich.wide(format)
    BoxWithConstraints(modifier) {
        val density = androidx.compose.ui.platform.LocalDensity.current
        val area = with(density) { Size(maxWidth.toPx(), maxHeight.toPx()) }
        val frame = fitted(fitted(area, outer), ratio)
        val corner = Offset((area.width - frame.width) / 2, (area.height - frame.height) / 2)
        val middles = TextRich.middles(texts, format)
        val fits = FloatArray(texts.size) { 1f }
        /** Har text ka (beech, naap); khali line ka dabba nahi. */
        val boxes = texts.mapIndexed { k, t ->
            if (t.text.isBlank()) null else key(k) {
                val shape = rememberTextShape(t, wide, frame.width / wide.toFloat()); fits[k] = shape.fit
                val edge = with(density) { 6.dp.toPx() }
                Offset(corner.x + (t.style.x ?: .5).toFloat() * frame.width - t.style.hold * shape.width / 2, corner.y + middles[k].toFloat() * frame.height) to Size(shape.width + 2 * (shape.pad + edge), shape.height + 2 * (shape.padY + edge))
            }
        }
        /** Samooh ka poora dabba (tedhi panktiyan bhi samayein). */
        val union = if (!whole) null else boxes.mapIndexedNotNull { k, b -> b?.let { (c, z) -> val a = texts[k].style.turn * PI / 180; val hx = (abs(cos(a)) * z.width + abs(sin(a)) * z.height).toFloat() / 2; val hy = (abs(sin(a)) * z.width + abs(cos(a)) * z.height).toFloat() / 2
            listOf(c.x - hx, c.y - hy, c.x + hx, c.y + hy) } }.takeIf { it.isNotEmpty() }?.let { l -> val x0 = l.minOf { it[0] }; val y0 = l.minOf { it[1] }; val x1 = l.maxOf { it[2] }; val y1 = l.maxOf { it[3] }; Offset((x0 + x1) / 2, (y0 + y1) / 2) to Size(x1 - x0, y1 - y0) }
        val shown by rememberUpdatedState(boxes)
        val group by rememberUpdatedState(union)
        val looks by rememberUpdatedState(texts)
        val picked by rememberUpdatedState(line)
        val start by rememberUpdatedState(onStart)
        val changed by rememberUpdatedState(onChange)
        val outside by rememberUpdatedState(onOutside)
        val span by rememberUpdatedState(frame)
        /** `at` ko dabbe ke seedhe roop me (ghumav hata kar), beech se. */
        fun local(at: Offset, k: Int): Offset {
            val d = at - (shown.getOrNull(k)?.first ?: at)
            val a = -(looks.getOrNull(k)?.style?.turn ?: 0.0) * PI / 180
            return Offset((d.x * cos(a) - d.y * sin(a)).toFloat(), (d.x * sin(a) + d.y * cos(a)).toFloat())
        }
        val removed by rememberUpdatedState(onRemove); val edited by rememberUpdatedState(onEdit); val fitted by rememberUpdatedState(fits)
        val full by rememberUpdatedState(area)
        /** Abhi kahan chipka (`Snap`). */
        var guides by remember { mutableStateOf(0) }
        val tick = androidx.compose.ui.platform.LocalHapticFeedback.current
        /** Dabbe ka kona parde par (`x`, `y` = -1 / 1); dabba parde se bada ho to bhi gola pakad me rahe. */
        fun knob(mid: Offset, size: Size, turn: Double, x: Int, y: Int, edge: Float): Offset {
            val a = turn * PI / 180; val dx = x * size.width / 2; val dy = y * size.height / 2
            val at = mid + Offset((dx * cos(a) - dy * sin(a)).toFloat(), (dx * sin(a) + dy * cos(a)).toFloat())
            return Offset(at.x.coerceIn(edge, maxOf(edge, full.width - edge)), at.y.coerceIn(edge, maxOf(edge, full.height - edge)))
        }
        Canvas(Modifier.fillMaxSize().pointerInput(Unit) {
            val reach = 20.dp.toPx(); val edge = 13.dp.toPx(); val pull = 7.dp.toPx()
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var mode = 0   // 1 = jagah, 2 = kone ka gola (aakaar + ghumav), 3 = ✕, 4 = ✎
                var target = -1
                val lean = if (group != null) 0.0 else looks.getOrNull(picked)?.style?.turn ?: 0.0
                (group ?: shown.getOrNull(picked))?.let { (mid, size) ->
                    fun near(x: Int, y: Int) = (down.position - knob(mid, size, lean, x, y, edge)).getDistance() < reach
                    mode = if (near(1, 1)) 2 else if (near(-1, -1)) 3 else if (edited != null && near(1, -1)) 4 else 0
                    if (mode != 0) target = picked
                }
                if (mode == 0) (listOf(picked) + shown.indices.reversed()).firstOrNull { k ->
                    val size = shown.getOrNull(k)?.second ?: return@firstOrNull false
                    val p = local(down.position, k)
                    abs(p.x) <= size.width / 2 && abs(p.y) <= size.height / 2
                }?.let { mode = 1; target = it }
                if (mode == 0) group?.let { (c, z) -> if (abs(down.position.x - c.x) <= z.width / 2 && abs(down.position.y - c.y) <= z.height / 2) { mode = 1; target = picked } }
                if (mode == 0) {
                    // bahar sirf dabaya (khincha nahi) to sheet band; do ungli kahin bhi = bada-chhota
                    var moved = false
                    do { val e = awaitPointerEvent(); moved = moved || e.changes.any { (it.position - down.position).getDistance() > viewConfiguration.touchSlop }; if (e.changes.count { it.pressed } > 1) { mode = 1; target = picked }; e.changes.forEach { it.consume() } }
                    while (mode == 0 && e.changes.any { it.pressed })
                    if (mode == 0) { if (!moved) outside(); return@awaitEachGesture }
                }
                down.consume()
                if (mode > 2) { val up = waitForUpOrCancellation(); if (up != null) { up.consume(); if (mode == 3) removed() else edited?.invoke() }; return@awaitEachGesture }
                val (centre, size) = (group ?: shown.getOrNull(target)) ?: return@awaitEachGesture
                val before = if (group != null) 0.0 else looks[target].style.turn
                start(target, fitted.toList())
                var dx = 0f; var dy = 0f; var grow = 1.0; var turn = 0.0
                var last = down.position
                var live = false
                val square = Offset((full.width - span.width) / 2, (full.height - span.height) / 2)
                while (true) {
                    val event = awaitPointerEvent()
                    val touching = event.changes.filter { it.pressed }
                    if (touching.isEmpty()) break
                    if (touching.size > 1) {
                        grow *= event.calculateZoom(); turn += event.calculateRotation(); val pan = event.calculatePan(); dx += pan.x; dy += pan.y; live = true
                        last = Offset.Unspecified
                    } else {
                        val now = touching[0].position
                        if (last == Offset.Unspecified) last = now
                        live = live || (now - down.position).getDistance() > viewConfiguration.touchSlop
                        if (live) {
                            if (mode == 1) { dx += now.x - last.x; dy += now.y - last.y }
                            else {
                                grow *= ((now - centre).getDistance() / maxOf(1f, (last - centre).getDistance()))
                                turn += (atan2(now.y - centre.y, now.x - centre.x) - atan2(last.y - centre.y, last.x - centre.x)).let { a -> if (a > PI) a - 2 * PI else if (a < -PI) a + 2 * PI else a.toDouble() } * 180 / PI
                            }
                            last = now
                        }
                    }
                    event.changes.forEach { it.consume() }
                    if (!live) continue
                    // chipakna: seedha kon, beech, aur kinare se kinara
                    val angle = before + turn; val straight = round(angle / 90) * 90; val stuck = abs(angle - straight) < 4; val t = if (stuck) straight - before else turn
                    var x = dx; var y = dy; var marks = 0
                    if (mode == 1) {
                        val at = centre - square; val (by, on) = Snap.box(at.x + dx, at.y + dy, (size.width * grow).toFloat(), (size.height * grow).toFloat(), if (stuck) straight else .5, span, pull)
                        x += by.x; y += by.y; marks = on
                    }
                    if (marks and guides.inv() != 0) tick.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                    guides = marks
                    changed((x / span.width).toDouble(), (y / span.height).toDouble(), grow, t)
                }
                guides = 0
            }
        }) {
            snapGuides(guides, androidx.compose.ui.geometry.Rect(Offset((this.size.width - span.width) / 2, (this.size.height - span.height) / 2), span))
            if (union != null) boxes.getOrNull(line)?.let { (c, z) -> rotate(texts[line].style.turn.toFloat(), c) { drawRect(Color.White.copy(alpha = .85f), Offset(c.x - z.width / 2, c.y - z.height / 2), z, style = Stroke(1.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())))) } }
            val (centre, size) = union ?: boxes.getOrNull(line) ?: return@Canvas
            val lean = if (union != null) 0.0 else texts[line].style.turn
            rotate(lean.toFloat(), centre) { drawRect(Mo.Pick, Offset(centre.x - size.width / 2, centre.y - size.height / 2), size, style = Stroke(PICK_LINE.toPx())) }
            val edge = 13.dp.toPx(); val u = 1.dp.toPx(); val ink = Color(0xFF16181C)
            fun spot(x: Int, y: Int) = knob(centre, size, lean, x, y, edge).also { drawCircle(Mo.Pick, 11 * u, it) }
            fun mark(at: Offset, vararg p: Float) { for (i in p.indices step 4) drawLine(ink, at + Offset(p[i] * u, p[i + 1] * u), at + Offset(p[i + 2] * u, p[i + 3] * u), 1.8f * u, StrokeCap.Round) }
            mark(spot(-1, -1), -3.5f, -3.5f, 3.5f, 3.5f, 3.5f, -3.5f, -3.5f, 3.5f)
            if (onEdit != null) mark(spot(1, -1), -4f, 4f, -3.2f, 1f, -4f, 4f, -1f, 3.2f, -3.2f, 1f, 1.8f, -4f, -1f, 3.2f, 4f, -1.8f, 1.8f, -4f, 4f, -1.8f)
            mark(spot(1, 1), -4.5f, -4.5f, 4.5f, 4.5f, -4.5f, -4.5f, -1f, -4.5f, -4.5f, -4.5f, -4.5f, -1f, 4.5f, 4.5f, 1f, 4.5f, 4.5f, 4.5f, 4.5f, 1f)
        }
    }
}
