package org.droidhubworld.timeline.ui.mobile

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
    onChange: (Double, Double, Double) -> Unit, onCancel: () -> Unit, onDone: () -> Unit,
) {
    val s = LocalEditorLabels.current
    var before by remember { mutableStateOf(1.0) }   // Mute hataane par yahi aawaz
    val muted = volume == 0.0
    fun tenth(part: Float) = (part * Loudness.MAX_FADE * 10).roundToInt() / 10.0
    ToolSheet(s.volumeLabel, onCancel, onDone, toggle = s.applyAll, on = all, onToggle = onAll) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp).clip(RoundedCornerShape(12.dp)).background(PaneFill).padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EdIcon(if (muted) Icon.Mute else Icon.Speaker, 18.dp, Mo.Text)
                    Text(s.volumeLabel.replace('\n', ' '), Modifier.weight(1f), color = Mo.Text, fontSize = 13.sp)
                    Text("${(volume * 100).roundToInt()}%", color = Mo.Pick, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                SheetSlider((volume / Loudness.MAX).toFloat(), { onChange((it * Loudness.MAX * 100).roundToInt() / 100.0, fadeIn, fadeOut) }, Modifier.fillMaxWidth(), ticks = 20)
                SheetMarks(listOf(0f to "0%", 0.5f to "100%", 1f to "200%"))
            }
            RulerRow(s.fadeIn, "${(fadeIn * 10).roundToInt() / 10.0}s", (fadeIn / Loudness.MAX_FADE).toFloat(), "0s", "5s") { onChange(volume, tenth(it), fadeOut) }
            RulerRow(s.fadeOut, "${(fadeOut * 10).roundToInt() / 10.0}s", (fadeOut / Loudness.MAX_FADE).toFloat(), "0s", "5s") { onChange(volume, fadeIn, tenth(it)) }
            BottomRow {
                SheetPill(s.mute, { if (muted) onChange(before, fadeIn, fadeOut) else { before = volume; onChange(0.0, fadeIn, fadeOut) } }, on = muted)
                Spacer(Modifier.weight(1f))
                SheetPill("↺  " + s.reset, { onChange(1.0, 0.0, 0.0) })
            }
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
    onChange: (Int, Int, Boolean) -> Unit, onRemove: () -> Unit, onCompare: () -> Unit, onCancel: () -> Unit, onDone: () -> Unit,
) {
    val s = LocalEditorLabels.current
    val on = fx.clean != null || comparing   // milane ke dauraan bhi button rahe
    var strength by remember(fx.clean) { mutableStateOf(fx.clean ?: AudioFx.STRENGTH) }
    var hz by remember(fx.highpass) { mutableStateOf(fx.highpass) }
    var touched by remember(fx) { mutableStateOf(false) }
    LaunchedEffect(strength, hz) { if (touched) { delay(700); onChange(strength, hz, fx.enhance) } }
    ToolSheet(s.audioCleanup, onCancel, onDone, toggle = s.applyAll, on = all, onToggle = onAll) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            StatusRow(s.prop(if (on) Prop.PHONE_NR_READY else Prop.PHONE_NR_OFF), on) {
                if (on) SheetPill(s.prop(Prop.PHONE_COMPARE), onCompare, on = comparing)
            }
            Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp).clip(RoundedCornerShape(10.dp)).background(PaneFill).padding(horizontal = 8.dp, vertical = 6.dp)) {
                Wave(host, path, from, seconds, Mo.Pick, Modifier.fillMaxWidth().height(40.dp))
                Text(s.prop(Prop.PHONE_CLEANED), Modifier.align(Alignment.BottomStart), color = Mo.Dim, fontSize = 9.sp)
            }
            RulerRow(s.prop(Prop.PHONE_STRENGTH), "$strength%", strength / 100f, "0%", "100%") { strength = (it * 100).roundToInt(); touched = true }
            RulerRow(s.prop(Prop.PHONE_HIGHPASS), "$hz Hz", (hz - 40) / 160f, "40 Hz", "200 Hz") { hz = (40 + it * 160).roundToInt() / 5 * 5; touched = true }
            BottomRow {
                SheetPill(s.prop(Prop.PHONE_CLARITY), { onChange(strength, hz, !fx.enhance) }, on = fx.enhance)
                Spacer(Modifier.weight(1f))
                SheetPill("↺  " + s.reset, onRemove)
            }
        }
    }
}

/** Kaun-se effect kis tab me (`Prop.PHONE_VOICE_TABS` ke kram me); "soon" = abhi bana nahi. */
internal val VOICE_TABS = listOf(
    listOf("", "deep", "high", "robot", "echo", "soon", "phone", "helium"),
    listOf("", "high", "helium", "monster", "deep"),
    listOf("", "robot", "alien"),
    listOf("", "alien", "robot", "ghost"),
    listOf("", "echo", "cave", "phone"),
)

@Composable
internal fun PhoneVoiceSheet(
    fx: AudioFx.Fx, all: Boolean, onAll: (Boolean) -> Unit, onPick: (String) -> Unit, onPitch: (Int) -> Unit, onSoon: () -> Unit,
    onCancel: () -> Unit, onDone: () -> Unit,
) {
    val s = LocalEditorLabels.current
    var tab by remember { mutableStateOf(VOICE_TABS.indexOfFirst { fx.voice in it }.coerceAtLeast(0)) }
    var pitch by remember(fx.pitch) { mutableStateOf(fx.pitch) }
    var touched by remember(fx) { mutableStateOf(false) }
    LaunchedEffect(pitch) { if (touched) { delay(700); if (pitch != fx.pitch) onPitch(pitch) } }
    fun name(id: String) = s.voiceFxNames.getOrElse((listOf("") + AudioFx.VOICES).indexOf(id)) { id }
    ToolSheet(s.voiceEffects, onCancel, onDone, toggle = s.applyAll, on = all, onToggle = onAll) {
        SheetChips(s.prop(Prop.PHONE_VOICE_TABS).split(','), tab) { tab = it }
        SheetGrid(VOICE_TABS[tab], Modifier.weight(1f)) { id, cell ->
            if (id == "soon") SheetTile(s.prop(Prop.PHONE_MEGAPHONE), false, onSoon, cell, inside = false, dim = true) { EdIcon(Icon.Speaker, 28.dp, Mo.Text) }
            else SheetTile(name(id), fx.voice == id, { onPick(id) }, cell, inside = false) {
                if (id.isEmpty()) NoneMark() else VoiceFxArt(id, Modifier.fillMaxSize())
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.prop(Prop.PHONE_PITCH), Modifier.weight(1f), color = Mo.Sub, fontSize = 12.sp, maxLines = 1)
                Text("${if (pitch > 0) "+" else ""}$pitch ${s.prop(Prop.PHONE_SEMITONES)}", color = Mo.Text, fontSize = 11.sp, maxLines = 1)
                Spacer(Modifier.width(8.dp))
                SheetPill("↺  " + s.reset, { pitch = 0; if (fx.pitch != 0) onPitch(0) })
            }
            SheetSlider((pitch + 12) / 24f, { pitch = (it * 24).roundToInt() - 12; touched = true }, Modifier.fillMaxWidth(), ticks = 24, from = 0.5f)
            SheetMarks(listOf(0f to "-12", 0.5f to "0", 1f to "+12"))
        }
    }
}

/** Aawaz alag patti par ja chuki hai; yahan sirf video ki aawaz chaalu / band aur wapas lena. */
@Composable
internal fun PhoneExtractSheet(
    host: TimelineHost, path: String?, from: Double, seconds: Double, muted: Boolean, onMuted: (Boolean) -> Unit, onSoon: () -> Unit,
    onUndo: () -> Unit, onDone: () -> Unit,
) {
    val s = LocalEditorLabels.current
    ToolSheet(s.extractAudio, onUndo, onDone) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            StatusRow(s.prop(Prop.PHONE_EXTRACT_READY), true) { SheetPill(s.prop(Prop.PHONE_MUTE_ORIGINAL), { onMuted(!muted) }, on = muted) }
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp).clip(RoundedCornerShape(12.dp)).background(PaneFill).padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box {
                    Row(Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(6.dp))) {
                        repeat(7) { k -> Box(Modifier.weight(1f).fillMaxHeight().background(Color(0xFF34343E))) { rememberFrame(host, path, from + seconds * k / 7)?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } } }
                    }
                    Text(s.prop(Prop.PHONE_VIDEO_TRACK), Modifier.align(Alignment.CenterStart).padding(start = 4.dp).clip(RoundedCornerShape(4.dp)).background(Color.Black.copy(alpha = .55f)).padding(horizontal = 6.dp, vertical = 2.dp), color = Color.White, fontSize = 10.sp)
                }
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(Teal.copy(alpha = .18f)).border(1.dp, Teal, RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 4.dp)) {
                    Wave(host, path, from, seconds, Teal, Modifier.fillMaxWidth().height(30.dp))
                    Text("${s.prop(Prop.PHONE_EXTRACTED)} · ${clockOf(seconds)}", Modifier.align(Alignment.BottomStart), color = Color.White, fontSize = 10.sp)
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(s.prop(Prop.PHONE_FORMAT), color = Mo.Sub, fontSize = 12.sp)
                listOf("AAC", "MP3", "WAV").forEachIndexed { i, name ->
                    val shape = RoundedCornerShape(16.dp)
                    Text(name, Modifier.clip(shape).border(1.dp, if (i == 0) Mo.Pick else Color(0xFF3A3A44), shape).clickable { if (i > 0) onSoon() }.padding(horizontal = 14.dp, vertical = 6.dp),
                        color = if (i == 0) Mo.Pick else Mo.Dim, fontSize = 12.sp)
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
