package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.editor.TextDesk

/** Phone ki text sheet: 17 = Add text, 18 = Titles. */
@Composable
internal fun PhoneWriteSheet(desk: TextDesk, kind: Int, timeline: Timeline, soon: () -> Unit) {
    val open = desk.writing ?: return
    val item = timeline.clips.getOrNull(open.clip)?.texts?.getOrNull(open.line) ?: desk.newText()
    if (kind == 17) PhoneAddTextSheet(open.line, item, item.text == desk.yourText, desk::editText, soon, onCancel = { desk.closeText(false) }, onDone = { desk.closeText(true) })
    else PhoneTitlesSheet(item, desk.writeAll, desk::writeEverywhere, desk::editText, desk::useTemplate, onAdd = desk::addLine, onReset = desk::resetText, soon = soon,
        onCancel = { desk.closeText(false) }, onDone = { desk.closeText(true) })
}

/** Preview par khuli line ke kone: khincho, bada-chhota karo, ghumao. */
@Composable
internal fun BoxScope.TextStage(desk: TextDesk, timeline: Timeline) {
    val open = desk.writing ?: return
    val clip = timeline.clips.getOrNull(open.clip) ?: return
    TextHandles(clip.texts, open.line, timeline.format, ExportSettings.parse(timeline.export).shape(timeline.format), Modifier.matchParentSize(),
        onStart = desk::grab, onChange = desk::dragText, onOutside = { desk.closeText(true) })
}
