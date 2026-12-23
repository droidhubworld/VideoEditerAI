package org.droidhubworld.timeline.ui.desktop.library

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.*
import org.droidhubworld.timeline.ui.desktop.inspector.effectName
import org.droidhubworld.timeline.ui.mobile.EffectThumb
import org.droidhubworld.timeline.ui.mobile.VoiceFxArt

/** Card kis cheez par lagega: chuni overlay, warna chuni clip, warna playhead wali clip. */
internal class Target(val clip: Int, val overlay: Int) {
    val none get() = clip < 0 && overlay < 0
}

internal fun DeskState.target(): Target = when {
    part != null -> Target(part.clip, part.overlay)   // uska Inspector khula hai: agla card bhi usi par
    overlay in timeline.overlays.indices -> Target(-1, overlay)
    selected in timeline.clips.indices -> Target(selected, -1)
    else -> Target(clipAt(timeline, time), -1)
}

/** `target` ki tasveer (cards par usi ka namuna). */
@Composable
internal fun rememberTargetPicture(host: TimelineHost, timeline: Timeline, target: Target): ImageBitmap? {
    val over = timeline.overlays.getOrNull(target.overlay)
    val clip = timeline.clips.getOrNull(target.clip)
    return if (over != null) rememberOverlayPicture(host, timeline, over.source, over.from).takeIf { !Stickers.isSticker(over.source) }
    else rememberFrame(host, clip?.let { host.resolve(timeline, it.source) }, clip?.start ?: 0.0)
}

/** `target` badlo, uska shuru ka hissa chala kar dikhao, aur `part` ka Inspector kholo. */
internal fun change(run: DeskCommands, target: Target, part: Part, clip: (Clip) -> Clip, overlay: (Overlay) -> Overlay) {
    val now = run.now()
    val o = now.overlays.getOrNull(target.overlay)
    val c = now.clips.getOrNull(target.clip)
    val at = Picked(part, target.clip, target.overlay)
    if (o == null && c == null) return
    val next = at.put(clip, overlay)(now)
    run.edit(next)
    val start = o?.start ?: TimelineModel.starts(now)[target.clip]
    run.replay(start, start + minOf(2.0, o?.duration ?: c!!.duration) - 0.02)
    if (at.on(next)) run.pick(at) else run.tracks.clear()
}

/** 0 = video, 1 = audio, 2 = body. */
@Composable
internal fun ColumnScope.EffectLibrary(host: TimelineHost, state: DeskState, run: DeskCommands, drag: MediaDrag, tab: Int) {
    val s = LocalEditorLabels.current
    var query by remember(tab) { mutableStateOf("") }
    var chip by remember(tab) { mutableStateOf(0) }
    var sort by remember { mutableStateOf(0) }
    fun <T> List<T>.sorted(name: (T) -> String) = if (sort == 1) sortedBy { name(it).lowercase() } else this
    fun has(name: String) = query.isBlank() || name.contains(query.trim(), ignoreCase = true)
    SearchRow(query, { query = it }, s.shelf(Shelf.FIND_EFFECTS), cardSorting(sort) { sort = it })
    val target = state.target()
    val picture = rememberTargetPicture(host, state.timeline, target)
    val applied = (state.timeline.overlays.getOrNull(target.overlay)?.motion ?: state.timeline.clips.getOrNull(target.clip)?.motion ?: "none").ifEmpty { "none" }
    fun apply(id: String, to: Target) {
        if (to.none) return host.message(s.emptyHint)
        fun put() = change(run, to, Part.EFFECT, { it.copy(motion = id, strength = 1.0, rest = Rest.set(it.rest, Rest.EFFECT, false)) }, { it.copy(motion = if (id == "none") "" else id, strength = 1.0, rest = Rest.set(it.rest, Rest.EFFECT, false)) })
        val jobs = run.jobs
        if (jobs == null) put() else jobs.body(id, listOfNotNull(run.now().clips.getOrNull(to.clip)), ::put)
    }
    when (tab) {
        0 -> {
            PillChips(listOf(s.allStyles) + s.shelf(Shelf.TRENDING, 6), chip) { chip = it }
            fun name(id: String) = if (id == "none") s.shelf(Shelf.NO_EFFECT) else s.effectName(id)
            val shown = Effects.IDS.filter { id -> (id == "none" && query.isBlank()) || id != "none" && (chip == 0 || id in Shelves.EFFECTS[chip - 1]) && has(name(id)) }.let { all -> all.filter { it == "none" } + all.filter { it != "none" }.sorted(::name) }
            if (shown.isEmpty()) PaneNote(s.deskNotes.split('|')[10])
            CardGrid {
                items(shown, key = { it }) { id ->
                    val still: @Composable BoxScope.() -> Unit = { Look(picture, id, false) }
                    val card = DragCard(name(id), Aim.CLIP, picture = still) { at -> apply(id, Target(clipAt(run.now(), at), -1)) }
                    ArtCard(name(id), on = id == applied && !target.none, plus = id != "none", modifier = Modifier.cardDrag(drag, card), onClick = { apply(id, target) }) { over -> Look(picture, id, over) }
                }
            }
        }
        1 -> {
            PillChips(listOf(s.allStyles) + s.shelf(Shelf.VOICE_CHANGE, 3), chip) { chip = it }
            fun name(id: String) = s.voiceFxNames[AudioFx.VOICES.indexOf(id) + 1]
            // chuni awaaz / clip par jo abhi laga hai
            val heard = state.timeline.voices.getOrNull(state.voicePick)?.let { AudioFx.voice(it.original, it.effects) }
                ?: state.timeline.overlays.getOrNull(state.overlay)?.let { AudioFx.voice(it.original, it.effects) }
                ?: state.timeline.clips.getOrNull(state.selected)?.let { AudioFx.voice(it.original, it.effects) }
            val shown = AudioFx.VOICES.filter { (chip == 0 || it in Shelves.VOICES[chip - 1]) && has(name(it)) }.sorted(::name)
            CardGrid { items(shown, key = { it }) { id ->
                ArtCard(name(id), ratio = 1.4f, on = id == heard, below = true, onClick = { run.sound { it.copy(voice = if (it.voice == id) "" else id) } }) { VoiceFxArt(id, Modifier.size(38.dp).clip(RoundedCornerShape(6.dp))) }
            } }
        }
        else -> {
            CardGrid { items(Effects.BODY.filter { has(s.effectName(it)) }.sorted { s.effectName(it) }, key = { it }) { id ->
                val card = DragCard(s.effectName(id), Aim.CLIP, picture = { Look(picture, id, false) }) { at -> apply(id, Target(clipAt(run.now(), at), -1)) }
                ArtCard(s.effectName(id), on = id == applied && !target.none, plus = true, modifier = Modifier.cardDrag(drag, card), onClick = { apply(if (id == applied) "none" else id, target) }) { over -> Look(picture, id, over) }
            } }
        }
    }
    HintBar(s.shelf(Shelf.HINT_EFFECT))
}

/** Tasveer par effect; mouse upar ho tabhi chalta hai (saare card ek saath chalein to preview dheema padta hai). */
@Composable
private fun BoxScope.Look(picture: ImageBitmap?, id: String, moving: Boolean) {
    if (picture == null) { Box(Modifier.matchParentSize().calm(Color(0xFF3A3150), Color(0xFF1B2A38))); return }
    val seconds = if (moving) { val t by rememberInfiniteTransition().animateFloat(0f, 2f, infiniteRepeatable(tween(2000, easing = LinearEasing))); t } else if (id == "flash") 0f else 1f
    EffectThumb(picture, id, seconds, false)
}
