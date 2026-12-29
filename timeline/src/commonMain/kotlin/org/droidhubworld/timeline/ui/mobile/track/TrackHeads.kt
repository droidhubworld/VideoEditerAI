package org.droidhubworld.timeline.ui.mobile.track

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.Icon
import org.droidhubworld.timeline.ui.editor.video
import org.droidhubworld.timeline.ui.mobile.Mo

/** Baayen sthir khana: har patti ka nishan, aankh, awaaz. */
@Composable
internal fun TrackHeads(desk: TrackDesk, rows: TrackRows, timeline: Timeline, lift: LaneLift) {
    fun commit(change: (Timeline) -> Timeline) = desk.calls.commit(change(desk.timeline))
    Box(Modifier.width(HEADS.dp).fillMaxHeight().background(Mo.Bg))
    for (row in 0 until rows.textRows) TrackHead(rows.yOf(rows.textTop(row)), AUDIO, Icon.Letter, eye = (Rows.TEXT in timeline.hiddenRows) to { commit { it.toggleRow(Rows.TEXT) } })
    if (rows.said) TrackHead(rows.yOf(rows.textTop(rows.textRows)), AUDIO, Icon.Captions, eye = (Rows.CAPTIONS in timeline.hiddenRows) to { commit { it.toggleRow(Rows.CAPTIONS) } })
    for (row in 0 until rows.fxRows) TrackHead(rows.yOf(rows.fxTop(row)), AUDIO, if (rows.shown.fx.indices.any { rows.fxRow[it] == row && rows.shown.fx[it].isLook }) Icon.Filters else Icon.Sparkle)
    if (rows.count == 0 && !rows.only) TrackHead(rows.yOf(rows.laneTop(0)), AUDIO, Icon.Pip)
    for (lane in 0 until rows.count) key("head" + rows.lanes.indexOf(lane)) { LaneHead(desk, rows, timeline, lift, lane) }
    for (row in 0 until rows.voiceRows) {
        val ids = rows.shown.voices.indices.filter { rows.voiceRow[it] == row }
        if (ids.isEmpty()) continue
        val quiet = ids.all { rows.shown.voices[it].muted }
        TrackHead(rows.yOf(rows.voiceTop(row)), AUDIO, if (row < rows.takes) Icon.Mic else Icon.Note,
            sound = quiet to { commit { t -> t.copy(voices = t.voices.mapIndexed { k, v -> if (k in ids) v.copy(muted = !quiet) else v }) } })
    }
    if (rows.addRow) TrackHead(rows.yOf(rows.addTop), AUDIO, Icon.Note)
}

@Composable
private fun LaneHead(desk: TrackDesk, rows: TrackRows, timeline: Timeline, lift: LaneLift, lane: Int) {
    val off = timeline.overlays.indices.any { rows.lanes[it] == lane && timeline.overlays[it].hidden }
    val sounded = timeline.overlays.indices.filter { rows.lanes.getOrNull(it) == lane && timeline.overlays[it].isVideo }
    val quiet = sounded.all { timeline.overlays[it].volume <= 0.0 }
    // do se zyada patti ho to nishan pakad kar kram badlo
    val grip = if (rows.count < 2) null else Modifier.pointerInput(lane, rows.count) {
        detectVerticalDragGestures(
            onDragStart = { desk.rowDrag = RowDrag(lane, scroll = desk.scrolled) },
            onDragEnd = { desk.rowDrag?.let { desk.calls.commit(TimelineModel.moveLane(desk.timeline, it.lane, desk.target(it, rows.count))) }; desk.rowDrag = null },
            onDragCancel = { desk.rowDrag = null },
        ) { change, dy -> change.consume(); desk.rowDrag = desk.rowDrag?.let { it.copy(py = it.py + dy / desk.density) } }
    }
    TrackHead(rows.yOf(lift.top(rows, lane)), AUDIO, if (grip != null) Icon.Grip else Icon.Pip, grip,
        eye = off to { desk.calls.commit(TimelineModel.setLaneHidden(desk.timeline, lane, !off)) },
        sound = if (sounded.isEmpty()) null else quiet to { desk.timeline.let { t -> desk.calls.commit(t.copy(overlays = t.overlays.mapIndexed { k, o -> if (k !in sounded) o else o.hush(!quiet) })) } })
}

/** Video patti ka sthir khana. */
@Composable
internal fun VideoHead(desk: TrackDesk, timeline: Timeline, videoY: Float) {
    Box(Modifier.offset(y = videoY.dp).width(HEADS.dp).height(VIDEO.dp).semantics { set(MainTrack, Unit) }.background(Mo.Bg))
    val videos = timeline.clips.filter { video(it.source) }
    val silent = videos.all { it.volume <= 0.0 }
    TrackHead(videoY, VIDEO, Icon.Film, eye = (Rows.VIDEO in timeline.hiddenRows) to { desk.calls.commit(desk.timeline.toggleRow(Rows.VIDEO)) }, sound = if (videos.isEmpty()) null else silent to {
        desk.timeline.let { t -> desk.calls.commit(t.copy(clips = t.clips.map { c -> if (video(c.source)) c.hush(!silent) else c })) }
    })
}

/** Test isse main video ki patti dhoondhte hain (uski unchai pattiyon ki ginti se badalti hai). */
internal val MainTrack = androidx.compose.ui.semantics.SemanticsPropertyKey<Unit>("MainTrack")
