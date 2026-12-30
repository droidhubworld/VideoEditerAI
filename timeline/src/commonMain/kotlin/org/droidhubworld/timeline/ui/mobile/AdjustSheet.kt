package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.model.Adjust
import kotlin.math.abs
import kotlin.math.roundToInt

private val ITEM = 72.dp
private val GREY = Color(0xFF5F5F5F)
private val TRACKS = mapOf(
    "warmth" to listOf(Color(0xFF4A7BF0), Color.White, Color(0xFFE5B52E)),
    "tint" to listOf(Color(0xFF4FC83C), Color.White, Color(0xFFC333D6)),
    "blueTone" to listOf(Color.White, Color(0xFF9DB7F5), Color(0xFF4A7BF0)),
    "skinTone" to listOf(GREY, GREY), "sharpen" to listOf(GREY, GREY), "vignette" to listOf(GREY, GREY),
)

/** Adjust khulte hi kaun si cheez beech me ho; lagte hi khali. */
internal object AdjustAt { var id by mutableStateOf(""); /** Graphs / Color wheel khula: bada popup. */ var tall by mutableStateOf(false) }

/** Upar chizon ki sarakne wali qataar, neeche chuni hui ka slider (-100..100). */
@Composable
internal fun AdjustSheet(values: Map<String, Double>, all: Boolean, onValue: (String, Double) -> Unit, onAll: (Boolean) -> Unit, onDone: () -> Unit, ids: List<String> = Adjust.IDS) {
    val s = LocalEditorLabels.current
    SheetCard(s.adjust, all, onAll, onDone) { AdjustBody(values, onValue, ids) }
}

/** Chizon ki qataar, patti aur maan (card ke andar ka hissa). */
@Composable
internal fun ColumnScope.AdjustBody(values: Map<String, Double>, onValue: (String, Double) -> Unit, ids: List<String>) {
    val s = LocalEditorLabels.current
    // jo beech me ho wahi chuna hua
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val centre by remember { derivedStateOf {
        val info = list.layoutInfo
        val mid = (info.viewportStartOffset + info.viewportEndOffset) / 2
        info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - mid) }?.index ?: list.firstVisibleItemIndex
    } }
    val picked = ids[centre.coerceIn(ids.indices)]
    // kisi khaas cheez (Face retouch, Motion blur) ke button se khula ho to wahi beech me
    LaunchedEffect(AdjustAt.id) { val i = ids.indexOf(AdjustAt.id); if (i >= 0) { list.scrollToItem(i); AdjustAt.id = "" } }
    val value = ((values[picked] ?: 0.0) * 100).roundToInt()
    fun set(v: Int) = onValue(picked, v.coerceIn(if (picked in Adjust.ONE_SIDED) 0 else -100, 100) / 100.0)
        BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 6.dp, end = 8.dp, bottom = 2.dp).offset(x = (-4).dp)) {
            val side = maxOf(0.dp, (maxWidth - ITEM) / 2)   // pehli aur aakhri bhi beech tak aa sake
            LazyRow(state = list, flingBehavior = rememberSnapFlingBehavior(list), contentPadding = PaddingValues(horizontal = side), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                itemsIndexed(ids) { i, id ->
                    // click ka ripple nahi: dabane par bas beech me aa jata hai
                    Column(Modifier.width(ITEM).clickable(interactionSource = null, indication = null) { scope.launch { list.animateScrollToItem(i) } },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(52.dp).clip(CircleShape)
                            .background(if ((values[id] ?: 0.0) != 0.0) Color(0xFF4D4D4D) else Color.Transparent)
                            .border(if (id == picked) 1.5.dp else 0.dp, if (id == picked) Color.White else Color.Transparent, CircleShape), contentAlignment = Alignment.Center) {
                            Canvas(Modifier.size(24.dp)) { adjustIcon(id) }
                        }
                        Text(s.adjustNames.getOrElse(Adjust.IDS.indexOf(id)) { id }, color = Color.White, fontSize = 11.sp, maxLines = 1, textAlign = TextAlign.Center)
                    }
                }
            }
            // kinare dhundhle
            Canvas(Modifier.matchParentSize()) {
                val w = 36.dp.toPx()
                drawRect(Brush.horizontalGradient(listOf(Mo.Surface, Color.Transparent), 0f, w), size = Size(w, size.height))
                drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Mo.Surface), size.width - w, size.width), Offset(size.width - w, 0f), Size(w, size.height))
            }
        }
        key(picked) {
            val track = TRACKS[picked]
            if (track == null) Ruler(value, ::set) else Track(value, picked in Adjust.ONE_SIDED, track, ::set)
        }
        Text("$value", Modifier.align(Alignment.CenterHorizontally), color = Color.White, fontSize = 14.sp)
}

/** Beech ka nishan thehra rehta hai, patti khisakti hai; 0 se yahan tak ki lakeerein ujli. */
@Composable
private fun Ruler(value: Int, onChange: (Int) -> Unit) {
    val now by rememberUpdatedState(value)
    val change by rememberUpdatedState(onChange)
    Canvas(Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(52.dp).pointerInput(Unit) {
        var at = 0f   // khinchte waqt aadhe kadam bhi jude rahein
        detectHorizontalDragGestures(onDragStart = { at = now.toFloat() }) { move, dx ->
            move.consume(); at = (at - dx / 8.dp.toPx()).coerceIn(-100f, 100f); change(at.roundToInt())
        }
    }) {
        val step = 8.dp.toPx(); val middle = size.width / 2; val y = size.height / 2
        for (k in -100..100) {
            val x = middle + (k - value) * step
            if (x < 0f || x > size.width) continue
            val lit = k in minOf(0, value)..maxOf(0, value) && value != 0
            val half = (if (k % 10 == 0) 9.dp else 5.dp).toPx()
            drawLine(if (lit) Color.White else Color(0xFF8A8A8A), Offset(x, y - half), Offset(x, y + half), (if (lit) 2.dp else 1.dp).toPx())
        }
        drawLine(Color.White, Offset(middle, y - 12.dp.toPx()), Offset(middle, y + 12.dp.toPx()), 4.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
private fun Track(value: Int, oneSided: Boolean, colors: List<Color>, onChange: (Int) -> Unit) {
    val change by rememberUpdatedState(onChange)
    fun at(x: Float, width: Int, knob: Float) {
        val part = ((x - knob) / (width - 2 * knob)).coerceIn(0f, 1f)
        val v = if (oneSided) (part * 100).roundToInt() else (part * 200 - 100).roundToInt()
        change(if (abs(v) <= 3) 0 else v)   // 0 aasani se mile
    }
    Canvas(Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(52.dp)
        .pointerInput(Unit) { detectTapGestures { at(it.x, size.width, 11.dp.toPx()) } }
        .pointerInput(Unit) { detectHorizontalDragGestures { move, _ -> move.consume(); at(move.position.x, size.width, 11.dp.toPx()) } }) {
        val knob = 11.dp.toPx(); val y = size.height / 2
        val part = if (oneSided) value / 100f else (value + 100) / 200f
        drawRoundRect(Brush.horizontalGradient(colors), Offset(knob, y - 2.dp.toPx()), Size(size.width - 2 * knob, 4.dp.toPx()), CornerRadius(2.dp.toPx()))
        drawCircle(Color.White, knob, Offset(knob + part * (size.width - 2 * knob), y))
    }
}

/** 24x24 ke khaane me bane line-icons. */
internal fun DrawScope.adjustIcon(id: String, c: Color = Color.White) {
    val u = size.width / 24f
    val w = Stroke(2f * u, cap = StrokeCap.Round)
    fun p(x: Float, y: Float) = Offset(x * u, y * u)
    fun l(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(c, p(x1, y1), p(x2, y2), w.width, StrokeCap.Round)
    fun ring(r: Float, fill: Boolean = false, x: Float = 12f, y: Float = 12f) = if (fill) drawCircle(c, r * u, p(x, y)) else drawCircle(c, r * u, p(x, y), style = w)
    fun path(vararg xy: Float, close: Boolean = false) = drawPath(Path().apply {
        moveTo(xy[0] * u, xy[1] * u); var k = 2; while (k < xy.size) { lineTo(xy[k] * u, xy[k + 1] * u); k += 2 }; if (close) close()
    }, c, style = w)
    fun half(start: Float) = drawArc(c, start, 180f, true, p(6.5f, 6.5f), Size(11f * u, 11f * u))
    when (id) {
        "brightness" -> { ring(4f); listOf(12f to 3f, 12f to 21f, 3f to 12f, 21f to 12f, 5.6f to 5.6f, 18.4f to 18.4f, 5.6f to 18.4f, 18.4f to 5.6f).forEach { (x, y) -> l(x, y, 12f + (x - 12f) * .82f, 12f + (y - 12f) * .82f) } }
        "contrast" -> { ring(9f); half(-90f) }
        "highlights" -> { ring(9f); half(-90f); listOf(8f, 12f, 16f).forEach { l(6f, it, 11f, it) } }
        "shadows" -> { ring(9f); l(12f, 3f, 12f, 21f); listOf(8f, 12f, 16f).forEach { l(12f, it, 17f, it) } }
        "whitePoint" -> ring(9f)
        "blackPoint" -> { ring(9f); ring(5.5f, fill = true) }
        "saturation" -> { path(12f, 3f, 18f, 11f, 18.5f, 15f, 16f, 19f, 12f, 21f, 8f, 19f, 5.5f, 15f, 6f, 11f, close = true); drawArc(c, -90f, 180f, true, p(8f, 10f), Size(8f * u, 8f * u)) }
        "warmth" -> { path(10f, 4f, 14f, 4f, 14f, 14f, 16f, 17f, 14f, 21f, 10f, 21f, 8f, 17f, 10f, 14f, close = true); ring(2f, true, 12f, 17f); l(12f, 9f, 12f, 16f) }
        "tint" -> { path(3f, 21f, 4f, 17f, 13f, 8f, 16f, 11f, 7f, 20f, close = true); ring(2.8f, true, 17f, 7f); l(11f, 6f, 18f, 13f) }
        "skinTone" -> { ring(9f); ring(1.2f, true, 9f, 10f); ring(1.2f, true, 15f, 10f); drawArc(c, 20f, 140f, false, p(8f, 9f), Size(8f * u, 8f * u), style = w) }
        "blueTone" -> path(7f, 18f, 4f, 16f, 4f, 13f, 7f, 11f, 9f, 7f, 13f, 6f, 16f, 9f, 16.5f, 11f, 20f, 13f, 20f, 16f, 17f, 18f, close = true)
        "sharpen" -> { path(12f, 4f, 21f, 20f, 3f, 20f, close = true); l(12f, 4f, 12f, 20f) }
        "brilliance" -> { ring(9f); path(12f, 6.5f, 13.6f, 10.4f, 17.5f, 12f, 13.6f, 13.6f, 12f, 17.5f, 10.4f, 13.6f, 6.5f, 12f, 10.4f, 10.4f, close = true) }
        "clarity" -> { path(12f, 3f, 20f, 12f, 12f, 21f, 4f, 12f, close = true); l(12f, 3f, 12f, 21f); l(12f, 9f, 17.3f, 9f); l(12f, 15f, 17.3f, 15f) }
        "hue" -> { ring(5.2f, x = 12f, y = 8.6f); ring(5.2f, x = 8.6f, y = 14.6f); ring(5.2f, x = 15.4f, y = 14.6f) }
        "vibrance" -> { ring(9f); drawArc(c, 150f, 120f, true, p(6f, 6f), Size(12f * u, 12f * u)); ring(2f, true, 15.5f, 14.5f) }
        "fade" -> { ring(9f); listOf(7.5f, 10.5f, 13.5f, 16.5f).forEachIndexed { i, y -> for (k in 0..3 - i) ring(.9f, true, 7.5f + k * 3f, y) } }
        "grain" -> { ring(9f); listOf(8f to 9f, 12f to 7.5f, 16f to 9.5f, 9.5f to 13f, 14f to 12.5f, 8.5f to 16f, 12.5f to 16.5f, 16.3f to 15f).forEach { (x, y) -> ring(1f, true, x, y) } }
        "softness" -> { ring(9f); ring(5.5f); ring(2f, true) }
        "glow" -> { ring(3.2f, true); listOf(12f to 3.5f, 12f to 20.5f, 3.5f to 12f, 20.5f to 12f).forEach { (x, y) -> l(x, y, 12f + (x - 12f) * .68f, 12f + (y - 12f) * .68f) } }
        "retouch" -> { ring(9f); ring(1.1f, true, 9f, 10f); ring(1.1f, true, 15f, 10f); drawArc(c, 20f, 140f, false, p(8f, 9f), Size(8f * u, 8f * u), style = w); path(18f, 2.5f, 21.5f, 6f) }
        else -> { drawRoundRect(c, p(3f, 3f), Size(18f * u, 18f * u), CornerRadius(2f * u)); drawCircle(Mo.Surface, 6.5f * u, p(12f, 12f)) }
    }
}
