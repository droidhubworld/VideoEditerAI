package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt

/** Adjust: gol icon ki khisakti qataar, neeche chuni hui ka slider (user ka video 21.19.52, aur pehle bhi aisa hi tha). `ids` = har maan ki pehchaan (icon, rangeen patti). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun IconSlides(ids: List<String>, list: List<RulerValue>, start: String = "") {
    var picked by remember { mutableStateOf(start) }
    val at = list.indexOfFirst { it.name == picked }.coerceAtLeast(0); val now = list.getOrNull(at) ?: return
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        list.forEachIndexed { i, v ->
            val seen = remember { BringIntoViewRequester() }; val ink = if (i == at) Mo.Pick else Mo.Text
            if (i == at) LaunchedEffect(v.name) { seen.bringIntoView() }
            Column(Modifier.width(62.dp).bringIntoViewRequester(seen).clickable(interactionSource = null, indication = null) { picked = v.name }.padding(top = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(38.dp).clip(CircleShape).background(if (i == at) Mo.Pick.copy(alpha = .14f) else Color.Transparent).border(1.dp, if (i == at) Mo.Pick else PaneEdge, CircleShape), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(18.dp)) { adjustIcon(ids[i], ink) }
                }
                Text(v.name, Modifier.padding(top = 3.dp), color = if (i == at) Mo.Pick else Mo.Sub, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                Box(Modifier.padding(top = 2.dp).size(4.dp).background(if (v.dot) Mo.Pick else Color.Transparent, CircleShape))
            }
        }
    }
    key(now.name) { ValueSlide(now, TRACKS[ids[at]]?.takeIf { it.distinct().size > 1 }) }
}

/** Naam chips me, neeche slider (HSL). */
@Composable
internal fun ChipSlides(list: List<RulerValue>) {
    var picked by remember { mutableStateOf(0) }; val now = list.getOrNull(picked) ?: return
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { list.forEachIndexed { i, v -> PaneChip(if (v.dot) v.name + " •" else v.name, i == picked) { picked = i } } }
    key(now.name) { ValueSlide(now, null) }
}

private const val EDGE = 25f   // dp: slider ke dono siron par jagah

/** Slider: 0 se gole tak peeli rekha, gole ke upar ank. Khinchne par gola ungli ke saath sarakta hai (chhute hi kudta nahi), patti chhuo to wahin; 0 ke paas 0 par tikta hai. */
@Composable
internal fun ValueSlide(value: RulerValue, colors: List<Color>?) {
    val now by rememberUpdatedState(value); val span = (value.top - value.low).toFloat()
    fun put(v: Float) { val n = v.roundToInt().coerceIn(now.low, now.top).let { if (abs(it) <= 2 && now.low < 0) 0 else it }; if (n != now.value) now.set(n) }
    BoxWithConstraints(Modifier.fillMaxWidth().height(46.dp)) {
        val part = (value.value - value.low) / span; val wide = maxWidth.value - 2 * EDGE
        Text("${value.value}", Modifier.align(Alignment.TopStart).offset(x = (EDGE + wide * part - 20f).dp).width(40.dp), color = if (value.value == 0) Mo.Sub else Mo.Pick, fontSize = 12.sp, lineHeight = 15.sp, textAlign = TextAlign.Center, maxLines = 1)
        Canvas(Modifier.matchParentSize()
            .pointerInput(Unit) { detectTapGestures { put(now.low + ((it.x / density - EDGE) / (size.width / density - 2 * EDGE)).coerceIn(0f, 1f) * span) } }
            .pointerInput(Unit) { var at = 0f; detectHorizontalDragGestures(onDragStart = { at = now.value.toFloat() }) { move, dx -> move.consume(); at = (at + dx / density / (size.width / density - 2 * EDGE) * span).coerceIn(now.low.toFloat(), now.top.toFloat()); put(at) } }) {
            val y = 30.dp.toPx(); val left = EDGE.dp.toPx(); val room = size.width - 2 * left; val thick = 3.dp.toPx()
            fun x(v: Int) = left + room * (v - value.low) / span
            val zero = x(0.coerceIn(value.low, value.top)); val knob = x(value.value)
            if (colors != null) drawRoundRect(Brush.horizontalGradient(colors, left, left + room), Offset(left, y - thick / 2), Size(room, thick), CornerRadius(thick))
            else {
                drawRoundRect(Color(0xFF4A4A54), Offset(left, y - thick / 2), Size(room, thick), CornerRadius(thick))
                drawRoundRect(Mo.Pick, Offset(minOf(zero, knob), y - thick / 2), Size(abs(knob - zero), thick), CornerRadius(thick))
            }
            drawCircle(if (value.value == 0) Color.White else Mo.Pick, 3.dp.toPx(), Offset(zero, y))
            drawCircle(Color.White, 9.dp.toPx(), Offset(knob, y))
        }
    }
}
