package org.droidhubworld.timeline.ui.desktop.inspector

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.library.SwitchRow

/** Mask: aakar aur uski setting. Khiskana preview par bhi (`MaskGuide`). */
@Composable
internal fun ColumnScope.MaskTab(it: Subject, edits: Edits) {
    val s = LocalEditorLabels.current
    val now = Mask.parse(it.mask)
    val names = s.maskNames.split(',')
    Shade(it.off) {
        Head(s.prop(Prop.SHAPE))
        (listOf("") + Mask.SHAPES).withIndex().chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (k, id) ->
                    val on = id == (now?.shape ?: "")
                    Column(Modifier.weight(1f).clip(BOX).background(Ed.Field).border(if (on) 1.5.dp else 1.dp, if (on) Ed.Accent else EDGE, BOX).clickable {
                        edits.once(it.mask(if (id.isEmpty()) "" else (now?.to(id) ?: Mask.start(id)).write()))
                    }.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        val ink = if (on) Ed.Accent else Ed.Dim
                        Canvas(Modifier.size(26.dp).clipToBounds()) {
                            val w = 1.6.dp.toPx()
                            if (id.isEmpty()) {
                                drawCircle(ink, size.minDimension * .42f, style = Stroke(w)); drawLine(ink, Offset(size.width * .22f, size.height * .22f), Offset(size.width * .78f, size.height * .78f), w)
                            } else drawPath(Path().apply {
                                Mask(id, w = .9, h = if (id == "mirror") .45 else .9).points(size.width.toDouble(), size.height.toDouble()).forEachIndexed { j, (x, y) -> if (j == 0) moveTo(x.toFloat(), y.toFloat()) else lineTo(x.toFloat(), y.toFloat()) }
                                close()
                            }, ink, style = Stroke(w))
                        }
                        Text(names.getOrElse(k) { id }, color = if (on) Ed.Text else Ed.Dim, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (now == null) return@Shade
        Rule()
        Head(s.prop(Prop.SETTINGS))
        val n = s.deskItems.split(',')
        // chauda ya lamba khincha mask apna anupaat rakhe; "line" ka naap nahi hota
        if (now.shape != "line") SlideRow(s.prop(Prop.SIZE), now.h * 100, 5.0..300.0, edits, "%", rest = Mask.start(now.shape).h * 100, log = true) { v -> it.mask { m -> val k = v / 100 / maxOf(m.h, .01); m.copy(w = (m.w * k).coerceIn(.05, 3.0), h = (m.h * k).coerceIn(.05, 3.0)) } }
        // sirf chaudai: gola -> andakaar (oval), chaukor -> patti
        if (now.shape != "line" && now.shape != "mirror") SlideRow(s.prop(Prop.MASK_WIDTH), now.w * 100, 5.0..300.0, edits, "%", rest = now.h * 100, log = true) { v -> it.mask { m -> m.copy(w = v / 100) } }
        SlideRow(s.prop(Prop.FEATHER), now.feather * 100, 0.0..100.0, edits, "%", rest = 0.0) { v -> it.mask { m -> m.copy(feather = v / 100) } }
        SlideRow(n[24], Place.wrap(now.turn), -180.0..180.0, edits, "°", 1, rest = 0.0) { v -> it.mask { m -> m.copy(turn = v) } }
        SlideRow(n[22], (now.x - .5) * 100, -50.0..50.0, edits, "%", 1, rest = 0.0) { v -> it.mask { m -> m.copy(x = .5 + v / 100) } }
        SlideRow(n[23], (now.y - .5) * 100, -50.0..50.0, edits, "%", 1, rest = 0.0) { v -> it.mask { m -> m.copy(y = .5 + v / 100) } }
        SwitchRow(s.prop(Prop.INVERT), now.reverse) { on -> edits.once(it.mask { m -> m.copy(reverse = on) }) }
        Note(s.prop(Prop.MASK_NOTE))
    }
}
