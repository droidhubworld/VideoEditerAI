package org.droidhubworld.timeline.ui.desktop.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.*

private val RED = Color(0xFFE5484D)

/** Voiceover: naya record, purani recordings, beat ke dot. */
@Composable
internal fun ColumnScope.VoiceLibrary(host: TimelineHost, state: DeskState, run: DeskCommands, drag: MediaDrag, beats: Boolean, onBeats: () -> Unit) {
    val s = LocalEditorLabels.current
    val notes = s.deskNotes.split('|')
    val timeline = state.timeline
    val scope = rememberCoroutineScope()
    val audition = rememberAudition(host, state)
    val place = SoundPlacer(host, scope, state, run, s.emptyHint)
    val stars = remember { Favourites(host, "takes") }
    var query by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf<Pair<String, Offset>?>(null) }
    var naming by remember { mutableStateOf<Pair<String, String>?>(null) }
    var folder by remember { mutableStateOf<List<String>>(emptyList()) }
    // record khatam hote hi nayi file bhi dikhe
    LaunchedEffect(timeline.voices.size, state.recording, state.voice) { if (!state.recording) folder = host.recordings() }
    val used = timeline.voices.map { it.source }.filter(::isTake)
    // naam me banne ka samay hai: number usi kram ka, dikhne me nayi pehle; pasand wali sabse upar
    val takes = (folder + used).distinctBy { it.substringAfterLast('/') }.sortedBy { it.substringAfterLast('/') }
    val shown = takes.withIndex().map { (i, source) -> source to (timeline.names[source]?.ifEmpty { null } ?: "${s.voiceover} ${i + 1}") }
        .filter { (source, name) -> (!timeline.dropped(source) || source in used) && (query.isBlank() || name.contains(query.trim(), ignoreCase = true)) }
        .reversed().sortedByDescending { (source, _) -> source.substringAfterLast('/') in stars }

    SearchRow(query, { query = it }, s.shelf(Shelf.FIND_TAKES))
    OutlineButton(s.shelf(Shelf.RECORD_NEW), Modifier.padding(horizontal = 9.dp, vertical = 8.dp), Icon.Mic, Brush.horizontalGradient(listOf(RED, RED)), iconColor = RED) {
        if (timeline.clips.isEmpty()) host.message(s.emptyHint) else run.voiceover()
    }
    if (shown.isEmpty()) PaneNote(if (query.isNotBlank()) notes[10] else s.shelf(Shelf.NO_TAKES))
    LazyColumn(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 6.dp), contentPadding = PaddingValues(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        items(shown, key = { it.first }) { (source, name) ->
            val path = host.resolve(timeline, source) ?: source
            LaunchedEffect(path) { MediaLength.load(host, path) }
            val on = state.voicePick in timeline.voices.indices && timeline.voices[state.voicePick].source == source
            val id = source.substringAfterLast('/')
            SoundRow(host, drag, audition, path, name, MediaLength.of(path), "", on, id in stars, { stars.toggle(id) },
                onPlay = { if (state.playing) run.play(); audition.toggle(path, MediaLength.of(path)) }, onAdd = { place.add(source) }, onDrop = { place.add(source, it) }, onMenu = { menu = source to it })
            menu?.takeIf { it.first == source }?.let { (_, at) ->
                ContextMenu(at, listOf(
                    MenuEntry(s.word(Word.ADD)) { place.add(source) },
                    MENU_LINE,
                    MenuEntry(s.word(Word.RENAME)) { naming = source to name },
                    MenuEntry(s.shelf(Shelf.FAVOURITE), checked = id in stars) { stars.toggle(id) },
                    MenuEntry(s.word(Word.SHOW)) { scope.launch { if (!host.showInFolder(path)) host.message(notes[11]) } },
                    MenuEntry(s.delete.replace('\n', ' ')) { forget(host, run, source, source in used, s.word(Word.REMOVED)) },
                ), { menu = null })
            }
        }
    }
    val shape = RoundedCornerShape(8.dp)
    if (!LocalShort.current) SwitchRow(s.shelf(Shelf.BEAT_DOTS), beats, Modifier.padding(9.dp).clip(shape).background(Ed.Field).border(1.dp, Ed.Line, shape).padding(horizontal = 10.dp, vertical = 9.dp)) { onBeats() }
    naming?.let { (source, name) -> RenameDialog(name, { rename(run, source, it) }) { naming = null } }
}
