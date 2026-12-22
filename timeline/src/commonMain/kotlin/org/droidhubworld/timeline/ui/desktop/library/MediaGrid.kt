package org.droidhubworld.timeline.ui.desktop.library

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.*

/** Khoj, + aur kram, tasveeron ke khane; aakhir me import ka khana. */
@Composable
internal fun ColumnScope.MediaGrid(host: TimelineHost, state: DeskState, run: DeskCommands, drag: MediaDrag, filter: Int) {
    val s = LocalEditorLabels.current
    val tools = s.deskTools.split(',')
    val notes = s.deskNotes.split('|')
    val timeline = state.timeline
    val latest by rememberUpdatedState(timeline)
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf(0) }   // 0 jodne ka kram, 1 naam, 2 lambai
    var folder by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(timeline.extra) { folder = runCatching { host.mediaLibrary(timeline) }.getOrNull().orEmpty() }
    // timeline se hatayi cheez bhi yahan rahe (jab tak project khula hai)
    var seen by remember(state.project?.name) { mutableStateOf<List<MediaItem>>(emptyList()) }
    val now = remember(timeline.clips, timeline.overlays, timeline.voices, timeline.music, folder) { mediaItems(timeline, folder) }
    LaunchedEffect(now) { seen = (seen + now).distinct() }
    val all = (seen + now).distinct()
    fun used(item: MediaItem) = if (item.overlay) timeline.overlays.indexOfFirst { it.source == item.source } else if (item.type == MediaType.AUDIO) timeline.voices.indexOfFirst { it.source == item.source } else timeline.clips.indexOfFirst { it.source == item.source }
    val kept = all.filter { !timeline.dropped(it.source) || used(it) >= 0 || it.source == timeline.music }
    val shown = kept.filter { (filter == 0 || it.overlay == (filter == 2)) && (query.isBlank() || timeline.nameOf(it.source).contains(query, ignoreCase = true)) }.let { list ->
        when (sort) { 1 -> list.sortedBy { timeline.nameOf(it.source).lowercase() }; 2 -> list.sortedByDescending { MediaLength.of(host.resolve(timeline, it.source)) }; else -> list }
    }
    val import = if (filter == 2) run.addOverlay else run.import
    var menu by remember { mutableStateOf<Pair<MediaItem, Offset>?>(null) }   // right-click
    var naming by remember { mutableStateOf<MediaItem?>(null) }
    if (kept.isEmpty()) {
        AddMedia(notes[1], notes[if (FileDrop.modifier != null) 2 else 3], tools[DESK_IMPORT], run.import)
        return
    }
    Row(Modifier.fillMaxWidth().padding(start = 9.dp, end = 5.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        SearchBox(query, { query = it }, s.search, Modifier.weight(1f))
        Tip(tools[DESK_IMPORT]) { IconBtn(Icon.Plus, import, size = 17.dp) }
        Box {
            var open by remember { mutableStateOf(false) }
            Tip(tools[DESK_SORT]) { IconBtn(Icon.Sort, { open = true }, size = 17.dp) }
            if (open) DropMenu((0..2).map { k -> MenuEntry(tools[DESK_SORT + 1 + k], checked = sort == k) { sort = k } }) { open = false }
        }
    }
    if (shown.isEmpty() && query.isNotBlank()) Text(notes[10], Modifier.fillMaxWidth().padding(20.dp), color = Ed.Dim, fontSize = 12.sp, textAlign = TextAlign.Center)
    LazyVerticalGrid(GridCells.Adaptive(82.dp), Modifier.weight(1f).padding(horizontal = 9.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(shown) { item ->
            val used = used(item)
            val on = if (item.overlay) state.overlay in timeline.overlays.indices && timeline.overlays[state.overlay].source == item.source
                else if (item.type == MediaType.AUDIO) state.voicePick in timeline.voices.indices && timeline.voices[state.voicePick].source == item.source
                else state.selected in timeline.clips.indices && timeline.clips[state.selected].source == item.source
            fun add(at: Double?) {
                if (item.type == MediaType.AUDIO && latest.clips.isEmpty()) return host.message(s.emptyHint)
                scope.launch { run.edit(addMedia(host, latest, item, at)) }
            }
            // timeline par ho to wahan le jao, warna jod do
            fun open() { if (used < 0) add(null) else if (item.overlay) run.tracks.pickOverlay(used) else if (item.type == MediaType.AUDIO) run.tracks.pickVoice(used) else run.tracks.select(used) }
            Tile(host, timeline, item, on, drag, ::open, onAdd = { add(if (item.overlay) state.time else null) }, onDrop = { add(it) }, onMenu = { menu = item to it })
            menu?.takeIf { it.first == item }?.let { (_, at) ->
                ContextMenu(at, mediaMenu(item, { add(null) },
                    overlay = { if (latest.clips.isEmpty()) host.message(s.emptyHint) else scope.launch { run.edit(addMedia(host, latest, item.copy(overlay = true), state.time)) } },
                    rename = { naming = item },
                    show = { scope.launch { if (!(host.resolve(latest, item.source)?.let { host.showInFolder(it) } ?: false)) host.message(notes[11]) } },
                    delete = {
                        val on = used >= 0 || item.source == timeline.music
                        val next = withoutMedia(latest, item).let { it.copy(names = it.names + (item.source to "")) }
                        run.edit(next)
                        if (on && Locks.keep(latest, next) == next) host.message(s.word(Word.REMOVED))
                    }), { menu = null })
            }
        }
        item {
            val shape = RoundedCornerShape(7.dp)
            Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(shape).background(Ed.Field).border(1.dp, Ed.Line, shape).clickable(onClick = import), contentAlignment = Alignment.Center) { EdIcon(Icon.Download, 20.dp, Ed.Dim) }
        }
    }
    naming?.let { item -> RenameDialog(timeline.nameOf(item.source), { name ->
        val file = latest.copy(names = latest.names - item.source)   // khali ya asli naam: file wala wapas
        run.edit(if (name.isEmpty() || name == file.nameOf(item.source)) file else latest.copy(names = latest.names + (item.source to name)))
    }) { naming = null } }
    HintBar(notes[9])
}

@Composable
private fun Tile(host: TimelineHost, timeline: Timeline, item: MediaItem, on: Boolean, drag: MediaDrag, onOpen: () -> Unit, onAdd: () -> Unit, onDrop: (Double) -> Unit, onMenu: (Offset) -> Unit) {
    val path = host.resolve(timeline, item.source)
    val hover = remember { MutableInteractionSource() }
    val over by hover.collectIsHoveredAsState()
    var origin by remember { mutableStateOf(Offset.Zero) }
    val drop by rememberUpdatedState(onDrop)
    LaunchedEffect(path) { if (path != null && item.type != MediaType.IMAGE) MediaLength.load(host, path) }
    val shape = RoundedCornerShape(7.dp)
    Column(Modifier.hoverable(hover).rightClick { _, window -> onMenu(window) }, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f).onGloballyPositioned { origin = it.positionInRoot() }.clip(shape).background(Ed.Field).border(if (on) 2.dp else 1.dp, if (on) Ed.Accent else Ed.Line, shape)
            .pointerHoverIcon(PointerIcon.Hand).mouseDrag(item, { drag.at = origin + it; drag.item = item }, { drag.at = origin + it }) { kept ->
                if (kept && drag.over) drop(drag.second(drag.at.x))
                drag.item = null
            }.clickable(onClick = onOpen)) {
            if (item.type == MediaType.AUDIO) Waveform(host, path, 0f, 160f, 160f / MediaLength.of(path).toFloat().coerceIn(1f, 60f), 60.0, 1f) { it }
            else rememberFrame(host, path, 0.0)?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            val length = MediaLength.of(path)
            if (length > 0) Text(lengthText(length), Modifier.align(Alignment.BottomEnd).padding(4.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xAA000000)).padding(horizontal = 4.dp, vertical = 1.dp), color = Color.White, fontSize = 10.sp, lineHeight = 12.sp)
            if (over && drag.item == null) Box(Modifier.align(Alignment.TopEnd).padding(4.dp).size(20.dp).clip(CircleShape).background(Ed.Accent).clickable(onClick = onAdd), contentAlignment = Alignment.Center) { Text("+", color = Ed.Deep, fontSize = 14.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold) }
        }
        Text(timeline.nameOf(item.source), color = if (on) Ed.Accent else Ed.Dim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Khali project: tooti lakeer wala dabba aur peela Import. */
@Composable
private fun ColumnScope.AddMedia(title: String, note: String, button: String, onImport: () -> Unit) {
    Column(Modifier.weight(1f).fillMaxWidth().padding(14.dp).drawBehind {
        drawRoundRect(Ed.Dim.copy(alpha = 0.6f), cornerRadius = CornerRadius(8.dp.toPx()), style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))))
    }.verticalScroll(rememberScrollState()).padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)) {
        EdIcon(Icon.Clapper, 34.dp, Ed.Dim)
        Text(title, color = Ed.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Text(note, color = Ed.Dim, fontSize = 11.sp, textAlign = TextAlign.Center)
        Text("＋  $button", Modifier.padding(top = 4.dp).clip(RoundedCornerShape(7.dp)).background(Ed.Accent).clickable(onClick = onImport).padding(horizontal = 18.dp, vertical = 8.dp), color = Ed.Deep, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}
