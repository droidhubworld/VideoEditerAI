package org.droidhubworld.timeline.ui.mobile

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.model.Ease

private val BACK = Color(0xFF15181B)
private val TILE = Color(0xFF22262A)

/** Keyframe Curves: do keyframe ke beech ki chaal. Har card par chalta bindu wahi chaal dikhata hai. */
@Composable
internal fun KeyCurveSheet(ease: String, onEase: (String) -> Unit, onHelp: () -> Unit, onCancel: () -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val s = LocalEditorLabels.current
    val phase by rememberInfiniteTransition().animateFloat(0f, 1.3f, infiniteRepeatable(tween(1800, easing = LinearEasing)))
    Column(modifier.fillMaxWidth().background(BACK).padding(horizontal = 12.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            SheetMark(true, Modifier, onCancel)
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Text(s.keyCurves, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text("?", Modifier.padding(start = 6.dp).size(18.dp).border(1.dp, Color(0xFF9AA0A5), RoundedCornerShape(9.dp))
                    .clickable(interactionSource = null, indication = null, onClick = onHelp), color = Color(0xFF9AA0A5), fontSize = 12.sp, textAlign = TextAlign.Center)
            }
            SheetMark(false, Modifier, onDone)
        }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Ease.IDS.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { id ->
                        Canvas(Modifier.weight(1f).height(64.dp).clip(RoundedCornerShape(10.dp)).background(TILE)
                            .border(if (id == ease) 2.dp else 0.dp, if (id == ease) Color.White else Color.Transparent, RoundedCornerShape(10.dp))
                            .clickable(interactionSource = null, indication = null) { onEase(id) }) {
                            val line = Color(0xFFD5D9DC); val w = size.width; val h = size.height
                            if (id.isEmpty()) {   // koi curve nahi (ek jaisi chaal)
                                drawCircle(line, h * .13f, style = Stroke(2.dp.toPx()))
                                drawLine(line, center + Offset(-h * .09f, -h * .09f), center + Offset(h * .09f, h * .09f), 2.dp.toPx())
                            } else {
                                val path = Path()
                                for (i in 0..48) {
                                    val x = w * .25f + w * .5f * i / 48; val y = h * .62f - h * .42f * Ease.at(id, i / 48.0).toFloat()
                                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                                }
                                drawPath(path, line, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                                val at = Ease.at(id, minOf(1f, phase).toDouble()).toFloat()
                                drawLine(Color(0xFF33383D), Offset(w * .22f, h * .82f), Offset(w * .78f, h * .82f), 3.dp.toPx(), StrokeCap.Round)
                                drawCircle(line, 2.5.dp.toPx(), Offset(w * .25f + w * .5f * at, h * .82f))
                            }
                        }
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
