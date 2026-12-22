package org.droidhubworld.timeline.ui.desktop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.ui.Ed
import org.droidhubworld.timeline.ui.timecode
import kotlin.math.atan2
import kotlin.math.roundToInt

/** Preview ki tasveer file / clipboard me: desktop app (`main.kt`) ye dono bharta hai. */
object DeskShot {
    /** Bani file ka raasta; null = nahi bani. */
    var save: ((ImageBitmap) -> String?)? = null
    var copy: ((ImageBitmap) -> Boolean)? = null
    /** Raaste wali disk me khali bytes. */
    var freeSpace: ((String) -> Long?)? = null
    /** Lakeer khinchne wala cursor (sirf desktop app deta hai). */
    var resize: ((across: Boolean) -> PointerIcon)? = null
    /** Preview ka abhi ka frame (`PreviewPane` bharta hai). */
    internal var layer: GraphicsLayer? = null
}

/**
 * Seek patti: khincho = waha jao; mouse rakho = us pal ki chhoti tasveer aur samay (`thumb`); I / O nishaan ke beech peela hissa.
 */
@Composable
internal fun SeekBar(time: Double, total: Double, onSeek: (Double) -> Unit, thumb: @Composable (Double) -> Unit, modifier: Modifier = Modifier) {
    var width by remember { mutableStateOf(1) }
    var hover by remember { mutableStateOf<Float?>(null) }
    val seek by rememberUpdatedState(onSeek)
    val length by rememberUpdatedState(maxOf(0.1, total))
    fun at(x: Float) = (x / width).coerceIn(0f, 1f) * length
    Box(modifier.height(22.dp).onSizeChanged { width = it.width.coerceAtLeast(1) }.pointerHoverIcon(PointerIcon.Hand).pointerInput(Unit) {
        awaitPointerEventScope {
            var down = false
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull() ?: continue
                val x = change.position.x
                when (event.type) {
                    PointerEventType.Press -> { down = true; seek(at(x)) }
                    PointerEventType.Release -> down = false
                    PointerEventType.Exit -> { hover = null; continue }
                    else -> if (down) seek(at(x))
                }
                if (down) change.consume()
                hover = x
            }
        }
    }) {
        Canvas(Modifier.fillMaxSize()) {
            val y = size.height / 2
            val bar = 3.dp.toPx()
            fun x(t: Double) = (t / length).toFloat().coerceIn(0f, 1f) * size.width
            drawRect(Ed.Line, Offset(0f, y - bar / 2), Size(size.width, bar))
            drawRect(Ed.Text, Offset(0f, y - bar / 2), Size(x(time), bar))
            val from = DeskLayout.markIn
            val to = DeskLayout.markOut
            if (from != null || to != null) {
                val a = x(from ?: 0.0); val b = x(to ?: length)
                drawRect(Ed.Accent.copy(alpha = 0.35f), Offset(a, y - 5.dp.toPx()), Size(maxOf(0f, b - a), 10.dp.toPx()))
                for ((v, side) in listOf(a to 1f, b to -1f)) {
                    drawRect(Ed.Accent, Offset(if (side > 0) v else v - 2.dp.toPx(), y - 7.dp.toPx()), Size(2.dp.toPx(), 14.dp.toPx()))
                    for (dy in listOf(-7.dp.toPx(), 5.dp.toPx())) drawRect(Ed.Accent, Offset(if (side > 0) v else v - 5.dp.toPx(), y + dy), Size(5.dp.toPx(), 2.dp.toPx()))
                }
            }
            drawCircle(Ed.Text, 6.dp.toPx(), Offset(x(time), y))
        }
        hover?.let { x ->
            val d = LocalDensity.current.density
            val w = 132 * d
            Column(Modifier.offset { IntOffset((x - w / 2).coerceIn(0f, maxOf(0f, width - w)).roundToInt(), (-104 * d).roundToInt()) }.requiredSize(132.dp, 100.dp)
                .clip(RoundedCornerShape(7.dp)).background(Ed.Field).border(1.dp, Ed.Line, RoundedCornerShape(7.dp)).padding(3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().weight(1f).clipToBounds(), contentAlignment = Alignment.Center) { thumb(at(x)) }
                Text(timecode(at(x)), color = Ed.Text, fontSize = 10.sp)
            }
        }
    }
}

/** Preview par chuni clip ko ghumane ka gola (frame ke andar upar). 0 / 90 / 180 / 270 par chipakta hai. `degrees` = abhi ka ghumav. */
@Composable
internal fun BoxScope.RotateHandle(degrees: Int, onStart: () -> Unit, onTurn: (Int) -> Unit) {
    val begin by rememberUpdatedState(onStart)
    val turn by rememberUpdatedState(onTurn)
    val now by rememberUpdatedState(degrees)
    var active by remember { mutableStateOf(false) }
    BoxWithConstraints(Modifier.matchParentSize(), contentAlignment = Alignment.TopCenter) {
        val d = LocalDensity.current.density
        val half = constraints.maxHeight / 2f
        val y = 26 * d   // gole ka beech, upar se
        Box(Modifier.offset(y = 17.dp).size(18.dp).clip(CircleShape).background(Ed.Accent).border(2.dp, Color.Black, CircleShape).pointerHoverIcon(PointerIcon.Hand).pointerInput(half) {
            var point = Offset.Zero
            var from = 0.0
            var start = 0
            fun angle(p: Offset) = atan2(p.x.toDouble(), -p.y.toDouble()) * 180 / kotlin.math.PI
            detectDragGestures(onDragStart = { point = Offset(0f, y - half) + (it - Offset(size.width / 2f, size.height / 2f)); from = angle(point); start = now; active = true; begin() },
                onDragEnd = { active = false }, onDragCancel = { active = false }) { change, delta ->
                change.consume(); point += delta
                var v = ((start + angle(point) - from).roundToInt() % 360 + 360) % 360
                for (snap in listOf(0, 90, 180, 270, 360)) if (kotlin.math.abs(v - snap) <= 3) v = snap % 360
                turn(v)
            }
        })
        if (active) Text("$degrees°", Modifier.offset(y = 40.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xCC1B1D20)).padding(horizontal = 7.dp, vertical = 2.dp), color = Ed.Text, fontSize = 11.sp)
    }
}

/** Do panel ke beech ki lakeer: khinch kar chaudai / unchai. `across` = upar-neeche wali (timeline ki). */
@Composable
internal fun Splitter(across: Boolean, onDrag: (Float) -> Unit, onDone: () -> Unit) {
    val drag by rememberUpdatedState(onDrag)
    val done by rememberUpdatedState(onDone)
    var hot by remember { mutableStateOf(false) }
    Box((if (across) Modifier.fillMaxWidth().height(6.dp) else Modifier.fillMaxHeight().width(6.dp))
        .pointerHoverIcon(DeskShot.resize?.invoke(across) ?: PointerIcon.Hand)
        .pointerInput(across) { awaitPointerEventScope { while (true) when (awaitPointerEvent().type) { PointerEventType.Enter -> hot = true; PointerEventType.Exit -> hot = false } } }
        .pointerInput(across) { detectDragGestures(onDragEnd = { done() }) { change, delta -> change.consume(); drag((if (across) delta.y else delta.x) / density) } },
        contentAlignment = Alignment.Center) {
        if (hot) Box((if (across) Modifier.size(36.dp, 3.dp) else Modifier.size(3.dp, 36.dp)).clip(RoundedCornerShape(2.dp)).background(Ed.Accent))
    }
}
