package org.droidhubworld.timeline.ui.mobile

import org.droidhubworld.timeline.ui.CloseCircle
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import org.droidhubworld.timeline.host.Prop
import org.droidhubworld.timeline.host.prop
import org.droidhubworld.timeline.model.Place
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.model.Clip
import org.droidhubworld.timeline.model.Framing
import kotlin.math.*

/** -180..180; dono sire alag rehte hain (slider -180 par ruk sake). */
private fun signed(degrees: Int) = (degrees % 360).let { if (it > 180) it - 360 else if (it < -180) it + 360 else it }

/** Phone ki sheet: "sab par" ka haal aur apne aap seedha karna. */
internal class PhoneRotate(val all: Boolean, val onAll: (Boolean) -> Unit, val onLevel: () -> Unit)

/** Sabse paas ka 90° wala kadam. */
private fun quarterOf(degrees: Int) = signed((degrees / 90.0).roundToInt() * 90)

/**
 * [cropping] = Crop wala parda (bina ghumane ke).
 * Poore parde par ghumana aur kaatna: preview par do ungli se zoom / ghumao, ek se khiskao; neeche clip ka apna
 * seek bar, kisi bhi angle ka slider aur 90° ka button. [progress] clip ke andar 0..1.
 */
@Composable
internal fun RotateScreen(cropping: Boolean, clip: Clip, shape: Float?, format: String, playing: Boolean, progress: Float, onPlay: () -> Unit, onSeek: (Float) -> Unit,
                          onChange: (Clip) -> Unit, onMenu: () -> Unit, onCancel: () -> Unit, onDone: () -> Unit, phone: PhoneRotate? = null, preview: @Composable (Modifier) -> Unit) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(clip)
    val change by rememberUpdatedState(onChange)
    var pinching by remember { mutableStateOf(false) }   // preview par ungli: jaali
    var sliding by remember { mutableStateOf(false) }
    val busy = pinching || sliding                       // bahar ka saaya
    var hint by remember { mutableStateOf(true) }        // preview par ungli lagne tak (slider se nahi hatta)
    if (pinching) hint = false
    val angle = signed(clip.rotate)
    val changed = (!cropping && clip.rotate != 0) || clip.zoom != 1.0 || clip.panX != 0.5 || clip.panY != 0.5

    fun Modifier.watchTouch(touched: (Boolean) -> Unit) = pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false); touched(true)
            try { do { val e = awaitPointerEvent() } while (e.changes.any { it.pressed }) } finally { touched(false) }
        }
    }

    // dial sirf -45..45: baaki 90° ke kadam `quarter` me (angle = quarter + dial)
    var quarter by remember { mutableStateOf(quarterOf(clip.rotate)) }
    val step = if (abs(signed(clip.rotate - quarter)) <= 45) quarter else quarterOf(clip.rotate)
    SideEffect { quarter = step }
    val fine = signed(clip.rotate - step)

    Column(Modifier.fillMaxSize().background(Mo.Bg)) {
        if (phone == null) Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            CloseCircle(onCancel)
            Box(Modifier.size(40.dp).clickable(interactionSource = null, indication = null, onClick = onMenu), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(20.dp)) { for (i in 0..2) drawCircle(Color.White, 2.dp.toPx(), Offset(size.width / 2, size.height * (.18f + .32f * i))) }
            }
        }
        Box(Modifier.fillMaxWidth().weight(1f).padding(vertical = 16.dp)) {
            preview(Modifier.fillMaxSize())
            if (phone != null) ToolFrame(if (format == "16:9") 16f / 9f else 9f / 16f)
            Canvas(Modifier.matchParentSize().watchTouch { pinching = it }.pointerInput(format, shape, cropping) {
                var turn = 0f
                var last = -1L
                detectTransformGestures { _, pan, zoom, rotation ->
                    val c = now
                    val z = (c.zoom * zoom).coerceIn(1.0, 4.0)
                    val (fw, fh) = stageSize(size.width.toFloat(), size.height.toFloat(), format)
                    // ungli ka chhota ghumav jud-jud kar poora degree bane
                    if (c.rotate.toLong() != last) turn = signed(c.rotate).toFloat()
                    if (!cropping) turn += rotation
                    val rotate = if (cropping) c.rotate else signed(turn.roundToInt())
                    last = rotate.toLong()
                    // jitna frame se bahar bacha ho utna hi khisakta hai
                    val (mw, mh) = Framing.media(fw, fh, shape ?: (fw / fh))
                    val (spareX, spareY) = Framing.spare(fw, fh, mw, mh, rotate, z.toFloat())
                    fun moved(at: Double, by: Float, spare: Float) = if (spare < 1f) 0.5 else (at - by / spare).coerceIn(0.0, 1.0)
                    change(c.copy(zoom = if (z <= 1.001) 1.0 else z, panX = moved(c.panX, pan.x, spareX), panY = moved(c.panY, pan.y, spareY), rotate = rotate, follow = if (cropping) c.follow else ""))
                }
            }) {
                val (fw, fh) = stageSize(size.width, size.height, format)
                val left = (size.width - fw) / 2; val top = (size.height - fh) / 2
                if (!busy) return@Canvas
                // ghumi hui tasveer: bahar wala hissa grey, kinare safed
                val rad = clip.rotate * PI.toFloat() / 180f
                val z = clip.zoom.toFloat()
                val (mw, mh) = Framing.media(fw, fh, shape ?: (fw / fh))
                val (spareX, spareY) = Framing.spare(fw, fh, mw, mh, clip.rotate, z)
                val bw = mw * z / 2; val bh = mh * z / 2
                val cx = size.width / 2 + (.5f - clip.panX.toFloat()) * spareX
                val cy = size.height / 2 + (.5f - clip.panY.toFloat()) * spareY
                val media = Path()
                listOf(-bw to -bh, bw to -bh, bw to bh, -bw to bh).forEachIndexed { i, (x, y) ->
                    val px = cx + x * cos(rad) - y * sin(rad); val py = cy + x * sin(rad) + y * cos(rad)
                    if (i == 0) media.moveTo(px, py) else media.lineTo(px, py)
                }
                media.close()
                clipRect(left, top, left + fw, top + fh, ClipOp.Difference) { drawPath(media, Color.White.copy(alpha = .4f)) }
                clipRect(left, top, left + fw, top + fh) { drawPath(media, Color.White, style = Stroke(2.dp.toPx())) }
                if (pinching) for (i in 1..2) {
                    drawLine(Color.White, Offset(left + fw * i / 3, top), Offset(left + fw * i / 3, top + fh), 1.dp.toPx())
                    drawLine(Color.White, Offset(left, top + fh * i / 3), Offset(left + fw, top + fh * i / 3), 1.dp.toPx())
                }
            }
            if (hint) Text(if (cropping) s.moveHint else s.pinchHint, Modifier.align(Alignment.Center).padding(16.dp).clip(RoundedCornerShape(8.dp)).background(Color.Black.copy(alpha = .7f)).padding(horizontal = 10.dp, vertical = 8.dp),
                color = Color.White, fontSize = 13.sp, textAlign = TextAlign.Center)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clickable(interactionSource = null, indication = null, onClick = onPlay), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(20.dp)) {
                    if (playing) { drawLine(Color.White, Offset(size.width * .3f, size.height * .12f), Offset(size.width * .3f, size.height * .88f), 5.dp.toPx())
                        drawLine(Color.White, Offset(size.width * .7f, size.height * .12f), Offset(size.width * .7f, size.height * .88f), 5.dp.toPx()) }
                    else drawPath(Path().apply { moveTo(size.width * .15f, 0f); lineTo(size.width, size.height / 2); lineTo(size.width * .15f, size.height); close() }, Color.White)
                }
            }
            Spacer(Modifier.width(14.dp))
            AngleBar(progress, from = 0f, label = null, Modifier.weight(1f)) { onSeek(it) }
        }
        if (phone != null) {
            val place = Place.parse(clip.place)
            ToolSheet(s.rotate, onCancel, onDone, toggle = s.applyAll, on = phone.all, onToggle = phone.onAll) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    fun turn(by: Int) { quarter = signed(step + by); change(now.copy(rotate = signed(now.rotate + by))) }
                    Turn(s.prop(Prop.PHONE_ROT_LEFT), false, Modifier.weight(1f), { turnMark(left = true) }) { turn(-90) }
                    Turn(s.prop(Prop.PHONE_ROT_RIGHT), false, Modifier.weight(1f), { turnMark(left = false) }) { turn(90) }
                    Turn(s.prop(Prop.PHONE_FLIP_H), place.flipX, Modifier.weight(1f), { flipMark(across = true) }) { change(now.copy(place = Place.parse(now.place).let { it.copy(flipX = !it.flipX) }.write())) }
                    Turn(s.prop(Prop.PHONE_FLIP_V), place.flipY, Modifier.weight(1f), { flipMark(across = false) }) { change(now.copy(place = Place.parse(now.place).let { it.copy(flipY = !it.flipY) }.write())) }
                }
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
                    Text(s.prop(Prop.PHONE_ANGLE), color = Mo.Sub, fontSize = 12.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            SheetSlider((fine + 45) / 90f, { part -> val v = (part * 90 - 45).roundToInt().let { if (abs(it) <= 1) 0 else it }; change(now.copy(rotate = signed(step + v))) },
                                Modifier.fillMaxWidth().watchTouch { sliding = it }, ticks = 30, from = .5f)
                            SheetMarks(listOf(0f to "-45°", .5f to "0°", 1f to "+45°"))
                        }
                        Text("$fine°", Modifier.padding(start = 8.dp).widthIn(min = 48.dp).border(1.dp, Color(0xFF3A3A44), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 8.dp),
                            color = Mo.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1)
                    }
                }
                Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    SheetPill(s.prop(Prop.PHONE_AUTO_LEVEL), phone.onLevel, on = false)
                    Spacer(Modifier.weight(1f))
                    SheetPill("↺  " + s.reset, { quarter = 0; change(now.copy(rotate = 0, zoom = 1.0, panX = 0.5, panY = 0.5, place = Place.parse(now.place).copy(flipX = false, flipY = false).write())) })
                }
            }
        } else {
        Text(if (cropping) s.crop else s.rotate, Modifier.fillMaxWidth().padding(top = 8.dp), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        if (!cropping) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 32.dp).watchTouch { sliding = it }) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AngleBar((angle + 180) / 360f, from = .5f, label = angle.takeIf { it != 0 }?.toString(), Modifier.fillMaxWidth()) { part ->
                    val v = (part * 360 - 180).roundToInt().let { if (abs(it) <= 3) 0 else it }
                    change(now.copy(rotate = v))
                }
            }
        }
        // 90° ulti ghadi
        Box(Modifier.align(Alignment.CenterHorizontally).padding(vertical = 10.dp).size(56.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF3F3F3F))
            .clickable(interactionSource = null, indication = null) { change(now.copy(rotate = signed(now.rotate - 90))) }, contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(26.dp)) {
                val w = size.width; val line = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
                drawPath(Path().apply { moveTo(w * .5f, w * .45f); lineTo(w * .76f, w * .71f); lineTo(w * .5f, w * .97f); lineTo(w * .24f, w * .71f); close() }, Color.White, style = line)
                drawArc(Color.White, 200f, 140f, false, Offset(w * .14f, w * .1f), androidx.compose.ui.geometry.Size(w * .72f, w * .6f), style = line)
                drawPath(Path().apply { moveTo(w * .12f, w * .04f); lineTo(w * .15f, w * .32f); lineTo(w * .43f, w * .27f) }, Color.White, style = line)
            }
        }
        } else Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            if (changed) FootButton(s.reset, Color.Transparent, Color.White) { onChange(clip.copy(rotate = if (cropping) clip.rotate else 0, zoom = 1.0, panX = 0.5, panY = 0.5)) }
            else Spacer(Modifier)
            FootButton(s.done, Color.White, Color.Black, onDone)
        }
        }
    }
}

/** Sheet ka ek bada button: nishan upar, naam neeche. */
@Composable
private fun Turn(name: String, on: Boolean, modifier: Modifier, mark: DrawScope.() -> Unit, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(modifier.clip(shape).background(if (on) Mo.Pick.copy(alpha = .14f) else Color(0xFF26262E)).border(1.5.dp, if (on) Mo.Pick else Color.Transparent, shape)
        .clickable(onClick = onClick).padding(horizontal = 2.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.size(22.dp), mark)
        Text(name, color = if (on) Mo.Pick else Color.White, fontSize = 10.sp, maxLines = 1)
    }
}

private fun DrawScope.turnMark(left: Boolean) {
    val line = Stroke(2.dp.toPx(), cap = StrokeCap.Round); val w = size.width
    scale(if (left) 1f else -1f, 1f, center) {
        drawArc(Color.White, -90f, 300f, false, Offset(w * .14f, w * .18f), androidx.compose.ui.geometry.Size(w * .72f, w * .72f), style = line)
        drawPath(Path().apply { moveTo(w * .66f, w * .02f); lineTo(w * .48f, w * .19f); lineTo(w * .66f, w * .36f) }, Color.White, style = line)
    }
}

private fun DrawScope.flipMark(across: Boolean) {
    val line = 2.dp.toPx(); val w = size.width
    rotate(if (across) 0f else 90f, center) {
        drawLine(Color.White, Offset(w / 2, 0f), Offset(w / 2, w), line, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 3.dp.toPx())))
        drawPath(Path().apply { moveTo(w * .36f, w * .2f); lineTo(w * .36f, w * .8f); lineTo(w * .04f, w * .8f); close() }, Color.White)
        drawPath(Path().apply { moveTo(w * .64f, w * .2f); lineTo(w * .64f, w * .8f); lineTo(w * .96f, w * .8f); close() }, Color.White, style = Stroke(line))
    }
}

/** Preview ke beech wala frame (PreviewPane ki tarah fit). */
private fun stageSize(width: Float, height: Float, format: String): Pair<Float, Float> {
    val ratio = if (format == "16:9") 16f / 9f else 9f / 16f
    return if (width / height > ratio) height * ratio to height else width to width / ratio
}

/** Patli patti: [from] se ghundi tak ujli, ghundi ke upar [label]. */
@Composable
private fun AngleBar(part: Float, from: Float, label: String?, modifier: Modifier, onChange: (Float) -> Unit) {
    val change by rememberUpdatedState(onChange)
    BoxWithConstraints(modifier.height(52.dp)) {
        val knob = 9.dp
        if (label != null) Text(label, Modifier.offset(x = (maxWidth - knob * 2) * part + knob - 20.dp).width(40.dp), color = Color.White, fontSize = 13.sp, textAlign = TextAlign.Center)
        Canvas(Modifier.fillMaxSize()
            .pointerInput(Unit) { val k = 9.dp.toPx(); detectTapGestures { change(((it.x - k) / (size.width - 2 * k)).coerceIn(0f, 1f)) } }
            .pointerInput(Unit) { val k = 9.dp.toPx(); detectHorizontalDragGestures { move, _ -> move.consume(); change(((move.position.x - k) / (size.width - 2 * k)).coerceIn(0f, 1f)) } }) {
            val k = knob.toPx(); val y = size.height / 2 + 6.dp.toPx(); val w = size.width - 2 * k
            drawLine(Color(0xFF5F5F5F), Offset(k, y), Offset(k + w, y), 4.dp.toPx(), StrokeCap.Round)
            drawLine(Color.White, Offset(k + w * from, y), Offset(k + w * part, y), 4.dp.toPx(), if (from == 0f) StrokeCap.Round else StrokeCap.Butt)
            drawCircle(Color.White, k, Offset(k + w * part, y))
        }
    }
}

@Composable
private fun FootButton(text: String, back: Color, ink: Color, onClick: () -> Unit) =
    Text(text, Modifier.clip(RoundedCornerShape(24.dp)).background(back).clickable(interactionSource = null, indication = null, onClick = onClick).padding(horizontal = 18.dp, vertical = 10.dp),
        color = ink, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
