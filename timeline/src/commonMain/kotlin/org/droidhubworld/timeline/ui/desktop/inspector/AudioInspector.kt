package org.droidhubworld.timeline.ui.desktop.inspector

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.*
import org.droidhubworld.timeline.ui.desktop.library.*
import kotlin.math.log10
import kotlin.math.round
import kotlin.math.roundToInt

private const val MAX_FADE = Loudness.MAX_FADE

/** Chuni awaaz (voiceover, gaana, nikali hui audio) ka Inspector: Basic, Beat Sync, Safai aur EQ, Awaaz. */
@Composable
internal fun AudioInspector(host: TimelineHost, state: DeskState, run: DeskCommands) {
    val s = LocalEditorLabels.current
    val timeline = state.timeline
    val i = state.voicePick
    val v = timeline.voices.getOrNull(i) ?: return
    val fx = AudioFx.parse(v.original, v.effects)
    val edits = rememberEdits(state, run, i)
    val tab = DeskLayout.soundTab
    fun put(change: (Voice) -> Voice): (Timeline) -> Timeline = { t -> t.copy(voices = t.voices.mapIndexed { k, o -> if (k == i) change(o) else o }) }
    fun sound(change: (AudioFx.Fx) -> AudioFx.Fx) = run.sound(change)
    fun resetBeats() { BeatCache.every = 1; BeatCache.tune(0.5f); DeskLayout.dot = 0; DeskLayout.beats = true; DeskLayout.snap = true }
    val reset = {
        when (tab) {
            0 -> { edits.once(put { it.copy(volume = 1.0, fadeIn = 0.0, fadeOut = 0.0, sound = "") }); if (fx.tempo != 1.0) sound { it.copy(tempo = 1.0) } }
            1 -> resetBeats()
            2 -> sound { AudioFx.Fx(voice = it.voice, pitch = it.pitch, mix = it.mix, tempo = it.tempo, tape = it.tape) }
            else -> sound { it.copy(voice = "", pitch = 0, mix = 100) }
        }
    }
    val tabs = listOf(Prop.BASIC, Prop.BEAT_SYNC, Prop.CLEANUP_EQ, Prop.VOICE_TAB).mapIndexed { n, w -> DeskTab(s.prop(w), n == tab) { DeskLayout.soundTab = n } }
    DeskInspector(s.prop(Prop.AUDIO_TITLE), run.deselect, reset, tabs, { Tip(s.prop(Prop.ON_HINT)) { OnOff(!v.muted) { on -> edits.once(put { it.copy(muted = !on) }) } } }) {
        key(i, tab) {
            DeskBody {
                if (v.muted) Text(s.prop(Prop.SOUND_OFF), Modifier.fillMaxWidth().clip(BOX).background(Ed.Accent.copy(alpha = 0.10f)).padding(8.dp), color = Ed.Text, fontSize = 11.sp, lineHeight = 15.sp)
                when (tab) {
                    0 -> SoundBasic(v, fx, edits, ::put, ::sound, run) { TuneRows(v.sound, 2, i, (state.time - v.start).coerceIn(0.0, v.duration), state.time >= v.start && state.time <= v.start + v.duration, edits) }
                    1 -> BeatTab(host, state, run, v)
                    2 -> CleanTab(fx, run, ::sound)
                    else -> VoiceTab(fx, run, ::sound)
                }
            }
        }
        Rule()
        Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolChip(Icon.Undo, s.reset.replace('\n', ' '), onClick = reset)
            if (state.canDelete) ToolChip(Icon.Trash, s.prop(Prop.DELETE_CLIP), onClick = run.delete)
        }
    }
}

/** Jo badlav nayi file banata hai: chhodne par hi lagta hai, khinchte waqt nahi. */
@Composable
private fun ApplySlider(name: String, value: Double, range: ClosedFloatingPointRange<Double>, unit: String = "", places: Int = 0, rest: Double = 0.0, enabled: Boolean = true, set: (Double) -> Unit) {
    var draft by remember(value) { mutableStateOf(value) }
    val now = rememberLive(draft)
    fun at(x: Double) = ((x - range.start) / (range.endInclusive - range.start)).toFloat().coerceIn(0f, 1f)
    fun put(x: Double) { if (x != value) set(x) }
    Row(Modifier.fillMaxWidth().heightIn(min = 26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Name(name, if (!enabled) null else ({ draft = rest; put(rest) }))
        Rail(at(draft), Modifier.weight(0.66f), at(rest), null, Ed.Accent, {}, { if (enabled) put(now.now) }) { f ->
            if (enabled) { val k = if (places == 0) 1.0 else 10.0; val x = round((range.start + f * (range.endInclusive - range.start)) * k) / k; now.now = x; draft = x }
        }
        if (enabled) NumberBox(draft, range, unit, Modifier.width(58.dp), places, if (places == 0) 1.0 else 0.1) { draft = it; put(it) }
        else Text(plain(draft, places) + unit, Modifier.width(58.dp), color = Ed.Dim, fontSize = 11.sp)
    }
}

private fun decibels(volume: Double) = if (volume <= 0.001) "−∞ dB" else (20 * log10(volume)).let { d -> (if (d >= 0.05) "+" else "") + plain(d, 1) + " dB" }

@Composable
private fun ColumnScope.SoundBasic(v: Voice, fx: AudioFx.Fx, edits: Edits, put: ((Voice) -> Voice) -> (Timeline) -> Timeline, sound: ((AudioFx.Fx) -> AudioFx.Fx) -> Unit, run: DeskCommands, tune: @Composable ColumnScope.() -> Unit) {
    val s = LocalEditorLabels.current
    Head(s.prop(Prop.VOL_FADE)) { Text(decibels(v.volume), color = Ed.Dim, fontSize = 11.sp) }
    SlideRow(s.prop(Prop.VOLUME), v.volume * 100, 0.0..Loudness.MAX * 100, edits, "%", rest = 100.0, color = Ed.Accent) { x -> put { it.copy(volume = x / 100) } }
    val fade = minOf(MAX_FADE, v.duration / 2)
    SlideRow(s.prop(Prop.FADE_IN), v.fadeIn, 0.0..fade, edits, "s", 1, rest = 0.0, color = Ed.Accent) { x -> put { it.copy(fadeIn = x) } }
    SlideRow(s.prop(Prop.FADE_OUT), v.fadeOut, 0.0..fade, edits, "s", 1, rest = 0.0, color = Ed.Accent) { x -> put { it.copy(fadeOut = x) } }
    if (v.fadeIn > 0 || v.fadeOut > 0) SegmentTabs(s.prop(Prop.AU_CURVES).split(','), v.fade) { k -> edits.once(put { it.copy(fade = k) }) }
    tune()
    Rule()
    Head(s.prop(Prop.ENHANCEMENT))
    Noise(fx, sound)
    SwitchRow(s.prop(Prop.SHOW_DOTS), DeskLayout.beats) { DeskLayout.beats = it }
    SwitchRow(s.prop(Prop.ISOLATION), fx.isolate) { on -> sound { it.copy(isolate = on) } }
    Rule()
    Head(s.prop(Prop.SPEED))
    ApplySlider(s.prop(Prop.SPEED), fx.tempo, 0.5..2.0, "x", 1, 1.0) { x -> sound { it.copy(tempo = x) } }
    CheckRow(s.prop(Prop.PITCH), !fx.tape, Ed.Accent) { if (fx.tempo == 1.0) run.say(s.prop(Prop.TN_TAPE_FIRST)) else sound { it.copy(tape = !it.tape) } }
    Note(s.prop(Prop.SPEED_NOTE))
}

@Composable
private fun Noise(fx: AudioFx.Fx, sound: ((AudioFx.Fx) -> AudioFx.Fx) -> Unit) {
    val s = LocalEditorLabels.current
    SwitchRow(s.prop(Prop.NOISE), fx.clean != null) { on -> sound { it.copy(clean = if (on) AudioFx.STRENGTH else null) } }
    fx.clean?.let { c -> ApplySlider(s.prop(Prop.STRENGTH), c.toDouble(), 0.0..100.0, "%", rest = AudioFx.STRENGTH.toDouble()) { x -> sound { it.copy(clean = x.roundToInt()) } } }
}

@Composable
private fun ColumnScope.BeatTab(host: TimelineHost, state: DeskState, run: DeskCommands, v: Voice) {
    val s = LocalEditorLabels.current
    val timeline = state.timeline
    val song = BeatCache.path(host, timeline, v.source)
    var again by remember { mutableStateOf(0) }
    LaunchedEffect(song, again) { if (song != null) BeatCache.load(host, song) }
    Head(s.prop(Prop.BEAT_DETECT))
    val all = BeatCache.raw(song).filter { it >= v.from && it <= v.from + v.duration }
    val bpm = Beats.perMinute(all)
    Column(Modifier.fillMaxWidth().clip(BOX).background(Ed.Field).border(1.dp, EDGE, BOX).padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("♪ " + soundName(timeline, v, s), color = Ed.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(when {
            Locks.sound(v) == Sound.VOICE -> s.prop(Prop.VOICE_NO_BEATS)
            all.isEmpty() -> s.prop(Prop.NO_BEATS)
            else -> "${all.size} " + s.prop(Prop.BEATS_FOUND) + (bpm?.let { "  ·  $it BPM" } ?: "")
        }, color = Ed.Dim, fontSize = 11.sp, lineHeight = 15.sp)
    }
    OutlineButton(s.prop(Prop.GENERATE), icon = Icon.Wave) { DeskLayout.beats = true; if (song != null) { BeatCache.forget(song); again++ } }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Name(s.prop(Prop.BEAT_MODE))
        Row(Modifier.weight(0.66f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Pick(s.prop(Prop.MAIN_BEATS), BeatCache.every == 4, Modifier.weight(1f)) { BeatCache.every = 4 }
            Pick(s.prop(Prop.ALL_BEATS), BeatCache.every == 1, Modifier.weight(1f)) { BeatCache.every = 1 }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Name(s.prop(Prop.DOT_COLOR))
        val names = s.prop(Prop.C_YELLOW, BEAT_COLORS.size)
        PickBox(names[DeskLayout.dot], names.mapIndexed { n, name -> MenuEntry(name, checked = n == DeskLayout.dot) { DeskLayout.dot = n } }, Modifier.weight(0.66f))
    }
    SwitchRow(s.prop(Prop.SHOW_DOTS), DeskLayout.beats) { DeskLayout.beats = it }
    SwitchRow(s.prop(Prop.SNAP_BEATS), DeskLayout.snap && DeskLayout.beats) { on -> DeskLayout.snap = on; if (on) DeskLayout.beats = true }
    val cuts = Beats.onTimeline(v, BeatCache.of(song, v))
    OutlineButton(s.prop(Prop.CUT_BEATS), icon = Icon.Cut) {
        val next = cuts.fold(run.now()) { t, at -> TimelineModel.split(t, at) }
        if (next != run.now()) run.edit(next) else run.say(s.prop(Prop.NO_BEATS))
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Name(s.prop(Prop.SENSITIVITY), { BeatCache.tune(0.5f) })
        Rail(BeatCache.sensitivity, Modifier.weight(0.66f), zero = 0.5f, onBegin = {}) { BeatCache.tune(it) }
        Text("${(BeatCache.sensitivity * 100).roundToInt()}%", Modifier.width(38.dp), color = Ed.Text, fontSize = 11.sp, textAlign = TextAlign.Center)
    }
}

/** Awaaz ka naam jaisa timeline par. */
internal fun soundName(timeline: Timeline, v: Voice, s: EditorLabels) = when (Locks.sound(v)) {
    Sound.AUDIO -> s.extractedAudio
    Sound.VOICE -> s.voiceover
    else -> v.original.ifEmpty { v.source }.let { src -> timeline.names[src]?.ifEmpty { null } ?: timeline.nameOf(src).substringBeforeLast('.') }
}

@Composable
private fun ColumnScope.CleanTab(fx: AudioFx.Fx, run: DeskCommands, sound: ((AudioFx.Fx) -> AudioFx.Fx) -> Unit) {
    val s = LocalEditorLabels.current
    Head(s.prop(Prop.ENHANCEMENT))
    Noise(fx, sound)
    SwitchRow(s.prop(Prop.DEHUM), fx.dehum) { on -> sound { it.copy(dehum = on) } }
    SwitchRow(s.prop(Prop.DEECHO), fx.dereverb) { on -> sound { it.copy(dereverb = on) } }
    SwitchRow(s.prop(Prop.ENHANCE), fx.enhance) { on -> sound { it.copy(enhance = on) } }
    Rule()
    Head(s.prop(Prop.EQUALIZER))
    val names = s.prop(Prop.EQ_FLAT, AudioFx.EQ_PRESETS.size)
    val preset = AudioFx.EQ_PRESETS.indexOf(fx.eq)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Name(s.prop(Prop.EQ_PRESET))
        PickBox(if (preset >= 0) names[preset] else s.prop(Prop.CUSTOM), names.mapIndexed { n, name -> MenuEntry(name, checked = n == preset) { sound { it.copy(eq = AudioFx.EQ_PRESETS[n]) } } }, Modifier.weight(0.66f))
    }
    listOf("60 Hz", "250 Hz", "1 kHz", "4 kHz", "16 kHz").forEachIndexed { b, name ->
        ApplySlider(name, fx.eq[b].toDouble(), -12.0..12.0, "dB") { x -> sound { it.copy(eq = it.eq.mapIndexed { n, g -> if (n == b) x.roundToInt() else g }) } }
    }
    SwitchRow(s.prop(Prop.LOWCUT), fx.lowcut) { on -> sound { it.copy(lowcut = on) } }
    Note(s.prop(Prop.SPEED_NOTE))
}

@Composable
private fun ColumnScope.VoiceTab(fx: AudioFx.Fx, run: DeskCommands, sound: ((AudioFx.Fx) -> AudioFx.Fx) -> Unit) {
    val s = LocalEditorLabels.current
    Head(s.prop(Prop.VOICE_FX))
    val ids = listOf("") + AudioFx.VOICES
    Cards(ids) { n, id, m ->
        val on = id == fx.voice
        Column(m.height(62.dp).clip(BOX).background(if (on) Ed.Accent.copy(alpha = .12f) else Ed.Field).border(if (on) 1.5.dp else 1.dp, if (on) Ed.Accent else EDGE, BOX).clickable { sound { it.copy(voice = id) } }.padding(5.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) {
            org.droidhubworld.timeline.ui.mobile.VoiceFxArt(id, Modifier.size(32.dp).clip(BOX))
            Text(s.voiceFxNames.getOrElse(n) { id }, color = if (on) Ed.Accent else Ed.Text, fontSize = 10.sp, lineHeight = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    Rule()
    Head(s.prop(Prop.TUNING))
    ApplySlider(s.prop(Prop.PITCH_SHIFT), fx.pitch.toDouble(), -12.0..12.0) { x -> sound { it.copy(pitch = x.roundToInt()) } }
    ApplySlider(s.prop(Prop.FORMANT), fx.formant.toDouble(), -6.0..6.0) { x -> sound { it.copy(formant = x.roundToInt()) } }
    ApplySlider(s.prop(Prop.MIX), fx.mix.toDouble(), 0.0..100.0, "%", rest = 100.0, enabled = fx.voice.isNotEmpty() || fx.pitch != 0) { x -> sound { it.copy(mix = x.roundToInt()) } }
    SwitchRow(s.prop(Prop.AUTOTUNE), fx.tune) { on -> sound { it.copy(tune = on) } }
    Note(s.prop(Prop.TUNE_NOTE))
    Note(s.prop(Prop.SPEED_NOTE))
}
