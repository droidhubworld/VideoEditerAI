package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.preview.PanelBackHandler

private val SHEET = Color(0xFF212121)
private val CARD = Color(0xF2292929)
private val HINT = Color(0xFF9E9E9E)
private val RED = Color(0xFFEA3323)

/** Record karte waqt padhne ki script: matn, raftaar, akshar, aur card preview me kahan hai (dp). */
internal class Teleprompter {
    var shown by mutableStateOf(false)
    var editing by mutableStateOf(false)
    var settings by mutableStateOf(false)
    var text by mutableStateOf("")
    var speed by mutableStateOf(0.25f)
    var size by mutableStateOf(20f)
    var x by mutableStateOf(Float.NaN)   // NaN = abhi beech me
    var y by mutableStateOf(Float.NaN)
    var height by mutableStateOf(210f)
    // sirf desktop ki khidki
    var width by mutableStateOf(Float.NaN)
    var opacity by mutableStateOf(0.88f)
    var mirror by mutableStateOf(false)
    var pinned by mutableStateOf(false)
}

/** Preview ke upar tairta card. Sirf isi jagah (player) ke andar khisakta hai. */
@Composable
internal fun TeleprompterCard(state: Teleprompter, recording: Boolean, modifier: Modifier = Modifier) {
    if (!state.shown) return
    val s = LocalEditorLabels.current
    val density = LocalDensity.current.density
    val scroll = rememberScrollState()
    val speed by rememberUpdatedState(state.speed)
    LaunchedEffect(recording) {
        if (!recording) return@LaunchedEffect
        scroll.scrollTo(0)
        var last = withFrameNanos { it }
        var rest = 0f   // ek frame me 1px se kam ho to jodte raho
        while (true) {
            val now = withFrameNanos { it }
            rest += (8f + speed * 110f) * density * (now - last) / 1_000_000_000f
            last = now
            val step = rest.toInt()
            if (step > 0) { scroll.scrollBy(step.toFloat()); rest -= step }
        }
    }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val width = maxWidth.value * 0.92f
        val height = state.height.coerceIn(96f, maxOf(96f, maxHeight.value))
        val maxX = maxOf(0f, maxWidth.value - width)
        val maxY = maxOf(0f, maxHeight.value - height)
        val x = (if (state.x.isNaN()) maxX / 2 else state.x).coerceIn(0f, maxX)
        val y = (if (state.y.isNaN()) maxY / 2 else state.y).coerceIn(0f, maxY)
        val limitX by rememberUpdatedState(maxX)
        val limitY by rememberUpdatedState(maxY)
        val limitH by rememberUpdatedState(maxHeight.value)
        Box(Modifier.offset(x.dp, y.dp).size(width.dp, height.dp).clip(RoundedCornerShape(22.dp)).background(CARD).pointerInput(Unit) { detectTapGestures { } }) {
            Box(Modifier.fillMaxSize().padding(start = 18.dp, end = 52.dp, top = 18.dp, bottom = 52.dp).verticalScroll(scroll)) {
                Text(state.text.ifBlank { s.scriptHint }, Modifier.fillMaxWidth().padding(bottom = if (recording) (height - 96f).dp else 0.dp).clickable(enabled = !recording) { state.editing = true },
                    color = if (state.text.isBlank()) HINT else Color.White, fontSize = state.size.sp, lineHeight = (state.size * 1.4f).sp, fontWeight = FontWeight.Bold)
            }
            Glyph({ close() }, Modifier.align(Alignment.TopEnd), enabled = true, onClick = { state.shown = false; state.settings = false })
            Glyph({ gear() }, Modifier.align(Alignment.BottomStart), enabled = !recording, onClick = { state.settings = true })
            Box(Modifier.align(Alignment.BottomEnd).size(52.dp).pointerInput(Unit) {
                detectDragGestures(onDragStart = { if (state.x.isNaN()) state.x = limitX / 2; if (state.y.isNaN()) state.y = limitY / 2 }) { change, d ->
                    change.consume()
                    state.x = (state.x.coerceIn(0f, limitX) + d.x / density).coerceIn(0f, limitX)
                    state.y = (state.y.coerceIn(0f, limitY) + d.y / density).coerceIn(0f, limitY)
                }
            }, contentAlignment = Alignment.Center) { Canvas(Modifier.size(24.dp)) { move() } }
            // neeche ki patti: card ko ooncha-neecha
            Box(Modifier.align(Alignment.BottomCenter).size(90.dp, 30.dp).pointerInput(Unit) {
                detectDragGestures { change, d -> change.consume(); state.height = (state.height + d.y / density).coerceIn(96f, maxOf(96f, limitH)) }
            }, contentAlignment = Alignment.Center) { Box(Modifier.width(44.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(HINT)) }
        }
    }
}

/** Gear: raftaar aur akshar ka aakaar. */
@Composable
internal fun TeleprompterSettings(state: Teleprompter, modifier: Modifier = Modifier) {
    val s = LocalEditorLabels.current
    PanelBackHandler(true) { state.settings = false }
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)).background(SHEET).pointerInput(Unit) { detectTapGestures { } }.padding(horizontal = 18.dp, vertical = 10.dp)) {
        Box(Modifier.align(Alignment.CenterHorizontally).width(44.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(HINT))
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(s.teleprompter, Modifier.weight(1f), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Glyph({ check() }, enabled = true, onClick = { state.settings = false })
        }
        Text(s.speedLabel, color = Color.White, fontSize = 14.sp)
        Line(state.speed, 0f..1f) { state.speed = it }
        Row(Modifier.fillMaxWidth()) {
            Text(s.textSize, Modifier.weight(1f), color = Color.White, fontSize = 14.sp)
            Text("${state.size.toInt()}", color = Color.White, fontSize = 14.sp)
        }
        Line(state.size, 14f..48f) { state.size = it }
    }
}

/** Patli lakeer aur gol button wala slider: kahin bhi dabao ya khincho. */
@Composable
private fun Line(value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    val change by rememberUpdatedState(onChange)
    fun pick(x: Float, width: Int, knob: Float) = change(range.start + ((x - knob) / (width - 2 * knob)).coerceIn(0f, 1f) * (range.endInclusive - range.start))
    Canvas(Modifier.fillMaxWidth().height(40.dp)
        .pointerInput(range) { detectTapGestures { pick(it.x, size.width, 10.dp.toPx()) } }
        .pointerInput(range) { detectHorizontalDragGestures { move, _ -> move.consume(); pick(move.position.x, size.width, 10.dp.toPx()) } }) {
        val knob = 10.dp.toPx(); val y = size.height / 2
        val at = knob + (value - range.start) / (range.endInclusive - range.start) * (size.width - 2 * knob)
        drawLine(Color(0xFF555555), Offset(knob, y), Offset(size.width - knob, y), 3.dp.toPx(), StrokeCap.Round)
        drawLine(Color.White, Offset(knob, y), Offset(at, y), 3.dp.toPx(), StrokeCap.Round)
        drawCircle(Color.White, knob, Offset(at, y))
    }
}

/** Script likhne ki poori sheet, keyboard ke upar "Done". */
@Composable
internal fun ScriptEditor(state: Teleprompter, modifier: Modifier = Modifier) {
    val s = LocalEditorLabels.current
    val focus = remember { FocusRequester() }
    PanelBackHandler(true) { state.editing = false }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Box(modifier.fillMaxSize().background(Color(0x99000000)).pointerInput(Unit) { detectTapGestures { } }.imePadding()) {
        Column(Modifier.fillMaxSize().padding(top = 48.dp).clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)).background(SHEET).padding(horizontal = 18.dp, vertical = 10.dp)) {
            Box(Modifier.align(Alignment.CenterHorizontally).width(44.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(HINT))
            BasicTextField(state.text, { state.text = it }, Modifier.fillMaxWidth().weight(1f).padding(vertical = 16.dp).focusRequester(focus),
                textStyle = TextStyle(Color.White, 18.sp), cursorBrush = SolidColor(Color.White),
                decorationBox = { field -> Box { if (state.text.isEmpty()) Text(s.scriptHint, color = HINT, fontSize = 18.sp); field() } })
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(Color.White).clickable { state.editing = false }.padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                Text(s.done, color = Color.Black, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** "Voiceover" ke neeche: teleprompter, bada laal button (tap ya dabaye rakho), ✓. */
@Composable
internal fun VoiceControls(
    recording: Boolean, seconds: Int, prompterOn: Boolean, onPrompter: () -> Unit,
    onStart: () -> Unit, onStop: () -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier,
) {
    val s = LocalEditorLabels.current
    val on by rememberUpdatedState(recording)
    val start by rememberUpdatedState(onStart)
    val stop by rememberUpdatedState(onStop)
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(s.voiceover, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(if (recording) "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}  ·  ${s.stopRecording}" else s.tapOrHold,
            color = if (recording) Color.White else HINT, fontSize = 13.sp, textAlign = TextAlign.Center)
        Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 10.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Glyph({ prompter(prompterOn) }, enabled = true, onClick = onPrompter)
            Spacer(Modifier.width(28.dp))
            Box(Modifier.size(78.dp).border(4.dp, Color.White, CircleShape).padding(7.dp).clip(CircleShape).pointerInput(Unit) {
                detectTapGestures(onPress = {
                    if (on) { stop(); return@detectTapGestures }
                    val from = kotlin.time.TimeSource.Monotonic.markNow()
                    start()
                    // dabaye rakha tha to chhodte hi band; halka tap ho to chalta rahe
                    if (tryAwaitRelease() && from.elapsedNow().inWholeMilliseconds > 500) stop()
                })
            }, contentAlignment = Alignment.Center) {
                Box(if (recording) Modifier.size(28.dp).clip(RoundedCornerShape(6.dp)).background(RED) else Modifier.fillMaxSize().background(RED, CircleShape))
            }
            Spacer(Modifier.width(28.dp))
            Glyph({ check() }, enabled = true, onClick = onDone)
        }
    }
}

@Composable
private fun Glyph(draw: DrawScope.() -> Unit, modifier: Modifier = Modifier, enabled: Boolean, onClick: () -> Unit) =
    Box(modifier.size(52.dp).clip(CircleShape).clickable(enabled = enabled, onClick = onClick), contentAlignment = Alignment.Center) { Canvas(Modifier.size(24.dp)) { draw() } }

private fun DrawScope.line(x1: Float, y1: Float, x2: Float, y2: Float, color: Color = Color.White) =
    drawLine(color, Offset(x1 * size.width, y1 * size.height), Offset(x2 * size.width, y2 * size.height), 2.dp.toPx(), StrokeCap.Round)

private fun DrawScope.close() { line(.2f, .2f, .8f, .8f); line(.8f, .2f, .2f, .8f) }
private fun DrawScope.check() { line(.12f, .55f, .38f, .8f); line(.38f, .8f, .9f, .24f) }
private fun DrawScope.move() {
    line(.5f, .06f, .5f, .94f); line(.06f, .5f, .94f, .5f)
    line(.36f, .2f, .5f, .06f); line(.64f, .2f, .5f, .06f); line(.36f, .8f, .5f, .94f); line(.64f, .8f, .5f, .94f)
    line(.2f, .36f, .06f, .5f); line(.2f, .64f, .06f, .5f); line(.8f, .36f, .94f, .5f); line(.8f, .64f, .94f, .5f)
}
private fun DrawScope.gear() {
    val c = Offset(size.width / 2, size.height / 2)
    drawCircle(Color.White, size.width * .28f, c, style = Stroke(2.5.dp.toPx()))
    drawCircle(Color.White, size.width * .09f, c)
    listOf(.5f to .06f, .81f to .19f, .94f to .5f, .81f to .81f, .5f to .94f, .19f to .81f, .06f to .5f, .19f to .19f).forEach { (px, py) ->
        line(.5f + (px - .5f) * .72f, .5f + (py - .5f) * .72f, px, py)
    }
}
private fun DrawScope.prompter(on: Boolean) {
    val body = Size(size.width * .9f, size.height * .72f)
    val at = Offset(size.width * .05f, size.height * .14f)
    drawRoundRect(Color.White, at, body, CornerRadius(3.dp.toPx()), style = if (on) androidx.compose.ui.graphics.drawscope.Fill else Stroke(2.dp.toPx()))
    val ink = if (on) Color.Black else Color.White
    line(.22f, .42f, .78f, .42f, ink); line(.22f, .64f, .4f, .64f, ink); line(.54f, .64f, .78f, .64f, ink)
}
