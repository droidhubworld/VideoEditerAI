package org.droidhubworld.timeline.ui.desktop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.ui.Ed

/** Mouse se rang chunna: cursor par bada karke dikhane wala gola aur hex; click = chun lo. */
@Composable
internal fun DeskDropper(frame: ImageBitmap?, hint: String, onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    var box by remember { mutableStateOf(IntSize(1, 1)) }
    var at by remember { mutableStateOf<Offset?>(null) }
    val image by rememberUpdatedState(frame)
    val done by rememberUpdatedState(onPick)
    /** Screen ki jagah -> tasveer ka pixel (Fit: beech me). */
    fun pixel(p: Offset): IntOffset? {
        val b = image ?: return null
        val fit = minOf(box.width.toFloat() / b.width, box.height.toFloat() / b.height)
        val x = ((p.x - (box.width - b.width * fit) / 2) / fit).toInt()
        val y = ((p.y - (box.height - b.height * fit) / 2) / fit).toInt()
        return if (x in 0 until b.width && y in 0 until b.height) IntOffset(x, y) else null
    }
    fun hexAt(p: IntOffset): String {
        val one = IntArray(1); image!!.readPixels(one, p.x, p.y, 1, 1)
        return "#" + (one[0] and 0xFFFFFF).toString(16).padStart(6, '0').uppercase()
    }
    Box(modifier.background(Color(0xFF0E0F11)).clipToBounds().onSizeChanged { box = it }.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                val p = event.changes.firstOrNull()?.position ?: continue
                if (event.type == PointerEventType.Exit) at = null else at = p
                if (event.type == PointerEventType.Press) { event.changes.forEach { it.consume() }; pixel(p)?.let { done(hexAt(it)) } }
            }
        }
    }, contentAlignment = Alignment.Center) {
        if (frame != null) Image(frame, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        val p = at
        val px = p?.let(::pixel)
        if (p != null && px != null && frame != null) {
            val hex = hexAt(px)
            Canvas(Modifier.fillMaxSize()) {
                val r = 48.dp.toPx()
                val circle = Path().apply { addOval(androidx.compose.ui.geometry.Rect(p, r)) }
                clipPath(circle) {
                    val around = 6   // itne pixel har taraf
                    val cell = 2 * r / (2 * around + 1)
                    drawRect(Color.Black, p - Offset(r, r), Size(2 * r, 2 * r))
                    drawImage(frame, IntOffset((px.x - around).coerceAtLeast(0), (px.y - around).coerceAtLeast(0)), IntSize(minOf(2 * around + 1, frame.width), minOf(2 * around + 1, frame.height)),
                        IntOffset((p.x - r).toInt(), (p.y - r).toInt()), IntSize((2 * r).toInt(), (2 * r).toInt()), filterQuality = FilterQuality.None)
                    drawRect(Color.White, p - Offset(cell / 2, cell / 2), Size(cell, cell), style = Stroke(1.5.dp.toPx()))
                }
                drawCircle(Color.White, r, p, style = Stroke(3.dp.toPx()))
                drawCircle(Color(0xFF000000 or hex.drop(1).toLong(16)), r + 7.dp.toPx(), p, style = Stroke(9.dp.toPx()))
            }
            Text(hex, Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp).clip(org.droidhubworld.timeline.ui.desktop.inspector.BOX).background(Color(0xDD1B1D20)).padding(horizontal = 10.dp, vertical = 5.dp), color = Color.White, fontSize = 12.sp)
        }
        Text(hint, Modifier.align(Alignment.TopCenter).padding(top = 10.dp).clip(org.droidhubworld.timeline.ui.desktop.inspector.BOX).background(Color(0xCC1B1D20)).padding(horizontal = 12.dp, vertical = 6.dp), color = Ed.Text, fontSize = 11.sp)
    }
}
