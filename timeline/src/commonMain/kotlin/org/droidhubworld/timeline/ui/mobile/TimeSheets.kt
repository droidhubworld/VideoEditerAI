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
import org.droidhubworld.timeline.model.Velocity
import org.droidhubworld.timeline.ui.*
import kotlin.math.roundToInt

/* Phone ke samay wale tools (design M122–M143): Speed, Reverse, Replace, Rearrange. */

private val Line = Color(0xFF3A3A44)

/** Curve ke chips ka kram: design wale pehle, baaki app wale baad me. */
private val CHIPS = listOf("montage", "hero", "bullet", "jumpcut", "flashin", "highlight", "flashout", "pulse", "slowend")

@Composable
internal fun PhoneSpeedSheet(
    speed: Double, curve: String, seconds: Double, now: Double, all: Boolean, onAll: (Boolean) -> Unit,
    tape: Boolean, onTape: (Boolean) -> Unit, smooth: Int, onSmooth: (Int) -> Unit, onSpeed: (Double) -> Unit, onCurve: (String) -> Unit, onCancel: () -> Unit, onDone: () -> Unit,
    /** Mukhya patti ki clip: Velocity (overlay par patti ke effect nahi lagte). */
    velocity: Boolean = false,
    /** Playhead clip me kahan (0..1). `onBig` = Curve khula: poori timeline jitna bada popup. */
    head: Double = 0.0, onBig: (Boolean) -> Unit = {},
) {
    val s = LocalEditorLabels.current
    var tab by remember { mutableStateOf(if (curve.isEmpty()) 0 else if (velocity && Velocity.of(curve) != null) 3 else 1) }
    val speeds = s.prop(Prop.VELOCITY_NAMES).split(',')
    LaunchedEffect(tab) { onBig(tab == 2) }
    fun short(v: Double) = "${v}x".replace(".0x", "x")
    ToolSheet(s.speedLabel.replace('\n', ' '), onCancel, onDone, Modifier.fillMaxHeight(), toggle = s.applyAll, on = all, onToggle = onAll) {
        Column(Modifier.fillMaxWidth().weight(1f)) {
            when (tab) {
                0 -> {
                    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                        listOf(0.5, 1.0, 2.0, 5.0, 10.0).forEach { v -> PaneChip(short(v), speed == v && curve.isEmpty()) { onSpeed(v) } }
                    }
                    Ruler((speed * 10).roundToInt(), (SpeedCurve.SLOWEST * 10).roundToInt(), (SpeedCurve.FASTEST * 10).roundToInt(), 7f, { short(it / 10.0) }, { it % 10 == 0 }) { onSpeed(it / 10.0) }
                }
                1 -> Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (listOf("") + CHIPS).forEach { id ->
                        val on = id == curve.substringBefore('@'); val shape = RoundedCornerShape(10.dp)
                        Column(Modifier.width(64.dp).clickable(interactionSource = null, indication = null) { onCurve(id) }, horizontalAlignment = Alignment.CenterHorizontally) {
                            CurvePicture(id, if (on) Mo.Pick else Color.White, Modifier.size(64.dp, 48.dp).clip(shape).background(PaneFill).border(if (on) 2.dp else 0.dp, if (on) Mo.Pick else Color.Transparent, shape))
                            Text(if (id.isEmpty()) s.keyNone else s.curveNames.getOrElse(SpeedCurve.PRESETS.keys.indexOf(id)) { id }, Modifier.padding(top = 4.dp), color = if (on) Mo.Pick else Mo.Sub, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                3 -> Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val picked = Velocity.of(curve)
                    (listOf<Velocity.Kind?>(null) + Velocity.KINDS).forEachIndexed { k, kind ->
                        val on = kind == picked; val ink = if (on) Mo.Pick else Color.White; val shape = RoundedCornerShape(10.dp)
                        Column(Modifier.width(72.dp).clickable(interactionSource = null, indication = null) { onCurve(kind?.curve.orEmpty()) }, horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(72.dp, 48.dp).clip(shape).background(PaneFill).border(if (on) 2.dp else 0.dp, if (on) Mo.Pick else Color.Transparent, shape), contentAlignment = Alignment.Center) {
                                if (kind == null) NoneMark() else {
                                    kind.hits.forEach { (u, _) -> Box(Modifier.align(androidx.compose.ui.BiasAlignment(u.toFloat() * 2 - 1, 0f)).width(4.dp).fillMaxHeight().background(Mo.Pick.copy(alpha = .45f))) }   // jhatka yahan
                                    CurvePicture(kind.curve, ink, Modifier.fillMaxSize())
                                }
                            }
                            Text(if (kind == null) s.keyNone else speeds.getOrElse(k) { kind.id }, Modifier.padding(top = 4.dp), color = if (on) Mo.Pick else Mo.Sub, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                else -> PaceGraph(curve, onCurve, seconds, now, head)
            }
            run {
                if (tab != 2) Text("${s.durationShort}: ${(seconds * 10).roundToInt() / 10.0}s  →  ${(now * 10).roundToInt() / 10.0}s", Modifier.fillMaxWidth().padding(vertical = 2.dp), color = Mo.Sub, fontSize = 11.sp, lineHeight = 14.sp, textAlign = TextAlign.Center)
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // band / jaldi / behtar: ek hi tap (reference: "Smooth: Better quality")
                    Row(Modifier.clip(RoundedCornerShape(18.dp)).border(1.dp, Line, RoundedCornerShape(18.dp)).padding(start = 10.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        val names = s.prop(Prop.SMOOTH_NAMES).split(',')
                        Text(names[0], Modifier.padding(end = 4.dp), color = Mo.Sub, fontSize = 12.sp, maxLines = 1)
                        names.drop(1).forEachIndexed { k, name -> Text(name, Modifier.padding(vertical = 2.dp).clip(RoundedCornerShape(16.dp)).background(if (k == smooth) (if (k == 0) PaneFill else Mo.Pick) else Color.Transparent).clickable { onSmooth(k) }.padding(horizontal = 7.dp, vertical = 6.dp),
                            color = if (k == smooth && k > 0) Color.Black else Mo.Text, fontSize = 12.sp, maxLines = 1) }
                    }
                    SheetPill(s.prop(Prop.PHONE_KEEP_PITCH), { onTape(!tape) }, on = !tape)
                }
            }
        }
        PopupTabs(listOf(s.speedNormal, s.prop(Prop.PHONE_PRESET), s.speedCurve) + if (velocity) speeds.take(1) else emptyList(), tab, { tab = it }, s.reset, { if (tab == 0) onSpeed(1.0) else onCurve("") })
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
    onOriginal: (Boolean) -> Unit, onMuted: (Boolean) -> Unit, onPreview: () -> Unit, onReset: () -> Unit, straight: Boolean, onStraight: (Boolean) -> Unit,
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
                SheetPill(s.prop(Prop.PHONE_REVERSE_AUDIO), { onStraight(!straight) }, Modifier.weight(1f), on = !original && !straight)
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
                            Box(Modifier.size(60.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF34343E))) { faced(rememberFrame(host, paths.getOrNull(i), clip.start), clip)?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } }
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
