package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.editor.TAB_STYLE
import org.droidhubworld.timeline.ui.editor.TextDesk

/** Preview par khuli line ke kone: khincho, bada-chhota karo, ghumao. */
@Composable
internal fun BoxScope.TextStage(desk: TextDesk, timeline: Timeline, time: Double) {
    val open = desk.writing ?: return
    if (desk.drop >= 0) return   // rang utha rahe hain: text dikhe, gole nahi
    if (timeline.words.getOrNull(open.word)?.shows(time) != true) return   // abhi parde par nahi
    val lines = desk.lines
    TextHandles(lines.map { Words.posed(timeline, it, time - timeline.words[it].start) }, lines.indexOf(open.word), timeline.format, ExportSettings.parse(timeline.export).shape(timeline.format), Modifier.matchParentSize(),
        onStart = { k, fits -> desk.toLine(k); desk.grab(fits) }, onChange = desk::dragText, onOutside = { if (desk.posing == null) desk.closeText(true) }, onRemove = desk::toss, onEdit = if (open.popup) null else ({ desk.openTab(TAB_STYLE, type = true) }), whole = lines.size > 1)
}
