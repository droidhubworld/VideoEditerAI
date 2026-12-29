package org.droidhubworld.timeline.ui.mobile

import androidx.compose.ui.graphics.drawscope.rotate
import org.droidhubworld.timeline.ui.CloseCircle
import androidx.compose.ui.layout.Layout
import kotlin.math.roundToInt
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.ui.*

/* Phone ke clip tools (design M103–M150) ka ek hi dhancha aur uske tukde. Desktop inhe nahi lagata. */

private val Line = Color(0xFF3A3A44)
private val Card = Color(0xFF26262E)

/**
 * Timeline ke upar chadhne wali sheet: pakadne ki lakeer, saaman, aur ek patli qataar ✕ naam ... [toggle] ✓ Done (timeline wale popup me upar, poore parde me neeche).
 * ✕ = khulne se pehle ka haal wapas; ✓ = rakho. Preview par dabane se bhi rakh kar band (badlav na khoye).
 */
@Composable
internal fun ToolSheet(
    title: String, onCancel: () -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier,
    toggle: String? = null, on: Boolean = false, onToggle: (Boolean) -> Unit = {},
    extra: @Composable () -> Unit = {},   // Done ke pehle ka button ("+ Add")
    head: (@Composable () -> Unit)? = null,   // naam ki jagah (Text ka likhne ka khana)
    content: @Composable ColumnScope.() -> Unit,
) {
    RegisterDismiss(onDone)
    // phone ka Back = ✕: har popup yahin se banta hai, isliye koi chhoot kar pichhli screen par nahi jata
    org.droidhubworld.timeline.preview.PanelBackHandler(true, onCancel)
    val s = LocalEditorLabels.current
    val top = LocalBarOnTop.current
    val fixed = LocalFixedSheet.current   // timeline wale popup ki unchai tay hai; poore parde wali screen (Crop, Remove background) me saaman jitni
    Column(modifier.fillMaxWidth().then(if (fixed) Modifier.fillMaxHeight() else Modifier).semantics { paneTitle = title }.clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)).background(Mo.Surface).pointerInput(Unit) { }) {
        Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 3.dp, bottom = 4.dp).size(32.dp, 3.dp).clip(RoundedCornerShape(2.dp)).background(Mo.Dim))
        // Pakka niyam (user, 28 disambar): timeline par khulne wale popup me ✕ upar baayen aur Done upar daayen; poore parde wale me yahi patti neeche.
        val bar: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth().then(if (head != null) Modifier.heightIn(min = SHEET_FOOT.dp) else Modifier.height(SHEET_FOOT.dp)).padding(start = 6.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            CloseCircle(onCancel, Modifier.padding(start = 4.dp, end = 6.dp))
            if (head != null) Box(Modifier.weight(1f).padding(end = 4.dp)) { head() }
            else Text(title.replace('\n', ' '), Modifier.weight(1f).padding(start = 2.dp, end = 6.dp), color = Mo.Text, fontSize = if (toggle != null && title.length > 8) 13.sp else 15.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (toggle != null) Row(Modifier.clip(RoundedCornerShape(16.dp)).clickable(interactionSource = null, indication = null) { onToggle(!on) }.padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(toggle, color = Mo.Sub, fontSize = 11.sp, maxLines = 1)
                Spacer(Modifier.width(6.dp))
                SheetSwitch(on)
            }
            extra()
            Spacer(Modifier.width(6.dp))
            Row(Modifier.clip(RoundedCornerShape(20.dp)).background(Mo.Pick).clickable(onClick = onDone).padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Tick(Color.Black, Modifier.size(12.dp))
                Text(s.done, color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
        }
        val line: @Composable () -> Unit = { Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = .07f))) }
        if (top) { bar(); line() }
        Column(Modifier.fillMaxWidth().then(if (fixed) Modifier.weight(1f) else Modifier), content = content)
        if (!top) { line(); bar() }
    }
}

internal val LocalFixedSheet = compositionLocalOf { false }
/** Neeche ka chhota popup (timeline par, ya Crop / Rotate / Remove background ki tasveer ke neeche): ✕ aur Done upar. Neeche sirf poore parde ki lambi soochi me (Sound, Stickers): wahan `PhoneLayout` false rakhta hai. */
internal val LocalBarOnTop = compositionLocalOf { true }

/** ✕, naam aur Done wali qataar. */
internal const val SHEET_FOOT = 36f

@Composable
private fun Tick(color: Color, modifier: Modifier) = Canvas(modifier) {
    val w = size.width; val h = size.height
    drawLine(color, Offset(w * .08f, h * .55f), Offset(w * .38f, h * .84f), 2.dp.toPx(), StrokeCap.Round)
    drawLine(color, Offset(w * .38f, h * .84f), Offset(w * .94f, h * .2f), 2.dp.toPx(), StrokeCap.Round)
}

@Composable
internal fun SheetSwitch(on: Boolean) = Canvas(Modifier.size(34.dp, 20.dp)) {
    val r = size.height / 2
    drawRoundRect(if (on) Mo.Pick else Line, Offset.Zero, size, CornerRadius(r, r))
    drawCircle(Color.White, r - 2.dp.toPx(), Offset(if (on) size.width - r else r, r))
}

/** Upar ki golaiyan (All, Warm, ...). */
@Composable
internal fun SheetChips(names: List<String>, picked: Int, onPick: (Int) -> Unit) =
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        names.forEachIndexed { i, name ->
            val on = i == picked
            val shape = RoundedCornerShape(16.dp)
            Text(name, Modifier.clip(shape).background(if (on) Mo.Pick.copy(alpha = .16f) else Color.Transparent).border(1.dp, if (on) Mo.Pick else Line, shape)
                .clickable { onPick(i) }.padding(horizontal = 12.dp, vertical = 6.dp), color = if (on) Mo.Pick else Mo.Text, fontSize = 12.sp, maxLines = 1)
        }
    }

/**
 * Ruler jaisi patti (`ticks` lakeerein, sab jagah yahi roop); `ticks` 0 = seedhi patti, gol ghundi. `from` se ghundi tak peela.
 * `value` / `from` 0..1.
 */
@Composable
internal fun SheetSlider(value: Float, onChange: (Float) -> Unit, modifier: Modifier = Modifier, ticks: Int = 40, from: Float = 0f, enabled: Boolean = true) {
    val change by rememberUpdatedState(onChange)
    val live by rememberUpdatedState(enabled)
    Canvas(modifier.height(34.dp)
        .pointerInput(Unit) { val k = 10.dp.toPx(); detectTapGestures { if (live) change(((it.x - k) / (size.width - 2 * k)).coerceIn(0f, 1f)) } }
        .pointerInput(Unit) { val k = 10.dp.toPx(); detectHorizontalDragGestures { move, _ -> move.consume(); if (live) change(((move.position.x - k) / (size.width - 2 * k)).coerceIn(0f, 1f)) } }) {
        val k = 10.dp.toPx(); val y = size.height / 2; val w = size.width - 2 * k
        val x = k + w * value.coerceIn(0f, 1f); val start = k + w * from
        val ink = if (enabled) Mo.Pick else Mo.Dim
        if (ticks > 0) {
            for (i in 0..ticks) {
                val at = k + w * i / ticks
                val lit = enabled && at >= minOf(start, x) - 1f && at <= maxOf(start, x) + 1f
                val half = (if (i % 5 == 0) 8.dp else 5.dp).toPx()
                drawLine(if (lit) ink else Line, Offset(at, y - half), Offset(at, y + half), 1.5.dp.toPx())
            }
            drawRoundRect(ink, Offset(x - 2.5.dp.toPx(), y - 12.dp.toPx()), Size(5.dp.toPx(), 24.dp.toPx()), CornerRadius(2.5.dp.toPx()))
        } else {
            drawLine(Line, Offset(k, y), Offset(k + w, y), 4.dp.toPx(), StrokeCap.Round)
            drawLine(ink, Offset(start, y), Offset(x, y), 4.dp.toPx(), StrokeCap.Round)
            drawCircle(ink, 8.dp.toPx(), Offset(x, y))
        }
    }
}

/** Naam aur uske paas maan ka chhota dabba: "Zoom [1.0x]". */
@Composable
internal fun SheetLabel(name: String, shown: String, modifier: Modifier = Modifier) =
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(name, color = Mo.Sub, fontSize = 12.sp, maxLines = 1)
        Text(shown, Modifier.clip(RoundedCornerShape(6.dp)).background(Card).padding(horizontal = 7.dp, vertical = 2.dp), color = Mo.Text, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }

/** Patti ke neeche nishaan, apni-apni jagah (0..1, ghundi wale hisaab se) par. */
@Composable
internal fun SheetMarks(marks: List<Pair<Float, String>>, modifier: Modifier = Modifier, strong: Boolean = false) = Layout(
    content = { marks.forEach { Text(it.second, color = if (strong) Mo.Text else Mo.Dim, fontSize = if (strong) 14.sp else 10.sp, fontWeight = if (strong) FontWeight.Bold else FontWeight.Normal, maxLines = 1) } },
    modifier = modifier.fillMaxWidth(),
) { items, constraints ->
    val placed = items.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
    val k = 10.dp.roundToPx(); val width = constraints.maxWidth
    layout(width, placed.maxOfOrNull { it.height } ?: 0) {
        placed.forEachIndexed { i, p -> p.place((k + (width - 2 * k) * marks[i].first - p.width / 2f).roundToInt().coerceIn(0, maxOf(0, width - p.width)), 0) }
    }
}

/** Naam, patti, aur aakhir me maan: "Intensity ──●── 80%". */
@Composable
internal fun SheetAmount(name: String, shown: String, value: Float, onChange: (Float) -> Unit, enabled: Boolean = true) =
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, color = Mo.Sub, fontSize = 12.sp, maxLines = 1)
        SheetSlider(value, onChange, Modifier.weight(1f).padding(horizontal = 6.dp), enabled = enabled)
        Text(shown, Modifier.widthIn(min = 40.dp), color = if (enabled) Mo.Text else Mo.Dim, fontSize = 12.sp, textAlign = TextAlign.End, maxLines = 1)
    }

/** Gehri goli: "↺ Reset"; `on` diya ho to andar chhota switch (Fill frame, Invert mask). */
@Composable
internal fun SheetPill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, on: Boolean? = null) =
    Row(modifier.clip(RoundedCornerShape(18.dp)).border(1.dp, Line, RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text, color = Mo.Text, fontSize = 12.sp, maxLines = 1)
        if (on != null) SheetSwitch(on)
    }

/** Grid ka ek dabba: chuna ho to peela ghera aur ✓. `inside` = naam dabbe ke andar, warna neeche. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SheetTile(
    name: String, on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, inside: Boolean = true, dim: Boolean = false, crown: Boolean = false,
    /** Pasandida: nishaan aur der tak dabana (null = is dabbe par nahi). */ saved: Boolean = false, onHold: (() -> Unit)? = null,
    picture: @Composable BoxScope.() -> Unit,
) {
    val buzz = androidx.compose.ui.platform.LocalHapticFeedback.current
    Column(modifier.combinedClickable(interactionSource = null, indication = null, onLongClick = onHold?.let { hold -> { buzz.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); hold() } }, onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        val shape = RoundedCornerShape(10.dp)
        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(shape).background(Card).border(if (on) 2.dp else 0.dp, if (on) Mo.Pick else Color.Transparent, shape), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxSize().padding(if (on) 3.dp else 0.dp).clip(RoundedCornerShape(8.dp)).alpha(if (dim) .45f else 1f), contentAlignment = Alignment.Center, content = picture)
            if (inside) Text(name, Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color.Black.copy(alpha = .55f)).padding(horizontal = 2.dp, vertical = 2.dp),
                color = if (on) Mo.Pick else Color.White, fontSize = 10.sp, lineHeight = 12.sp, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (on) Box(Modifier.align(Alignment.TopEnd).padding(3.dp).size(15.dp).clip(CircleShape).background(Mo.Pick), contentAlignment = Alignment.Center) { Tick(Color.Black, Modifier.size(8.dp)) }
            if (crown) Crown(Modifier.align(Alignment.TopStart).padding(3.dp).size(16.dp))
            if (saved) Box(Modifier.align(Alignment.BottomStart).padding(3.dp).size(16.dp).clip(CircleShape).background(Color(0xAA000000)), contentAlignment = Alignment.Center) { BookMark(true, Mo.Pick, Modifier.size(10.dp)) }
        }
        if (!inside) Text(name, Modifier.padding(top = 4.dp), color = if (on) Mo.Pick else if (dim) Mo.Dim else Mo.Text, fontSize = 10.sp, lineHeight = 12.sp, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Premium ka nishan: tile ke kone me taaj. (Kaam abhi sab khule hain, `Pro.locked`.) */
@Composable
internal fun Crown(modifier: Modifier) = androidx.compose.foundation.Canvas(modifier) {
    val w = size.width; val h = size.height
    drawRoundRect(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFFFFD54A), Color(0xFFFF9F1C))), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * .3f))
    val p = androidx.compose.ui.graphics.Path().apply { moveTo(w * .2f, h * .34f); lineTo(w * .36f, h * .5f); lineTo(w * .5f, h * .26f); lineTo(w * .64f, h * .5f); lineTo(w * .8f, h * .34f); lineTo(w * .72f, h * .72f); lineTo(w * .28f, h * .72f); close() }
    drawPath(p, Color(0xFF2A1B00))
}

/** Chaar-chaar dabbon ki khadi grid. (Lazy grid nahi: ye sheet animation ke andar rehti hai.) */
@Composable
internal fun <T> SheetGrid(items: List<T>, modifier: Modifier = Modifier, columns: Int = 4, cell: @Composable (T, Modifier) -> Unit) =
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { cell(it, Modifier.weight(1f)) }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }

/** Tool ki sheet khuli ho to chuni clip par peela chaukhata (ungli ke kaam band); `box` = clip abhi kahan baithi hai (unchai 1), null = poora frame. */
@Composable
internal fun BoxScope.ToolFrame(shape: Float, box: org.droidhubworld.timeline.model.Framing.Spot? = null) = Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
    Box(Modifier.aspectRatio(shape).drawBehind {
        val line = Stroke(org.droidhubworld.timeline.ui.editor.PICK_LINE.toPx()); val k = size.height
        if (box == null) drawRect(Mo.Pick, style = line)
        else rotate(box.turn, Offset(box.cx * k, box.cy * k)) { drawRect(Mo.Pick, Offset((box.cx - box.w / 2) * k, (box.cy - box.h / 2) * k), Size(box.w * k, box.h * k), style = line) }
    })
}
