package org.droidhubworld.timeline.ui.mobile

import org.droidhubworld.timeline.ui.CloseCircle
import androidx.compose.ui.draw.drawBehind
import org.droidhubworld.timeline.host.Prop
import org.droidhubworld.timeline.host.prop
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import org.droidhubworld.timeline.ui.cutImage
import org.droidhubworld.timeline.ui.rememberMatte
import org.droidhubworld.timeline.model.Cutout
import org.droidhubworld.timeline.preview.keyedCopy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.ChromaKey
import org.droidhubworld.timeline.model.CropRect
import org.droidhubworld.timeline.preview.OverlayVideo
import org.droidhubworld.timeline.preview.hasNativePlayer
import org.droidhubworld.timeline.preview.keyEffect
import org.droidhubworld.timeline.ui.rememberFrame
import org.droidhubworld.timeline.ui.rememberPicture
import kotlin.math.roundToInt

/**
 * Remove background ka poora parda: Cut out (abhi nahi bana) / Chroma key / None.
 * Chroma key me pin ko tasveer par khiskakar rang chunte hain. `onDone("")` = hatao.
 */
@Composable
internal fun KeyScreen(
    host: TimelineHost, path: String?, video: Boolean, from: Double, length: Double, speed: Double, initial: String,
    onCancel: () -> Unit, onDone: (String) -> Unit, phone: Boolean = false, onDoneAll: (String) -> Unit = {},
) {
    BlockOutsideDismiss()   // dropper preview par
    RegisterDismiss(onCancel)
    val s = LocalEditorLabels.current
    val start = remember { ChromaKey.parse(initial) }
    var chroma by remember { mutableStateOf(start != null) }
    var cut by remember { mutableStateOf(initial == Cutout.MODE) }
    var made by remember { mutableStateOf(0) }   // mask ban gaye: dobara padho
    var percent by remember { mutableStateOf(-1) }   // -1 = kaam nahi chal raha
    var job by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    var rgb by remember { mutableStateOf(start?.rgb) }
    var intensity by remember { mutableStateOf(start?.intensity ?: 50) }
    var sensitivity by remember { mutableStateOf(start?.sensitivity ?: 30) }
    var reflection by remember { mutableStateOf(start?.reflection ?: 0) }
    var edgeBlur by remember { mutableStateOf(start?.edgeBlur ?: 0) }
    var thickness by remember { mutableStateOf(start?.thickness ?: 0) }
    var panel by remember { mutableStateOf(false) }   // alag Chroma Key parda
    var before by remember { mutableStateOf<List<Any?>>(emptyList()) }   // X par lautne ke liye
    var pin by remember { mutableStateOf(Offset(.2f, .18f)) }
    var pos by remember { mutableStateOf(0.0) }   // file ke andar, `from` se
    var playing by remember { mutableStateOf(false) }
    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        if (pos >= length - 0.05) pos = 0.0
        var last = withFrameNanos { it }
        while (pos < length) { val now = withFrameNanos { it }; pos = minOf(length, pos + (now - last) / 1e9 * speed); last = now }
        playing = false
    }
    val live = video && hasNativePlayer && path != null
    // rang chunne ke liye asli (bina kata) frame
    val frame = if (video) rememberFrame(host, path, from + pos, full = true) else rememberPicture(host, path)
    fun pick() {
        val image = frame ?: return
        val buffer = IntArray(1)
        image.readPixels(buffer, (pin.x * image.width).toInt().coerceIn(0, image.width - 1), (pin.y * image.height).toInt().coerceIn(0, image.height - 1), 1, 1)
        rgb = buffer[0] and 0xffffff
    }
    LaunchedEffect(chroma, frame != null) { if (chroma && rgb == null) pick() }
    val key = rgb?.takeIf { chroma }?.let { ChromaKey(it, intensity, sensitivity, reflection, edgeBlur, thickness) }
    val effect = remember(key) { key?.let(::keyEffect) }
    val matte = rememberMatte(host, path, from + pos, cut, made)
    var first by remember { mutableStateOf(false) }
    fun cutOut() {
        val file = path ?: return
        if (percent >= 0) return
        playing = false; percent = 0
        job = scope.launch {
            try {
                first = host.cutoutDownload()
                val done = host.cutout(file, if (Cutout.isPhoto(file)) 0.0 else from, if (Cutout.isPhoto(file)) 0.0 else length) { percent = it }
                if (done == false) host.message(s.cutFailed)
                else { cut = true; chroma = false; made++; if (done == null) host.message(s.cutOnExport) }
            } finally { percent = -1 }
        }
    }
    if (percent >= 0) BusyDialog(s.cuttingTitle, if (first) s.cuttingNote else "", percent) { job?.cancel() }
    val ratio = frame?.let { it.width.toFloat() / it.height } ?: (9f / 16)
    var everyClip by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(Color(0xFF0E0F11)).padding(horizontal = if (phone) 0.dp else 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = if (phone) 16.dp else 0.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
            val w = minOf(maxWidth, maxHeight * ratio); val h = w / ratio
            val current by rememberUpdatedState(::pick)
            Box(Modifier.size(w, h)) {
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).background(Color.Black).drawBehind { if (phone && (chroma || cut)) checker(12.dp.toPx()) }.clipToBounds()) {
                    if (live) OverlayVideo(path!!, from + pos, playing, speed, 1.0, CropRect(), 1f, null, Modifier.fillMaxSize(), key, matte)
                    else frame?.let { raw -> remember(raw, key) { key?.let { keyedCopy(raw, it) } ?: raw } }?.let { image -> matte?.let { m -> remember(image, m) { cutImage(image, m) } } ?: image }?.let { Image(it, null, Modifier.fillMaxSize().graphicsLayerEffect(effect), contentScale = ContentScale.FillBounds) }
                }
                if (chroma) Canvas(Modifier.fillMaxSize().pointerInput(frame) {
                    awaitEachGesture {
                        var change = awaitFirstDown()
                        while (change.pressed) {
                            pin = Offset((change.position.x / size.width).coerceIn(0f, 1f), (change.position.y / size.height).coerceIn(0f, 1f))
                            current()
                            change.consume()
                            change = awaitPointerEvent().changes.firstOrNull { it.id == change.id } ?: break
                        }
                    }
                }) { drawPin(Offset(pin.x * size.width, pin.y * size.height), Color(0xFF000000 or (rgb ?: 0).toLong())) }
            }
        }
        if (video) {
            Box(Modifier.padding(horizontal = if (phone) 16.dp else 0.dp)) { Bar((pos / length.coerceAtLeast(.1)).toFloat()) { playing = false; pos = it * length } }
            Canvas(Modifier.size(34.dp).clickable(interactionSource = null, indication = null) { playing = !playing }.padding(8.dp)) {
                if (playing) { drawRect(Color.White, Offset(0f, 0f), androidx.compose.ui.geometry.Size(size.width * .32f, size.height)); drawRect(Color.White, Offset(size.width * .68f, 0f), androidx.compose.ui.geometry.Size(size.width * .32f, size.height)) }
                else drawPath(Path().apply { moveTo(0f, 0f); lineTo(size.width, size.height / 2); lineTo(0f, size.height); close() }, Color.White)
            }
        }
        if (phone) ToolSheet(s.removeBackground, onCancel, onDone = {
            val made = if (cut) Cutout.MODE else key?.encode() ?: ""
            if (everyClip) onDoneAll(made) else onDone(made)
        }, modifier = Modifier.weight(1.4f), toggle = s.applyAll, on = everyClip, onToggle = { if (it && cut) host.message(s.comingSoon) else everyClip = it }) {
            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Mode(s.keyNone, !chroma && !cut, Modifier.weight(1f), { noneIcon() }) { chroma = false; cut = false }
                    // Cutout abhi ek-ek clip par: "sab par" hata do
                    Mode(s.prop(Prop.PHONE_AI_CUTOUT), cut, Modifier.weight(1f), { cutIcon() }) { everyClip = false; cutOut() }
                    Mode(s.chromaKey, chroma, Modifier.weight(1f), { dropperIcon() }) { chroma = true; cut = false; if (rgb == null) pick() }
                }
                if (chroma) {
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF26262E)).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(14.dp).clip(RoundedCornerShape(50)).background(Color(0xFF000000 or (rgb ?: 0).toLong())).border(1.dp, Color.White, RoundedCornerShape(50)))
                        Text("  ${s.prop(Prop.PHONE_PICKED)}: #${(rgb ?: 0).toString(16).padStart(6, '0').uppercase()}", Modifier.weight(1f), color = Mo.Text, fontSize = 12.sp, maxLines = 1)
                        SheetPill(s.prop(Prop.PHONE_PICKER), { host.message(s.prop(Prop.PHONE_PICK_HINT)); pick() })
                    }
                    val names = s.chromaLabels.split(',')
                    Ruled(s.intensity, "$intensity%", intensity / 100f) { intensity = (it * 100).roundToInt() }
                    Ruled(names.getOrElse(0) { "" }, "$sensitivity%", sensitivity / 100f) { sensitivity = (it * 100).roundToInt() }
                    Ruled(names.getOrElse(2) { "" }, "$edgeBlur%", edgeBlur / 100f) { edgeBlur = (it * 100).roundToInt() }
                    Ruled(names.getOrElse(3) { "" }, "$thickness", (thickness + 10) / 20f) { thickness = (it * 20).roundToInt() - 10 }
                    // spill: peechhe ke rang ki jhalak hatao; chalu ho to matra bhi
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SheetPill(s.prop(Prop.PHONE_SPILL), { reflection = if (reflection > 0) 0 else 50 }, on = reflection > 0)
                        Spacer(Modifier.weight(1f))
                        SheetPill("↺  " + s.reset, { intensity = 50; sensitivity = 30; edgeBlur = 0; thickness = 0; reflection = 0 })
                    }
                    if (reflection > 0) Ruled(s.prop(Prop.PHONE_SPILL), "$reflection%", reflection / 100f) { reflection = (it * 100).roundToInt() }
                }
            }
        }
        else if (panel) ChromaPanel(
            intensity, sensitivity, reflection, edgeBlur, thickness, rgb,
            { intensity = it }, { sensitivity = it }, { reflection = it }, { edgeBlur = it }, { thickness = it }, { pick() },
            onCancel = {   // X: Remove background wale parde par wapas, jo badla tha wo laut jaye
                @Suppress("UNCHECKED_CAST") val b = before
                chroma = b[0] as Boolean; rgb = b[1] as Int?; intensity = b[2] as Int; sensitivity = b[3] as Int; reflection = b[4] as Int; edgeBlur = b[5] as Int; thickness = b[6] as Int
                panel = false
            },
            onDone = { onDone(key?.encode() ?: "") },
        ) else {
        Box(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
            CloseCircle(onCancel, Modifier.align(Alignment.CenterStart))
            Text(s.removeBackground.replace('\n', ' '), Modifier.align(Alignment.Center), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Choice(s.cutOut, cut, onClick = { cutOut() }) { cutIcon() }
            Choice(s.chromaKey, chroma, onClick = {
                before = listOf(chroma, rgb, intensity, sensitivity, reflection, edgeBlur, thickness)
                chroma = true; cut = false; panel = true
                if (rgb == null) pick()
            }) { dropperIcon() }
            Choice(s.keyNone, !chroma && !cut, onClick = { chroma = false; cut = false }) { noneIcon() }
        }
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.End) {
            Pill(s.keyDone, true) { onDone(if (cut) Cutout.MODE else key?.encode() ?: "") }
        }
        }
    }
}

/** Upar teen me se ek (None / Cutout / Chroma Key). */
@Composable
private fun Mode(name: String, on: Boolean, modifier: Modifier, icon: DrawScope.() -> Unit, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(modifier.clip(shape).background(if (on) Mo.Pick.copy(alpha = .14f) else Color(0xFF26262E)).border(1.5.dp, if (on) Mo.Pick else Color.Transparent, shape)
        .clickable(onClick = onClick).padding(horizontal = 4.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Canvas(Modifier.size(20.dp), icon)
        Text(name, color = if (on) Mo.Pick else Color.White, fontSize = 11.sp, maxLines = 1)
    }
}

/** Naam aur maan upar, lakeeron wali patti neeche. */
@Composable
private fun Ruled(name: String, shown: String, value: Float, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            Text(name, Modifier.weight(1f), color = Mo.Sub, fontSize = 12.sp, maxLines = 1)
            Text(shown, color = Mo.Text, fontSize = 12.sp)
        }
        SheetSlider(value, onChange, Modifier.fillMaxWidth(), ticks = 30)
    }
}

/** Chroma Key ka alag parda: dropper + 5 patti; X = Remove background par wapas, ✓ = lagao. */
@Composable
private fun ChromaPanel(
    intensity: Int, sensitivity: Int, reflection: Int, edgeBlur: Int, thickness: Int, rgb: Int?,
    onIntensity: (Int) -> Unit, onSensitivity: (Int) -> Unit, onReflection: (Int) -> Unit, onEdgeBlur: (Int) -> Unit, onThickness: (Int) -> Unit,
    onPick: () -> Unit, onCancel: () -> Unit, onDone: () -> Unit,
) {
    val s = LocalEditorLabels.current
    val names = s.chromaLabels.split(',')
    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SheetMark(true, Modifier, onCancel)
            Text(s.chromaKey, Modifier.weight(1f), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            SheetMark(false, Modifier, onDone)
        }
        Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
            val shape = RoundedCornerShape(14.dp)
            Box(Modifier.size(56.dp).clip(shape).background(Color(0xFF2B2E31)).border(2.dp, Color(0xFF5FE0C0), shape)
                .clickable(interactionSource = null, indication = null, onClick = onPick), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(26.dp)) { dropperIcon() }
                if (rgb != null) Box(Modifier.align(Alignment.BottomEnd).padding(5.dp).size(10.dp).clip(RoundedCornerShape(50)).background(Color(0xFF000000 or rgb.toLong())).border(1.dp, Color.White, RoundedCornerShape(50)))
            }
        }
        Row2(s.intensity, "$intensity", intensity / 100f) { onIntensity((it * 100).roundToInt()) }
        Row2(names.getOrElse(0) { "Sensitivity" }, "$sensitivity", sensitivity / 100f) { onSensitivity((it * 100).roundToInt()) }
        Row2(names.getOrElse(1) { "Reflection" }, "$reflection", reflection / 100f) { onReflection((it * 100).roundToInt()) }
        Row2(names.getOrElse(2) { "Edge Blur" }, "$edgeBlur", edgeBlur / 100f) { onEdgeBlur((it * 100).roundToInt()) }
        Row2(names.getOrElse(3) { "Edge Thickness" }, "$thickness", (thickness + 10) / 20f) { onThickness((it * 20).roundToInt() - 10) }
        Text(names.getOrElse(4) { "" }, Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp), color = Color(0xFF6B7075), fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
private fun Row2(label: String, shown: String, value: Float, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color(0xFFB5BABE), fontSize = 13.sp); Text(shown, color = Color(0xFFB5BABE), fontSize = 13.sp)
        }
        Bar(value, onChange)
    }
}

/** Patli patti, gol button (0..1). */
@Composable
internal fun Bar(value: Float, onChange: (Float) -> Unit) {
    val change by rememberUpdatedState(onChange)
    Canvas(Modifier.fillMaxWidth().height(32.dp).pointerInput(Unit) {
        awaitEachGesture {
            var touch = awaitFirstDown()
            val knob = 9.dp.toPx()
            while (touch.pressed) {
                change(((touch.position.x - knob) / (size.width - 2 * knob)).coerceIn(0f, 1f))
                touch.consume()
                touch = awaitPointerEvent().changes.firstOrNull { it.id == touch.id } ?: break
            }
        }
    }) {
        val knob = 9.dp.toPx(); val y = size.height / 2
        val x = knob + (size.width - 2 * knob) * value.coerceIn(0f, 1f)
        drawLine(Color(0xFF45474B), Offset(knob, y), Offset(size.width - knob, y), 4.dp.toPx(), StrokeCap.Round)
        drawLine(Color.White, Offset(knob, y), Offset(x, y), 4.dp.toPx(), StrokeCap.Round)
        drawCircle(Color.White, knob, Offset(x, y))
    }
}

private fun Modifier.graphicsLayerEffect(effect: RenderEffect?) = graphicsLayer { renderEffect = effect }

@Composable
private fun Choice(name: String, on: Boolean, onClick: () -> Unit, icon: DrawScope.() -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val shape = RoundedCornerShape(12.dp)
        Box(Modifier.size(68.dp).clip(shape).background(Color(0xFF3A3C40)).then(if (on) Modifier.border(2.dp, Color.White, shape) else Modifier)
            .clickable(interactionSource = null, indication = null, onClick = onClick), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(24.dp), icon)
        }
        Text(name, color = Color.White, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
private fun Pill(name: String, light: Boolean, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(50)).background(if (light) Color.White else Color(0xFF222326)).clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 10.dp)) {
        Text(name, color = if (light) Color.Black else Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

/** Boond jaisa nishan; neeche ki nok jis pixel par hai wahi rang chunta hai. */
private fun DrawScope.drawPin(tip: Offset, colour: Color) {
    val r = 22.dp.toPx(); val c = Offset(tip.x, tip.y - r * 1.35f)
    val drop = Path().apply {
        moveTo(tip.x, tip.y)
        cubicTo(tip.x - r * .5f, tip.y - r * .35f, c.x - r, c.y + r * .7f, c.x - r, c.y)
        cubicTo(c.x - r, c.y - r * 1.33f, c.x + r, c.y - r * 1.33f, c.x + r, c.y)
        cubicTo(c.x + r, c.y + r * .7f, tip.x + r * .5f, tip.y - r * .35f, tip.x, tip.y)
        close()
    }
    drawPath(drop, colour, style = Fill)
    drawPath(drop, Color.White, style = Stroke(2.dp.toPx()))
}

private fun DrawScope.line(a: Float, b: Float, c: Float, d: Float) =
    drawLine(Color.White, Offset(a * size.width, b * size.height), Offset(c * size.width, d * size.height), 2.dp.toPx(), StrokeCap.Round)

private fun DrawScope.cutIcon() {
    line(0f, 0f, .25f, 0f); line(0f, 0f, 0f, .25f); line(1f, 0f, .75f, 0f); line(1f, 0f, 1f, .25f)
    line(0f, 1f, .25f, 1f); line(0f, 1f, 0f, .75f); line(1f, 1f, .75f, 1f); line(1f, 1f, 1f, .75f)
    drawCircle(Color.White, size.width * .14f, Offset(size.width / 2, size.height * .34f), style = Stroke(2.dp.toPx()))
    drawArc(Color.White, 180f, 180f, false, Offset(size.width * .24f, size.height * .58f), androidx.compose.ui.geometry.Size(size.width * .52f, size.height * .4f), style = Stroke(2.dp.toPx()))
}

internal fun DrawScope.dropperIcon() {
    line(.12f, .88f, .2f, .68f); line(.2f, .68f, .56f, .32f); line(.32f, .8f, .68f, .44f); line(.12f, .88f, .32f, .8f)
    line(.48f, .24f, .76f, .52f)
    drawCircle(Color.White, size.width * .16f, Offset(size.width * .76f, size.height * .24f))
}

private fun DrawScope.noneIcon() {
    drawCircle(Color.White, size.width * .46f, style = Stroke(2.dp.toPx()))
    line(.18f, .34f, .82f, .66f)
}
