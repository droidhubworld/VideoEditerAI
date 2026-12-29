package org.droidhubworld.timeline.ui.mobile.track

import org.droidhubworld.timeline.model.isVideo
import org.droidhubworld.timeline.model.Cutout
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import org.droidhubworld.timeline.ui.mobile.LocalCover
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
    /** Chuna hua text (`Timeline.words`, -1 = koi nahi), aur kaunsi patti saamne chahiye (`LOOK_*`). */
    textPick: Int = -1, look: Int = 0,
    /** Effects / text mode (`ONLY_*`): sirf main video (upar) aur uske neeche wahi pattiyan. */
    onlyRows: Int = 0,
) {
    val only = onlyRows != 0
    val density = LocalDensity.current.density
    val desk = remember(host, density) { TrackDesk(host, density, timeline, calls, time, pps, overlay) }
    // har video aur aawaz ki file kitni lambi: kinara khinchne par usi par ruke
    val films = remember(timeline.clips, timeline.overlays, timeline.voices) { (timeline.clips.map { it.source } + timeline.overlays.filter { it.isVideo && it.total <= 0 }.map { it.source } + timeline.voices.map { it.source }).filter { it.isNotEmpty() && !Cutout.isPhoto(it) }.distinct() }
    LaunchedEffect(films) { for (f in films) host.resolve(timeline, f)?.let { org.droidhubworld.timeline.ui.desktop.MediaLength.load(host, it) } }
    desk.timeline = timeline; desk.calls = calls; desk.clock = time; desk.zoom = pps; desk.overlay = overlay; desk.fxPick = fxPick; desk.wordPick = textPick; desk.down = onlyRows == ONLY_TEXT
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
        // Pattiyan samay ki patti ke theek neeche se shuru (jagah zyada ho to neeche khali): popup unke upar chadhe to timeline na hile.
        // Itni pattiyan ki jagah kam ho: main video sabse neeche pakka, upar wali khade scroll me.
        val stack = remember(timeline) { TrackRows(timeline, timeline, false, 0f, 0f).height }
        val videoY = if (only) RULER + TOP_GAP else minOf(maxOf(100f, maxHeight.value - VIDEO - 4f), RULER + TOP_GAP + stack + 4f)
        desk.videoY = videoY
        LaunchedEffect(onlyRows) { desk.vscroll = if (only) 1e5f else 0f }   // pehli patti saamne
        val cover = LocalCover.current
        val upper = look != 0 || overlay >= 0 || voicePick >= 0 || fxPick >= 0
        /** Popup ke neeche dabi: jis par kaam ho raha hai uski patti (`UpperTracks` batata hai) ya main video itna upar. */
        var hidden by remember { mutableStateOf(0f) }
        val low = if (cover <= 0f) 0f else if (upper) hidden else videoY + VIDEO
        val lift by animateFloatAsState(maxOf(0f, low + 4f - (maxHeight.value - cover)).takeIf { cover > 0f && low > 0f && cover < maxHeight.value - RULER - AUDIO } ?: 0f, tween(180))
        val held = if (desk.trim?.first == true) (timeline.clips.getOrNull(selected)?.duration ?: 0.0) - (shown.clips.getOrNull(selected)?.duration ?: 0.0) else 0.0
        val anchor by remember(pps) { derivedStateOf { floor(desk.clock() * pps / LEAP) * LEAP / pps } }
        val geo = remember(width, anchor, pps, held, density) {
            TrackGeo(width, anchor, pps, held, density, Modifier.offset { IntOffset(((anchor - desk.clock()) * pps).toFloat().dp.roundToPx(), 0) })
        }
        TimeRuler(geo, shown.totalSeconds, shown.markers)
        val lifted = desk.held
        if (lifted != null) LiftedClips(host, shown, lifted, videoY)
        else {
            UpperTracks(desk, geo, shown, timeline, starts, selected, overlay, voicePick, if (only) maxOf(AUDIO, maxHeight.value - videoY - VIDEO - 4f) else maxOf(40f, videoY - 4f - RULER), time, textPick, look, fxPick, lift, onlyRows) { hidden = it }
            // upar uthi pattiyan samay ki patti par na chadhein
            Box(Modifier.offset(y = RULER.dp).fillMaxSize().clipToBounds()) { Box(Modifier.offset(y = (-RULER).dp).fillMaxSize()) {
                VideoTrack(desk, geo, shown, starts, selected, videoY - lift, time)
                VideoHead(desk, shown, videoY - lift)
                AddClip(desk, geo, shown, videoY - lift)
            } }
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
private fun UpperTracks(desk: TrackDesk, geo: TrackGeo, shown: Timeline, timeline: Timeline, starts: List<Double>, selected: Int, overlay: Int, voicePick: Int, region: Float, time: () -> Double, textPick: Int, look: Int, fxPick: Int, lift: Float, mode: Int, onLow: (Float) -> Unit) {
    val (inFx, fxEdge) = desk.fxDragged(shown)
    val (inWords, wordEdge) = desk.wordDragged(inFx)
    val rows = TrackRows(inWords, timeline, desk.bar != null, region, desk.vscroll, mode); val only = rows.only
    desk.vmax = rows.vmax
    val (live, barEdge) = desk.dragged(shown, false)
    val edge = barEdge ?: fxEdge ?: wordEdge
    val laneLift = desk.laneLift(rows.count)
    BeatBuzz(desk, shown, starts, selected, edge)
    LaneScroll(desk, rows, overlay, timeline.overlays.size)
    RowScroll(desk, rows, voicePick, look, textPick)
    val aimed = rows.aimed(overlay, voicePick, fxPick, look, textPick)
    SideEffect { onLow(if (aimed == null) 0f else (if (only) desk.videoY + VIDEO + 4f else RULER) + rows.yOf(aimed) + AUDIO) }
    if (only) Box(Modifier.offset(y = (desk.videoY + VIDEO + 4f - lift).dp).fillMaxWidth().height(region.dp).clipToBounds()) {
        Box(geo.shift.fillMaxSize()) { if (mode == ONLY_FX) FxTracks(desk, geo, rows) else WordTracks(desk, geo, rows, starts, selected) }
        TrackHeads(desk, rows, timeline, laneLift)
    }
    else Box(Modifier.offset(y = RULER.dp).fillMaxWidth().height((region - lift).coerceAtLeast(0f).dp).clipToBounds()) { Box(Modifier.offset(y = (-lift).dp).fillMaxWidth().wrapContentHeight(Alignment.Top, unbounded = true).height(region.dp)) {
        Box(geo.shift.fillMaxSize()) {
            AudioTracks(desk, geo, rows, voicePick)
            WordTracks(desk, geo, rows, starts, selected)
            OverlayTracks(desk, geo, rows, live, laneLift, overlay, time)
            FxTracks(desk, geo, rows)
        }
        TrackHeads(desk, rows, timeline, laneLift)
    } }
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

internal const val LOOK_TEXT = 1
internal const val LOOK_CAPTIONS = 2
internal const val LOOK_SOUND = 3

/** Jis cheez par kaam ho raha hai uski patti saamne: text, captions ya aawaz chuni ho / unka popup khule to timeline khud upar-neeche khisakti hai. */
@Composable
private fun RowScroll(desk: TrackDesk, rows: TrackRows, voicePick: Int, look: Int, word: Int) {
    val top = rows.aimed(-1, voicePick, -1, look, word)   // overlay aur effect ka apna scroll
    LaunchedEffect(top, rows.region) {
        if (top == null) return@LaunchedEffect
        if (rows.only) { val y = rows.yOf(top); if (y < 0f) desk.vscroll = desk.scrolled - y else if (y + AUDIO > rows.region - FLOAT) desk.vscroll = desk.scrolled - (y + AUDIO - rows.region + FLOAT); return@LaunchedEffect }
        val from = desk.scrolled
        val to = if (top - from > rows.region - TOP_GAP) top - rows.region + TOP_GAP else if (top - AUDIO_STEP < from) maxOf(0f, top - AUDIO_STEP) else return@LaunchedEffect
        animate(from, to, animationSpec = tween(180)) { v, _ -> desk.vscroll = v }
    }
}
