package org.droidhubworld.timeline.ui.mobile

import org.droidhubworld.timeline.ui.CloseCircle
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.model.Loudness
import org.droidhubworld.timeline.host.LocalEditorLabels
import kotlin.math.roundToInt

private val BACK = Color(0xFF191D20)

/** Volume: scale khiskao (0–200%), Fade In / Out, sab par, chup. Badlav turant; ✕ wapas, ✓ rakho. */
@Composable
internal fun VolumeSheet(
    volume: Double, fadeIn: Double, fadeOut: Double, all: Boolean, onAll: (Boolean) -> Unit,
    onChange: (Double, Double, Double) -> Unit, onCancel: () -> Unit, onDone: () -> Unit,
) {
    val s = LocalEditorLabels.current
    var before by remember { mutableStateOf(1.0) }   // Mute hataane par yahi aawaz
    Column(Modifier.fillMaxWidth().background(BACK).padding(horizontal = 16.dp)) {
        Box(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            SheetMark(true, Modifier.align(Alignment.CenterStart), onCancel)
            Text(s.volume, Modifier.align(Alignment.Center), color = Color.White, fontSize = 16.sp)
            SheetMark(false, Modifier.align(Alignment.CenterEnd), onDone)
        }
        Text(s.volume, color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
        Ruler((volume * 100).roundToInt(), 0, (Loudness.MAX * 100).toInt(), 6f, { "$it" }, { it % 10 == 0 }) { onChange(it / 100.0, fadeIn, fadeOut) }
        Fade(s.fadeIn, fadeIn) { onChange(volume, it, fadeOut) }
        Fade(s.fadeOut, fadeOut) { onChange(volume, fadeIn, it) }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Chip({ onAll(!all) }) {
                Canvas(Modifier.size(16.dp)) {
                    drawRoundRect(Color.White, cornerRadius = CornerRadius(4.dp.toPx()), style = Stroke(1.5.dp.toPx()))
                    if (all) drawRoundRect(Color.White, Offset(size.width * .22f, size.height * .22f), Size(size.width * .56f, size.height * .56f), CornerRadius(2.dp.toPx()))
                }
                Text(s.applyAll, color = Color.White, fontSize = 12.sp, maxLines = 1)
            }
            Spacer(Modifier.weight(1f))
            val muted = volume == 0.0
            Chip({ if (muted) onChange(before, fadeIn, fadeOut) else { before = volume; onChange(0.0, fadeIn, fadeOut) } }, muted) {
                Canvas(Modifier.size(15.dp)) {
                    val tint = if (muted) Color.Black else Color.White
                    val w = size.width; val h = size.height
                    drawPath(Path().apply { moveTo(0f, h * .35f); lineTo(w * .22f, h * .35f); lineTo(w * .55f, h * .08f); lineTo(w * .55f, h * .92f); lineTo(w * .22f, h * .65f); lineTo(0f, h * .65f); close() }, tint)
                    if (muted) drawLine(tint, Offset(w * .65f, h * .32f), Offset(w, h * .68f), 1.6.dp.toPx()).also { drawLine(tint, Offset(w, h * .32f), Offset(w * .65f, h * .68f), 1.6.dp.toPx()) }
                    else drawArc(tint, -55f, 110f, false, Offset(w * .3f, h * .2f), Size(w * .6f, h * .6f), style = Stroke(1.6.dp.toPx()))
                }
                Text(s.mute, color = if (muted) Color.Black else Color.White, fontSize = 12.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun Chip(onClick: () -> Unit, filled: Boolean = false, content: @Composable RowScope.() -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Row(Modifier.clip(shape).background(if (filled) Color.White else Color.Transparent).border(1.dp, Color(0xFF454B50), shape)
        .clickable(interactionSource = null, indication = null, onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), content = content)
}

/** Beech ki lakeer pakki, scale uske neeche khisakta hai. */
@Composable
internal fun Ruler(value: Int, low: Int, top: Int, spacing: Float, name: (Int) -> String, major: (Int) -> Boolean, onValue: (Int) -> Unit) {
    val text = rememberTextMeasurer()
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onValue)
    val STEP = spacing.dp
    Canvas(Modifier.fillMaxWidth().height(46.dp).clipToBounds().pointerInput(Unit) {
        var at = 0f
        detectHorizontalDragGestures(onDragStart = { at = current.toFloat() }) { touch, dx ->
            touch.consume()
            at = (at - dx / STEP.toPx()).coerceIn(low.toFloat(), top.toFloat())
            at.roundToInt().let { if (it != current) change(it) }   // har pixel par nahi: khali edit preview ko dobara banate the
        }
    }.pointerInput(Unit) {
        detectTapGestures { (current + (it.x - size.width / 2) / STEP.toPx()).roundToInt().coerceIn(low, top).let { v -> if (v != current) change(v) } }
    }) {
        val step = STEP.toPx()
        val middle = size.width / 2
        val half = (middle / step).toInt() + 1
        for (v in maxOf(low, value - half)..minOf(top, value + half)) {
            val x = middle + (v - value) * step
            val big = major(v)
            drawLine(if (big) Color.White else Color(0xFF6B7278), Offset(x, 28.dp.toPx()), Offset(x, 40.dp.toPx()), if (big) 1.5.dp.toPx() else 1.dp.toPx())
            if (big && kotlin.math.abs(x - middle) > 34.dp.toPx()) {
                val label = text.measure(name(v), TextStyle(color = Color(0xFF8A9096), fontSize = 11.sp))
                drawText(label, topLeft = Offset(x - label.size.width / 2, 6.dp.toPx()))
            }
        }
        val label = text.measure(name(value), TextStyle(color = Color.Black, fontSize = 12.sp))
        val wide = maxOf(40.dp.toPx(), label.size.width + 16.dp.toPx())
        drawRoundRect(Color.White, Offset(middle - wide / 2, 2.dp.toPx()), Size(wide, 22.dp.toPx()), CornerRadius(11.dp.toPx()))
        drawText(label, topLeft = Offset(middle - label.size.width / 2, 13.dp.toPx() - label.size.height / 2))
        drawLine(Color.White, Offset(middle, 25.dp.toPx()), Offset(middle, 44.dp.toPx()), 2.dp.toPx())
    }
}

@Composable
private fun Fade(name: String, seconds: Double, onSeconds: (Double) -> Unit) {
    val change by rememberUpdatedState(onSeconds)
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(name, color = Color.White, fontSize = 12.sp)
        Text("${(seconds * 10).roundToInt() / 10.0}s", color = Color(0xFFB4BABF), fontSize = 12.sp)
    }
    Canvas(Modifier.fillMaxWidth().height(28.dp).pointerInput(Unit) {
        fun at(x: Float) {
            val edge = 7.dp.toPx()
            change((((x - edge) / (size.width - edge * 2)).coerceIn(0f, 1f) * Loudness.MAX_FADE * 10).roundToInt() / 10.0)
        }
        detectDragGestures(onDragStart = { at(it.x) }) { touch, _ -> touch.consume(); at(touch.position.x) }
    }.pointerInput(Unit) {
        detectTapGestures { val edge = 7.dp.toPx(); change((((it.x - edge) / (size.width - edge * 2)).coerceIn(0f, 1f) * Loudness.MAX_FADE * 10).roundToInt() / 10.0) }
    }) {
        val edge = 7.dp.toPx()
        val y = size.height / 2
        val x = edge + (size.width - edge * 2) * (seconds / Loudness.MAX_FADE).toFloat().coerceIn(0f, 1f)
        drawLine(Color(0xFF3A4045), Offset(edge, y), Offset(size.width - edge, y), 2.dp.toPx())
        drawLine(Color.White, Offset(edge, y), Offset(x, y), 2.dp.toPx())
        drawCircle(BACK, 6.dp.toPx(), Offset(x, y))
        drawCircle(Color.White, 6.dp.toPx(), Offset(x, y), style = Stroke(2.dp.toPx()))
    }
}

@Composable
internal fun SheetMark(cross: Boolean, modifier: Modifier, onClick: () -> Unit) {
    if (cross) {
        RegisterDismiss(onClick)   // bahar dabane par yahi chalega
        return CloseCircle(onClick, modifier.padding(2.dp))
    }
    Canvas(modifier.size(36.dp).clickable(interactionSource = null, indication = null, onClick = onClick).padding(10.dp)) {
        val w = size.width; val h = size.height; val line = 2.dp.toPx()
        drawLine(Color.White, Offset(0f, h * .55f), Offset(w * .36f, h * .9f), line); drawLine(Color.White, Offset(w * .36f, h * .9f), Offset(w, h * .2f), line)
    }
}
