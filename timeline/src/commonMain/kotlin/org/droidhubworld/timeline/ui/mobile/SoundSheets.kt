package org.droidhubworld.timeline.ui.mobile

import org.droidhubworld.timeline.model.Remake
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.host.Prop
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.host.prop
import org.droidhubworld.timeline.model.AudioFx
import org.droidhubworld.timeline.model.Loudness
import org.droidhubworld.timeline.ui.*
import kotlin.math.roundToInt

/* Phone ke aawaz wale tools (design M114–M121): Volume, Cleanup, Voice effects, Extract audio. */

private val Teal = Color(0xFF2FB9A6)

/** 0:05 jaisa. */
internal fun clockOf(seconds: Double) = seconds.roundToInt().let { "${it / 60}:${(it % 60).toString().padStart(2, '0')}" }

/** `path` ke `from`..`from + seconds` ki asli lehar. */
@Composable
internal fun Wave(host: TimelineHost, path: String?, from: Double, seconds: Double, color: Color, modifier: Modifier) {
    if (path != null) LaunchedEffect(path, from, seconds) { WaveCache.load(host, path, from, from + seconds) }
    val read = path?.let { WaveCache.reader(it) }
    Canvas(modifier) {
        val step = 4.dp.toPx()
        val n = (size.width / step).toInt().coerceAtLeast(1)
        for (i in 0 until n) {
            val level = read?.invoke(from + seconds * i / n, from + seconds * (i + 1) / n) ?: 0f
            val half = maxOf(1.dp.toPx(), level * size.height / 2)
            val x = i * step + step / 2
            drawLine(color, Offset(x, size.height / 2 - half), Offset(x, size.height / 2 + half), 2.dp.toPx(), StrokeCap.Round)
        }
    }
}

/** Haalat ki patti: hara bindu, baat, aur daayen ek button. */
@Composable
internal fun StatusRow(text: String, on: Boolean, action: @Composable () -> Unit = {}) =
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp).clip(RoundedCornerShape(10.dp)).background(if (on) Color(0xFF1E2E28) else PaneFill).padding(start = 12.dp, end = 6.dp).heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(if (on) Color(0xFF4CD964) else Mo.Dim))
        Text(text, Modifier.weight(1f).padding(vertical = 6.dp), color = Mo.Text, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        action()
    }

@Composable
private fun ValueBox(text: String) = Text(text, Modifier.widthIn(min = 52.dp).clip(RoundedCornerShape(8.dp)).background(PaneFill).padding(horizontal = 8.dp, vertical = 5.dp),
    color = Mo.Text, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = androidx.compose.ui.text.style.TextAlign.Center)

/** Naam, lakeeron wali patti aur maan ka dabba; neeche dono sire. */
@Composable
internal fun RulerRow(name: String, shown: String, value: Float, low: String, high: String, onChange: (Float) -> Unit) =
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)) {
        Text(name, color = Mo.Sub, fontSize = 12.sp, maxLines = 1)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                SheetSlider(value, onChange, Modifier.fillMaxWidth(), ticks = 20)
                SheetMarks(listOf(0f to low, 1f to high))
            }
            Spacer(Modifier.width(8.dp))
            ValueBox(shown)
        }
    }

@Composable
internal fun BottomRow(content: @Composable RowScope.() -> Unit) =
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), content = content)

@Composable
internal fun PhoneVolumeSheet(
    volume: Double, fadeIn: Double, fadeOut: Double, all: Boolean, onAll: (Boolean) -> Unit,
    onChange: (Double, Double, Double) -> Unit, onCancel: () -> Unit, onDone: () -> Unit, fade: Boolean = false,
) {
    val s = LocalEditorLabels.current
    var before by remember { mutableStateOf(1.0) }   // Mute hataane par yahi aawaz
    val muted = volume == 0.0
    fun second(name: String, v: Double, set: (Double) -> Unit) = RulerValue(name, (v * 10).roundToInt(), 0, (Loudness.MAX_FADE * 10).roundToInt(), show = { "${it / 10.0}s" }, dot = v > 0) { set(it / 10.0) }
    ToolSheet(s.volumeLabel.replace('\n', ' '), onCancel, onDone, Modifier.fillMaxHeight(), toggle = s.applyAll, on = all, onToggle = onAll) {
        Column(Modifier.fillMaxWidth().weight(1f)) {
            RulerPick(listOf(
                RulerValue(s.volumeLabel.replace('\n', ' '), (volume * 100).roundToInt(), 0, (Loudness.MAX * 100).roundToInt()) { onChange(it / 100.0, fadeIn, fadeOut) },
                second(s.fadeIn, fadeIn) { onChange(volume, it, fadeOut) }, second(s.fadeOut, fadeOut) { onChange(volume, fadeIn, it) },
            ), if (fade) s.fadeIn else "")
        }
        PopupTabs(emptyList(), -1, {}, s.reset, { onChange(1.0, 0.0, 0.0) }) {
            SheetPill(s.mute, { if (muted) onChange(before, fadeIn, fadeOut) else { before = volume; onChange(0.0, fadeIn, fadeOut) } }, on = muted)
        }
    }
}

/**
 * Shor hatana. Slider chhodne ke thodi der baad hi file banti hai (har baar ffmpeg chalta hai).
 * `onChange(strength, highpass, clarity)`, `onRemove` = asli aawaz.
 */
@Composable
internal fun PhoneCleanupSheet(
    fx: AudioFx.Fx, host: TimelineHost, path: String?, from: Double, seconds: Double, comparing: Boolean, all: Boolean, onAll: (Boolean) -> Unit,
    onChange: (Int, Int, Boolean) -> Unit, onRemove: () -> Unit, onCompare: () -> Unit, onCancel: () -> Unit, onDone: () -> Unit, /** Sirf bolne wali aawaz. */ onIsolate: () -> Unit = {},
) {
    val s = LocalEditorLabels.current
    val on = fx.clean != null || comparing   // milane ke dauraan bhi button rahe
    var strength by remember(fx.clean) { mutableStateOf(fx.clean ?: AudioFx.STRENGTH) }
    var hz by remember(fx.highpass) { mutableStateOf(fx.highpass) }
    var touched by remember(fx) { mutableStateOf(false) }
    LaunchedEffect(strength, hz) { if (touched) { delay(700); onChange(strength, hz, fx.enhance) } }
    ToolSheet(s.audioCleanup, onCancel, onDone, Modifier.fillMaxHeight(), toggle = s.applyAll, on = all, onToggle = onAll) {
        Column(Modifier.fillMaxWidth().weight(1f)) {
            StatusRow(s.prop(if (on) Prop.PHONE_NR_READY else Prop.PHONE_NR_OFF), on) {
                if (on) SheetPill(s.prop(Prop.PHONE_COMPARE), onCompare, on = comparing)
            }
            RulerPick(listOf(
                RulerValue(s.prop(Prop.PHONE_STRENGTH), strength, 0, 100) { strength = it; touched = true },
                RulerValue(s.prop(Prop.PHONE_HIGHPASS), hz / 5, 8, 40, show = { "${it * 5} Hz" }) { hz = it * 5; touched = true },
            ))
        }
        PopupTabs(emptyList(), -1, {}, s.reset, onRemove, short = true) { SheetPill(s.prop(Prop.ISOLATION), onIsolate, on = fx.isolate); Spacer(Modifier.width(6.dp)); SheetPill(s.prop(Prop.PHONE_CLARITY), { onChange(strength, hz, !fx.enhance) }, on = fx.enhance) }
    }
}

/** Kaun-se effect kis tab me (`Prop.PHONE_VOICE_TABS` ke kram me). */
internal val VOICE_TABS = listOf(
    listOf("", "deep", "high", "robot", "echo", "megaphone", "phone", "helium"),
    listOf("", "high", "helium", "monster", "deep"),
    listOf("", "robot", "alien"),
    listOf("", "alien", "robot", "ghost"),
    listOf("", "echo", "cave", "phone", "megaphone"),
)

@Composable
internal fun PhoneVoiceSheet(
    fx: AudioFx.Fx, all: Boolean, onAll: (Boolean) -> Unit, onPick: (String) -> Unit, onPitch: (Int) -> Unit,
    onCancel: () -> Unit, onDone: () -> Unit,
) {
    val s = LocalEditorLabels.current
    var tab by remember { mutableStateOf(VOICE_TABS.indexOfFirst { fx.voice in it }.coerceAtLeast(0)) }
    var pitch by remember(fx.pitch) { mutableStateOf(fx.pitch) }
    var touched by remember(fx) { mutableStateOf(false) }
    LaunchedEffect(pitch) { if (touched) { delay(700); if (pitch != fx.pitch) onPitch(pitch) } }
    fun name(id: String) = s.voiceFxNames.getOrElse((listOf("") + AudioFx.VOICES).indexOf(id)) { id }
    var side by remember { mutableStateOf(0) }
    ToolSheet(s.voiceEffects, onCancel, onDone, Modifier.fillMaxHeight(), toggle = s.applyAll, on = all, onToggle = onAll) {
        Column(Modifier.fillMaxWidth().weight(1f)) {
            if (side == 1) RulerPick(listOf(RulerValue(s.prop(Prop.PHONE_PITCH), pitch, -12, 12, show = { (if (it > 0) "+" else "") + it }) { pitch = it; touched = true }))
            else {
                SheetChips(s.prop(Prop.PHONE_VOICE_TABS).split(','), tab) { tab = it }
                TileRow(VOICE_TABS[tab], fx.voice, tab, ::name, onPick = onPick) { id -> if (id.isEmpty()) NoneMark() else VoiceFxArt(id, Modifier.fillMaxSize()) }
            }
        }
        PopupTabs(listOf(s.voiceEffects.replace('\n', ' '), s.prop(Prop.PHONE_PITCH)), side, { side = it }, s.reset.takeIf { side == 1 }, { pitch = 0; if (fx.pitch != 0) onPitch(0) })
    }
}

/** Aawaz alag patti par ja chuki hai; yahan sirf video ki aawaz chaalu / band aur wapas lena. */
@Composable
internal fun PhoneExtractSheet(
    host: TimelineHost, path: String?, from: Double, seconds: Double, muted: Boolean, onMuted: (Boolean) -> Unit, format: String, onFormat: (String) -> Unit,
    /** Chune roop me phone ke Music me; null = yahan nahi hota. */ onSave: (() -> Unit)?, onUndo: () -> Unit, onDone: () -> Unit,
) {
    val s = LocalEditorLabels.current
    ToolSheet(s.extractAudio, onUndo, onDone) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            StatusRow(s.prop(Prop.PHONE_EXTRACT_READY), true) { SheetPill(s.prop(Prop.PHONE_MUTE_ORIGINAL), { onMuted(!muted) }, on = muted) }
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(s.prop(Prop.PHONE_FORMAT), color = Mo.Sub, fontSize = 12.sp)
                Remake.AUDIO.forEach { type ->
                    val on = type == format
                    val shape = RoundedCornerShape(16.dp)
                    Text(type.uppercase(), Modifier.clip(shape).border(1.dp, if (on) Mo.Pick else Color(0xFF3A3A44), shape).clickable { if (!on) onFormat(type) }.padding(horizontal = 14.dp, vertical = 6.dp),
                        color = if (on) Mo.Pick else Mo.Dim, fontSize = 12.sp)
                }
            }
            if (onSave != null) Box(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 10.dp)) { PaneYellow("⬇  " + s.prop(Prop.SOUND_SAVE).substringBefore(',')) { onSave() } }
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp).clip(RoundedCornerShape(12.dp)).background(PaneFill).padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box {
                    Row(Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(6.dp))) {
                        repeat(7) { k -> Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFF34343E))) { rememberFrame(host, path, from + seconds * k / 7)?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } } }
                    }
                    Text(s.prop(Prop.PHONE_VIDEO_TRACK), Modifier.align(Alignment.CenterStart).padding(start = 4.dp).clip(RoundedCornerShape(4.dp)).background(Color.Black.copy(alpha = .55f)).padding(horizontal = 6.dp, vertical = 2.dp), color = Color.White, fontSize = 10.sp)
                }
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Teal.copy(alpha = .18f)).border(1.dp, Teal, RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 4.dp)) {
                    Wave(host, path, from, seconds, Teal, Modifier.fillMaxWidth().height(30.dp))
                    Text("${s.prop(Prop.PHONE_EXTRACTED)} · ${clockOf(seconds)}", color = Color.White, fontSize = 10.sp)
                }
            }
            BottomRow {
                SheetPill(s.prop(Prop.PHONE_KEEP_VIDEO_AUDIO), { onMuted(!muted) }, on = !muted)
                Spacer(Modifier.weight(1f))
                SheetPill("↺  " + s.prop(Prop.PHONE_UNDO_EXTRACT), onUndo)
            }
        }
    }
}
