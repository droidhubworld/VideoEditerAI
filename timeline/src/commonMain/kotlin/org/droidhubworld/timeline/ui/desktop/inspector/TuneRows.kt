package org.droidhubworld.timeline.ui.desktop.inspector

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*

/** Playhead par volume ka bindu aur baayan / daayan: clip, overlay aur awaaz teeno me. `kind`: `withTune` wala. */
@Composable
internal fun ColumnScope.TuneRows(sound: String, kind: Int, index: Int, local: Double, inside: Boolean, edits: Edits) {
    val s = LocalEditorLabels.current
    val tune = SoundTune.parse(sound)
    val mark = KeyMark(tune.at(local) >= 0, inside) { edits.once { it.withTune(kind, index) { t -> t.toggle(local) } } }
    SlideRow(s.prop(Prop.TN_HERE), tune.level(local) * 100, 0.0..Loudness.MAX * 100, edits, "%", rest = 100.0, key = mark, enabled = inside, color = Ed.Accent) { v -> { it.withTune(kind, index) { t -> t.set(local, v / 100) } } }
    if (tune.points.isEmpty()) Note(s.prop(Prop.TN_NOTE))
    else ToolChip(Icon.Trash, "${s.prop(Prop.TN_CLEAR)} (${tune.points.size})") { edits.once { it.withTune(kind, index) { t -> t.copy(points = emptyList()) } } }
    SlideRow(s.prop(Prop.PRO_PAN), tune.pan.toDouble(), -100.0..100.0, edits, rest = 0.0, color = Ed.Accent) { v -> { it.withTune(kind, index) { t -> t.copy(pan = v.toInt()) } } }
}
