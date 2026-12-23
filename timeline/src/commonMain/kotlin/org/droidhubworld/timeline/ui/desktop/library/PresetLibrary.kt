package org.droidhubworld.timeline.ui.desktop.library

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.*

private class Choice(val preset: Preset?, val name: String, val key: String)

/** 0 = mere, 1 = rang, 2 = filter, 3 = bundle. Mere preset app me rehte hain: har project me milte hain. */
@Composable
internal fun ColumnScope.PresetLibrary(host: TimelineHost, state: DeskState, run: DeskCommands, drag: MediaDrag, tab: Int) {
    val s = LocalEditorLabels.current
    val timeline = state.timeline
    val stars = remember { Favourites(host, "presetStars") }
    var mine by remember { mutableStateOf(Presets.decode(host.recall("presets").orEmpty())) }
    fun keep(list: List<Preset>) { mine = list; host.keep("presets", Presets.encode(list)) }
    var query by remember(tab) { mutableStateOf("") }
    var sort by remember { mutableStateOf(0) }
    var naming by remember { mutableStateOf<Pair<String, (String) -> Unit>?>(null) }
    var menu by remember { mutableStateOf<Pair<String, Offset>?>(null) }
    val target = state.target()
    val picture = rememberTargetPicture(host, timeline, target)
    val over = timeline.overlays.getOrNull(target.overlay)
    val clip = timeline.clips.getOrNull(target.clip)

    fun save() {
        if (over == null && clip == null) return host.message(s.shelf(Shelf.PICK_CLIP))
        naming = "" to { name ->
            val now = run.now()
            val made = now.overlays.getOrNull(target.overlay)?.let { Presets.of(name, it) } ?: now.clips.getOrNull(target.clip)?.let { Presets.of(name, it) }
            if (made != null) { keep(mine.filter { it.name != made.name } + made); host.message(s.shelf(Shelf.PRESET_SAVED)) }
        }
    }
    fun apply(preset: Preset, to: Target) { if (to.none) host.message(s.emptyHint) else change(run, to, Part.PRESET, { PresetMark.put(it, preset, preset.key) }, { PresetMark.put(it, preset, preset.key) }) }

    val color = s.shelf(Shelf.P_CINEMATIC, 4); val bundle = s.shelf(Shelf.P_RETRO, 3)
    val choices: List<Choice> = when (tab) {
        0 -> mine.map { Choice(it, it.name, it.key) }
        1 -> Presets.COLOR.mapIndexed { i, p -> Choice(p, color[i], p.key) }
        2 -> Filters.IDS.mapIndexed { i, id -> Choice(Preset("", id = id.ifEmpty { "none" }), s.filterNames[i], "filter:$id") }
        else -> Presets.BUNDLES.mapIndexed { i, p -> Choice(p, bundle[i], p.key) } + Choice(null, bundle[2], "podcast")
    }.filter { query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) }.let { if (sort == 1) it.sortedBy { c -> c.name.lowercase() } else it }.sortedByDescending { it.key in stars }

    SearchRow(query, { query = it }, s.shelf(Shelf.FIND_PRESETS), cardSorting(sort) { sort = it })
    OutlineButton(s.shelf(Shelf.SAVE_PRESET), Modifier.padding(horizontal = 9.dp).padding(top = 9.dp), Icon.Plus, color = Ed.Accent, onClick = ::save)
    if (choices.isEmpty()) PaneNote(if (query.isNotBlank()) s.deskNotes.split('|')[10] else s.shelf(Shelf.NO_PRESETS))
    CardGrid {
        items(choices, key = { it.key }) { choice ->
            val filter = tab == 2
            val id = choice.preset?.id?.takeIf { it != "none" }.orEmpty()   // filter ke tab me: filter ka naam
            fun use(to: Target) {
                val preset = choice.preset ?: return host.message(s.comingSoon)
                if (!filter) apply(preset, to)
                else if (to.none) host.message(s.emptyHint)
                else Preset("", filter = id).let { p -> change(run, to, Part.PRESET, { PresetMark.put(it, p, "filter:$id") }, { PresetMark.put(it, p, "filter:$id") }) }   // baaki sudhaar waise hi
            }
            val preset = choice.preset
            val art: @Composable BoxScope.() -> Unit = {
                Box(Modifier.matchParentSize().calm(Color(0xFF26262E), Color(0xFF18181E)))
                if (preset != null) PresetSample(picture, if (filter) Preset("", filter = id) else preset)
            }
            val card = DragCard(choice.name, Aim.CLIP, picture = art) { at -> use(Target(clipAt(run.now(), at), -1)) }
            val look = if (filter) (over?.filter ?: clip?.filter) == id
                else preset != null && PresetMark.key(over?.preset ?: clip?.preset.orEmpty()) == choice.key || preset != null && (over?.let { preset.on(it) == it } ?: clip?.let { preset.on(it) == it } ?: false)
            ArtCard(choice.name, ratio = 1.6f, on = look, ready = preset != null, star = if (preset == null) null else choice.key in stars, onStar = { stars.toggle(choice.key) },
                modifier = Modifier.rightClick { _, window -> menu = choice.key to window }.then(if (preset != null) Modifier.cardDrag(drag, card) else Modifier), onClick = { use(target) }) { art() }
            menu?.takeIf { it.first == choice.key }?.let { (_, at) ->
                ContextMenu(at, listOfNotNull(
                    MenuEntry(s.shelf(Shelf.APPLY), soon = preset == null) { use(target) },
                    if (preset != null) MenuEntry(s.shelf(Shelf.FAVOURITE), checked = choice.key in stars) { stars.toggle(choice.key) } else null,
                ) + if (tab != 0 || preset == null) emptyList() else listOf(
                    MENU_LINE,
                    MenuEntry(s.word(Word.RENAME)) { naming = preset.name to { name -> if (name.isNotBlank()) keep(mine.filter { it.name != name || it === preset }.map { if (it === preset) it.copy(name = name) else it }) } },
                    MenuEntry(s.delete.replace('\n', ' ')) { keep(mine - preset) },
                ), { menu = null })
            }
        }
        if (tab == 1) wideItem { DashedButton(s.shelf(Shelf.IMPORT_LUT)) { if (clip == null) host.message(s.shelf(Shelf.PICK_CLIP)) else run.pickLut { path -> run.now().let { now -> now.clips.getOrNull(target.clip)?.let { c -> run.edit(TimelineModel.update(now, target.clip, c.copy(lut = path))) } } } } }
    }
    HintBar(s.shelf(Shelf.HINT_PRESET))
    naming?.let { (name, done) -> RenameDialog(name, { if (it.isNotBlank()) done(it) }, title = if (name.isEmpty()) s.shelf(Shelf.PRESET_NAME) else null) { naming = null } }
}

/** Card par chuni clip ki tasveer us rang me. */
@Composable
internal fun BoxScope.PresetSample(picture: ImageBitmap?, preset: Preset) {
    if (picture == null) return
    Image(picture, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop, alpha = .5f, colorFilter = colorOf(Filters.look(preset.filter, preset.adjust)))
}
