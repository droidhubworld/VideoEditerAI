package org.droidhubworld.timeline.ui.desktop.library

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.*
import org.droidhubworld.timeline.ui.mobile.drawTransition
import org.droidhubworld.timeline.ui.mobile.transitionMoment

/** Kis jod par lagega: chuni clip se pehle wala (pehli clip ho to uske baad wala), warna playhead ke sabse paas. */
internal fun DeskState.cut(): Int = if (part?.part == Part.TRANSITION) part.clip else if (selected in 1..timeline.clips.lastIndex) selected else if (selected == 0 && timeline.clips.size > 1) 1 else nearestCut(timeline, time)

/** 0 = sab, 1 fade, 2 slide, 3 zoom, 4 glitch. */
@Composable
internal fun ColumnScope.TransitionLibrary(host: TimelineHost, state: DeskState, run: DeskCommands, drag: MediaDrag, tab: Int, onTab: (Int) -> Unit) {
    val s = LocalEditorLabels.current
    val timeline = state.timeline
    var query by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf(0) }
    val cut = state.cut()
    val applied = timeline.clips.getOrNull(cut)
    fun name(id: String) = s.transitionNames.getOrElse(Transitions.IDS.indexOf(id)) { id }
    fun play(t: Timeline, i: Int) {
        val at = TimelineModel.starts(t)[i]
        run.replay(maxOf(0.0, at - 0.4), minOf(t.totalSeconds, at + t.clips[i].transitionSeconds + 0.4) - 0.02)
    }
    fun apply(id: String, i: Int) {
        val now = run.now()
        val c = now.clips.getOrNull(i)?.takeIf { i > 0 } ?: return host.message(s.shelf(Shelf.NEED_TWO))
        val next = TimelineModel.update(now, i, c.copy(transition = id, rest = Rest.set(c.rest, Rest.TRANSITION, false)))
        run.edit(next)
        play(next, i)
        run.pick(Picked(Part.TRANSITION, i))
    }
    SearchRow(query, { query = it }, s.shelf(Shelf.FIND_TRANSITIONS), cardSorting(sort) { sort = it })
    PillChips(transitionTabs(s), tab, onTab)
    val shown = Transitions.IDS.filter { id -> if (id.isEmpty()) query.isBlank() else (tab == 0 || Shelves.transition(id, tab - 1)) && (query.isBlank() || name(id).contains(query.trim(), ignoreCase = true)) }.let { if (sort == 1) it.sortedBy { id -> if (id.isEmpty()) "" else name(id).lowercase() } else it }
    if (shown.isEmpty()) PaneNote(s.deskNotes.split('|')[10])
    CardGrid {
        items(shown, key = { it }) { id ->
            val card = DragCard(name(id), Aim.CUT, picture = { Moment(id, false) }) { at -> apply(id, nearestCut(run.now(), at)) }
            ArtCard(name(id), on = applied?.transition == id, plus = id.isNotEmpty(), modifier = if (id.isEmpty()) Modifier else Modifier.cardDrag(drag, card), onClick = { apply(id, cut) }) { over -> if (id.isNotEmpty()) Moment(id, over) }
        }
    }
    // lage hue ka samay, aur sab jodon par
    if (applied != null && applied.transition.isNotEmpty()) Column(Modifier.fillMaxWidth().background(Ed.Deep).padding(horizontal = 10.dp, vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(s.durationLabel, color = Ed.Dim, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1)
            var seconds by remember(cut, applied.transitionSeconds) { mutableStateOf(applied.transitionSeconds) }
            Dial(seconds, Modifier.weight(1f), { seconds = it }) {
                val now = run.now()
                now.clips.getOrNull(cut)?.let { c -> val next = TimelineModel.update(now, cut, c.copy(transitionSeconds = seconds)); run.edit(next); play(next, cut) }
            }
            Text("${seconds}s", color = Ed.Text, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1)
            if (timeline.clips.size > 2) Chip(s.applyAll, border = true) {
                val now = run.now()
                run.edit(now.copy(clips = now.clips.mapIndexed { i, c -> if (i == 0) c else c.copy(transition = applied.transition, transitionSeconds = applied.transitionSeconds) }))
            }
        }
    }
    HintBar(s.shelf(Shelf.HINT_TRANSITION))
}

internal fun transitionTabs(s: EditorLabels) = listOf(s.allStyles) + s.shelf(Shelf.FADE, 3) + s.shelf(Shelf.GLITCH)

/** Slider jo chhodne par hi pakka hota hai: poora khinchna ek Undo. */
@Composable
private fun Dial(value: Double, modifier: Modifier, onMove: (Double) -> Unit, onDone: () -> Unit) {
    var moved by remember { mutableStateOf(0) }
    val done by rememberUpdatedState(onDone)
    LaunchedEffect(moved) { if (moved > 0) { kotlinx.coroutines.delay(350); done() } }
    ThinSlider(value.toFloat(), { onMove(TimelineModel.round1(it.toDouble())); moved++ }, Transitions.SHORT.start.toFloat()..Transitions.SHORT.endInclusive.toFloat(), modifier)
}

private val FROM = Brush.linearGradient(listOf(Color(0xFFB9B9C2), Color(0xFF6E6E78)))
private val TO = Brush.linearGradient(listOf(Color(0xFF3A3A43), Color(0xFF17171C)))

/** Transition ka ek pal (surmai); mouse upar ho to chalta hai. */
@Composable
private fun BoxScope.Moment(id: String, moving: Boolean) {
    val p = if (moving) { val t by rememberInfiniteTransition().animateFloat(0f, 1f, infiniteRepeatable(tween(1100, easing = LinearEasing))); t } else transitionMoment(id)
    Canvas(Modifier.matchParentSize().clipToBounds()) { drawTransition(Transitions.pose(id, p), TO, FROM) }
}
