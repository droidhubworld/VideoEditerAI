package org.droidhubworld.timeline.ui.mobile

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
    onCancel: () -> Unit, onDone: (String) -> Unit,
) {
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
    val key = rgb?.takeIf { chroma }?.let { ChromaKey(it, intensity) }
    val effect = remember(key) { key?.let(::keyEffect) }
    val matte = rememberMatte(host, path, from + pos, cut, made)
    fun cutOut() {
        val file = path ?: return
        if (percent >= 0) return
        playing = false; percent = 0
        job = scope.launch {
            try {
                val done = host.cutout(file, if (Cutout.isPhoto(file)) 0.0 else from, if (Cutout.isPhoto(file)) 0.0 else length) { percent = it }
                if (done == false) host.message(s.cutFailed)
                else { cut = true; chroma = false; made++; if (done == null) host.message(s.cutOnExport) }
            } finally { percent = -1 }
        }
    }
    if (percent >= 0) BusyDialog(s.cuttingTitle, s.cuttingNote, percent) { job?.cancel() }
    val ratio = frame?.let { it.width.toFloat() / it.height } ?: (9f / 16)

    Column(Modifier.fillMaxSize().background(Color(0xFF0E0F11)).padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
            val w = minOf(maxWidth, maxHeight * ratio); val h = w / ratio
            val current by rememberUpdatedState(::pick)
            Box(Modifier.size(w, h)) {
                Box(Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)).background(Color.Black).clipToBounds()) {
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
            Bar((pos / length.coerceAtLeast(.1)).toFloat()) { playing = false; pos = it * length }
            Canvas(Modifier.size(34.dp).clickable(interactionSource = null, indication = null) { playing = !playing }.padding(8.dp)) {
                if (playing) { drawRect(Color.White, Offset(0f, 0f), androidx.compose.ui.geometry.Size(size.width * .32f, size.height)); drawRect(Color.White, Offset(size.width * .68f, 0f), androidx.compose.ui.geometry.Size(size.width * .32f, size.height)) }
                else drawPath(Path().apply { moveTo(0f, 0f); lineTo(size.width, size.height / 2); lineTo(0f, size.height); close() }, Color.White)
            }
        }
        Text(s.removeBackground.replace('\n', ' '), Modifier.padding(vertical = 10.dp), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Choice(s.cutOut, cut, onClick = { cutOut() }) { cutIcon() }
            Choice(s.chromaKey, chroma, onClick = { chroma = true; cut = false }) { dropperIcon() }
            Choice(s.keyNone, !chroma && !cut, onClick = { chroma = false; cut = false }) { noneIcon() }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(64.dp), verticalArrangement = Arrangement.Center) {
            if (chroma) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(s.intensity, color = Color.White, fontSize = 13.sp); Text("$intensity", color = Color.White, fontSize = 13.sp)
                }
                Bar(intensity / 100f) { intensity = (it * 100).roundToInt() }
            }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Pill(s.cancel, false, onCancel)
            Pill(s.keyDone, true) { onDone(if (cut) Cutout.MODE else key?.encode() ?: "") }
        }
    }
}

/** Patli patti, gol button (0..1). */
@Composable
private fun Bar(value: Float, onChange: (Float) -> Unit) {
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

private fun DrawScope.dropperIcon() {
    line(.12f, .88f, .2f, .68f); line(.2f, .68f, .56f, .32f); line(.32f, .8f, .68f, .44f); line(.12f, .88f, .32f, .8f)
    line(.48f, .24f, .76f, .52f)
    drawCircle(Color.White, size.width * .16f, Offset(size.width * .76f, size.height * .24f))
}

private fun DrawScope.noneIcon() {
    drawCircle(Color.White, size.width * .46f, style = Stroke(2.dp.toPx()))
    line(.18f, .34f, .82f, .66f)
}
