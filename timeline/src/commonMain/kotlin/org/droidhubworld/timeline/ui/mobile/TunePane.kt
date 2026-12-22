package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import kotlin.math.roundToInt

/** Playhead par volume ka bindu aur baayan / daayan: Keyframe sheet (clip, overlay) aur Volume pane (awaaz) dono me. */
@Composable
internal fun TunePane(sound: String, local: Double, onSeek: (Double) -> Unit, change: (step: Boolean, (SoundTune) -> SoundTune) -> Unit) {
    val s = LocalEditorLabels.current
    val tune = SoundTune.parse(sound)
    PaneCard {
        PaneAmount(s.prop(Prop.TN_HERE), tune.level(local), 0.0..Loudness.MAX, "${(tune.level(local) * 100).roundToInt()}%") { v -> change(false) { it.set(local, v) } }
        PaneAmount(s.prop(Prop.PRO_PAN), tune.pan.toDouble(), -100.0..100.0, "${tune.pan}") { v -> change(false) { it.copy(pan = v.roundToInt()) } }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SheetPill("◀", { tune.points.lastOrNull { it.first < local - Keys.NEAR }?.let { onSeek(it.first) } })
        SheetPill("▶", { tune.points.firstOrNull { it.first > local + Keys.NEAR }?.let { onSeek(it.first) } })
        SheetPill(if (tune.at(local) >= 0) "− ◆" else "＋ ◇", { change(true) { it.toggle(local) } }, on = tune.at(local) >= 0)
        Spacer(Modifier.weight(1f))
        if (tune.points.isNotEmpty()) SheetPill("↺ " + s.prop(Prop.TN_CLEAR), { change(true) { it.copy(points = emptyList()) } })
    }
    if (tune.points.size < 2) PaneHead(s.prop(Prop.TN_NOTE))
}
