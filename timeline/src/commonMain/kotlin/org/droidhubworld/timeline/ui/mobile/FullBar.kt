package org.droidhubworld.timeline.ui.mobile

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.droidhubworld.timeline.model.Chapters
import org.droidhubworld.timeline.ui.*

/**
 * Poori screen wala preview: chalao / roko, samay ki patti, wapas. Tasveer chhuo to patti chhupti / aati hai; chalte waqt thodi der me khud chhupti hai.
 * Neeche ki cheezein (clip, overlay) yahan ungli se nahi hilti.
 */
@Composable
internal fun BoxScope.FullBar(time: Double, total: Double, playing: Boolean, onPlay: () -> Unit, onSeek: (Double) -> Unit, onExit: () -> Unit) {
    var shown by remember { mutableStateOf(true) }; var touched by remember { mutableStateOf(0) }
    LaunchedEffect(playing, shown, touched) { if (playing && shown) { delay(2500); shown = false } }
    LaunchedEffect(playing) { if (!playing) shown = true }   // ruka ya khatm hua: button saamne
    Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { shown = !shown } })
    AnimatedVisibility(shown, Modifier.align(Alignment.BottomCenter), enter = fadeIn(), exit = fadeOut()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp).glass(RoundedCornerShape(16.dp)).padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBtn(if (playing) Icon.Pause else Icon.Play, { touched++; onPlay() }, total > 0, size = 26.dp, tint = Mo.Text)
            Text(Chapters.clock(time), Modifier.padding(horizontal = 6.dp), color = Mo.Text, fontSize = 12.sp, maxLines = 1)
            ThinSlider(time.toFloat(), { touched++; onSeek(it.toDouble()) }, 0f..total.toFloat().coerceAtLeast(.1f), Modifier.weight(1f), color = Mo.Pick)
            Text(Chapters.clock(total), Modifier.padding(horizontal = 6.dp), color = Mo.Text, fontSize = 12.sp, maxLines = 1)
            IconBtn(Icon.Full, onExit, size = 22.dp, tint = Mo.Text)
        }
    }
}
