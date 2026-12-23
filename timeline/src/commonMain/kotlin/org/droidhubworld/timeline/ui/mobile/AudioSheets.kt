package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.library.Audition
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.time.TimeSource

/*
 * Phone ke Sound (design M17-M22) aur Voiceover (M62-M75). Sara haal yahin, taaki `EditorCore` me ek hi cheez rahe
 * (wo function pehle hi bahut bada hai).
 */

internal const val AUDIO_VOICEOVER = 1
internal const val AUDIO_SOUND = 2

private const val SHORT = 0.3
private val VIDEO_TYPES = setOf("mp4", "mov", "mkv", "webm", "m4v", "3gp")

/** `open`: AUDIO_VOICEOVER ya AUDIO_SOUND. */
internal class SoundDesk : SheetDesk() {
    var target by mutableStateOf(-1)       // jis aawaz par kaam (voices me index)
    var recording by mutableStateOf(false)
    var muteVideo by mutableStateOf(true)
    var countdown by mutableStateOf(3)
    var duckDb by mutableStateOf(-12)
    var stop: () -> Unit = {}

    fun show(kind: Int, history: History, picked: Int, tab: Int = 0) { target = picked; begin(kind, history, tab) }
    /** Sheet band; record chal raha ho to pehle use timeline par rakho. */
    override fun close() { if (recording) stop(); super.close() }
    val prompting get() = open == AUDIO_VOICEOVER && tab == 0 || open == AUDIO_SOUND && tab == 4
}

/** Sheet ko editor se jo chahiye. */
internal class AudioLink(
    val host: TimelineHost, override val history: History, override val onHistory: (History) -> Unit, val time: Double, val playing: Boolean,
    val onPlay: () -> Unit, val onSeek: (Double) -> Unit, val onRecording: (Boolean) -> Unit, val prompter: Teleprompter,
    /** Aawaz number `i` ek baar chalao. */
    val hear: (Int) -> Unit,
) : SheetLink

/** Voiceover ki aawaz: library ke gaane / effect nahi. */
private fun Timeline.isTake(v: Voice) = shelf[v.file] != "music" && shelf[v.file] != "sfx"
private fun Timeline.target(desk: SoundDesk) = desk.target.takeIf { it in voices.indices } ?: voices.indexOfLast { isTake(it) }
private fun Timeline.isVideoSound(v: Voice) = v.file.substringAfterLast('.').lowercase() in VIDEO_TYPES

/* ------------------------------------------------------------------------------------------------- Voiceover */

@Composable
internal fun PhoneVoiceoverSheet(desk: SoundDesk, link: AudioLink) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    val names = s.prop(Prop.AU_VO_TABS).split(',')
    val timeline = link.history.present
    val at = timeline.target(desk)
    fun tab(i: Int) {
        if (desk.recording) return
        // Delete: dabate hi hatta hai; "Undo" se wapas
        if (i == 5 && desk.tab != 5) {
            val t = now.history.present
            val k = t.target(desk)
            if (k >= 0) { now.step(desk, Voices.delete(t, k)); desk.target = -1 }
        }
        desk.tab = i
    }
    PaneSheet(s.voiceover, listOf(Icon.Mic, Icon.Sparkle, Icon.Speaker, Icon.Gauge, Icon.Wave, Icon.Trash), names, desk.tab, ::tab, { now.restore(desk) }, { desk.close() }) {
        val voice = timeline.voices.getOrNull(at)
        when {
            desk.tab == 0 -> RecordPane(desk, link)
            desk.tab == 5 -> DeletedPane(desk, link)
            voice == null -> Empty(s.prop(Prop.AU_RECORD_FIRST), s.prop(Prop.AU_AGAIN)) { desk.tab = 0 }
            desk.tab == 1 -> EnhancePane(desk, link, at, voice)
            desk.tab == 2 -> VolumePane(desk, link, at, voice)
            desk.tab == 3 -> SpeedPane(desk, link, at, voice)
            else -> FadePane(desk, link, at, voice)
        }
    }
}

@Composable
private fun RecordPane(desk: SoundDesk, link: AudioLink) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    val host = link.host
    val prompter = link.prompter
    val timeline = link.history.present
    val session = rememberVoiceSession(host, timeline, link.time, link.playing, link.onPlay, link.onSeek,
        { on -> desk.recording = on; now.onRecording(on && desk.muteVideo) },
        { next ->
            val fresh = next.voices.indexOfFirst { v -> now.history.present.voices.none { it.source == v.source } }
            now.step(desk, next)
            if (fresh >= 0) desk.target = fresh
        })
    desk.stop = session.stop
    DisposableEffect(Unit) { onDispose { desk.stop = {}; desk.recording = false } }
    var counting by remember { mutableStateOf(0) }
    LaunchedEffect(counting) {
        if (counting > 0) { delay(1000); counting -= 1; if (counting == 0) session.start() }
    }
    var tenths by remember { mutableStateOf(0) }
    val levels = remember { mutableStateListOf<Float>() }
    LaunchedEffect(session.recording) {
        if (!session.recording) return@LaunchedEffect
        val mark = TimeSource.Monotonic.markNow()
        levels.clear(); tenths = 0
        while (true) {
            delay(80)
            tenths = (mark.elapsedNow().inWholeMilliseconds / 100).toInt()
            levels.add(host.recorder?.level ?: 0f)
            if (levels.size > 48) levels.removeAt(0)
        }
    }

    PaneCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(s.prop(Prop.AU_PROMPTER), Modifier.weight(1f), color = Mo.Text, fontSize = 13.sp, maxLines = 1)
            if (prompter.shown) Text(s.prop(Prop.AU_EDIT), Modifier.clickable { prompter.editing = true }.padding(horizontal = 8.dp, vertical = 6.dp), color = Mo.Pick, fontSize = 12.sp, maxLines = 1)
            SheetPill(if (prompter.shown) "ON" else s.prop(Prop.AU_OFF), { prompter.shown = !prompter.shown; prompter.settings = false }, on = prompter.shown)
        }
        if (prompter.shown && !session.recording) {
            // 1.0x = pehle wali raftaar
            val speed = (prompter.speed * 110f + 8f) / 35.5f
            SheetAmount(s.prop(Prop.AU_SCROLL), "${TimelineModel.round1(speed.toDouble())}x", (speed - 0.5f) / 1.5f, { prompter.speed = ((0.5f + it * 1.5f) * 35.5f - 8f) / 110f })
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(s.prop(Prop.AU_TEXT_SIZE), Modifier.weight(1f), color = Mo.Sub, fontSize = 12.sp, maxLines = 1)
                val sizes = listOf(16f, 20f, 26f)
                s.prop(Prop.AU_SIZES).split(',').forEachIndexed { i, name -> PaneChip(name, prompter.size == sizes[i]) { prompter.size = sizes[i] } }
            }
        }
    }

    PaneCard {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${(tenths / 600).toString().padStart(2, '0')}:${(tenths / 10 % 60).toString().padStart(2, '0')}.${tenths % 10}",
                color = Mo.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Canvas(Modifier.fillMaxWidth().height(24.dp)) {
                val step = size.width / 48
                for (i in 0 until 48) {
                    val level = levels.getOrNull(i) ?: 0f
                    val half = maxOf(1.dp.toPx(), level.coerceIn(0f, 1f) * size.height / 2)
                    val x = i * step + step / 2
                    drawLine(if (i < levels.size) Mo.Pick else PaneEdge, Offset(x, size.height / 2 - half), Offset(x, size.height / 2 + half), 2.dp.toPx(), StrokeCap.Round)
                }
            }
        }
    }

    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            SheetPill("↺  " + s.prop(Prop.AU_UNDO), {
                if (!session.recording && now.back(desk)) desk.target = -1
            })
        }
        Box(Modifier.size(64.dp).border(3.dp, Mo.Pick, CircleShape).padding(6.dp).clip(CircleShape).clickable {
            when {
                session.recording -> session.stop()
                counting > 0 -> counting = 0
                desk.countdown > 0 && host.recorder != null -> counting = desk.countdown
                else -> session.start()
            }
        }, contentAlignment = Alignment.Center) {
            Box(if (session.recording) Modifier.size(24.dp).clip(RoundedCornerShape(5.dp)).background(PaneRed) else Modifier.fillMaxSize().background(PaneRed, CircleShape))
            if (counting > 0) Text("$counting", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            SheetPill("${s.prop(Prop.AU_COUNTDOWN)}: ${if (desk.countdown == 0) s.prop(Prop.AU_OFF) else "${desk.countdown}s"}", {
                desk.countdown = when (desk.countdown) { 3 -> 5; 5 -> 0; else -> 3 }
            })
        }
    }
    Text(s.prop(if (session.recording) Prop.AU_TAP_STOP else Prop.AU_RECORD), Modifier.fillMaxWidth(), color = Mo.Sub, fontSize = 11.sp, textAlign = TextAlign.Center)
    PaneCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(s.prop(Prop.AU_MUTE_VIDEO), Modifier.weight(1f).padding(end = 6.dp), color = Mo.Text, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2)
            SheetPill(if (desk.muteVideo) "ON" else s.prop(Prop.AU_OFF), { if (!session.recording) desk.muteVideo = !desk.muteVideo }, on = desk.muteVideo)
        }
    }
}

/** Aawaz par `AudioFx` badlo: asli file se nayi file banti hai. Lautata hai (chal raha hai %, lagao). */
@Composable
private fun rememberEffects(desk: SoundDesk, link: AudioLink, at: Int): Pair<Int, ((AudioFx.Fx) -> AudioFx.Fx) -> Unit> {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(-1) }
    return busy to apply@{ change ->
        if (busy >= 0) return@apply
        val host = now.host
        if (!host.canMakeFiles) { host.message(s.comingSoon); return@apply }
        val t = now.history.present
        val v = t.voices.getOrNull(at) ?: return@apply
        val was = AudioFx.parse(v.original, v.effects)
        val next = change(was)
        if (next == was) return@apply
        val from = v.original.ifEmpty { v.source }
        val wanted = next.write()
        busy = 0
        scope.launch {
            try {
                val to = if (wanted.isEmpty()) from else host.resolve(t, from)?.let { host.processAudio(it, wanted) { p -> busy = p } }
                if (to == null) host.message(s.cleanupFailed)
                else {
                    val fresh = now.history.present
                    val k = fresh.voices.indexOf(v)
                    if (k >= 0) {
                        val done = Voices.retime(fresh, k, was.tempo, next.tempo, to, if (wanted.isEmpty()) "" else from, wanted)
                        now.commit(desk, done)
                        desk.target = k
                        now.hear(k)
                    }
                }
            } finally { busy = -1 }
        }
    }
}

@Composable
private fun Working(busy: Int) {
    val s = LocalEditorLabels.current
    if (busy >= 0) Text("${s.prop(Prop.AU_WORKING)} $busy%", Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), color = Mo.Pick, fontSize = 12.sp)
}

@Composable
private fun EnhancePane(desk: SoundDesk, link: AudioLink, at: Int, voice: Voice) {
    val s = LocalEditorLabels.current
    val (busy, apply) = rememberEffects(desk, link, at)
    val fx = AudioFx.parse(voice.original, voice.effects)
    var noise by remember(fx.clean) { mutableStateOf(fx.clean ?: 0) }
    var clarity by remember(fx.eq[3]) { mutableStateOf((fx.eq[3].coerceIn(0, 8) * 100) / 8) }
    var touched by remember(fx) { mutableStateOf(false) }
    // slider chhodne ke thodi der baad hi file banti hai
    LaunchedEffect(noise, clarity) {
        if (!touched) return@LaunchedEffect
        delay(700)
        apply { it.copy(clean = noise.takeIf { n -> n > 0 }, eq = it.eq.toMutableList().also { e -> e[3] = (clarity * 8f / 100).roundToInt() }) }
    }
    PaneCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(s.prop(Prop.AU_ENHANCE), Modifier.weight(1f), color = Mo.Text, fontSize = 13.sp, maxLines = 1)
            SheetPill(if (fx.enhance) "ON" else s.prop(Prop.AU_OFF), { apply { it.copy(enhance = !it.enhance) } }, on = fx.enhance)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(s.prop(Prop.DEECHO), Modifier.weight(1f), color = Mo.Text, fontSize = 13.sp, maxLines = 1)
            SheetPill(if (fx.dereverb) "ON" else s.prop(Prop.AU_OFF), { apply { it.copy(dereverb = !it.dereverb) } }, on = fx.dereverb)
        }
    }
    Working(busy)
    RulerRow(s.prop(Prop.AU_NOISE), "$noise%", noise / 100f, "0%", "100%") { noise = (it * 100).roundToInt(); touched = true }
    RulerRow(s.prop(Prop.AU_CLARITY), "$clarity%", clarity / 100f, "0%", "100%") { clarity = (it * 100).roundToInt(); touched = true }
    // Studio, Warm, Podcast, Crisp
    val presets = listOf(listOf(0, 0, 1, 2, 1), AudioFx.EQ_PRESETS[4], AudioFx.EQ_PRESETS[1], AudioFx.EQ_PRESETS[3])
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        s.prop(Prop.AU_PRESETS).split(',').forEachIndexed { i, name -> PaneChip(name, fx.eq == presets[i]) { apply { it.copy(eq = presets[i], enhance = true) } } }
    }
}

@Composable
private fun VolumePane(desk: SoundDesk, link: AudioLink, at: Int, voice: Voice) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    fun volume(value: Double) {
        val t = now.history.present
        now.commit(desk, t.copy(voices = t.voices.mapIndexed { i, v -> if (i == at) v.copy(volume = value) else v }))
        desk.target = at
    }
    val timeline = link.history.present
    val ducked = Ducking.restore(timeline) != timeline
    /** Music ke tukde badalne par aawazon ka kram badalta hai: chuni hui ko dhoondh kar rakho. */
    fun duck(on: Boolean, db: Int) {
        val t = now.history.present
        val mine = t.voices.getOrNull(at) ?: return
        val next = if (on) Ducking.apply(t, 10.0.pow(db / 20.0)) else Ducking.restore(t)
        if (next == t) { if (on && !ducked) now.host.message(s.prop(Prop.AU_NEED_MUSIC)); return }
        now.commit(desk, next)
        desk.target = next.voices.indexOf(mine)
    }
    PaneCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EdIcon(if (voice.volume == 0.0) Icon.Mute else Icon.Speaker, 18.dp, Mo.Text)
            Text(s.volumeLabel.replace('\n', ' '), Modifier.weight(1f), color = Mo.Text, fontSize = 13.sp)
            Text("${(voice.volume * 100).roundToInt()}%", color = Mo.Pick, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        SheetSlider((voice.volume / Loudness.MAX).toFloat(), { volume((it * Loudness.MAX * 100).roundToInt() / 100.0) }, Modifier.fillMaxWidth(), ticks = 20)
        SheetMarks(listOf(0f to "0%", 0.5f to "100%", 1f to "200%"))
    }
    TunePane(voice.sound, (link.time - voice.start).coerceIn(0.0, voice.duration), { link.onSeek(voice.start + it.coerceIn(0.0, maxOf(0.0, voice.duration - 0.02))) }) { step, edit ->
        val next = now.history.present.withTune(2, at, edit)
        if (step) now.step(desk, next) else now.commit(desk, next)
        desk.target = at
    }
    PaneCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(s.prop(Prop.AU_DUCK), Modifier.weight(1f).padding(end = 6.dp), color = Mo.Text, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2)
            SheetPill(if (ducked) "ON" else s.prop(Prop.AU_OFF), { duck(!ducked, desk.duckDb) }, on = ducked)
        }
        SheetAmount(s.prop(Prop.AU_DUCK_DEPTH), "${desk.duckDb} dB", (-desk.duckDb - 3) / 21f, {
            desk.duckDb = -(3 + (it * 21).roundToInt())
            if (ducked) duck(true, desk.duckDb)
        })
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(s.mute + " 0%" to 0.0, "100%" to 1.0, "150%" to 1.5, "200%" to 2.0).forEach { (name, value) -> PaneChip(name, voice.volume == value) { volume(value) } }
    }
}

@Composable
private fun SpeedPane(desk: SoundDesk, link: AudioLink, at: Int, voice: Voice) {
    val s = LocalEditorLabels.current
    val (busy, apply) = rememberEffects(desk, link, at)
    val tempo = AudioFx.parse(voice.original, voice.effects).tempo
    var speed by remember(tempo) { mutableStateOf(tempo) }
    LaunchedEffect(speed) { if (speed != tempo) { delay(700); apply { it.copy(tempo = speed) } } }
    PaneCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EdIcon(Icon.Gauge, 18.dp, Mo.Text)
            Text(s.prop(Prop.AU_SPEED), Modifier.weight(1f), color = Mo.Text, fontSize = 13.sp, maxLines = 1)
            Text("${speed}x", color = Mo.Pick, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        SheetSlider(((speed - 0.5) / 1.5).toFloat(), { speed = TimelineModel.round1(0.5 + it * 1.5) }, Modifier.fillMaxWidth(), ticks = 15)
        SheetMarks(listOf(0f to "0.5x", 0.333f to "1x", 1f to "2x"))
    }
    Working(busy)
    PaneCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(s.prop(Prop.AU_PITCH), Modifier.weight(1f).padding(end = 6.dp), color = Mo.Text, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2)
            val tape = AudioFx.parse(voice.original, voice.effects).tape
            SheetPill(if (tape) s.prop(Prop.AU_OFF) else "ON", { if (tempo == 1.0) link.host.message(s.prop(Prop.TN_TAPE_FIRST)) else apply { it.copy(tape = !it.tape) } }, on = !tape)
        }
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(0.8, 1.0, 1.2, 1.5).forEach { x -> PaneChip("${x}x", speed == x) { speed = x } }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)) {
        Text(s.prop(Prop.AU_DURATION), Modifier.weight(1f), color = Mo.Sub, fontSize = 12.sp)
        Text("${TimelineModel.round1(voice.duration * tempo / speed)}s  (1x: ${TimelineModel.round1(voice.duration * tempo)}s)", color = Mo.Text, fontSize = 12.sp)
    }
}

@Composable
private fun FadePane(desk: SoundDesk, link: AudioLink, at: Int, voice: Voice) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    fun fade(change: (Voice) -> Voice) {
        val t = now.history.present
        now.commit(desk, t.copy(voices = t.voices.mapIndexed { i, v -> if (i == at) change(v) else v }))
        desk.target = at
    }
    PaneCard {
        Canvas(Modifier.fillMaxWidth().height(56.dp)) {
            val length = voice.duration.coerceAtLeast(SHORT)
            val into = (voice.fadeIn / length).toFloat().coerceIn(0f, 1f) * size.width
            val out = (voice.fadeOut / length).toFloat().coerceIn(0f, 1f) * size.width
            val top = 4.dp.toPx(); val bottom = size.height - 4.dp.toPx()
            fun y(x: Float) = bottom + (top - bottom) * Loudness.bend(x.toDouble(), voice.fade).toFloat()
            drawPath(Path().apply { moveTo(0f, bottom); (0..16).forEach { lineTo(into * it / 16, y(it / 16f)) }; (16 downTo 0).forEach { lineTo(size.width - out * it / 16, y(it / 16f)) } },
                Mo.Pick, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        }
    }
    RulerRow(s.fadeIn, "${TimelineModel.round1(voice.fadeIn)}s", (voice.fadeIn / 3).toFloat(), "0s", "3s") { k -> fade { it.copy(fadeIn = TimelineModel.round1(k * 3.0)) } }
    RulerRow(s.fadeOut, "${TimelineModel.round1(voice.fadeOut)}s", (voice.fadeOut / 3).toFloat(), "0s", "3s") { k -> fade { it.copy(fadeOut = TimelineModel.round1(k * 3.0)) } }
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        s.prop(Prop.AU_CURVES).split(',').forEachIndexed { i, name -> PaneChip(name, i == voice.fade) { fade { it.copy(fade = i) } } }
    }
}

@Composable
private fun DeletedPane(desk: SoundDesk, link: AudioLink) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    PaneDeleted(s.prop(Prop.AU_DELETED), s.prop(Prop.AU_DELETED_SUB), if (desk.steps.isEmpty()) null else ({ if (now.back(desk)) desk.tab = 0 }), s.prop(Prop.AU_AGAIN)) { desk.tab = 0 }
}

/* ----------------------------------------------------------------------------------------------------- Sound */

/** `onVolume` / `onVoice`: chuni aawaz par pehle se bane tool. */
@Composable
internal fun PhoneSoundSheet(desk: SoundDesk, link: AudioLink, onVolume: (Int) -> Unit, onVoice: (Int) -> Unit) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    val host = link.host
    val scope = rememberCoroutineScope()
    val timeline = link.history.present
    var picker by remember { mutableStateOf("") }   // "", "music", "audio", "video"
    var found by remember { mutableStateOf(emptyList<LibrarySound>()) }
    var takes by remember { mutableStateOf(emptyList<String>()) }
    LaunchedEffect(Unit) { found = host.sounds(); takes = host.recordings() }
    val audition = remember { Audition(host, scope) }
    DisposableEffect(Unit) { onDispose { audition.stop() } }
    LaunchedEffect(link.playing, desk.tab) { audition.stop() }

    /** Playhead par, khali patti me. `tag` = desktop library ke kis khaane me. */
    fun add(path: String, tag: String, known: Double = 0.0) {
        audition.stop()
        scope.launch {
            val length = if (known > 0) known else host.audioLength(path) ?: 0.0
            val t = now.history.present
            val start = now.time.coerceIn(0.0, maxOf(0.0, t.totalSeconds - SHORT))
            val room = t.totalSeconds - start
            val duration = if (length > SHORT) minOf(length, room) else room
            if (duration < SHORT && length < SHORT) return@launch
            var base = t
            // purani ek lambi music ho to use bhi aam patti bana do
            t.music?.takeIf { it.isNotBlank() }?.let { m ->
                val len = host.audioLength(m) ?: 0.0
                base = Voices.add(base.copy(music = null, shelf = base.shelf + (m to "music")),
                    Voice(m, 0.0, if (len > SHORT) minOf(len, t.totalSeconds) else t.totalSeconds, total = maxOf(0.0, len)))
            }
            val next = Voices.add(base, Voice(path, start, minOf(duration, room), total = maxOf(0.0, length)))
            now.step(desk, next.copy(shelf = next.shelf + (path to tag)))
            desk.target = next.voices.lastIndex
            host.message(s.prop(Prop.AU_ADDED))
        }
    }
    if (picker.isNotEmpty()) host.Picker(if (picker == "video") MediaKind.CLIP else MediaKind.MUSIC, timeline, { path ->
        val kind = picker
        picker = ""
        if (kind != "video") add(path, kind)
        else if (path.substringAfterLast('.').lowercase() in VIDEO_TYPES) add(path, "audio")
        else host.message(s.prop(Prop.AU_NOT_VIDEO))
    }, { picker = "" })

    fun remove(i: Int) { now.step(desk, Voices.delete(now.history.present, i)); desk.target = -1 }
    /** Neeche ke tools kis aawaz par. */
    fun chosen(): Int = now.history.present.voices.let { list -> desk.target.takeIf { it in list.indices } ?: list.lastIndex }
        .also { if (it < 0) host.message(s.prop(Prop.AU_NEED)) }

    val tabs = s.prop(Prop.AU_TABS).split(',')
    ToolSheet(s.soundTool, { now.restore(desk) }, { desk.close() }) {
        PaneTabs(tabs, desk.tab, spread = false) { if (!desk.recording) desk.tab = it }
        key(desk.tab) {
            var query by remember { mutableStateOf("") }
            var kind by remember { mutableStateOf(0) }
            fun fits(name: String) = query.isBlank() || name.contains(query.trim(), ignoreCase = true)
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                /** Video me pehle se lagi aawaazein (hataane ke liye). */
                @Composable
                fun placed(title: String, show: (Voice) -> Boolean) {
                    val list = timeline.voices.indices.filter { show(timeline.voices[it]) }
                    if (list.isEmpty()) return
                    PaneHead(title)
                    list.forEach { i ->
                        val v = timeline.voices[i]
                        SoundRow(fileTitle(v.file), "${clockOf(v.start)} → ${clockOf(v.start + v.duration)}", false, null) {
                            Box(Modifier.clip(CircleShape).clickable { remove(i) }.padding(8.dp)) { EdIcon(Icon.Trash, 16.dp, Mo.Sub) }
                        }
                    }
                }
                when (desk.tab) {
                    0 -> {
                        PaneCard {
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(s.prop(Prop.AU_ONLINE), color = Mo.Sub, fontSize = 12.sp, textAlign = TextAlign.Center)
                                PaneYellow(s.prop(Prop.AU_PICK_SONG)) { picker = "music" }
                            }
                        }
                        timeline.music?.takeIf { it.isNotBlank() }?.let { m ->
                            SoundRow(fileTitle(m), "", false, null) {
                                Box(Modifier.clip(CircleShape).clickable { now.step(desk, now.history.present.copy(music = null)) }.padding(8.dp)) { EdIcon(Icon.Trash, 16.dp, Mo.Sub) }
                            }
                        }
                        placed(s.prop(Prop.AU_IN_VIDEO)) { timeline.shelf[it.file] == "music" }
                    }
                    1 -> {
                        PaneSearch(query, s.prop(Prop.AU_SEARCH)) { query = it }
                        SheetChips(listOf(s.prop(Prop.AU_ALL)) + s.shelf(Shelf.WHOOSH, Shelves.SOUNDS.size), kind) { kind = it }
                        val kinds = s.shelf(Shelf.WHOOSH, Shelves.SOUNDS.size)
                        val list = found.filter { (kind == 0 || it.kind == Shelves.SOUNDS[kind - 1]) && fits(fileTitle(it.path)) }
                        if (list.isEmpty()) PaneHead(s.prop(Prop.AU_NOTHING))
                        list.forEach { item ->
                            val on = audition.playing == item.path
                            SoundRow(fileTitle(item.path), "${kinds.getOrElse(Shelves.SOUNDS.indexOf(item.kind)) { "" }} · ${TimelineModel.round1(item.seconds)}s", on, { audition.toggle(item.path, item.seconds) }) {
                                AddButton { add(item.path, "sfx", item.seconds) }
                            }
                        }
                    }
                    2 -> {
                        PaneCard {
                            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(s.prop(Prop.AU_EXTRACT), color = Mo.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                Text(s.prop(Prop.AU_EXTRACT_SUB), color = Mo.Sub, fontSize = 11.sp, lineHeight = 15.sp, textAlign = TextAlign.Center)
                                PaneYellow("＋ " + s.prop(Prop.AU_PICK_VIDEO)) { picker = "video" }
                            }
                        }
                        placed(s.prop(Prop.AU_EXTRACTED)) { timeline.isVideoSound(it) }
                    }
                    3 -> {
                        val sources = s.prop(Prop.AU_SOURCES).split(',')
                        SheetChips(sources, 0) { if (it == 0) picker = "audio" else host.message(s.comingSoon) }
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { PaneYellow(s.prop(Prop.AU_PICK_FILE)) { picker = "audio" } }
                        PaneSearch(query, s.prop(Prop.AU_SEARCH)) { query = it }
                        val mine = (takes + timeline.shelf.filterValues { it == "audio" || it == "music" }.keys + timeline.voices.map { it.file })
                            .distinct().filter { path -> found.none { it.path == path } && fits(fileTitle(path)) }
                        if (mine.isEmpty()) PaneHead(s.prop(Prop.AU_NOTHING))
                        mine.forEach { path ->
                            SoundRow(fileTitle(path), path.substringAfterLast('.').uppercase(), false, null) {
                                AddButton { add(path, timeline.shelf[path] ?: "audio") }
                            }
                        }
                    }
                    else -> RecordPane(desk, link)
                }
            }
        }
        PaneStrip(listOf(Icon.Speaker, Icon.Wave, Icon.Marker, Icon.VoiceFx), s.prop(Prop.AU_STRIP).split(','), -1) { i ->
            if (desk.recording) return@PaneStrip
            val k = chosen()
            if (k >= 0) when (i) {
                0, 1 -> onVolume(k)
                3 -> onVoice(k)
                else -> {
                    val v = now.history.present.voices[k]
                    scope.launch {
                        val path = host.resolve(now.history.present, v.source) ?: v.source
                        val beats = BeatCache.now(host, path).map { v.start + it - v.from }.filter { it >= v.start && it <= v.start + v.duration }
                        val t = now.history.present
                        val next = Chapters.onBeats(t, beats, 1)
                        if (next == t) host.message(s.prop(Prop.AU_NO_BEATS))
                        else { now.step(desk, next); host.message("${abs(next.markers.size - t.markers.size)} ${s.prop(Prop.AU_MARKED)}") }
                    }
                }
            }
        }
    }
}

/* ----------------------------------------------------------------------------------------------------- tukde */

@Composable
private fun Empty(text: String, action: String, onClick: () -> Unit) = PaneMessage(text) { PaneYellow(action, onClick) }

@Composable
private fun SoundRow(name: String, sub: String, on: Boolean, onPlay: (() -> Unit)?, end: @Composable () -> Unit) =
    Row(Modifier.fillMaxWidth().background(if (on) Mo.Pick.copy(alpha = .08f) else Color.Transparent).padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)).background(PaneFill).clickable(enabled = onPlay != null) { onPlay?.invoke() }, contentAlignment = Alignment.Center) {
            EdIcon(if (onPlay == null) Icon.Note else if (on) Icon.Pause else Icon.Play, 16.dp, if (on) Mo.Pick else Mo.Text)
        }
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(name, color = Mo.Text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub.isNotEmpty()) Text(sub, color = Mo.Dim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        end()
    }

@Composable
private fun AddButton(onClick: () -> Unit) {
    val s = LocalEditorLabels.current
    PaneYellow(s.prop(Prop.AU_ADD) + "  ＋", onClick)
}

