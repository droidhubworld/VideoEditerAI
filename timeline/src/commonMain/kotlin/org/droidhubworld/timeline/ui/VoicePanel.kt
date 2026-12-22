package org.droidhubworld.timeline.ui

import org.droidhubworld.timeline.ui.CloseCircle
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.Locks
import org.droidhubworld.timeline.model.Sound
import org.droidhubworld.timeline.model.Timeline
import org.droidhubworld.timeline.model.Voice
import org.droidhubworld.timeline.model.Voices
import org.droidhubworld.timeline.preview.PanelBackHandler
import kotlin.time.TimeSource

private val BACK = Color(0xFF212121)
private val CELL = Color(0xFF383838)
private val DIM = Color(0xFFBBBBBB)
private val RED = Color(0xFFE5484D)

/** Chalu recording ki haalat: phone ki record screen aur desktop ki patti dono yahi istemal karte hain. */
internal class VoiceSession {
    var recording by mutableStateOf(false)
    var seconds by mutableStateOf(0)
    var start: () -> Unit = {}
    var stop: () -> Unit = {}
    /** Roko aur is record ko fenk do. */
    var cancel: () -> Unit = {}
}

@Composable
internal fun rememberVoiceSession(
    host: TimelineHost, timeline: Timeline, time: Double, playing: Boolean, onPlay: () -> Unit, onSeek: (Double) -> Unit,
    onRecording: (Boolean) -> Unit, onChange: (Timeline) -> Unit,
    /** true (desktop): sirf purani recording ki jagah lo; wahan ka music apni jagah rahe, record alag patti par. */
    apart: Boolean = false,
): VoiceSession {
    val s = LocalEditorLabels.current
    val scope = rememberCoroutineScope()
    val session = remember { VoiceSession() }
    var from by remember { mutableStateOf<Double?>(null) }   // record ho raha ho to kahan se
    var mark by remember { mutableStateOf<TimeSource.Monotonic.ValueTimeMark?>(null) }
    var busy by remember { mutableStateOf(false) }
    var played by remember { mutableStateOf(false) }
    val latest by rememberUpdatedState(timeline)
    val now by rememberUpdatedState(time)
    val isPlaying by rememberUpdatedState(playing)
    val play by rememberUpdatedState(onPlay)
    val seek by rememberUpdatedState(onSeek)
    val record by rememberUpdatedState(onRecording)
    val change by rememberUpdatedState(onChange)

    session.stop = stop@{
        val start = from ?: return@stop
        val length = (mark?.elapsedNow()?.inWholeMilliseconds ?: 0L) / 1000.0
        from = null
        session.recording = false
        val path = host.recorder?.stop()
        if (isPlaying) play()
        record(false)
        val room = latest.totalSeconds - start
        if (path != null && length >= 0.3 && room > 0.1) {
            val take = Voice(path, start, minOf(length, room))
            change(if (apart) Voices.add(latest.copy(voices = latest.voices.covered(start, take.duration) { Locks.sound(it) == Sound.VOICE && !it.locked }), take)
                else latest.copy(voices = latest.voices.covered(start, take.duration) + take))
        }
        seek(start)
    }
    session.cancel = cancel@{
        val start = from ?: return@cancel
        from = null
        session.recording = false
        host.recorder?.discard()
        if (isPlaying) play()
        record(false)
        seek(start)
    }
    session.start = start@{
        val recorder = host.recorder ?: return@start host.message(s.comingSoon)
        if (busy || from != null) return@start
        busy = true
        scope.launch {
            if (isPlaying) play()
            val at = if (now >= latest.totalSeconds - 0.3) 0.0 else now
            seek(at)
            record(true)
            if (!recorder.start(latest)) { record(false); host.message(s.micDenied) }
            else {
                from = at; played = false; session.seconds = 0; session.recording = true
                mark = TimeSource.Monotonic.markNow()
                play()
            }
            busy = false
        }
    }
    // video khatam / ruka to record bhi band
    LaunchedEffect(playing) { if (playing) played = true else if (played && from != null) session.stop() }
    LaunchedEffect(session.recording) { while (session.recording) { delay(200); session.seconds = (mark?.elapsedNow()?.inWholeSeconds ?: 0L).toInt() } }
    DisposableEffect(Unit) { onDispose { if (from != null) { host.recorder?.stop(); record(false) } } }
    return session
}

/**
 * Neeche ki patti (desktop): bada laal button dabao, video (bina aawaz) playhead se chalta hai aur aap bolte ho.
 * Dobara dabane par, ya video khatam hone par, record timeline par lag jata hai.
 */
@Composable
internal fun VoicePanel(
    host: TimelineHost, timeline: Timeline, time: Double, playing: Boolean, onPlay: () -> Unit, onSeek: (Double) -> Unit,
    onRecording: (Boolean) -> Unit, onChange: (Timeline) -> Unit, onClose: () -> Unit,
) {
    val s = LocalEditorLabels.current
    val session = rememberVoiceSession(host, timeline, time, playing, onPlay, onSeek, onRecording, onChange)
    PanelBackHandler(true) { if (session.recording) session.stop() else onClose() }

    Box(Modifier.fillMaxSize()) {
        // record ke dauran baaki editor ko chhu nahi sakte
        if (session.recording) Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } })
        Column(Modifier.align(Alignment.BottomCenter).widthIn(max = 520.dp).fillMaxWidth().clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
            .background(BACK).pointerInput(Unit) { detectTapGestures { } }.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (!session.recording) CloseCircle(onClose, Modifier.padding(end = 10.dp))
                Text(s.voiceover, Modifier.weight(1f), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.padding(vertical = 14.dp).size(76.dp).border(3.dp, Color.White, CircleShape).padding(6.dp).clip(CircleShape)
                .clickable { if (!session.recording) session.start() else session.stop() }, contentAlignment = Alignment.Center) {
                Box(if (!session.recording) Modifier.fillMaxSize().background(RED, CircleShape) else Modifier.size(28.dp).clip(RoundedCornerShape(6.dp)).background(RED))
            }
            Text(if (!session.recording) s.tapToRecord else "${session.seconds / 60}:${(session.seconds % 60).toString().padStart(2, '0')}  ·  ${s.stopRecording}",
                color = if (!session.recording) DIM else Color.White, fontSize = 14.sp)
        }
    }
}

/** Naya record purane ki jagah leta hai: beech me shuru hone wale hatte hain, pehle se chal raha wahin kat jata hai (undo se wapas). */
private fun List<Voice>.covered(start: Double, length: Double, may: (Voice) -> Boolean = { it.lane == 0 }) = mapNotNull { v ->
    when {
        !may(v) -> v   // phone: record pehli patti par hota hai; baaki pattiyan waisi hi
        v.start >= start && v.start < start + length -> null
        v.start < start && v.start + v.duration > start -> v.copy(duration = start - v.start, total = v.length)
        else -> v
    }
}

/** Ek record: aawaz kam-zyada, playhead par le jao, ya hatao. */
@Composable
internal fun VoiceEdit(timeline: Timeline, index: Int, time: Double, onChange: (Timeline) -> Unit, onClose: () -> Unit) {
    val s = LocalEditorLabels.current
    val voice = timeline.voices.getOrNull(index) ?: return
    var volume by remember(index) { mutableStateOf(voice.volume.toFloat()) }
    var start by remember(index) { mutableStateOf(voice.start) }
    fun save() {
        onChange(timeline.copy(voices = timeline.voices.mapIndexed { i, v -> if (i == index) v.copy(volume = volume.toDouble(), start = start) else v }))
        onClose()
    }
    Dialog(onDismissRequest = onClose) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(BACK).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { CloseCircle(onClose); Text("${s.voiceover} ${index + 1}", color = Color.White, fontSize = 17.sp) }
            Text("${s.volume}  ${(volume * 100).toInt()}%", color = DIM, fontSize = 13.sp)
            Slider(volume, { volume = it }, valueRange = 0f..1f, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = CELL))
            Pill(s.moveToPlayhead, false, Modifier.fillMaxWidth()) { start = time.coerceIn(0.0, maxOf(0.0, timeline.totalSeconds - 0.3)); save() }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(s.delete, false, Modifier.weight(1f)) { onChange(timeline.copy(voices = timeline.voices.filterIndexed { i, _ -> i != index })); onClose() }
                Pill(s.done, true, Modifier.weight(1f), ::save)
            }
        }
    }
}

@Composable
private fun Pill(text: String, filled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.clip(RoundedCornerShape(24.dp)).background(if (filled) Color.White else CELL).clickable(onClick = onClick).padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
        Text(text, color = if (filled) Color.Black else Color.White, fontSize = 14.sp, maxLines = 1)
    }
}
