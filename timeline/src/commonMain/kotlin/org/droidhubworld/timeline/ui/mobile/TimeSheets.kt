package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.host.Prop
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.host.prop
import org.droidhubworld.timeline.model.Clip
import org.droidhubworld.timeline.model.SpeedCurve
import org.droidhubworld.timeline.ui.*
import kotlin.math.roundToInt

/* Phone ke samay wale tools (design M122–M143): Speed, Reverse, Replace, Rearrange. */

private val Line = Color(0xFF3A3A44)

/** Do tab, chune ke neeche peeli lakeer. */
@Composable
private fun Tabs(names: List<String>, picked: Int, onPick: (Int) -> Unit) = Row(Modifier.fillMaxWidth()) {
    names.forEachIndexed { i, name ->
        Column(Modifier.weight(1f).clickable { onPick(i) }.padding(top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(name, color = if (i == picked) Mo.Pick else Mo.Sub, fontSize = 13.sp, fontWeight = if (i == picked) FontWeight.Bold else FontWeight.Normal)
            Box(Modifier.padding(top = 6.dp).size(36.dp, 2.dp).background(if (i == picked) Mo.Pick else Color.Transparent))
        }
    }
}

/** Ruler ke padaav: barabar doori par, beech ka hisaab seedha. */
private val STOPS = listOf(0.1, 0.5, 1.0, 2.0, 5.0, 10.0, 100.0)
private fun placeOf(speed: Double): Float {
    val i = STOPS.indexOfLast { it <= speed + 1e-9 }.coerceIn(0, STOPS.size - 2)
    return ((i + (speed - STOPS[i]) / (STOPS[i + 1] - STOPS[i])) / (STOPS.size - 1)).toFloat().coerceIn(0f, 1f)
}
private fun speedAt(place: Float): Double {
    val k = place * (STOPS.size - 1)
    val i = k.toInt().coerceIn(0, STOPS.size - 2)
    return ((STOPS[i] + (STOPS[i + 1] - STOPS[i]) * (k - i)) * 10).roundToInt() / 10.0
}

/** Curve ke chips ka kram: design wale pehle, baaki app wale baad me. */
private val CHIPS = listOf("montage", "hero", "bullet", "jumpcut", "flashin", "highlight", "flashout", "pulse", "slowend")

@Composable
internal fun PhoneSpeedSheet(
    speed: Double, curve: String, seconds: Double, now: Double, all: Boolean, onAll: (Boolean) -> Unit,
    onSpeed: (Double) -> Unit, onCurve: (String) -> Unit, onSoon: () -> Unit, onCancel: () -> Unit, onDone: () -> Unit,
) {
    val s = LocalEditorLabels.current
    var tab by remember { mutableStateOf(if (curve.isEmpty()) 0 else 1) }
    ToolSheet(s.speedLabel, onCancel, onDone, toggle = s.applyAll, on = all, onToggle = onAll) {
        Tabs(listOf(s.speedNormal, s.speedCurve), tab) { tab = it }
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            if (tab == 0) {
                Text("${(speed * 10).roundToInt() / 10.0}x", Modifier.fillMaxWidth().padding(top = 10.dp), color = Mo.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text(if (speed > 1.0) s.prop(Prop.PHONE_FAST) else if (speed < 1.0) s.prop(Prop.PHONE_SLOW) else s.speedNormal, Modifier.fillMaxWidth(), color = Mo.Dim, fontSize = 11.sp, textAlign = TextAlign.Center)
                Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)) {
                    SheetMarks(STOPS.mapIndexed { i, v -> i / (STOPS.size - 1f) to "${v}x".replace(".0x", "x") })
                    // 5x se aage abhi nahi
                    SheetSlider(placeOf(speed), { onSpeed(speedAt(it).coerceIn(SpeedCurve.SLOWEST, SpeedCurve.FASTEST)) }, Modifier.fillMaxWidth(), ticks = 60, from = placeOf(1.0))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    listOf(0.5, 1.0, 2.0, 5.0, 10.0).forEach { v ->
                        val on = speed == v
                        val shape = RoundedCornerShape(16.dp)
                        Text("${v}x".replace(".0x", "x"), Modifier.padding(horizontal = 4.dp).clip(shape).background(if (on) Mo.Pick.copy(alpha = .16f) else Color.Transparent).border(1.dp, if (on) Mo.Pick else Line, shape)
                            .clickable { if (v > SpeedCurve.FASTEST) onSoon() else onSpeed(v) }.padding(horizontal = 12.dp, vertical = 6.dp),
                            color = if (on) Mo.Pick else if (v > SpeedCurve.FASTEST) Mo.Dim else Mo.Text, fontSize = 12.sp)
                    }
                }
            } else {
                Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 14.dp, top = 8.dp)) {
                    Box(Modifier.width(32.dp).height(150.dp)) {
                        // oonchai wahi jo graph ki (log): 5x = 0.1, 1x = 0.43, 0.1x = 0.9
                        listOf("5x" to 8, "1x" to 57, "0.1x" to 128).forEach { (name, y) -> Text(name, Modifier.offset(y = y.dp), color = Mo.Dim, fontSize = 9.sp) }
                    }
                    Column(Modifier.weight(1f)) {
                        CurveEditor(curve, onCurve, ink = Mo.Pick, back = PaneFill) {
                            val id = curve.substringBefore('@')
                            val name = if (curve.isEmpty()) s.keyNone else if (SpeedCurve.id(curve) == "custom") s.customize
                                else s.curveNames.getOrElse(SpeedCurve.PRESETS.keys.indexOf(id)) { id }
                            Text("${s.prop(Prop.PHONE_PRESET)}: $name", Modifier.align(Alignment.TopEnd).padding(6.dp).clip(RoundedCornerShape(8.dp)).background(Color.Black.copy(alpha = .4f)).padding(horizontal = 8.dp, vertical = 2.dp), color = Mo.Sub, fontSize = 10.sp)
                        }
                    }
                }
                val ids = listOf("custom") + CHIPS
                val names = ids.map { id -> if (id == "custom") s.customize else s.curveNames.getOrElse(SpeedCurve.PRESETS.keys.indexOf(id)) { _ -> id } }
                SheetChips(names, if (curve.isEmpty()) -1 else ids.indexOf(if (SpeedCurve.id(curve) == "custom") "custom" else curve.substringBefore('@'))) {
                    onCurve(if (ids[it] == "custom") SpeedCurve.custom(SpeedCurve.points(curve)) else ids[it])
                }
            }
            Text("${s.durationShort}: ${(seconds * 10).roundToInt() / 10.0}s  →  ${(now * 10).roundToInt() / 10.0}s", Modifier.fillMaxWidth().padding(top = 6.dp), color = Mo.Sub, fontSize = 11.sp, textAlign = TextAlign.Center)
            BottomRow {
                // sur hamesha wahi rehta hai; band karne wala abhi nahi bana
                SheetPill(s.prop(Prop.PHONE_KEEP_PITCH), onSoon, on = true)
                Spacer(Modifier.weight(1f))
                SheetPill("↺  " + s.reset, { if (tab == 0) onSpeed(1.0) else onCurve("") })
            }
        }
    }
}

/** Clip ki chhoti tasveeron ki patti. */
@Composable
internal fun FilmStrip(host: TimelineHost, path: String?, from: Double, seconds: Double, backwards: Boolean = false, count: Int = 8, modifier: Modifier = Modifier.fillMaxWidth().height(40.dp)) =
    Row(modifier.clip(RoundedCornerShape(6.dp))) {
        repeat(count) { k ->
            val at = if (backwards) count - 1 - k else k
            Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFF34343E))) { rememberFrame(host, path, from + seconds * at / count)?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } }
        }
    }

/** `original` = abhi asli kram dikh raha hai. Ulti file khulte hi ban jati hai. */
@Composable
internal fun PhoneReverseSheet(
    host: TimelineHost, path: String?, from: Double, seconds: Double, original: Boolean, muted: Boolean, all: Boolean, onAll: (Boolean) -> Unit,
    onOriginal: (Boolean) -> Unit, onMuted: (Boolean) -> Unit, onPreview: () -> Unit, onReset: () -> Unit, onSoon: () -> Unit,
    onCancel: () -> Unit, onDone: () -> Unit,
) {
    val s = LocalEditorLabels.current
    ToolSheet(s.reverse, onCancel, onDone, toggle = s.applyAll, on = all, onToggle = onAll) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            StatusRow(s.prop(if (original) Prop.PHONE_REVERSE_ORIGINAL else Prop.PHONE_REVERSE_READY), !original) { SheetPill(s.prop(Prop.PHONE_PREVIEW), onPreview) }
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp).clip(RoundedCornerShape(12.dp)).background(PaneFill).padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box {
                    FilmStrip(host, path, from, seconds, !original)
                    Row(Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        val ends = listOf(clockOf(if (original) 0.0 else seconds), clockOf(if (original) seconds else 0.0))
                        ends.forEach { Text((if (original) "▶▶ " else "◀◀ ") + it, Modifier.clip(RoundedCornerShape(4.dp)).background(Color.Black.copy(alpha = .6f)).padding(horizontal = 4.dp), color = Mo.Pick, fontSize = 10.sp) }
                    }
                }
                if (!original) Text("${s.prop(Prop.PHONE_REVERSE_SEQ)} · ${clockOf(seconds)}", color = Mo.Dim, fontSize = 10.sp)
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // aawaz hamesha saath me ulti hoti hai; alag rakhna abhi nahi bana
                SheetPill(s.prop(Prop.PHONE_REVERSE_AUDIO), onSoon, Modifier.weight(1f), on = !original)
                SheetPill(s.prop(Prop.PHONE_MUTE_AUDIO), { onMuted(!muted) }, Modifier.weight(1f), on = muted)
            }
            BottomRow {
                SheetPill(s.prop(Prop.PHONE_ORIGINAL_ORDER), { onOriginal(!original) }, on = original)
                Spacer(Modifier.weight(1f))
                SheetPill("↺  " + s.reset, onReset)
            }
        }
    }
}

/** `media` = pehle se maujood videos / photos (`Clip.source` jaise); `picked` = abhi chuna hua. */
@Composable
internal fun PhoneReplaceSheet(
    host: TimelineHost, media: List<Pair<String, String?>>, picked: String?, keepEffects: Boolean, keepAudio: Boolean,
    onKeepEffects: (Boolean) -> Unit, onKeepAudio: (Boolean) -> Unit, onPick: (String) -> Unit, onBrowse: () -> Unit,
    onCancel: () -> Unit, onDone: () -> Unit,
) {
    val s = LocalEditorLabels.current
    ToolSheet(s.replace, onCancel, onDone, toggle = s.prop(Prop.PHONE_KEEP_EFFECTS), on = keepEffects, onToggle = onKeepEffects) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            StatusRow(s.prop(Prop.PHONE_PICK_MEDIA), true) { SheetPill(s.prop(Prop.PHONE_BROWSE), onBrowse) }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                media.forEach { (source, path) ->
                    val on = source == picked
                    val shape = RoundedCornerShape(10.dp)
                    Box(Modifier.size(76.dp).clip(shape).background(PaneFill).border(if (on) 2.dp else 0.dp, if (on) Mo.Pick else Color.Transparent, shape).clickable { onPick(source) }.padding(if (on) 3.dp else 0.dp)) {
                        rememberFrame(host, path, 0.0)?.let { Image(it, null, Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop) }
                    }
                }
            }
            if (picked != null) Text("${s.prop(Prop.PHONE_SELECTED)}: ${picked.substringAfterLast('/')}", Modifier.padding(horizontal = 14.dp, vertical = 6.dp), color = Mo.Sub, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            BottomRow {
                SheetPill(s.prop(Prop.PHONE_KEEP_AUDIO), { onKeepAudio(!keepAudio) }, on = keepAudio)
            }
        }
    }
}

/** Clip dabakar khincho to kram badalta hai. `keys` = har clip ki pakki pehchaan (khulte waqt ka number). */
@Composable
internal fun PhoneRearrangeSheet(
    host: TimelineHost, clips: List<Clip>, keys: List<Int>, paths: List<String?>, onMove: (Int, Int) -> Unit,
    onSort: () -> Unit, onReset: () -> Unit, onCancel: () -> Unit, onDone: () -> Unit,
) {
    val s = LocalEditorLabels.current
    var numbers by remember { mutableStateOf(true) }
    var held by remember { mutableStateOf<Int?>(null) }   // kis pehchaan ko pakda hai
    var pull by remember { mutableStateOf(0f) }
    val move by rememberUpdatedState(onMove)
    val order by rememberUpdatedState(keys)
    ToolSheet(s.rearrange, onCancel, onDone, toggle = s.prop(Prop.PHONE_SHOW_NUMBERS), on = numbers, onToggle = { numbers = it }) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            Text("💡  " + s.prop(Prop.PHONE_DRAG_TIP), Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF33301F)).padding(10.dp), color = Mo.Text, fontSize = 11.sp, lineHeight = 15.sp)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                clips.forEachIndexed { i, clip ->
                    val id = keys.getOrElse(i) { i }
                    key(id) {
                        val on = held == id
                        val shape = RoundedCornerShape(10.dp)
                        Column(Modifier.width(68.dp).graphicsLayer { translationX = if (on) pull else 0f; scaleX = if (on) 1.08f else 1f; scaleY = scaleX }.clip(shape).background(PaneFill)
                            .border(if (on) 2.dp else 1.dp, if (on) Mo.Pick else Line, shape)
                            .pointerInput(id) {
                                val card = 76.dp.toPx()
                                detectDragGesturesAfterLongPress(onDragStart = { held = id; pull = 0f }, onDragEnd = { held = null }, onDragCancel = { held = null }) { touch, by ->
                                    touch.consume()
                                    pull += by.x
                                    val at = order.indexOf(id)
                                    if (pull > card / 2 && at < order.lastIndex) { move(at, at + 1); pull -= card }
                                    else if (pull < -card / 2 && at > 0) { move(at, at - 1); pull += card }
                                }
                            }.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(60.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF34343E))) { rememberFrame(host, paths.getOrNull(i), clip.start)?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } }
                            Text((if (numbers) "#${i + 1} · " else "") + clockOf(clip.duration), Modifier.padding(top = 4.dp), color = if (on) Mo.Pick else Mo.Text, fontSize = 10.sp, maxLines = 1)
                            Text("≡", color = Mo.Dim, fontSize = 12.sp)
                        }
                    }
                }
            }
            BottomRow {
                SheetPill("⇅  " + s.prop(Prop.PHONE_AUTO_SORT), onSort)
                Spacer(Modifier.weight(1f))
                SheetPill("↺  " + s.prop(Prop.PHONE_RESET_ORDER), onReset)
            }
        }
    }
}
