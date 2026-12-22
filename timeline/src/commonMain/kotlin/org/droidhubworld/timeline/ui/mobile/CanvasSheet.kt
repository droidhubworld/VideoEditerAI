package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.model.CanvasBack

private val BACK = Color(0xFF191D20)
private val TILE = Color(0xFF262B2F)

/** Background (Canvas): clip jahan poori screen na bhare wahan peechhe usi clip ka dhundhla (% me, video chalta rahta hai) ya sirf ek rang; poore project par. */
@Composable
internal fun CanvasSheet(canvas: String, picture: ImageBitmap?, dropping: Boolean, onDrop: () -> Unit, onStyle: () -> Unit, userImage: ImageBitmap?, onCanvas: (String) -> Unit, onCancel: () -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val s = LocalEditorLabels.current
    val names = s.canvasNames.split(',')
    val now = CanvasBack.parse(canvas)
    var hue by remember { mutableStateOf(false) }
    if (dropping) BlockOutsideDismiss()   // rang player par chunte hain
    Column(modifier.fillMaxWidth().background(BACK).padding(horizontal = 14.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            SheetMark(true, Modifier, onCancel)
            Text(s.canvasLabel, Modifier.weight(1f), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            SheetMark(false, Modifier, onDone)
        }
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SoonRow(org.droidhubworld.timeline.host.LocalEditorLabels.current.soonCanvas.split(','))
            Text(names.getOrElse(1) { "Blur" }, color = Color(0xFFCFD3D6), fontSize = 13.sp)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Tile(null, now == null || now.blur == null && now.color == null, { onCanvas("") }) {
                    Canvas(Modifier.size(26.dp)) {
                        val line = 2.dp.toPx(); val c = Color(0xFFCFD3D6)
                        drawCircle(c, size.minDimension * .42f, style = Stroke(line))
                        drawLine(c, Offset(size.width * .22f, size.height * .22f), Offset(size.width * .78f, size.height * .78f), line)
                    }
                }
                for (percent in CanvasBack.BLURS) Tile(null, now?.blur == percent, { onCanvas(CanvasBack.blur(percent)) }) {
                    if (picture != null) Image(picture, null, Modifier.fillMaxSize().blur((percent * .08f).dp), contentScale = ContentScale.Crop)
                    else Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFFF9A825), Color(0xFFD81B60), Color(0xFF3949AB)))))
                    Text("$percent %", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            Text(names.getOrElse(3) { "Style" }, color = Color(0xFFCFD3D6), fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // apni tasveer: chuni ho to uski jhalak, dabane par dusri chuno
                Tile(null, now?.image != null, onStyle) {
                    if (userImage != null) Image(userImage, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else Canvas(Modifier.size(26.dp)) {
                        val line = 2.dp.toPx(); val c = Color(0xFFCFD3D6)
                        drawRoundRect(c, Offset(size.width * .08f, size.height * .18f), androidx.compose.ui.geometry.Size(size.width * .84f, size.height * .7f), androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()), style = Stroke(line))
                        drawLine(c, Offset(size.width * .78f, size.height * .02f), Offset(size.width * .78f, size.height * .3f), line)
                        drawLine(c, Offset(size.width * .64f, size.height * .16f), Offset(size.width * .92f, size.height * .16f), line)
                    }
                }
            }
            Text(names.getOrElse(2) { "Color" }, color = Color(0xFFCFD3D6), fontSize = 13.sp)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                // dropper: tasveer par dabakar wahin ka rang
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(TILE).border(if (dropping) 2.dp else 0.dp, if (dropping) Color(0xFF7FE3C8) else Color.Transparent, RoundedCornerShape(10.dp)).clickable(interactionSource = null, indication = null) { onDrop(); hue = false }, contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(22.dp)) { dropperIcon() }
                }
                // rangin chakra: apna rang chunne ki patti kholta hai
                Box(Modifier.size(40.dp).clip(CircleShape).background(Brush.sweepGradient(HUES)).clickable(interactionSource = null, indication = null) { hue = !hue; if (dropping) onDrop() })
                CanvasBack.COLORS.forEach { hex ->
                    val on = now?.color.equals(hex, ignoreCase = true)
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF000000 or hex.removePrefix("#").toLong(16)))
                        .border(if (on) 2.dp else 1.dp, if (on) Color.White else Color(0x33FFFFFF), RoundedCornerShape(10.dp))
                        .clickable(interactionSource = null, indication = null) { onCanvas(hex) })
                }
            }
            if (hue) {
                var width by remember { mutableStateOf(1f) }
                fun pick(x: Float) {
                    val c = Color.hsv((x / width).coerceIn(0f, 1f) * 359f, 1f, 1f)
                    val hex = { v: Float -> (v * 255).toInt().toString(16).padStart(2, '0').uppercase() }
                    onCanvas("#" + hex(c.red) + hex(c.green) + hex(c.blue))
                }
                Box(Modifier.fillMaxWidth().height(28.dp).clip(RoundedCornerShape(14.dp)).background(Brush.horizontalGradient(HUES))
                    .onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
                    .pointerInput(Unit) { detectTapGestures { pick(it.x) } }
                    .pointerInput(Unit) { detectDragGestures(onDragStart = { pick(it.x) }) { change, _ -> pick(change.position.x) } })
            }
        }
    }
}

private val HUES = (0..6).map { Color.hsv(it * 60f, 1f, 1f) }

@Composable
private fun Tile(label: String?, on: Boolean, onClick: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.size(68.dp).clip(RoundedCornerShape(14.dp)).background(TILE)
        .border(if (on) 2.dp else 0.dp, if (on) Color.White else Color.Transparent, RoundedCornerShape(14.dp))
        .clickable(interactionSource = null, indication = null, onClick = onClick), contentAlignment = Alignment.Center, content = content)
}
