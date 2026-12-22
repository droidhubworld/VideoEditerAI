package org.droidhubworld.timeline.ui.desktop.inspector

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.*
import org.droidhubworld.timeline.ui.desktop.library.*
import kotlin.math.round

/** Rang ke khane, aur aakhri khana = apna rang (neeche khulta hai). */
@Composable
internal fun ColorRow(name: String, value: String, colors: List<String>, edits: Edits, change: (String) -> (Timeline) -> Timeline) {
    var open by remember { mutableStateOf(false) }
    val s = LocalEditorLabels.current
    Row(Modifier.fillMaxWidth().heightIn(min = 26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Name(name)
        Row(Modifier.weight(0.66f), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            colors.forEach { c ->
                val on = c.equals(value, ignoreCase = true)
                Box(Modifier.size(24.dp).clip(BOX).background(Color(textInk(c))).border(if (on) 2.dp else 1.dp, if (on) Ed.Accent else EDGE, BOX).clickable { edits.once(change(c)) })
            }
            val own = colors.none { it.equals(value, ignoreCase = true) }
            Tip(s.prop(Prop.CUSTOM)) {
                Box(Modifier.size(24.dp).clip(BOX).background(if (own) SolidColor(Color(textInk(value))) else Brush.sweepGradient(List(7) { k -> Color.hsv(k * 60f % 360, .8f, 1f) }))
                    .border(if (own || open) 2.dp else 1.dp, if (own || open) Ed.Accent else EDGE, BOX).clickable { open = !open })
            }
        }
    }
    if (open) ColorPad(value, edits, change)
}

/** Rang ka chaukor: baayen se daayen gehrai, upar se neeche andhera. */
@Composable
internal fun ColorSquare(hsv: Triple<Float, Float, Float>, modifier: Modifier, onBegin: () -> Unit, onPick: (Float, Float) -> Unit) =
    DotPad(listOf(Offset(hsv.second, 1 - hsv.third)), modifier, inset = 0.dp, onBegin = onBegin, onAdd = { at -> onPick(at.x, 1 - at.y); 0 }, onMove = { _, at -> onPick(at.x, 1 - at.y) }) { _ ->
        drawRect(Brush.horizontalGradient(listOf(Color.White, Color.hsv(hsv.first, 1f, 1f)))); drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
        val at = Offset(hsv.second * size.width, (1 - hsv.third) * size.height)
        drawCircle(Color.Black, 6.dp.toPx(), at, style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx())); drawCircle(Color.White, 6.dp.toPx(), at, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5.dp.toPx()))
    }

/** Rang ki patti ke saaton rang. */
internal val HUE_RAIL = List(7) { k -> Color.hsv(minOf(359.9f, k * 60f), 1f, 1f) }

/** Rang chunne ka chaukor (gehrai aur chamak), rang ki patti aur hex. */
@Composable
private fun ColorPad(value: String, edits: Edits, change: (String) -> (Timeline) -> Timeline) {
    val hex = hexOf(Color(textInk(value)))
    var hsv by remember { mutableStateOf(hsvOf(hex)) }
    // bahar se badla (Undo, doosra khana): surmai rang par hue yaad rehta hai
    if (hexOf(Color.hsv(hsv.first, hsv.second, hsv.third)) != hex) hsv = hsvOf(hex)
    val now = rememberLive(hsv)
    fun put(h: Float = now.now.first, a: Float = now.now.second, v: Float = now.now.third) { now.now = Triple(h, a, v); hsv = now.now; edits.slide(change(hexOf(Color.hsv(h, a, v)))) }
    Column(Modifier.fillMaxWidth().clip(BOX).background(Ed.Deep).border(1.dp, EDGE, BOX).padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ColorSquare(hsv, Modifier.fillMaxWidth().height(110.dp), edits::begin) { a, v -> put(a = a, v = v) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Rail(hsv.first / 360, Modifier.weight(1f), rail = HUE_RAIL, onBegin = edits::begin) { v -> put(h = minOf(359.9f, v * 360)) }
            HexBox(hex) { c -> edits.once(change(c)) }
        }
    }
}

/** "#RRGGBB" likhne ka khana. */
@Composable
internal fun HexBox(value: String, onSet: (String) -> Unit) {
    var text by remember { mutableStateOf(value) }
    var focused by remember { mutableStateOf(false) }
    fun put() { val c = "#" + text.trim().removePrefix("#").uppercase(); if (c.length == 7 && c.drop(1).toLongOrNull(16) != null && c != value) onSet(c) }
    BasicTextField(if (focused) text else value, { text = it.take(7) }, Modifier.width(70.dp).clip(BOX).background(Ed.Deep).border(1.dp, if (focused) Ed.Accent else EDGE, BOX).padding(horizontal = 6.dp, vertical = 4.dp)
        .onFocusChanged { if (it.isFocused && !focused) text = value else if (!it.isFocused && focused) put(); focused = it.isFocused }, singleLine = true, textStyle = TextStyle(Ed.Text, 11.sp, lineHeight = 15.sp), cursorBrush = SolidColor(Ed.Accent),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions { put() })
}

internal fun hexOf(c: Color) = "#" + (c.toArgb() and 0xFFFFFF).toString(16).padStart(6, '0').uppercase()
internal fun hsvOf(hex: String): Triple<Float, Float, Float> {
    val c = Color(textInk(hex)); val high = maxOf(c.red, c.green, c.blue); val low = minOf(c.red, c.green, c.blue); val d = high - low
    val h = when { d < 1e-5f -> 0f; high == c.red -> 60 * ((c.green - c.blue) / d); high == c.green -> 60 * ((c.blue - c.red) / d + 2); else -> 60 * ((c.red - c.green) / d + 4) }
    return Triple((h + 360) % 360, if (high <= 0) 0f else d / high, high)
}
