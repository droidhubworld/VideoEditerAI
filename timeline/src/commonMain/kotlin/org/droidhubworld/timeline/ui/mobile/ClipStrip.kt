package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.ui.*

/** Poore parde wale tool (Crop, Rotate, Remove background) me timeline ki jagah: usi clip ki tasveerein, playhead aur ▶. `part` 0..1. */
@Composable
internal fun ClipStrip(host: TimelineHost, path: String?, from: Double, seconds: Double, part: Float, clock: String, playing: Boolean, onPlay: () -> Unit, onSeek: (Float) -> Unit) {
    val seek by rememberUpdatedState(onSeek)
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IconBtn(if (playing) Icon.Pause else Icon.Play, onPlay, size = 22.dp, tint = Mo.Text)
        Box(Modifier.weight(1f).height(40.dp)) {
            FilmStrip(host, path, from, seconds)
            Canvas(Modifier.matchParentSize()
                .pointerInput(Unit) { detectTapGestures { seek((it.x / size.width).coerceIn(0f, 1f)) } }
                .pointerInput(Unit) { detectHorizontalDragGestures { move, _ -> move.consume(); seek((move.position.x / size.width).coerceIn(0f, 1f)) } }) {
                val x = (size.width * part).coerceIn(1.5.dp.toPx(), size.width - 1.5.dp.toPx())
                drawLine(Mo.Playhead, Offset(x, 0f), Offset(x, size.height), 2.5.dp.toPx()); drawCircle(Mo.Playhead, 3.5.dp.toPx(), Offset(x, 2.dp.toPx()))
            }
        }
        Text(clock, color = Mo.Sub, fontSize = 11.sp, maxLines = 1)
    }
}
