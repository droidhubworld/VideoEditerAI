package org.droidhubworld.timeline.ui.desktop.library

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.preview.PreviewSound
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.*

internal val AUDIO_TYPES = setOf("mp3", "wav", "m4a", "aac")

/** Library ki awaaz sunna (timeline par jode bina). Ek waqt me ek hi. */
internal class Audition(private val host: TimelineHost, private val scope: CoroutineScope) {
    var playing by mutableStateOf<String?>(null)
        private set
    private var job: Job? = null
    private var turn = 0

    private var halt: (() -> Unit)? = null

    fun stop() { turn++; job?.cancel(); job = null; halt?.invoke(); halt = null; playing = null }

    fun toggle(path: String, seconds: Double) {
        val same = playing == path
        stop()
        if (same) return
        val mine = turn
        halt = host.hear(path) { if (turn == mine) { halt = null; playing = null } }   // phone
        if (halt != null) { playing = path; return }
        val make = PreviewSound.create
        if (make == null || seconds <= 0) return
        playing = path
        job = scope.launch {
            val out = make()
            try {
                // aage-peeche khamoshi: preview ka fade in/out chhoti si "click" ko na kha jaye
                var left = ((seconds + .15) * 44100).toLong() * 4
                val total = left
                var began: kotlin.time.TimeSource.Monotonic.ValueTimeMark? = null
                host.previewAudio(listOf(PreviewClip("", 0.0, 1.0, seconds + 3.0)), null, 1.0, listOf(Voice(path, 1.0, seconds))) { bytes ->
                    if (left <= 0) return@previewAudio
                    val part = if (bytes.size > left) bytes.copyOf(left.toInt()) else bytes
                    left -= part.size
                    out.feed(part)
                    if (began == null) { out.start(); began = kotlin.time.TimeSource.Monotonic.markNow() }
                }
                // bhari hui awaaz baj jane do
                began?.let { delay(((total - left) / 176.4 - it.elapsedNow().inWholeMilliseconds).toLong().coerceAtLeast(0) + 80) }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { }
            finally { out.stop(); if (turn == mine) playing = null }
        }
    }
}

/** Timeline chalne lage, ya panel band ho, to sunna band. */
@Composable
internal fun rememberAudition(host: TimelineHost, state: DeskState): Audition {
    val scope = rememberCoroutineScope()
    val audition = remember { Audition(host, scope) }
    LaunchedEffect(state.playing, state.voice) { if (state.playing || state.voice) audition.stop() }
    DisposableEffect(Unit) { onDispose { audition.stop() } }
    return audition
}

/** Awaaz ki ek line: ▶, lehar, naam, lambai aur kism, +. */
@Composable
internal fun SoundRow(
    host: TimelineHost, drag: MediaDrag, audition: Audition, path: String?, name: String, seconds: Double, tag: String, on: Boolean,
    star: Boolean? = null, onStar: () -> Unit = {}, onPlay: () -> Unit, onAdd: () -> Unit, onDrop: (Double) -> Unit, onMenu: (Offset) -> Unit,
) {
    val hover = remember { MutableInteractionSource() }
    val over by hover.collectIsHoveredAsState()
    val shape = RoundedCornerShape(8.dp)
    val wave: @Composable (Float) -> Unit = { wide -> Waveform(host, path, 0f, wide, wide / seconds.toFloat().coerceIn(0.05f, 60f), 60.0, 1f) { it } }
    val card = DragCard(name, Aim.TIME, wide = true, picture = { wave(150f) }, drop = onDrop)
    Row(Modifier.fillMaxWidth().hoverable(hover).clip(shape).background(if (on) Ed.Accent.copy(alpha = 0.10f) else if (over) Color(0xFF2C2C35) else Color.Transparent)
        .rightClick { _, window -> onMenu(window) }.cardDrag(drag, card).padding(5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        val live = path != null && audition.playing == path
        Box(Modifier.size(22.dp).clip(CircleShape).clickable(onClick = onPlay), contentAlignment = Alignment.Center) { EdIcon(if (live) Icon.Pause else Icon.Play, 16.dp, if (live) Ed.Accent else Ed.Text) }
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xFF33333C)).padding(horizontal = 4.dp)) { wave(26f) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(name, color = if (on) Ed.Accent else Ed.Text, fontSize = 12.sp, lineHeight = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (seconds > 0) Text(lengthText(seconds), color = Ed.Dim, fontSize = 10.sp, lineHeight = 13.sp, maxLines = 1)
                if (tag.isNotEmpty()) Text(tag, Modifier.clip(RoundedCornerShape(3.dp)).background(Ed.Line).padding(horizontal = 4.dp), color = Ed.Dim, fontSize = 9.sp, lineHeight = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (star != null) Text(if (star) "★" else "☆", Modifier.clip(CircleShape).clickable(onClick = onStar).padding(3.dp), color = if (star) Ed.Accent else Ed.Dim, fontSize = 14.sp, lineHeight = 16.sp)
        PlusBox(over, back = Color.Transparent, onClick = onAdd)
    }
}

/** Timeline par awaaz jodne ke raaste (playhead, chuni patti, khinch kar): har awaaz wale tab me ek hi. */
internal class SoundPlacer(private val host: TimelineHost, private val scope: CoroutineScope, private val state: DeskState, private val run: DeskCommands, private val empty: String) {
    /** `lane` null = pehli khali patti. */
    fun add(source: String, at: Double? = null, lane: Int? = null) {
        val now = run.now()
        if (now.clips.isEmpty()) return host.message(empty)
        // playhead bilkul ant par ho to wahan jagah hi nahi: shuru se
        val start = at ?: if (state.time > now.totalSeconds - 0.5) 0.0 else state.time
        scope.launch {
            val before = looseMusic(host, run.now())
            val next = addMedia(host, before, MediaItem(source, MediaType.AUDIO), start, lane ?: 0)
            run.edit(next)
            if (next.voices.size > before.voices.size) run.tracks.pickVoice(next.voices.lastIndex)
        }
    }

    /** "Track par jodo" ka andar ka menu: bani hui music pattiyan aur ek nayi. */
    fun tracks(source: String, name: String, fresh: String): List<MenuEntry> {
        val t = run.now()
        val lanes = t.voices.filter { Locks.sound(it) == Sound.MUSIC }.map { it.lane }.distinct().sorted()
        return lanes.mapIndexed { k, lane -> MenuEntry("$name ${k + 1}") { add(source, lane = lane) } } + MenuEntry(fresh) { add(source, lane = (t.voices.maxOfOrNull { it.lane } ?: -1) + 1) }
    }
}

private class SoundItem(val source: String, val name: String, val kind: String, val own: Boolean, val seconds: Double)

/** Audio: 0 = mera, 1 = music, 2 = sound FX. */
@Composable
internal fun ColumnScope.AudioLibrary(host: TimelineHost, state: DeskState, run: DeskCommands, drag: MediaDrag, tab: Int) {
    val s = LocalEditorLabels.current
    val notes = s.deskNotes.split('|')
    val tools = s.deskTools.split(',')
    val timeline = state.timeline
    val scope = rememberCoroutineScope()
    val audition = rememberAudition(host, state)
    val place = SoundPlacer(host, scope, state, run, s.emptyHint)
    var query by remember(tab) { mutableStateOf("") }
    var chip by remember { mutableStateOf(0) }
    var sort by remember { mutableStateOf(0) }
    var picker by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf<Pair<SoundItem, Offset>?>(null) }
    var naming by remember { mutableStateOf<SoundItem?>(null) }
    val own by produceState(emptyList<LibrarySound>()) { value = host.sounds().filter { it.kind in Shelves.SOUNDS } }
    val kinds = s.shelf(Shelf.WHOOSH, 5)
    val shelfName = listOf("audio", "music", "sfx")[tab]
    val built = own.map { it.path }.toSet()
    val used = (timeline.voices.map { it.file } + listOfNotNull(timeline.music)).filter { mediaType(it) == MediaType.AUDIO && !isTake(it) && it !in built }
    val mine = (timeline.shelf.keys + used).distinct().filter { (timeline.shelf[it] ?: "audio") == shelfName && (!timeline.dropped(it) || it in used) }
        .map { SoundItem(it, timeline.nameOf(it).substringBeforeLast('.'), "", false, MediaLength.of(host.resolve(timeline, it))) }
    val all = mine + if (tab == 2) own.map { SoundItem(it.path, timeline.nameOf(it.path).substringBeforeLast('.'), it.kind, true, it.seconds) } else emptyList()
    val shown = all.filter { (tab != 2 || chip == 0 || it.kind == Shelves.SOUNDS[chip - 1]) && (query.isBlank() || it.name.contains(query.trim(), ignoreCase = true)) }.let { list ->
        when (sort) { 1 -> list.sortedBy { it.name.lowercase() }; 2 -> list.sortedByDescending { it.seconds }; else -> list }
    }
    fun shelve(paths: List<String>) { if (paths.isNotEmpty()) run.now().let { t -> run.edit(t.copy(shelf = t.shelf + paths.associateWith { shelfName }, names = t.names.filterNot { (k, v) -> k in paths && v.isEmpty() })) } }
    fun import() { scope.launch { val picked = host.pickFiles(AUDIO_TYPES); if (picked == null) picker = true else shelve(picked) } }
    if (picker) host.Picker(MediaKind.MUSIC, timeline, { picker = false; shelve(listOf(it)) }, { picker = false })

    SearchRow(query, { query = it }, s.shelf(Shelf.entries[Shelf.FIND_AUDIO.ordinal + tab]), Sorting((0..2).map { tools[DESK_SORT + 1 + it] }, sort) { sort = it })
    if (tab == 2) PillChips(listOf(s.allStyles) + kinds, chip) { chip = it }
    if (shown.isEmpty() && query.isNotBlank()) PaneNote(notes[10])
    else if (tab < 2 && mine.isEmpty()) PaneNote(s.shelf(if (tab == 1) Shelf.MUSIC_NOTE else Shelf.AUDIO_NOTE))
    // "+ laao" aakhri line ke theek neeche; lambi soochi me bhi hamesha dikhta hai
    Column(Modifier.fillMaxWidth().weight(1f)) {
    LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false).padding(horizontal = 6.dp), contentPadding = PaddingValues(vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        items(shown, key = { it.source }) { item ->
            val path = if (item.own) item.source else host.resolve(timeline, item.source)
            LaunchedEffect(path) { if (path != null && !item.own) MediaLength.load(host, path) }
            val on = state.voicePick in timeline.voices.indices && timeline.voices[state.voicePick].file == item.source
            SoundRow(host, drag, audition, path, item.name, item.seconds, if (item.kind.isEmpty()) "" else kinds[Shelves.SOUNDS.indexOf(item.kind).coerceAtLeast(0)], on,
                onPlay = { if (state.playing) run.play(); path?.let { audition.toggle(it, item.seconds) } }, onAdd = { place.add(item.source) }, onDrop = { place.add(item.source, it) }, onMenu = { menu = item to it })
            menu?.takeIf { it.first.source == item.source }?.let { (_, at) ->
                ContextMenu(at, listOf(
                    MenuEntry(s.word(Word.ADD), onClick = { place.add(item.source) }),
                    MenuEntry(s.shelf(Shelf.ADD_TRACK), items = place.tracks(item.source, tools[DESK_MUSIC], s.shelf(Shelf.NEW_TRACK))),
                ) + if (item.own) emptyList() else listOf(
                    MENU_LINE,
                    MenuEntry(s.word(Word.RENAME)) { naming = item },
                    MenuEntry(s.word(Word.SHOW)) { scope.launch { if (!(path?.let { host.showInFolder(it) } ?: false)) host.message(notes[11]) } },
                    MenuEntry(s.delete.replace('\n', ' ')) { forget(host, run, item.source, item.source in used, s.word(Word.REMOVED)) },
                ), { menu = null })
            }
        }
    }
    DashedButton(s.shelf(if (tab == 2) Shelf.IMPORT_SFX else Shelf.IMPORT_AUDIO), Modifier.padding(horizontal = 9.dp).padding(top = 2.dp, bottom = 9.dp), ::import)
    }
    naming?.let { item -> RenameDialog(item.name, { name -> rename(run, item.source, name) }) { naming = null } }
}

/** Library se (aur timeline se) hatao; file disk par rehti hai. */
internal fun forget(host: TimelineHost, run: DeskCommands, source: String, used: Boolean, removed: String) {
    val now = run.now()
    val next = withoutMedia(now, MediaItem(source, MediaType.AUDIO)).let { it.copy(names = it.names + (source to ""), shelf = it.shelf - source) }
    run.edit(next)
    if (used && Locks.keep(now, next) == next) host.message(removed)
}

/** Khali naam = file wala wapas. */
internal fun rename(run: DeskCommands, source: String, name: String) {
    val now = run.now()
    val file = now.copy(names = now.names - source)
    run.edit(if (name.isEmpty() || name == file.nameOf(source)) file else now.copy(names = now.names + (source to name)))
}

