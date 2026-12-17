package org.droidhubworld.timeline.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.*
import kotlin.math.roundToInt

/** Tasveer frame me kahan (export wala hi hisaab). */
private fun place(o: Overlay, picture: ImageBitmap, frame: Size): Rect {
    val w = (o.width * frame.width).toFloat()
    val h = w * picture.height / picture.width
    val left = (o.x * frame.width).toFloat() - w / 2
    val top = (o.y * frame.height).toFloat() - h / 2
    return Rect(left, top, left + w, top + h)
}

/**
 * Is pal ki overlay tasveerein. Dabao = chuno; chuni tasveer ko ungli se khiskao, do ungli se chhota-bada karo.
 * `onChange` null = sirf dikhana.
 */
@Composable
internal fun OverlayLayer(
    host: TimelineHost, timeline: Timeline, time: Double, selected: Int,
    onPick: ((Int) -> Unit)?, onChange: ((Int, Overlay) -> Unit)?, modifier: Modifier = Modifier,
) {
    var moving by remember { mutableStateOf<Overlay?>(null) }   // ungli chalte waqt wala roop
    val shown = timeline.overlays.mapIndexed { i, o ->
        val now = if (i == selected) moving ?: o else o
        Triple(i, now, rememberOverlayPicture(host, timeline, o.source))
    }.filter { !it.second.hidden && it.second.shows(time) && it.third != null }.sortedBy { it.second.lane }
    val latest by rememberUpdatedState(shown)
    val chosen by rememberUpdatedState(selected)
    val pick by rememberUpdatedState(onPick)
    val change by rememberUpdatedState(onChange)

    Canvas(if (onChange == null) modifier else modifier.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val frame = Size(size.width.toFloat(), size.height.toFloat())
            var travelled = 0f
            var overlay = latest.firstOrNull { it.first == chosen }?.second
            var moved = false
            while (true) {
                val event = awaitPointerEvent()
                if (event.changes.none { it.pressed }) break
                val pan = event.calculatePan()
                val zoom = event.calculateZoom()
                travelled += pan.getDistance()
                val o = overlay
                if (o != null && (moved || travelled > viewConfiguration.touchSlop || zoom != 1f)) {
                    moved = true
                    overlay = o.copy(x = (o.x + pan.x / frame.width).coerceIn(0.0, 1.0), y = (o.y + pan.y / frame.height).coerceIn(0.0, 1.0),
                        width = (o.width * zoom).coerceIn(0.08, 2.0))
                    moving = overlay
                    event.changes.forEach { it.consume() }
                }
            }
            if (moved) overlay?.let { change?.invoke(chosen, it) }
            else if (travelled <= viewConfiguration.touchSlop) {
                pick?.invoke(latest.lastOrNull { place(it.second, it.third!!, frame).contains(down.position) }?.first ?: -1)
            }
            moving = null
        }
    }) {
        shown.forEach { (i, o, picture) ->
            val r = place(o, picture!!, size)
            drawPicture(picture, Stickers.isSticker(o.source), Stickers.frameAt(time - o.start), r.left.roundToInt(), r.top.roundToInt(), r.width.roundToInt(), r.height.roundToInt())
            if (i == selected) drawRect(Color(0xFFFBC02D), Offset(r.left, r.top), Size(r.width, r.height), style = Stroke(2.dp.toPx()))
        }
    }
}
