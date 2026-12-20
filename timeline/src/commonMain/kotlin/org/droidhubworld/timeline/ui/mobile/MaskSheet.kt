package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.model.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val BACK = Color(0xFF191D20)
private val TILE = Color(0xFF262B2F)
private val GUIDE = Color(0xFF5FE0C0)

/** Mask: aakar chuno; khiskana, naap aur ghumana video par ungli se (`MaskGuide`). */
@Composable
internal fun MaskSheet(mask: String, onMask: (String) -> Unit, onCancel: () -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier) {
    BlockOutsideDismiss()   // mask preview par khinchte hain
    val s = LocalEditorLabels.current
    val now = Mask.parse(mask)
    val names = s.maskNames.split(',')
    Column(modifier.fillMaxWidth().background(BACK).padding(horizontal = 14.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            SheetMark(true, Modifier, onCancel)
            Text(s.maskTitle, Modifier.weight(1f), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            SheetMark(false, Modifier, onDone)
        }
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            (listOf("") + Mask.SHAPES).withIndex().chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { (i, id) ->
                        val on = id == (now?.shape ?: "")
                        Column(Modifier.weight(1f).clickable(interactionSource = null, indication = null) {
                            onMask(if (id.isEmpty()) "" else Mask.start(id).copy(reverse = now?.reverse ?: false, feather = now?.feather ?: 0.0).write())
                        }, horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(12.dp)).background(TILE)
                                .border(if (on) 2.dp else 0.dp, if (on) Color.White else Color.Transparent, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                                Canvas(Modifier.size(32.dp).clipToBounds()) {
                                    val color = Color(0xFFCFD3D6); val line = 2.dp.toPx()
                                    if (id.isEmpty()) {
                                        drawCircle(color, size.minDimension * .4f, style = Stroke(line))
                                        drawLine(color, Offset(size.width * .25f, size.height * .25f), Offset(size.width * .75f, size.height * .75f), line)
                                    } else {
                                        val shape = Mask(id, w = .9, h = if (id == "mirror") .45 else .9).points(size.width.toDouble(), size.height.toDouble())
                                        drawPath(pathOf(shape.map { Offset(it.first.toFloat(), it.second.toFloat()) }), color, style = Stroke(line))
                                    }
                                }
                            }
                            Text(names.getOrElse(i) { id }, color = if (on) Color.White else Color(0xFF7D8388), fontSize = 11.sp, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        if (now != null) Box(Modifier.padding(bottom = 8.dp).clip(RoundedCornerShape(10.dp)).border(1.dp, Color(0xFF3A4045), RoundedCornerShape(10.dp))
            .clickable { onMask(now.copy(reverse = !now.reverse).write()) }.padding(horizontal = 14.dp, vertical = 8.dp)) {
            Text("▷|◁  " + s.reversal, color = if (now.reverse) GUIDE else Color.White, fontSize = 13.sp)
        }
    }
}

private fun pathOf(points: List<Offset>) = Path().apply {
    points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
    close()
}

/**
 * Preview ke upar: mask ki rekhayein. Khincho = khiskao, do ungli = naap / ghumav, neeche wala gol button = naram kinara.
 * `media` = tasveer frame ke andar kahan hai (frame ka chaudai, unchai dekar).
 */
@Composable
internal fun MaskGuide(mask: String, format: String, media: (Float, Float) -> Rect, onMask: (String) -> Unit, modifier: Modifier = Modifier) {
    val now = Mask.parse(mask) ?: return
    val latest by rememberUpdatedState(now)
    val change by rememberUpdatedState(onMask)
    val place by rememberUpdatedState(media)
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.aspectRatio(if (format == "16:9") 16f / 9f else 9f / 16f).clipToBounds().pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val rect = place(size.width.toFloat(), size.height.toFloat())
                var m = latest
                val handle = handleAt(m, rect)
                val soften = (down.position - handle).getDistance() < 28.dp.toPx()
                while (true) {
                    val event = awaitPointerEvent()
                    if (event.changes.none { it.pressed }) break
                    val pan = event.calculatePan()
                    m = if (soften) m.copy(feather = (m.feather + pan.y / (rect.height * .25f)).coerceIn(0.0, 1.0))
                    else {
                        val zoom = event.calculateZoom()
                        m.copy(x = (m.x + pan.x / rect.width).coerceIn(0.0, 1.0), y = (m.y + pan.y / rect.height).coerceIn(0.0, 1.0),
                            w = (m.w * zoom).coerceIn(0.05, 3.0), h = (m.h * zoom).coerceIn(0.05, 3.0), turn = m.turn + event.calculateRotation())
                    }
                    change(m.write())
                    event.changes.forEach { it.consume() }
                }
            }
        }) {
            val rect = media(size.width, size.height)
            val points = now.points(rect.width.toDouble(), rect.height.toDouble()).map { Offset(rect.left + it.first.toFloat(), rect.top + it.second.toFloat()) }
            drawPath(pathOf(points), GUIDE, style = Stroke(1.5.dp.toPx()))
            drawCircle(GUIDE, 8.dp.toPx(), Offset(rect.left + (now.x * rect.width).toFloat(), rect.top + (now.y * rect.height).toFloat()), style = Stroke(2.dp.toPx()))
            val handle = handleAt(now, rect)
            drawCircle(Color.White, 12.dp.toPx(), handle)
            val d = 5.dp.toPx()
            listOf(-d * .55f, d * .45f).forEach { dy ->
                val c = handle + Offset(0f, dy)
                drawLine(Color(0xFF33383D), c + Offset(-d, -d * .4f), c + Offset(0f, d * .4f), 2.dp.toPx())
                drawLine(Color(0xFF33383D), c + Offset(0f, d * .4f), c + Offset(d, -d * .4f), 2.dp.toPx())
            }
        }
    }
}

/** Naram kinare wala button: aakar ke neeche (ghumav ke saath). */
private fun handleAt(m: Mask, rect: Rect): Offset {
    val half = if (m.shape == "line") 0f else (m.h * minOf(rect.width, rect.height) / 2).toFloat()
    val d = half + 70f + (m.feather * rect.height * .08f).toFloat()
    val a = m.turn * PI / 180
    return Offset(rect.left + (m.x * rect.width).toFloat() - (d * sin(a)).toFloat(), rect.top + (m.y * rect.height).toFloat() + (d * cos(a)).toFloat())
}

/** Keyframe wali tasveer ko preview par khinchne / chutki se badalne ke liye (badlav isi pal ke keyframe me). */
@Composable
internal fun KeyDrag(format: String, onStart: () -> Unit, onDrag: (dx: Float, dy: Float, zoom: Float, turn: Float) -> Unit, modifier: Modifier = Modifier, onEnd: () -> Unit = {}) {
    val end by rememberUpdatedState(onEnd)
    val start by rememberUpdatedState(onStart)
    val move by rememberUpdatedState(onDrag)
    Box(modifier, contentAlignment = Alignment.Center) {
        Box(Modifier.aspectRatio(if (format == "16:9") 16f / 9f else 9f / 16f).pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown()
                var moved = false
                var travelled = 0f
                while (true) {
                    val event = awaitPointerEvent()
                    if (event.changes.none { it.pressed }) break
                    val pan = event.calculatePan(); val zoom = event.calculateZoom(); val turn = event.calculateRotation()
                    travelled += pan.getDistance()
                    if (!moved && travelled <= viewConfiguration.touchSlop && zoom == 1f) continue
                    if (!moved) { moved = true; start() }
                    move(pan.x / size.width, pan.y / size.height, zoom, turn)
                    event.changes.forEach { it.consume() }
                }
                end()
            }
        })
    }
}
