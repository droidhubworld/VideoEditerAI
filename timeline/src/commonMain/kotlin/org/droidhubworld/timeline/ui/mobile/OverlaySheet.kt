package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.model.Filters
import org.droidhubworld.timeline.model.Overlay
import org.droidhubworld.timeline.model.TimelineModel
import org.droidhubworld.timeline.ui.*

internal enum class OverlayTool { FILTERS, VOLUME, SPEED }

/** Overlay tasveer ki sheet: Filters, Animation ya Crop. Har chunav turant lagta hai. */
@Composable
internal fun OverlaySheet(tool: OverlayTool, o: Overlay, picture: ImageBitmap?, all: Boolean, onAll: (Boolean) -> Unit, onChange: (Overlay) -> Unit, onDone: () -> Unit) {
    val s = LocalEditorLabels.current
    val title = when (tool) {
        OverlayTool.FILTERS -> s.filterLabel
        OverlayTool.VOLUME -> s.volumeLabel; OverlayTool.SPEED -> s.speedLabel
    }
    SheetCard(title.replace('\n', ' '), all, if (tool == OverlayTool.FILTERS) onAll else null, onDone) {
        Column(Modifier.fillMaxWidth().padding(top = 10.dp, end = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (tool) {
                OverlayTool.FILTERS -> Choices(Filters.IDS, s.filterNames, o.filter, { picture to filterColor(it) }) { onChange(o.copy(filter = it)) }
                OverlayTool.VOLUME -> Part("${(o.volume * 100).toInt()}%", o.volume.toFloat(), 0f..1f) { onChange(o.copy(volume = (it * 20).toInt() / 20.0)) }
                // raftaar badle to utna hi hissa dikhe: patti lambi / chhoti hoti hai
                OverlayTool.SPEED -> Part("${o.speed}x", o.speed.toFloat(), 0.3f..4f) {
                    val speed = TimelineModel.round1(it.toDouble()).coerceAtLeast(0.3)
                    if (speed != o.speed) onChange(o.copy(speed = speed, duration = TimelineModel.round1(o.duration * o.speed / speed).coerceAtLeast(TimelineModel.MIN)))
                }
            }
        }
    }
}

@Composable
private fun Choices(ids: List<String>, names: List<String>, picked: String, look: ((String) -> Pair<ImageBitmap?, ColorFilter?>)?, onPick: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ids.forEachIndexed { i, id ->
            val on = picked == id
            val shape = RoundedCornerShape(10.dp)
            val name = names.getOrElse(i) { id }
            Column(Modifier.clickable(interactionSource = null, indication = null) { onPick(id) }, horizontalAlignment = Alignment.CenterHorizontally) {
                if (look == null) Text(name, Modifier.clip(shape).background(if (on) Color.White else Color(0xFF3F3F3F)).padding(horizontal = 14.dp, vertical = 8.dp), color = if (on) Color.Black else Color.White, fontSize = 13.sp, maxLines = 1)
                else {
                    val (picture, color) = look(id)
                    Box(Modifier.size(64.dp).clip(shape).background(Color(0xFF3F3F3F)).border(if (on) 2.dp else 0.dp, if (on) Color.White else Color.Transparent, shape).padding(if (on) 4.dp else 0.dp)) {
                        if (picture != null) Image(picture, null, Modifier.fillMaxSize().clip(RoundedCornerShape(7.dp)), contentScale = ContentScale.Crop, colorFilter = color)
                    }
                    Text(name, color = if (on) Color.White else Mo.Dim, fontSize = 11.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun Part(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.width(92.dp), color = Color.White, fontSize = 12.sp, maxLines = 1)
        ThinSlider(value, onChange, range, Modifier.weight(1f), color = Color.White)
    }
}
