package org.droidhubworld.timeline.ui.mobile

import org.droidhubworld.timeline.host.prop
import org.droidhubworld.timeline.host.Prop
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.model.ExportSettings
import kotlin.math.roundToInt

private val BACK = Mo.Surface
private val TILE = Color(0xFF26262E)

/**
 * Export se pehle ki settings: resolution, frame rate, bitrate, aspect ratio, format, watermark.
 * `maxHeight` = is device ka sabse bada export; usse bade resolution dikhte hi nahi.
 */
@Composable
internal fun ExportSheet(
    initial: ExportSettings, seconds: Double, maxHeight: Int, onChange: (ExportSettings) -> Unit, onClose: () -> Unit, onExport: () -> Unit, modifier: Modifier = Modifier, ratioOnly: Boolean = false,
) {
    val s = LocalEditorLabels.current
    val names = s.exportLabels.split('|')
    fun n(i: Int, d: String) = names.getOrElse(i) { d }
    // chuni hui setting turant lagti hai (preview par bhi); X se band karne par bhi bani rehti hai
    val now = initial.copy(height = initial.height.coerceAtMost(maxHeight))
    fun set(x: ExportSettings) = onChange(x)
    Column(modifier.fillMaxWidth().background(BACK).padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            SheetMark(true, Modifier, onClose)
            Text(if (ratioOnly) n(4, "Aspect Ratio") else n(0, "Select Export Settings"), Modifier.weight(1f), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.size(40.dp))
        }
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Spacer(Modifier.height(2.dp))
            if (!ratioOnly) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(n(6, "Remove watermark"), Modifier.weight(1f), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Switch(!now.watermark, { set(now.copy(watermark = !it)) }, colors = SwitchDefaults.colors(checkedTrackColor = Mo.Pick, checkedThumbColor = Color.Black, uncheckedTrackColor = TILE, uncheckedThumbColor = Color(0xFF9AA0A4), uncheckedBorderColor = Color.Transparent))
            }
            val heights = ExportSettings.HEIGHTS.filter { it <= maxHeight }
            if (!ratioOnly) Section(n(1, "Resolution"), heights.firstOrNull { it == now.height }?.let { label(it) }) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    heights.forEach { h ->
                        Tile(label(h), now.height == h, Modifier.weight(1f)) {
                            // resolution badalte hi bitrate naye ke sujhav par (khinch kar badla ho tab bhi)
                            set(now.copy(height = h, bitrate = ExportSettings.recommended(h, now.fps)))
                        }
                    }
                }
                if (now.height >= 2160) Text(n(11, "May be slow on this phone"), color = Color(0xFFF2A65A), fontSize = 12.sp)
            }
            if (!ratioOnly) Section(n(2, "Frame rate"), "${now.fps}") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExportSettings.FPS.forEach { f -> Tile("$f", now.fps == f, Modifier.weight(1f)) { set(now.copy(fps = f, bitrate = ExportSettings.recommended(now.height, f))) } }
                }
            }
            if (!ratioOnly) Section(n(3, "Bitrate (Mbps)"), if (now.bitrate == ExportSettings.recommended(now.height, now.fps)) "${now.bitrate} · ${n(10, "Recommend")}" else "${now.bitrate}") {
                Bar((now.bitrate - 1) / 99f) { set(now.copy(bitrate = 1 + (it * 99).roundToInt())) }
            }
            Section(if (ratioOnly) "" else n(4, "Aspect Ratio"), null) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                    ExportSettings.RATIOS.forEach { r ->
                        val (a, b) = if (r.isEmpty()) 1f to 1f else r.split(':').let { it[0].toFloat() to it[1].toFloat() }
                        val on = now.ratio == r
                        // tile khud usi ratio ki shakal ka; andar chhota nishan
                        val k = (if (r.isEmpty()) 64f else 76f) / maxOf(a, b)
                        Column(Modifier.clickable(interactionSource = null, indication = null) { set(now.copy(ratio = r)) }, horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size((a * k).dp.coerceAtLeast(56.dp), (b * k).dp.coerceAtLeast(56.dp)).clip(RoundedCornerShape(14.dp)).background(TILE)
                                .border(if (on) 2.dp else 0.dp, if (on) Mo.Pick else Color.Transparent, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                                RatioMark(r, if (on) Mo.Pick else Color(0xFFCFD3D6))
                            }
                            Text(if (r.isEmpty()) n(9, "None") else r, color = if (on) Mo.Pick else Color(0xFF9AA0A4), fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }
            if (!ratioOnly) Section(s.prop(Prop.EXP_FORMAT), null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExportSettings.KINDS.forEach { k -> Tile(k.uppercase(), now.kind == k, Modifier.weight(1f)) { set(now.copy(kind = k)) } }
                }
                if (now.kind == "gif") Text(s.prop(Prop.EXP_GIF_NOTE), color = Color(0xFF9AA0A4), fontSize = 12.sp)
            }
            if (!ratioOnly) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(s.prop(Prop.EXP_AUDIO), Modifier.weight(1f), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Switch(now.audio, { set(now.copy(audio = it)) }, colors = SwitchDefaults.colors(checkedTrackColor = Mo.Pick, checkedThumbColor = Color.Black, uncheckedTrackColor = TILE, uncheckedThumbColor = Color(0xFF9AA0A4), uncheckedBorderColor = Color.Transparent))
            }
            if (!ratioOnly) Section(n(5, "Video Format"), null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("h265" to "H.265", "h264" to "H.264").forEach { (id, name) -> Tile(name, now.codec == id, Modifier.weight(1f), tall = true) { set(now.copy(codec = id)) } }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        if (!ratioOnly) Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(50)).background(Mo.Pick).clickable { set(now); onExport() }, contentAlignment = Alignment.Center) {
                Text(n(7, "Export Video"), color = Color.Black, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            val mb = now.megabytes(seconds)
            Text("${n(8, "Estimated file size")}: " + if (mb < 1) "<1 MB" else if (mb >= 1000) "${(mb / 100).roundToInt() / 10.0} GB" else "${mb.roundToInt()} MB",
                Modifier.padding(top = 6.dp), color = Color(0xFF9AA0A4), fontSize = 12.sp)
        }
    }
}

private fun label(height: Int) = when (height) { 2160 -> "4K"; 4320 -> "8K"; else -> "${height}P" }

@Composable
private fun Section(title: String, value: String?, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            if (value != null) Text(": $value", color = Color(0xFF9AA0A4), fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        content()
    }
}

@Composable
private fun Tile(label: String, on: Boolean, modifier: Modifier, tall: Boolean = false, onClick: () -> Unit) {
    Box(modifier.height(if (tall) 64.dp else 52.dp).clip(RoundedCornerShape(12.dp)).background(TILE)
        .border(if (on) 2.dp else 0.dp, if (on) Mo.Pick else Color.Transparent, RoundedCornerShape(12.dp))
        .clickable(interactionSource = null, indication = null, onClick = onClick), contentAlignment = Alignment.Center) {
        Text(label, color = if (on) Mo.Pick else Color(0xFF9AA0A4), fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

/** Ratio tile ke andar ka chhota nishan: None = kati lakeer, baaki chhota frame (andar saral chinh). */
@Composable
private fun RatioMark(ratio: String, color: Color) {
    Canvas(Modifier.size(34.dp)) {
        val line = 2.dp.toPx()
        if (ratio.isEmpty()) {
            drawRect(color, Offset(size.width * .12f, size.height * .12f), Size(size.width * .76f, size.height * .76f), style = Stroke(line))
            drawLine(color, Offset(size.width * .22f, size.height * .22f), Offset(size.width * .78f, size.height * .78f), line)
            return@Canvas
        }
        val (a, b) = ratio.split(':').let { it[0].toFloat() to it[1].toFloat() }
        val k = size.minDimension * .9f / maxOf(a, b)
        val w = a * k * (if (a == b) .8f else 1f); val h = b * k * (if (a == b) .8f else 1f)
        val tl = Offset((size.width - w) / 2, (size.height - h) / 2)
        drawRoundRect(color, tl, Size(w, h), CornerRadius(4.dp.toPx()), style = Stroke(line))
        val c = Offset(size.width / 2, size.height / 2); val r = minOf(w, h) * .2f
        when (ratio) {
            "16:9", "5:4" -> drawPath(Path().apply { moveTo(c.x - r * .6f, c.y - r); lineTo(c.x + r, c.y); lineTo(c.x - r * .6f, c.y + r); close() }, color)
            "4:5" -> drawCircle(color, r, c, style = Stroke(line))
            else -> drawCircle(color, r * .7f, c)
        }
    }
}
