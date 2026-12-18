package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Player par rang chunna: ek ungli se khincho, chhalla apni jagah se sarakta hai aur us jagah ka rang dikhata hai. `frame` = abhi ka asli frame; `ratio` = player ka frame (chaudai/unchai).
 */
@Composable
internal fun PreviewDropper(frame: ImageBitmap?, ratio: Float, hint: String, onColor: (String) -> Unit, modifier: Modifier = Modifier) {
    var box by remember { mutableStateOf(IntSize(1, 1)) }
    var ring by remember { mutableStateOf<Offset?>(null) }   // chhalla jahan hai wahin rehta hai; ungli sirf use khiskati hai
    var picked by remember { mutableStateOf(Color.White) }
    val current by rememberUpdatedState(frame)
    fun pickAt(screen: Offset) {
        val image = current ?: return
        ring = screen
        val local = screen
        // Fit: tasveer dabbe me beech me
        val fit = minOf(box.width.toFloat() / image.width, box.height.toFloat() / image.height)
        val px = ((local.x - (box.width - image.width * fit) / 2) / fit).toInt()
        val py = ((local.y - (box.height - image.height * fit) / 2) / fit).toInt()
        if (px !in 0 until image.width || py !in 0 until image.height) return
        val one = IntArray(1); image.readPixels(one, px, py, 1, 1)
        val rgb = one[0] and 0xFFFFFF
        picked = Color(0xFF000000.toInt() or rgb)
        onColor("#" + rgb.toString(16).padStart(6, '0').uppercase())
    }
    // shuru me chhalla beech me, us jagah ka rang pehle hi chun lo
    LaunchedEffect(frame != null, box) { if (ring == null && frame != null && box.width > 1) pickAt(Offset(box.width / 2f, box.height / 2f)) }
    Box(modifier.background(Color(0xFF0E0F11)).clipToBounds().onSizeChanged { box = it }.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown()
            var multi = false
            do {
                val event = awaitPointerEvent()
                val pressed = event.changes.filter { it.pressed }
                if (pressed.size >= 2) {
                    multi = true   // do ungli: kuch nahi (zoom hata diya)
                    event.changes.forEach { it.consume() }
                } else if (!multi && pressed.size == 1) {
                    // ungli jahan bhi rakho, chhalla apni jagah se hi ungli ke saath-saath khiskta hai
                    val move = pressed[0].positionChange()
                    val now = ring ?: Offset(box.width / 2f, box.height / 2f)
                    pickAt(Offset((now.x + move.x).coerceIn(0f, box.width.toFloat()), (now.y + move.y).coerceIn(0f, box.height.toFloat())))
                    pressed[0].consume()
                }
            } while (event.changes.any { it.pressed })
        }
    }, contentAlignment = Alignment.Center) {
        if (frame != null) Image(frame, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        ring?.let { at ->
            Canvas(Modifier.fillMaxSize()) {
                val r = 34.dp.toPx()
                drawCircle(picked, r, at, style = Stroke(12.dp.toPx()))
                drawCircle(Color.White, r + 6.dp.toPx(), at, style = Stroke(1.dp.toPx()))   // bahar ki safed seema
                drawCircle(Color.White, r - 6.dp.toPx(), at, style = Stroke(1.dp.toPx()))   // andar ki safed seema
                drawCircle(picked, 6.dp.toPx(), at)                                          // beech ka bindu: chuna hua rang
                drawCircle(Color.White, 6.dp.toPx(), at, style = Stroke(1.dp.toPx()))
            }
        }
        if (hint.isNotEmpty()) Text(hint, Modifier.align(Alignment.TopCenter).padding(top = 14.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xCC1B1D20)).padding(horizontal = 14.dp, vertical = 7.dp),
            color = Color.White, fontSize = 12.sp)
    }
}
