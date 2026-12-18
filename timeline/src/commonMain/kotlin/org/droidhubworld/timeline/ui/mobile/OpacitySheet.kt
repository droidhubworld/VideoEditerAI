package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import kotlin.math.roundToInt

/** Toolbar ki jagah chhota card: timeline aur preview dikhte rehte hain, ✓ se band. */
@Composable
internal fun OpacitySheet(value: Float, all: Boolean, onValue: (Float) -> Unit, onAll: (Boolean) -> Unit, onDone: () -> Unit) {
    val s = LocalEditorLabels.current
    val change by rememberUpdatedState(onValue)
    SheetCard(s.opacity, all, onAll, onDone) {
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.weight(1f).height(40.dp)
                .pointerInput(Unit) { detectTapGestures { change(((it.x - 11.dp.toPx()) / (size.width - 22.dp.toPx())).coerceIn(0f, 1f)) } }
                .pointerInput(Unit) { detectHorizontalDragGestures { move, _ -> move.consume(); change(((move.position.x - 11.dp.toPx()) / (size.width - 22.dp.toPx())).coerceIn(0f, 1f)) } }) {
                val knob = 11.dp.toPx(); val y = size.height / 2
                val at = knob + value * (size.width - 2 * knob)
                drawLine(Color(0xFF555555), Offset(knob, y), Offset(size.width - knob, y), 6.dp.toPx(), StrokeCap.Round)
                drawLine(Color.White, Offset(knob, y), Offset(at, y), 6.dp.toPx(), StrokeCap.Round)
                drawCircle(if (value >= .5f) Color.Black else Color.White, 2.dp.toPx(), Offset(size.width / 2, y))   // beech ka nishan
                drawCircle(Color.White, knob, Offset(at, y))
            }
            Text("${(value * 100).roundToInt()}%", Modifier.width(56.dp).padding(start = 12.dp), color = Color.White, fontSize = 14.sp, maxLines = 1)
        }
    }
}

/** Neeche wale card ka dhancha: naam, "Apply to all" ka gola, ✓. */
@Composable
internal fun SheetCard(title: String, all: Boolean, onAll: ((Boolean) -> Unit)?, onDone: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val s = LocalEditorLabels.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp).clip(RoundedCornerShape(16.dp)).background(Mo.Surface).padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SheetMark(true, Modifier, onDone)
            Spacer(Modifier.width(6.dp))
            Text(title, Modifier.weight(1f), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            if (onAll != null) Row(Modifier.clip(RoundedCornerShape(20.dp)).clickable(interactionSource = null, indication = null) { onAll(!all) }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(22.dp)) {
                    drawCircle(Color.White, size.width / 2 - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
                    if (all) drawCircle(Color.White, size.width / 4)
                }
                Spacer(Modifier.width(8.dp))
                Text(s.applyAll, color = Color.White, fontSize = 13.sp, maxLines = 1)
            }
            Box(Modifier.size(44.dp).clip(CircleShape).clickable(interactionSource = null, indication = null, onClick = onDone), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(24.dp)) {
                    val w = size.width; val h = size.height
                    drawLine(Color.White, Offset(w * .12f, h * .55f), Offset(w * .38f, h * .8f), 2.dp.toPx(), StrokeCap.Round)
                    drawLine(Color.White, Offset(w * .38f, h * .8f), Offset(w * .9f, h * .24f), 2.dp.toPx(), StrokeCap.Round)
                }
            }
        }
        content()
    }
}
