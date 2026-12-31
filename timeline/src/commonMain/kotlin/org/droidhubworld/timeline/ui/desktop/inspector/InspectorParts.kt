package org.droidhubworld.timeline.ui.desktop.inspector

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.Blend
import org.droidhubworld.timeline.model.Timeline
import org.droidhubworld.timeline.ui.desktop.library.PickBox
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.Tip
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.round

internal val BOX = RoundedCornerShape(5.dp)
internal val EDGE = Color(0xFF3A3A46)

/** Do hisson ke beech patli rekha. */
@Composable
internal fun Rule() = Box(Modifier.fillMaxWidth().padding(vertical = 2.dp).height(1.dp).background(Ed.Line))

/** Hisse ka naam, daayen (ho to) kuchh aur. */
@Composable
internal fun Head(text: String, end: (@Composable () -> Unit)? = null) =
    Row(Modifier.fillMaxWidth().heightIn(min = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f), color = Ed.Text, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        end?.invoke()
    }

@Composable
internal fun RowScope.Name(text: String, onReset: (() -> Unit)? = null) {
    val reset by rememberUpdatedState(onReset)
    // naam par do baar click = shuru wala maan
    Text(text, Modifier.weight(0.34f).then(if (onReset == null) Modifier else Modifier.pointerInput(Unit) {
        var last = 0L
        awaitEachGesture { val down = awaitFirstDown(false); if (down.uptimeMillis - last < 350) reset?.invoke(); last = down.uptimeMillis }
    }), color = Ed.Dim, fontSize = 12.sp, lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
}

internal fun plain(v: Double, places: Int): String {
    val k = 10.0.pow(places); val r = round(v * k) / k + 0.0
    return if (r == round(r)) r.toLong().toString() else r.toString()
}

/** Ank likhne ka khana: Enter ya bahar click = lagao, upar / neeche teer = ek kadam, Esc = wapas. */
@Composable
internal fun NumberBox(value: Double, range: ClosedFloatingPointRange<Double>, unit: String, modifier: Modifier = Modifier, places: Int = 0, step: Double = 1.0, onSet: (Double) -> Unit) {
    val shown = plain(value, places)
    var text by remember { mutableStateOf(TextFieldValue(shown)) }
    var focused by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    fun put(to: String) { to.trim().replace(',', '.').toDoubleOrNull()?.let { if (plain(it, places) != shown) onSet(it.coerceIn(range.start, range.endInclusive)) } }
    // khane me aate hi poora ank chuna: likhte hi naya
    LaunchedEffect(focused) { if (focused) { withFrameNanos { }; text = text.copy(selection = TextRange(0, text.text.length)) } }
    Row(modifier.clip(BOX).background(Ed.Deep).border(1.dp, if (focused) Ed.Accent else EDGE, BOX).padding(horizontal = 5.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        val style = TextStyle(Ed.Text, 11.sp, lineHeight = 15.sp, textAlign = TextAlign.Center)
        BasicTextField(if (focused) text else TextFieldValue(shown), { text = it }, Modifier.weight(1f, fill = false).widthIn(min = 14.dp).width(IntrinsicSize.Min)
            .onFocusChanged { if (it.isFocused && !focused) text = TextFieldValue(shown) else if (!it.isFocused && focused) put(text.text); focused = it.isFocused }
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (e.key) {
                    Key.Enter, Key.NumPadEnter -> { focus.clearFocus(); true }
                    Key.Escape -> { text = TextFieldValue(shown); focus.clearFocus(); true }
                    Key.DirectionUp, Key.DirectionDown -> {
                        val next = ((text.text.toDoubleOrNull() ?: value) + (if (e.key == Key.DirectionUp) step else -step) * (if (e.isShiftPressed) 10 else 1)).coerceIn(range.start, range.endInclusive)
                        text = plain(next, places).let { t -> TextFieldValue(t, TextRange(0, t.length)) }; onSet(next); true
                    }
                    else -> false
                }
            }, singleLine = true, textStyle = style, cursorBrush = SolidColor(Ed.Accent))
        if (unit.isNotEmpty()) Text(unit, color = Ed.Dim, fontSize = 10.sp, lineHeight = 15.sp, maxLines = 1, softWrap = false)
    }
}

/** Slider, 0..1. `zero` = beech wala nishan (wahan se bharta hai); `rail` = rangeen patti. */
@Composable
internal fun Rail(at: Float, modifier: Modifier = Modifier, zero: Float = 0f, rail: List<Color>? = null, color: Color = Ed.Text, onBegin: () -> Unit, onEnd: () -> Unit = {}, onChange: (Float) -> Unit) {
    val begin by rememberUpdatedState(onBegin)
    val change by rememberUpdatedState(onChange)
    val end by rememberUpdatedState(onEnd)
    Canvas(modifier.height(18.dp).pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown()
            val pad = 6.dp.toPx()
            fun put(x: Float) = change(((x - pad) / (size.width - 2 * pad)).coerceIn(0f, 1f))
            begin(); put(down.position.x); down.consume()
            drag(down.id) { put(it.position.x); it.consume() }
            end()
        }
    }) {
        val y = size.height / 2; val pad = 6.dp.toPx(); val long = size.width - 2 * pad; val w = 3.dp.toPx()
        fun x(v: Float) = pad + v.coerceIn(0f, 1f) * long
        if (rail != null) drawLine(Brush.horizontalGradient(rail, pad, size.width - pad), Offset(pad, y), Offset(size.width - pad, y), w, StrokeCap.Round)
        else {
            drawLine(Ed.Dim.copy(alpha = 0.4f), Offset(pad, y), Offset(size.width - pad, y), w, StrokeCap.Round)
            if (abs(at - zero) > 0.001f) drawLine(color, Offset(x(zero), y), Offset(x(at), y), w, StrokeCap.Round)
        }
        drawCircle(Color(0x66000000), 7.dp.toPx(), Offset(x(at), y)); drawCircle(Color.White, 5.5.dp.toPx(), Offset(x(at), y))
    }
}

/** Khinchte waqt ki taaza soochi: agli compose se pehle doosra event aa jaye to bhi purani soochi par na chale. */
internal class Live<T>(var now: T)
@Composable
internal fun <T> rememberLive(value: T): Live<T> = remember { Live(value) }.also { it.now = value }

/** Keyframe ka ◆ (row ke daayen): `on` = playhead par keyframe hai. */
internal class KeyMark(val on: Boolean, val enabled: Boolean, val toggle: () -> Unit)

@Composable
internal fun Diamond(on: Boolean, modifier: Modifier = Modifier, size: Dp = 11.dp, color: Color = Ed.Accent) = Canvas(modifier.size(size)) { diamond(center, this.size.width / 2, on, color) }

internal fun DrawScope.diamond(at: Offset, r: Float, full: Boolean, color: Color) {
    val path = Path().apply { moveTo(at.x, at.y - r); lineTo(at.x + r, at.y); lineTo(at.x, at.y + r); lineTo(at.x - r, at.y); close() }
    if (full) drawPath(path, color) else drawPath(path, color, style = Stroke(1.3.dp.toPx()))
}

@Composable
internal fun KeyButton(key: KeyMark) = Tip(LocalEditorLabels.current.prop(if (key.on) Prop.DROP_KEY else Prop.ADD_KEY)) {
    Box(Modifier.clip(BOX).clickable(enabled = key.enabled, onClick = key.toggle).padding(4.dp).alpha(if (key.enabled) 1f else 0.4f)) { Diamond(key.on, color = if (key.on) Ed.Accent else Ed.Dim) }
}

/**
 * Naam, slider, ank ka khana, (ho to) ◆. `log` = guna wale maan (0.1x..5x) par barabar chaal. `change` dekar maan -> timeline ka badlav;
 * poora khinchna ek Undo. Naam par do baar click = `rest`.
 */
@Composable
internal fun SlideRow(name: String, value: Double, range: ClosedFloatingPointRange<Double>, edits: Edits, unit: String = "", places: Int = 0, rest: Double? = null, log: Boolean = false,
                      rail: List<Color>? = null, key: KeyMark? = null, enabled: Boolean = true, box: ClosedFloatingPointRange<Double> = range, color: Color = Ed.Text, change: (Double) -> (Timeline) -> Timeline) {
    val (a, b) = range.start to range.endInclusive
    fun at(v: Double) = (if (log) ln(v.coerceIn(a, b) / a) / ln(b / a) else (v - a) / (b - a)).toFloat().coerceIn(0f, 1f)
    fun of(f: Float): Double { val v = if (log) a * (b / a).pow(f.toDouble()) else a + (b - a) * f; val k = 10.0.pow(places); return round(v * k) / k }
    // shuru wale maan ke paas chipko
    fun near(v: Double) = if (rest != null && abs(at(v) - at(rest)) < 0.012f) rest else v
    Row(Modifier.fillMaxWidth().heightIn(min = 26.dp).alpha(if (enabled) 1f else 0.4f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Name(name, if (rest == null || !enabled) null else ({ edits.once(change(rest)) }))
        Rail(at(value), Modifier.weight(0.66f), if (log || rest == null) 0f else at(rest), rail, color, { if (enabled) edits.begin() }) { if (enabled) edits.slide(change(near(of(it)))) }
        if (enabled) NumberBox(value, box, unit, Modifier.width(58.dp), places, if (places == 0) 1.0 else 0.1) { edits.once(change(it)) }
        else Text(plain(value, places) + unit, Modifier.width(58.dp), color = Ed.Dim, fontSize = 11.sp, textAlign = TextAlign.Center)
        if (key != null) KeyButton(key)
    }
}

/** Chhota chaukor button (chune par peela). */
@Composable
internal fun Pick(name: String, on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) =
    Text(name, modifier.clip(BOX).background(if (on) Ed.Accent else Ed.Field).border(1.dp, if (on) Ed.Accent else EDGE, BOX).clickable(onClick = onClick).padding(horizontal = 9.dp, vertical = 5.dp),
        color = if (on) Ed.Deep else Ed.Text, fontSize = 11.sp, lineHeight = 14.sp, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)

/** Ghere wala button, nishan baayen. */
@Composable
internal fun ToolChip(icon: Icon, name: String, color: Color = Ed.Text, onClick: () -> Unit) =
    Row(Modifier.clip(BOX).background(Ed.Field).border(1.dp, EDGE, BOX).clickable(onClick = onClick).padding(horizontal = 9.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        EdIcon(icon, 14.dp, color)
        Text(name.replace('\n', ' '), color = color, fontSize = 12.sp, lineHeight = 15.sp, maxLines = 1)
    }

/** Nishan wala chhota button. */
@Composable
internal fun Glyph(name: String, on: Boolean = false, enabled: Boolean = true, onClick: () -> Unit, draw: DrawScope.(Color) -> Unit) = Tip(name) {
    Box(Modifier.clip(BOX).background(if (on) Ed.Accent.copy(alpha = 0.16f) else Ed.Field).border(1.dp, if (on) Ed.Accent else EDGE, BOX).clickable(enabled = enabled, onClick = onClick).padding(5.dp).alpha(if (enabled) 1f else 0.4f)) {
        Canvas(Modifier.size(15.dp)) { draw(if (on) Ed.Accent else Ed.Text) }
    }
}

/** Naam aur "jald aayega"; click par wahi sandesh. */
@Composable
internal fun SoonRow(name: String, onSoon: () -> Unit, end: String? = null) =
    Row(Modifier.fillMaxWidth().clip(BOX).clickable(onClick = onSoon).heightIn(min = 26.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(1f), color = Ed.Dim, fontSize = 12.sp, lineHeight = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (end != null) Text(end, Modifier.padding(end = 8.dp), color = Ed.Dim, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1)
        SoonTag()
    }

@Composable
internal fun SoonTag() = Text(LocalEditorLabels.current.comingSoon, Modifier.clip(BOX).background(Ed.Field).padding(horizontal = 6.dp, vertical = 2.dp), color = Ed.Dim, fontSize = 10.sp, lineHeight = 13.sp, maxLines = 1)

@Composable
internal fun Note(text: String) = Text(text, Modifier.fillMaxWidth(), color = Ed.Dim, fontSize = 11.sp, lineHeight = 15.sp)

/** Graph ki halki jaali. */
internal fun DrawScope.grid(across: Int, down: Int) {
    for (i in 0..across) drawLine(Color(0x1FFFFFFF), Offset(size.width * i / across, 0f), Offset(size.width * i / across, size.height), 1f)
    for (i in 0..down) drawLine(Color(0x1FFFFFFF), Offset(0f, size.height * i / down), Offset(size.width, size.height * i / down), 1f)
}

/**
 * Khinchne wale bindu (curves, speed ka graph, pahiya, keyframe graph sab isi par). `dots` 0..1 me (y neeche). Khali jagah par `onAdd` (naya number de, ya -1),
 * khinchne par `onMove`, do baar click par `onRemove`. `onHold` = bindu chhua (bina khinche bhi); wo diya ho to bindu ungli ke neeche koodta nahi, apni jagah se khiskta hai.
 * `inset` = kinare ki jagah, taaki sire wale bindu poore dikhein.
 */
@Composable
internal fun DotPad(dots: List<Offset>, modifier: Modifier, inset: Dp = 8.dp, reach: Dp = 14.dp, onBegin: () -> Unit, onAdd: ((Offset) -> Int)? = null, onMove: (Int, Offset) -> Unit,
                    onRemove: ((Int) -> Unit)? = null, onEnd: () -> Unit = {}, onHold: ((Int) -> Unit)? = null, draw: DrawScope.(picked: Int) -> Unit) {
    val latest by rememberUpdatedState(dots)
    val begin by rememberUpdatedState(onBegin); val add by rememberUpdatedState(onAdd); val move by rememberUpdatedState(onMove); val remove by rememberUpdatedState(onRemove); val end by rememberUpdatedState(onEnd); val hold by rememberUpdatedState(onHold)
    var picked by remember { mutableStateOf(-1) }
    Canvas(modifier.pointerInput(Unit) {
        var last = 0L; var lastAt = Offset.Zero
        awaitEachGesture {
            val down = awaitFirstDown()
            val pad = inset.toPx()
            fun unit(p: Offset) = Offset(((p.x - pad) / (size.width - 2 * pad)).coerceIn(0f, 1f), ((p.y - pad) / (size.height - 2 * pad)).coerceIn(0f, 1f))
            fun far(i: Int) = (Offset(pad + latest[i].x * (size.width - 2 * pad), pad + latest[i].y * (size.height - 2 * pad)) - down.position).getDistance()
            val twice = down.uptimeMillis - last < 350 && (down.position - lastAt).getDistance() < 6.dp.toPx()
            last = down.uptimeMillis; lastAt = down.position
            var held = latest.indices.minByOrNull(::far)?.takeIf { far(it) < reach.toPx() } ?: -1
            down.consume()
            if (twice && held >= 0 && remove != null) { last = 0; picked = -1; remove?.invoke(held); return@awaitEachGesture }
            begin()
            // ungli bindu ke theek beech me nahi lagti: utna fark bana rahe
            val off = if (held >= 0 && hold != null) latest[held] - unit(down.position) else Offset.Zero
            if (held < 0) held = add?.invoke(unit(down.position)) ?: -1
            picked = held
            if (held >= 0) hold?.invoke(held)
            if (held >= 0) drag(down.id) { val to = unit(it.position) + off; move(held, Offset(to.x.coerceIn(0f, 1f), to.y.coerceIn(0f, 1f))); it.consume() }
            end()
        }
    }.padding(inset)) { draw(picked) }
}

/** Overlay / sticker neeche ki tasveer se kaise mile. */
@Composable
internal fun BlendRow(it: Subject, edits: Edits) {
    val s = LocalEditorLabels.current
    val all = s.prop(Prop.LY_BLENDS).split(','); val on = maxOf(0, Blend.IDS.indexOf(it.over?.blend.orEmpty())); val names = all.take(maxOf(Blend.DESK, on + 1))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Name(s.prop(Prop.BLEND))
        PickBox(names[on], names.mapIndexed { i, name -> MenuEntry(name, checked = i == on) { edits.once(it.blend(Blend.IDS[i])) } }, Modifier.weight(0.66f))
    }
}
