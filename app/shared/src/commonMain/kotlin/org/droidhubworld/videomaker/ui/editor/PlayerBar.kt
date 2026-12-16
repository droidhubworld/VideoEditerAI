package org.droidhubworld.videomaker.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Preview ke neeche: peeche/aage, play, stop, seek patti, timecode. Play abhi bina aawaz (frame badalte hain). */
@Composable
internal fun PlayerBar(time: Double, total: Double, playing: Boolean, onSeek: (Double) -> Unit, onPlay: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconBtn(Icon.Prev, { onSeek(time - 1.0 / 30) }, size = 18.dp)
            IconBtn(Icon.Next, { onSeek(time + 1.0 / 30) }, size = 18.dp)
            IconBtn(if (playing) Icon.Pause else Icon.Play, onPlay, size = 18.dp)
            IconBtn(Icon.Stop, { if (playing) onPlay(); onSeek(0.0) }, size = 18.dp)
            ThinSlider(time.toFloat(), { onSeek(it.toDouble()) }, 0f..total.toFloat().coerceAtLeast(0.1f), Modifier.weight(1f))
            Text("{   }", color = Ed.Dim, fontSize = 13.sp)
            Text(timecode(time), Modifier.background(Ed.Field).padding(horizontal = 10.dp, vertical = 5.dp), color = Ed.Text, fontSize = 14.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            listOf(Icon.Monitor, Icon.Camera, Icon.Volume, Icon.Full).forEach { IconBtn(it, enabled = false, size = 18.dp) }
        }
    }
}
