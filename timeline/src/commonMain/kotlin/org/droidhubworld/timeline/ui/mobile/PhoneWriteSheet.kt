package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.editor.TextDesk

/** Phone ki text sheet: 17 = Add text, 18 = Titles, 33 = sirf ek tab (chune hue text ki patti se). */
@Composable
internal fun PhoneWriteSheet(desk: TextDesk, kind: Int, timeline: Timeline, soon: () -> Unit) {
    val open = desk.writing ?: return
    val item = timeline.words.getOrNull(open.word)?.item ?: desk.newText()
    if (kind != 18) PhoneAddTextSheet(open.word, item, item.text == desk.yourText, desk::editText, soon, onCancel = { desk.closeText(false) }, onDone = { desk.closeText(true) }, only = open.tab)
    else PhoneTitlesSheet(item, desk.writeAll, desk::writeEverywhere, desk::editText, desk::useTemplate, onAdd = desk::addLine, onReset = desk::resetText, soon = soon,
        onCancel = { desk.closeText(false) }, onDone = { desk.closeText(true) })
}

/** Preview par khuli line ke kone: khincho, bada-chhota karo, ghumao. */
@Composable
internal fun BoxScope.TextStage(desk: TextDesk, timeline: Timeline, time: Double) {
    val open = desk.writing ?: return
    val word = timeline.words.getOrNull(open.word)?.takeIf { it.shows(time) } ?: return   // abhi parde par nahi
    TextHandles(listOf(word.item), 0, timeline.format, ExportSettings.parse(timeline.export).shape(timeline.format), Modifier.matchParentSize(),
        onStart = { desk.grab() }, onChange = desk::dragText, onOutside = { desk.closeText(true) })
}
