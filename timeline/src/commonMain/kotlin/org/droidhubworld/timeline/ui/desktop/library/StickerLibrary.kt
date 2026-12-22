package org.droidhubworld.timeline.ui.desktop.library

import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.*

private const val STILL = 12   // ruka hua namuna: bani hui harkat ke beech ka frame

/** Naya sticker `at` second par; wahi chun bhi liya jata hai. */
internal fun addSticker(host: TimelineHost, run: DeskCommands, sticker: Sticker, at: Double, empty: String) {
    val now = run.now()
    if (now.clips.isEmpty()) return host.message(empty)
    run.edit(TimelineModel.addOverlay(now, sticker.source, at, sticker.kind.width))
    run.tracks.pickOverlay(now.overlays.size)
}

/** Stickers / GIFs / Emoji. Card tabhi hilta hai jab mouse uske upar ho. */
@Composable
internal fun ColumnScope.StickerLibrary(host: TimelineHost, state: DeskState, run: DeskCommands, drag: MediaDrag, kind: StickerKind) {
    val s = LocalEditorLabels.current
    var query by remember(kind) { mutableStateOf("") }
    var chip by remember(kind) { mutableStateOf(-1) }   // -1 = sab
    var sort by remember { mutableStateOf(0) }
    val groups = remember(kind) { Shelves.stickerGroups(kind) }
    val names = s.shelf(Shelf.VLOG, 1) + s.shelf(Shelf.ARROWS, 1) + s.emoji + s.shelf(Shelf.BELLS, 3)
    SearchRow(query, { query = it }, s.shelf(Shelf.FIND_STICKERS), cardSorting(sort) { sort = it })
    if (groups.size > 1) PillChips(listOf(s.allStyles) + groups.map { names[it] }, groups.indexOf(chip) + 1) { chip = if (it == 0) -1 else groups[it - 1] }
    val shown = Stickers.all.filter { it.kind == kind && (chip < 0 || it.id in Shelves.STICKERS[chip]) && (query.isBlank() || it.words.contains(query.trim(), ignoreCase = true)) }.let { if (sort == 1) it.sortedBy { k -> k.id } else it }
    if (shown.isEmpty()) PaneNote(s.deskNotes.split('|')[10])
    CardGrid {
        items(shown, key = { it.id }) { sticker ->
            val picture = rememberPicture(host, sticker.source)
            val card = DragCard("", Aim.TIME, picture = { picture?.let { StickerImage(it, STILL, Modifier.fillMaxSize().padding(4.dp)) } }) { addSticker(host, run, sticker, it, s.emptyHint) }
            ArtCard("", ratio = 1.4f, label = false, modifier = Modifier.cardDrag(drag, card), onClick = { addSticker(host, run, sticker, state.time, s.emptyHint) }) { over ->
                Box(Modifier.matchParentSize().calm(Color(0xFF262631), Color(0xFF17171D)))
                if (picture != null) StickerImage(picture, if (over) playingFrame() else STILL, Modifier.fillMaxSize().padding(9.dp))
            }
        }
    }
    // apni tasveer / video bhi sticker ki tarah
    DashedButton(s.deskTools.split(',')[DESK_IMPORT], Modifier.padding(horizontal = 9.dp).padding(bottom = 8.dp)) { if (state.timeline.clips.isEmpty()) host.message(s.emptyHint) else run.addOverlay() }
    HintBar(s.shelf(Shelf.HINT_STICKER))
}

@Composable
private fun playingFrame(): Int {
    var frame by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { var first = -1L; while (true) withFrameNanos { if (first < 0) first = it; frame = Stickers.frameAt((it - first) / 1e9) } }
    return frame
}
