package org.droidhubworld.timeline.ui.mobile.track

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import org.droidhubworld.timeline.model.Keys
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.mobile.Mo

private const val HEAD = 25f     // baayen khane me ek nishan ki chaudai

/** Keyframe ke heere (patti ke andar). */
@Composable
internal fun BoxScope.KeyMarks(keys: String, dpPerSec: Float, origin: Double, time: () -> Double, cut: Float = 0f) {
    if (keys.isEmpty()) return
    remember(keys) { Keys.parse(keys) }.forEach { key ->
        // playhead isi keyframe par ho to peela
        val here by remember { derivedStateOf { abs(time() - (origin + key.t)) <= Keys.NEAR } }
        if (key.t >= -0.01) Box(Modifier.align(Alignment.BottomStart).offset(((key.t * dpPerSec).toFloat() - cut).dp - (if (here) 7.9f else 7.5f).dp, (-3).dp).size((if (here) 15.75f else 15f).dp).rotate(45f).background(if (here) Mo.Pick else Color.White).border(1.dp, Color.Black))
    }
}

/** Ek patti ka rangeen tukda: nishan aur naam. */
@Composable
internal fun TrackBlock(modifier: Modifier, fill: Color, line: Color, content: @Composable RowScope.() -> Unit) {
    val shape = RoundedCornerShape(7.dp)
    Row(modifier.clip(shape).background(fill).border(1.dp, line, shape).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp), content = content)
}

/** Chuni clip / overlay ka peela kinara; `content` = beech ka nishan. */
@Composable
internal fun EdgeGrip(left: Boolean, modifier: Modifier, content: @Composable BoxScope.() -> Unit) {
    val round = if (left) RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp) else RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp)
    Box(modifier.width(HANDLE.dp).clip(round).background(Mo.Pick), contentAlignment = Alignment.Center, content = content)
}

/** Aade khinchna: `start`, har px par `move`, aakhir me `end`; ruk jaye to `cancel`. */
internal fun Modifier.pulls(vararg keys: Any?, start: () -> Unit, move: (Float) -> Unit, end: () -> Unit, cancel: () -> Unit) = pointerInput(*keys) {
    detectHorizontalDragGestures(onDragStart = { start() }, onDragEnd = end, onDragCancel = cancel) { change, dx -> change.consume(); move(dx) }
}

/**
 * Baayen sthir khane ki ek patti: [type] [aankh] [awaaz]. `eye`: (band hai?, dabane par), `sound`: (chup hai?, dabane par).
 * `grip`: type wale nishan ko pakadne ka kaam.
 */
@Composable
internal fun TrackHead(y: Float, height: Float, type: Icon, grip: Modifier? = null, eye: Pair<Boolean, () -> Unit>? = null, sound: Pair<Boolean, () -> Unit>? = null) {
    Row(Modifier.offset(y = y.dp).width((HEADS - 4f).dp).height(height.dp).clip(RoundedCornerShape(7.dp)).background(Mo.Surface), verticalAlignment = Alignment.CenterVertically) {
        Box((grip ?: Modifier).width(HEAD.dp).fillMaxHeight(), contentAlignment = Alignment.Center) { EdIcon(type, 16.dp, Mo.Dim) }
        if (eye != null) Box(Modifier.width(HEAD.dp).fillMaxHeight().clickable(onClick = eye.second), contentAlignment = Alignment.Center) {
            EdIcon(if (eye.first) Icon.EyeOff else Icon.Eye, 16.dp, if (eye.first) Mo.Dim else Mo.Text)
        }
        if (sound != null) Box(Modifier.width(HEAD.dp).fillMaxHeight().clickable(onClick = sound.second), contentAlignment = Alignment.Center) {
            EdIcon(if (sound.first) Icon.Mute else Icon.Speaker, 16.dp, if (sound.first) Mo.Dim else Mo.Text)
        }
    }
}
