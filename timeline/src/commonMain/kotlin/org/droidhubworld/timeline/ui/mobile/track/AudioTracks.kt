package org.droidhubworld.timeline.ui.mobile.track

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.EditorLabels
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.model.Locks
import org.droidhubworld.timeline.model.Sound
import org.droidhubworld.timeline.model.Voice
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.mobile.Mo

/** Voiceover aur awaaz: dabao = chuno (neeche menu), der tak dabakar khiskao, chuni patti ke peele kinare khinch kar chhota-bada. */
@Composable
internal fun AudioTracks(desk: TrackDesk, geo: TrackGeo, rows: TrackRows, picked: Int) {
    val shown = rows.shown
    val on = rows.music != null
    if (rows.addRow) AddRow(geo, rows, rows.addTop, shown.totalSeconds, Icon.Note, rows.music?.substringAfterLast('/') ?: LocalEditorLabels.current.addAudio,
        if (on) Mo.SoundFill else Mo.Audio, if (on) Mo.SoundLine else Color.Transparent, if (on) Color.White else Mo.AudioText) { desk.calls.sound() }
    shown.voices.forEachIndexed { i, saved ->
        val pull = desk.voiceEdge?.takeIf { it.index == i }
        val v = pull?.let { desk.voiceTrim(shown, i, it.left, it.px) } ?: saved
        val moved = desk.voiceMove?.takeIf { it.first == i }?.second ?: 0f
        val left = geo.x(v.start) + moved / desk.density
        val w = geo.wide(v.duration)
        if (pull != null || moved != 0f || !geo.away(left, w)) key(i) { VoiceBlock(desk, geo, rows, i, saved, v, left, w, i == picked) }
    }
}

@Composable
private fun VoiceBlock(desk: TrackDesk, geo: TrackGeo, rows: TrackRows, i: Int, saved: Voice, v: Voice, left: Float, w: Float, picked: Boolean) {
    val host = desk.host
    val shown = rows.shown
    val y = rows.yOf(rows.voiceTop(rows.voiceRow[i])).dp
    val part = geo.strip(left, w)
    val song = BeatCache.path(host, desk.timeline, saved.source)
    LaunchedEffect(song) { if (song != null) BeatCache.load(host, song) }
    val file = host.resolve(shown, saved.source)
    LaunchedEffect(file, saved.from, saved.duration) { if (file != null) WaveCache.load(host, file, saved.from, saved.from + saved.duration) }
    val take = isTake(v.source)
    val shape = RoundedCornerShape(7.dp)
    Box(Modifier.offset(part.x.dp, y).wide(part.w.dp).height(AUDIO.dp).padding(end = 1.dp).alpha(if (v.muted) .45f else 1f).clip(shape).background(if (take) Mo.VoiceFill else Mo.SoundFill)
        .border(if (picked) 2.dp else 1.dp, if (picked) Mo.Pick else if (take) Mo.VoiceLine else Mo.SoundLine, shape)
        .pointerInput(i, saved, geo.pps) {
            detectDragGesturesAfterLongPress(
                onDragStart = { desk.voiceMove = i to 0f }, onDragCancel = { desk.voiceMove = null },
                onDragEnd = {
                    val px = desk.voiceMove?.second ?: 0f; desk.voiceMove = null
                    desk.calls.moveVoice(i, (saved.start + px / desk.density / geo.pps).coerceIn(0.0, maxOf(0.0, desk.timeline.totalSeconds - 0.3)))
                },
            ) { change, by -> change.consume(); desk.voiceMove = i to ((desk.voiceMove?.second ?: 0f) + by.x) }
        }.clickable { desk.calls.voice(i) }, contentAlignment = Alignment.CenterStart) {
        Wave(file, song, v, take, geo.pps, part.cut)
        VolumeLine(v.sound, geo.pps, v.duration, part.cut)
        Row(Modifier.padding(start = if (picked) 16.dp else 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            EdIcon(if (v.muted) Icon.Mute else if (take) Icon.Mic else Icon.Note, 13.dp, Color.White)
            Text((if (Locks.sound(v) == Sound.AUDIO) "♪ " else "") + voiceName(v, LocalEditorLabels.current), color = Color.White, fontSize = 11.sp, maxLines = 1)
        }
    }
    if (picked) for (onLeft in listOf(true, false)) Box(Modifier.offset((if (onLeft) left - 4f else left + w - 12f).dp, y).width(16.dp).height(AUDIO.dp)
        .pulls(i, saved, geo.pps, onLeft, start = { desk.voiceEdge = VoiceEdge(i, onLeft, 0f) }, move = { dx -> desk.voiceEdge = desk.voiceEdge?.let { it.copy(px = it.px + dx) } },
            end = {
                val px = desk.voiceEdge?.px ?: 0f; desk.voiceEdge = null
                desk.voiceTrim(desk.timeline, i, onLeft, px)?.let { desk.calls.trimVoice(i, it) }
            }, cancel = { desk.voiceEdge = null }), contentAlignment = if (onLeft) Alignment.CenterEnd else Alignment.CenterStart) {
        Box(Modifier.width(10.dp).height(AUDIO.dp).clip(RoundedCornerShape(4.dp)).background(Mo.Pick), contentAlignment = Alignment.Center) { Box(Modifier.width(2.dp).height(16.dp).background(Color(0xFF5A4300))) }
    }
}

/** Asli lehar; jahan file se lehar na mile wahan sajavati lakeerein. Neeche beat ke nishan: yahin cut karein. */
@Composable
private fun BoxScope.Wave(file: String?, song: String?, v: Voice, take: Boolean, pps: Float, cut: Float) {
    val heard = if (file != null && !WaveCache.missing(file)) WaveCache.reader(file) else null
    val ink = (if (take) Mo.VoiceWave else Mo.SoundWave).copy(alpha = .55f)
    Canvas(Modifier.matchParentSize()) {
        var k = (v.from * 40).toInt() + (cut / 3).toInt()
        var at = (2 - cut % 3).dp.toPx()
        val second = pps.dp.toPx(); val skipped = cut.dp.toPx(); val mid = size.height / 2
        val step = 3.dp.toPx()
        while (at < size.width) {
            val half = if (heard != null) maxOf(.5.dp.toPx(), heard(v.from + (at + skipped) / second.toDouble(), v.from + (at + skipped + step) / second.toDouble()) * (mid - 4.dp.toPx()))
                else (1 + (k * 7 + k * k * 3) % 6).dp.toPx()
            drawLine(ink, Offset(at, mid - half), Offset(at, mid + half), 1.5.dp.toPx())
            at += step; k++
        }
        for (b in BeatCache.of(song)) if (b >= v.from && b <= v.from + v.duration)
            drawCircle(Mo.Pick, 2.dp.toPx(), Offset(((b - v.from) * pps - cut).toFloat().dp.toPx(), size.height - 3.5.dp.toPx()))
    }
}

/** Awaaz ki patti ka naam. */
internal fun voiceName(v: Voice, s: EditorLabels) = when (Locks.sound(v)) {
    Sound.AUDIO -> s.extractedAudio
    Sound.VOICE -> s.voiceover
    Sound.MUSIC -> v.source.substringAfterLast('/').substringBeforeLast('.').replace(Regex("^\\d{13}-"), "")
}
