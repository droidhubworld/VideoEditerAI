package org.droidhubworld.timeline.ui.desktop.library

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.DeskDialog
import org.droidhubworld.timeline.ui.desktop.DropMenu
import org.droidhubworld.timeline.ui.desktop.Tip
import org.droidhubworld.timeline.ui.mobile.Teleprompter

/** 1x = phone wali aam raftaar (35.5 dp har second). */
private const val PACE = 35.5f
private val RATES = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
private fun Teleprompter.rate() = (8f + speed * 110f) / PACE
private fun speedOf(rate: Float) = (rate * PACE - 8f) / 110f

/** Preview ke upar tairti script ki khidki: khiskao, bada-chhota karo, dhundhla karo; padhi ja rahi line peeli. */
@Composable
internal fun DeskPrompter(host: TimelineHost, state: Teleprompter, recording: Boolean, modifier: Modifier = Modifier) {
    // likhi hui script agli baar bhi mile
    LaunchedEffect(Unit) { if (state.text.isBlank()) state.text = host.recall("script").orEmpty() }
    LaunchedEffect(state.text) { delay(500); if (host.recall("script").orEmpty() != state.text) host.keep("script", state.text) }
    if (state.editing) ScriptDialog(state)
    if (!state.shown) return
    val s = LocalEditorLabels.current
    val density = LocalDensity.current.density
    val scroll = rememberScrollState()
    var rolling by remember { mutableStateOf(false) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val speed by rememberUpdatedState(state.speed)
    LaunchedEffect(recording) { if (recording) scroll.scrollTo(0); rolling = recording }
    LaunchedEffect(rolling) {
        if (!rolling) return@LaunchedEffect
        if (scroll.value >= scroll.maxValue) scroll.scrollTo(0)
        var last = withFrameNanos { it }
        var rest = 0f   // ek frame me 1px se kam ho to jodte raho
        while (true) {
            val now = withFrameNanos { it }
            rest += (8f + speed * 110f) * density * (now - last) / 1_000_000_000f
            last = now
            val step = rest.toInt()
            if (step > 0) { scroll.scrollBy(step.toFloat()); rest -= step }
            if (scroll.maxValue in 1..scroll.value) break
        }
        rolling = false
    }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val room = maxWidth.value; val tall = maxHeight.value
        val width = (if (state.width.isNaN()) minOf(330f, room * .92f) else state.width).coerceIn(minOf(230f, room), room)
        val height = state.height.coerceIn(minOf(120f, tall), tall)
        val x = (if (state.x.isNaN()) room - width - 8f else state.x).coerceIn(0f, room - width)
        val y = (if (state.y.isNaN()) tall - height - 8f else state.y).coerceIn(0f, tall - height)
        val place by rememberUpdatedState(listOf(x, y, width, height, room, tall))
        val shape = RoundedCornerShape(10.dp)
        Column(Modifier.offset(x.dp, y.dp).size(width.dp, height.dp).clip(shape).background(Color(0xFF17171C).copy(alpha = state.opacity)).border(1.dp, Ed.Dim.copy(alpha = .6f), shape).pointerInput(Unit) { detectTapGestures { } }) {
            // naam wali patti: isse pakad kar khiskao
            Row(Modifier.fillMaxWidth().background(Color(0x55000000)).then(if (state.pinned) Modifier else Modifier.pointerHoverIcon(PointerIcon.Hand).pointerInput(Unit) {
                detectDragGestures { change, d -> change.consume(); val (px, py, w, h, r) = place; state.x = (px + d.x / density).coerceIn(0f, r - w); state.y = (py + d.y / density).coerceIn(0f, place[5] - h) }
            }).padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                EdIcon(Icon.Grip, 13.dp, Ed.Dim)
                Text(s.teleprompter, Modifier.weight(1f).padding(start = 5.dp), color = Ed.Text, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Tip(s.opacity) { ThinSlider(state.opacity, { state.opacity = it }, 0.2f..1f, Modifier.width(54.dp)) }
                Tip(s.shelf(Shelf.PIN)) { IconBtn(Icon.Pin, { state.pinned = !state.pinned }, size = 13.dp, tint = if (state.pinned) Ed.Accent else Ed.Text) }
                Tip(s.shelf(Shelf.EDIT_SCRIPT)) { IconBtn(Icon.Pencil, { state.editing = true }, size = 13.dp) }
                Text("✕", Modifier.clip(RoundedCornerShape(5.dp)).clickable { state.shown = false }.padding(horizontal = 6.dp, vertical = 3.dp), color = Ed.Text, fontSize = 12.sp, lineHeight = 15.sp)
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                IconBtn(if (rolling) Icon.Pause else Icon.Play, { rolling = !rolling }, state.text.isNotBlank(), size = 14.dp, tint = Ed.Accent)
                Box {
                    var open by remember { mutableStateOf(false) }
                    val rate = (state.rate() * 100).toInt() / 100f
                    Small("${s.speedLabel}: ${rate}x ▾") { open = true }
                    if (open) DropMenu(RATES.map { r -> MenuEntry("${r}x", checked = kotlin.math.abs(r - rate) < .02f) { state.speed = speedOf(r) } }) { open = false }
                }
                Small("A−") { state.size = (state.size - 2).coerceAtLeast(12f) }
                Text("${state.size.toInt()}", color = Ed.Dim, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1)
                Small("A+") { state.size = (state.size + 2).coerceAtMost(48f) }
                SwitchRow(s.shelf(Shelf.MIRROR), state.mirror, Modifier.padding(start = 4.dp).width(IntrinsicSize.Max)) { state.mirror = it }
            }
            Box(Modifier.fillMaxWidth().weight(1f)) {
                BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
                    val rest = maxHeight - (state.size * 1.4f).dp
                    // sabse upar dikhti (aadhi se zyada) line
                    val line = layout?.let { l -> l.getLineForVerticalPosition(scroll.value + state.size * .7f * density).coerceIn(0, l.lineCount - 1) } ?: 0
                    val text = state.text.ifBlank { s.scriptHint }
                    val shown = remember(text, line, layout) {
                        val l = layout?.takeIf { it.layoutInput.text.text == text }
                        if (l == null || state.text.isBlank()) AnnotatedString(text) else buildAnnotatedString { append(text); addStyle(SpanStyle(color = Ed.Accent), l.getLineStart(line), l.getLineEnd(line)) }
                    }
                    Box(Modifier.fillMaxSize().verticalScroll(scroll).graphicsLayer { scaleX = if (state.mirror) -1f else 1f }) {
                        Text(shown, Modifier.fillMaxWidth().padding(bottom = rest.coerceAtLeast(0.dp)).drawBehind {
                            // padhi ja rahi line ki peeli patti
                            layout?.takeIf { state.text.isNotBlank() && line < it.lineCount }?.let { l -> drawRoundRect(Ed.Accent.copy(alpha = .16f), Offset(-6.dp.toPx(), l.getLineTop(line)), Size(size.width + 12.dp.toPx(), l.getLineBottom(line) - l.getLineTop(line)), CornerRadius(4.dp.toPx())) }
                        }.clickable(interactionSource = null, indication = null, enabled = state.text.isBlank()) { state.editing = true },
                            color = if (state.text.isBlank()) Ed.Dim else Color.White, fontSize = state.size.sp, lineHeight = (state.size * 1.4f).sp, fontWeight = FontWeight.SemiBold, onTextLayout = { layout = it })
                    }
                }
                // kona: bada-chhota
                if (!state.pinned) Canvas(Modifier.align(Alignment.BottomEnd).size(18.dp).pointerInput(Unit) {
                    detectDragGestures { change, d ->
                        change.consume()
                        val (px, py, w, h, r) = place
                        state.x = px; state.y = py
                        state.width = (w + d.x / density).coerceIn(minOf(230f, r), r - px); state.height = (h + d.y / density).coerceIn(minOf(120f, place[5]), place[5] - py)
                    }
                }) {
                    val w = 2.dp.toPx(); val e = size.width - w
                    drawLine(Ed.Head, Offset(0f, e), Offset(e, e), w); drawLine(Ed.Head, Offset(e, 0f), Offset(e, e), w)
                }
            }
        }
    }
}

@Composable
private fun Small(text: String, on: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(5.dp)
    Text(text, Modifier.clip(shape).background(if (on) Ed.Accent.copy(alpha = .18f) else Color(0x33FFFFFF)).border(1.dp, if (on) Ed.Accent else Color.Transparent, shape).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 3.dp),
        color = if (on) Ed.Accent else Ed.Text, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1)
}

/** Script likhna. */
@Composable
private fun ScriptDialog(state: Teleprompter) {
    val s = LocalEditorLabels.current
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    DeskDialog(s.shelf(Shelf.EDIT_SCRIPT), { state.editing = false }, 520.dp, focus = false) {
        Box(Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(8.dp)).background(Ed.Field).border(1.dp, Ed.Line, RoundedCornerShape(8.dp)).padding(12.dp)) {
            if (state.text.isEmpty()) Text(s.scriptHint, color = Ed.Dim, fontSize = 15.sp, lineHeight = 22.sp)
            BasicTextField(state.text, { state.text = it }, Modifier.fillMaxSize().focusRequester(focus), textStyle = TextStyle(Ed.Text, 15.sp, lineHeight = 22.sp), cursorBrush = SolidColor(Ed.Accent))
        }
        Box(Modifier.align(Alignment.End)) { DarkButton(s.done, { state.editing = false }, filled = true) }
    }
}
