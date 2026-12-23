package org.droidhubworld.timeline.ui.desktop.inspector

import org.droidhubworld.timeline.ui.desktop.library.PickBox
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.*

/** `.cube` file chuno aur padh kar dekho; sahi ho to path, warna sandesh. Rad / kharab = null. */
internal suspend fun pickLut(host: TimelineHost, s: EditorLabels): String? {
    val file = (host.pickFiles(Lut.TYPES) ?: run { host.message(s.comingSoon); return null }).firstOrNull() ?: return null
    if (host.readText(file)?.let(Lut::parse) == null) { host.message(s.prop(Prop.LUT_BAD)); return null }
    return file
}

/** Clip par lagi .cube file: naam, asar, badalna, hatana. */
@Composable
internal fun LutRows(it: Subject, edits: Edits, run: DeskCommands) {
    val s = LocalEditorLabels.current
    val lut = it.clip?.lut.orEmpty()
    fun put(text: String) = it.put({ c -> c.copy(lut = text) })
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Name(s.prop(Prop.LUT))
        Box(Modifier.weight(0.66f)) {
            PickBox(if (lut.isEmpty()) s.keyNone else Lut.name(lut), listOf(MenuEntry(s.keyNone, checked = lut.isEmpty()) { edits.once(put("")) }, MenuEntry(s.shelf(Shelf.IMPORT_LUT)) { run.pickLut { path -> edits.once(put(path)) } }), Modifier.fillMaxWidth())
        }
    }
    if (lut.isNotEmpty()) SlideRow(s.intensity, Lut.amount(lut) * 100, 0.0..100.0, edits, "%", rest = 100.0) { v -> put(Lut.write(Lut.path(lut), v / 100)) }
}
