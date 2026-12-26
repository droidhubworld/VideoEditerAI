package org.droidhubworld.timeline.ui.mobile.track

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.floor
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.Timeline
import org.droidhubworld.timeline.model.TimelineModel
import org.droidhubworld.timeline.ui.Icon
import org.droidhubworld.timeline.ui.IconBtn
import org.droidhubworld.timeline.ui.mobile.Mo
import org.droidhubworld.timeline.ui.mobile.PhoneFeel

/**
 * Phone ki timeline. Playhead beech me sthir; ungli se timeline sarakti hai, do ungli se zoom. Patriyan neeche se: video
 * (clips ke beech transition ke gol button, chuni clip par peele kinare, daayen "+"), aawaz, overlay, text. `pps` = zoom (dp / second).
 * Har patti apni file me: ek hi bada function Android tez code me badalta hi nahi tha, isliye khinchna atakta tha.
 */
@Composable
internal fun MobileTimeline(
    host: TimelineHost, timeline: Timeline, time: () -> Double, selected: Int, pps: Float, overlay: Int, voicePick: Int, playing: Boolean,
    calls: TrackCalls, modifier: Modifier, fxPick: Int = -1,
) {
    val density = LocalDensity.current.density
    val desk = remember(host, density) { TrackDesk(host, density, timeline, calls, time, pps, overlay) }
    desk.timeline = timeline; desk.calls = calls; desk.clock = time; desk.zoom = pps; desk.overlay = overlay; desk.fxPick = fxPick
    val scope = rememberCoroutineScope()
    val fling = remember { Fling(scope) }
    LaunchedEffect(playing) { if (playing) fling.stop() }
    remember(host) { PhoneFeel.load(host) }
    val shown = desk.trim?.let { desk.trimmed(timeline, selected, it) } ?: timeline
    PreloadTiles(host, timeline, pps)
    val starts = TimelineModel.starts(shown)

    BoxWithConstraints(modifier.background(Mo.Bg).clipToBounds().trackTouch(desk, fling)) {
        val width = maxWidth.value
        // main video sabse neeche; uske upar aawaz, phir text, phir overlay
        val videoY = maxOf(100f, maxHeight.value - VIDEO - 4f)
        val held = if (desk.trim?.first == true) (timeline.clips.getOrNull(selected)?.duration ?: 0.0) - (shown.clips.getOrNull(selected)?.duration ?: 0.0) else 0.0
        val anchor by remember(pps) { derivedStateOf { floor(desk.clock() * pps / LEAP) * LEAP / pps } }
        val geo = remember(width, anchor, pps, held, density) {
            TrackGeo(width, anchor, pps, held, density, Modifier.offset { IntOffset(((anchor - desk.clock()) * pps).toFloat().dp.roundToPx(), 0) })
        }
        TimeRuler(geo, shown.totalSeconds, shown.markers)
        val lifted = desk.held
        if (lifted != null) LiftedClips(host, shown, lifted, videoY)
        else {
            UpperTracks(desk, geo, shown, timeline, starts, selected, overlay, voicePick, maxOf(40f, videoY - 4f - RULER), time)
            VideoTrack(desk, geo, shown, starts, selected, videoY, time)
            VideoHead(desk, shown, videoY)
            AddClip(desk, geo, shown, videoY)
        }
        // samay ki patti ke neeche halki rekha; pill aur ruler iske upar hi rahte hain
        Box(Modifier.offset(y = (RULER - 1f).dp).fillMaxWidth().height(1.dp).background(Mo.Dim.copy(alpha = .35f)))
        if (lifted == null) PlayheadMark(width)
        if (shown.clips.isEmpty()) FirstClip { desk.calls.add() }
        Box(Modifier.align(Alignment.TopStart).padding(2.dp)) { IconBtn(Icon.Prev, { desk.calls.seek(0.0) }, size = 14.dp, tint = Mo.Text) }
        Box(Modifier.align(Alignment.TopEnd).padding(2.dp)) { IconBtn(Icon.Next, { desk.calls.seek(desk.timeline.totalSeconds) }, size = 14.dp, tint = Mo.Text) }
    }
}

/** Video ke upar ka hissa (khada scroll): aawaz, overlay, text; baayen unke nishan; khinchte waqt hari lakeer. */
@Composable
private fun UpperTracks(desk: TrackDesk, geo: TrackGeo, shown: Timeline, timeline: Timeline, starts: List<Double>, selected: Int, overlay: Int, voicePick: Int, region: Float, time: () -> Double) {
    val (inFx, fxEdge) = desk.fxDragged(shown)
    val rows = TrackRows(inFx, timeline, desk.bar != null, region, desk.vscroll)
    desk.vmax = rows.vmax
    val (live, barEdge) = desk.dragged(shown, false)
    val edge = barEdge ?: fxEdge
    val lift = desk.laneLift(rows.count)
    BeatBuzz(desk, shown, starts, selected, edge)
    LaneScroll(desk, rows, overlay, timeline.overlays.size)
    Box(Modifier.offset(y = RULER.dp).fillMaxWidth().height(region.dp).clipToBounds()) {
        Box(geo.shift.fillMaxSize()) {
            AudioTracks(desk, geo, rows, voicePick)
            WordTracks(geo, rows, starts, selected, desk.calls)
            OverlayTracks(desk, geo, rows, live, lift, overlay, time)
            FxTracks(desk, geo, rows)
        }
        TrackHeads(desk, rows, timeline, lift)
    }
    // khinchte waqt hamesha, hilte kinare par (kisi kinare ke paas ho to wahin chipki)
    if (edge != null) Box(geo.shift.offset((geo.x(edge) - 1f).dp, 22.dp).width(2.dp).fillMaxHeight().background(Color(0xFFB6D936)))
}

/** Khinchta kinara naye beat par aaya: ek halka vibration. */
@Composable
private fun BeatBuzz(desk: TrackDesk, shown: Timeline, starts: List<Double>, selected: Int, edge: Double?) {
    val pulled = desk.voiceEdge?.let { e -> desk.voiceTrim(shown, e.index, e.left, e.px)?.let { if (e.left) it.start else it.start + it.duration } }
        ?: desk.trim?.let { starts.getOrNull(selected)?.plus(shown.clips.getOrNull(selected)?.duration ?: 0.0) }
        ?: edge.takeIf { desk.bar != null && desk.bar?.mode != MOVE }
    val onBeat = pulled?.let { at -> desk.beatNear(at)?.takeIf { abs(it - at) < 0.06 } }
    LaunchedEffect(onBeat) { if (onBeat != null) PhoneFeel.buzz(desk.host) }
}
