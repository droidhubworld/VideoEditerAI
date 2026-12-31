package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.host.Prop
import org.droidhubworld.timeline.host.prop
import org.droidhubworld.timeline.model.CutStroke

/** `Prop.STROKE_NAMES`: Stroke, Brush, char kism, Size, Opacity. */
@Composable
internal fun strokeNames() = LocalEditorLabels.current.prop(Prop.STROKE_NAMES).split(',')

private val INKS = listOf("#FFFFFF", "#B8B8B8", "#6E6E6E", "#000000", "#FFD60A", "#FF8A00", "#FF3B30", "#FF4DB8", "#A259FF", "#2D8CFF", "#35E6FF", "#34C759", "#C6F24E")

/** Kati cheez ki lakeer: kism, rang, motai, gaadhapan. null = nahi. */
@Composable
internal fun StrokePane(stroke: CutStroke?, onStroke: (CutStroke?) -> Unit) {
    val s = LocalEditorLabels.current; val names = strokeNames(); val now = stroke ?: CutStroke()
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        (listOf("") + CutStroke.KINDS).forEachIndexed { i, kind ->
            val on = kind == (stroke?.kind ?: ""); val shape = RoundedCornerShape(12.dp)
            Column(Modifier.weight(1f).clip(shape).background(if (on) Mo.Pick.copy(alpha = .14f) else Color(0xFF26262E)).border(1.5.dp, if (on) Mo.Pick else Color.Transparent, shape)
                .clickable { onStroke(if (kind.isEmpty()) null else now.copy(kind = kind)) }.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Canvas(Modifier.size(24.dp)) { figure(kind, if (on) Mo.Pick else Color.White) }
                Text(if (i == 0) s.keyNone else if (kind == "glow") s.prop(Prop.STROKE_GLOW) else names.getOrElse(i + 1) { kind }, color = if (on) Mo.Pick else Color.White, fontSize = 10.sp, maxLines = 1)
            }
        }
    }
    if (stroke == null) { Spacer(Modifier.height(10.dp)); return }
    val hex = "#" + now.rgb.toString(16).padStart(6, '0').uppercase()
    fun ink(c: String) { c.removePrefix("#").toIntOrNull(16)?.let { onStroke(now.copy(rgb = it and 0xFFFFFF)) } }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        INKS.forEach { c -> PaneSwatch(Color(0xFF000000 or c.drop(1).toLong(16)), c == hex) { ink(c) } }
        PaneHex(hex, ::ink)
    }
    RulerPick(listOf(
        RulerValue(names.getOrElse(6) { "" }, now.size, 1, 100, "") { onStroke(now.copy(size = it)) },
        RulerValue(names.getOrElse(7) { "" }, now.opacity, 0, 100) { onStroke(now.copy(opacity = it)) }))
}

/** Sir aur kandhe, charon or us kism ki lakeer. */
private fun DrawScope.figure(kind: String, color: Color) {
    val w = size.width; val h = size.height
    if (kind.isEmpty()) { drawCircle(color, w * .38f, style = Stroke(1.8.dp.toPx())); drawLine(color, Offset(w * .24f, h * .24f), Offset(w * .76f, h * .76f), 1.8.dp.toPx()); return }
    fun body(grow: Float) = Path().apply {
        val g = grow * w
        if (kind == "straight") { moveTo(w * .36f - g, h * .1f - g); lineTo(w * .64f + g, h * .1f - g); lineTo(w * .7f + g, h * .5f); lineTo(w * .88f + g, h * .66f - g); lineTo(w * .88f + g, h * .92f + g); lineTo(w * .12f - g, h * .92f + g); lineTo(w * .12f - g, h * .66f - g); lineTo(w * .3f - g, h * .5f); close() }
        else { addOval(androidx.compose.ui.geometry.Rect(Offset(w / 2, h * .32f), w * .19f + g)); op(this, Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(w * .16f - g, h * .56f - g, w * .84f + g, h * .92f + g, androidx.compose.ui.geometry.CornerRadius(w * .2f + g))) }, PathOperation.Union) }
    }
    drawPath(body(0f), color.copy(alpha = .35f))
    val line = 1.6.dp.toPx()
    if (kind == "glow") for (k in 3 downTo 1) drawPath(body(.02f), color.copy(alpha = .16f), style = Stroke(line * (1 + k * 1.3f), join = StrokeJoin.Round))
    drawPath(body(if (kind == "offset" || kind == "dotted") .07f else .02f), color, style = Stroke(line, cap = StrokeCap.Round, pathEffect = if (kind == "dotted") PathEffect.dashPathEffect(floatArrayOf(.1f, line * 2.1f)) else null))
}
