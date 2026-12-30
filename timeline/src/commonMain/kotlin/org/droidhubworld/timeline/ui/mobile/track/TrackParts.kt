package org.droidhubworld.timeline.ui.mobile.track

import androidx.compose.material3.Text
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.ui.mobile.easeLine
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import org.droidhubworld.timeline.model.Keys
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.mobile.Mo

private const val HEAD = 25f     // baayen khane me ek nishan ki chaudai

/** Keyframe ke heere (patti ke andar). */
/** Chuni patti par kiske ◆: 0 jagah / naap, 1 mask (uska popup khula), 2 volume (Keyframe ka Volume tab). */
internal val LocalMarkKind = androidx.compose.runtime.compositionLocalOf { 0 }
@Composable
internal fun marksOf(keys: String, mask: String, sound: String): String {
    val times = when (LocalMarkKind.current) { 0 -> return keys; 1 -> org.droidhubworld.timeline.model.MaskKeys.times(mask); else -> org.droidhubworld.timeline.model.SoundTune.parse(sound).points.map { it.first } }
    return Keys.write(times.map { org.droidhubworld.timeline.model.Key(it) })
}

@Composable
internal fun BoxScope.KeyMarks(keys: String, dpPerSec: Float, origin: Double, time: () -> Double, cut: Float = 0f, /** Do ◆ ke beech ka graph dabaya: us beech ka samay. */ onGraph: ((Double) -> Unit)? = null) {
    if (keys.isEmpty()) return
    val list = remember(keys) { Keys.parse(keys) }
    if (onGraph != null) list.zipWithNext().forEach { (a, b) ->
        val gap = ((b.t - a.t) * dpPerSec).toFloat(); val wide = if (gap >= 96f) 72f else 22f
        // seedhi chaal par kuchh nahi (video jaisa); jagah kam ho to sirf chitra
        if (a.ease.isNotEmpty() && gap >= 40f) Row(Modifier.align(Alignment.BottomStart).offset((((a.t + b.t) / 2 * dpPerSec).toFloat() - cut - wide / 2).dp, (-3).dp).size(wide.dp, 16.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xCC000000)).border(1.dp, Mo.Pick, RoundedCornerShape(4.dp))
            .clickable { onGraph(origin + (a.t + b.t) / 2) }.padding(horizontal = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            androidx.compose.foundation.Canvas(Modifier.size(15.dp, 12.dp)) { easeLine(a.ease, Mo.Pick, androidx.compose.ui.geometry.Rect(1.dp.toPx(), 3.dp.toPx(), size.width - 1.dp.toPx(), size.height - 3.dp.toPx())) }
            if (wide > 30f) Text(org.droidhubworld.timeline.ui.mobile.easeName(LocalEditorLabels.current, a.ease), color = Color.White, fontSize = 9.sp, lineHeight = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    list.forEach { key ->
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

/** Chuni clip / overlay ka peela kinara; ungli lagte hi (`held`) safed. `content` = beech ka nishan. */
@Composable
internal fun EdgeGrip(left: Boolean, held: Boolean, content: @Composable BoxScope.() -> Unit) {
    val round = if (left) RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp) else RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp)
    Box(Modifier.fillMaxSize().clip(round).background(if (held) Color.White else Mo.Pick), contentAlignment = Alignment.Center, content = content)
}

private const val REACH = 14f   // dikhne wale kinare se itna bahar aur andar bhi pakad me aata hai (dp)
private const val PULL = 4f     // itna khinchne par hi kinara hilta hai: sirf chhune se kuchh na badle

/**
 * Khinchne wala kinara: dikhta `width` jitna hai (`x` se), pakad `REACH` zyada. `room` = patti ki lambai: chhoti patti me andar kam,
 * taaki beech me dabane ki jagah bache. `start`, har px par `move`, aakhir me `end`; ruk jaye to `cancel`. `grip` ko pata: pakda hua hai?
 */
@Composable
internal fun PullEdge(left: Boolean, x: Float, y: Dp, width: Float, height: Dp, room: Float, vararg keys: Any?, modifier: Modifier = Modifier,
    start: () -> Unit, move: (Float) -> Unit, end: () -> Unit, cancel: () -> Unit, grip: @Composable BoxScope.(Boolean) -> Unit) {
    var held by remember { mutableStateOf(false) }
    val inner = minOf(REACH, maxOf(0f, room / 4))
    val before = if (left) REACH else inner
    Box(modifier.offset((x - before).dp, y).width((width + REACH + inner).dp).height(height).pulls(*keys, hold = { held = it }, start = start, move = move, end = end, cancel = cancel)) {
        Box(Modifier.offset(before.dp).width(width.dp).fillMaxHeight(), contentAlignment = Alignment.Center) { grip(held) }
    }
}

/**
 * Ungli kahan hai, parde ke hisaab se. Khinchti cheez khud ungli ke saath chalti hai: uske apne hisaab se ungli hilti hi nahi,
 * aur Compose aise move bhejta hi nahi (patti aadhi doori chalti thi). Isliye doori hamesha yahan se naapo.
 */
private class Finger { var at: LayoutCoordinates? = null; fun of(p: Offset) = at?.takeIf { it.isAttached }?.localToRoot(p) ?: p }

/** Ungli lagte hi pakad apni: tirchhi chaal ko timeline ka scroll nahi chheen sakta. Doosri ungli lage to chhod do. */
@Composable
private fun Modifier.pulls(vararg keys: Any?, hold: (Boolean) -> Unit, start: () -> Unit, move: (Float) -> Unit, end: () -> Unit, cancel: () -> Unit): Modifier {
    val finger = remember { Finger() }
    return onPlaced { finger.at = it }.pointerInput(*keys) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val from = finger.of(down.position).x
            down.consume(); hold(true)
            var told = 0f   // `move` ko ab tak kitna bataya
            var going = false; var done = false
            try {
                follow(down.id, { done = true }) { p ->
                    val far = finger.of(p).x - from
                    if (!going && abs(far) > PULL * density) { going = true; start() }
                    if (going) { move(far - told); told = far }
                }
            } finally {
                hold(false)
                if (going) if (done) end() else cancel()
            }
        }
    }
}

/** Ungli uthne tak har jagah batao (uthne wali bhi) aur chaal apne paas rakho; `done` = theek se uthi. */
private suspend fun AwaitPointerEventScope.follow(id: PointerId, done: () -> Unit, at: (Offset) -> Unit) {
    while (true) {
        val event = awaitPointerEvent()
        val change = event.changes.firstOrNull { it.id == id } ?: return
        if (event.changes.count { it.pressed } > 1) return
        at(change.position)
        val up = !change.pressed
        change.consume()
        if (up) return done()
    }
}

/**
 * Patti khiskana, chuni ho ya na ho ek hi ishara: dabakar rakho (`lift`), phir khincho (`move` = shuru se kul doori, px), chhodo (`drop`).
 * Bina ruke khincho to timeline sarakti hai. Hile bina chhoda to `cancel`.
 */
@Composable
internal fun Modifier.holdMove(vararg keys: Any?, lift: () -> Unit, move: (Offset) -> Unit, drop: () -> Unit, cancel: () -> Unit): Modifier {
    val finger = remember { Finger() }
    val onLift by rememberUpdatedState(lift)
    return onPlaced { finger.at = it }.pointerInput(*keys) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val from = finger.of(down.position)
            awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
            onLift()
            var moved = false; var done = false
            try {
                follow(down.id, { done = true }) { p ->
                    val far = finger.of(p) - from
                    if (far.getDistance() > PULL * density) moved = true
                    if (moved) move(far)
                }
            } finally { if (done && moved) drop() else cancel() }
        }
    }
}

/** Timeline par chuni clip ka kinara: patla, har track par ek jaisa (user, 29 disambar). */
internal val PICK_EDGE = 1.5.dp

/** Uthai hui patti ka roop: zara badi, safed kinara. */
internal fun Modifier.lifted(on: Boolean) = if (!on) this else graphicsLayer { scaleY = 1.14f; shadowElevation = 8.dp.toPx() }.border(2.dp, Color.White, RoundedCornerShape(7.dp))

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
