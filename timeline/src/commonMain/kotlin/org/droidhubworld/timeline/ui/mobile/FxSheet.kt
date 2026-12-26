package org.droidhubworld.timeline.ui.mobile

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.ImageBitmap
import org.droidhubworld.timeline.model.*
import kotlin.math.roundToInt

/** Effects ki patti ka haal: `pick` = chuna effect (-1 = koi nahi), `base` = popup khulte waqt ki halat (null = band). */
@Stable
internal class FxDesk {
    var pick by mutableStateOf(-1)
    var base by mutableStateOf<History?>(null)
}

/** Naya effect jodna, chune hue ko badalna, kitna gehra aur kis par. Pehla effect dabate hi playhead par ban jata hai; poora popup ek Undo. */
@Composable
internal fun FxSheet(desk: FxDesk, history: History, onHistory: (History) -> Unit, time: Double, picture: ImageBitmap?, onSoon: () -> Unit) {
    val base = desk.base ?: return
    val now by rememberUpdatedState(history)
    val at by rememberUpdatedState(time)
    val fx = history.present.fx.getOrNull(desk.pick)
    var every by remember { mutableStateOf(fx?.all ?: false) }
    fun put(t: Timeline) = onHistory(base.push(t))
    fun change(edit: (Fx) -> Fx) { if (desk.pick in now.present.fx.indices) put(FxTrack.set(now.present, desk.pick, edit)) }
    PhoneEffectsSheet(picture, fx?.id.orEmpty(), (fx?.strength ?: 1.0).toFloat(), fx?.all ?: every,
        onAll = { every = it; change { f -> f.copy(all = it) } },
        onPick = { id ->
            val t = now.present
            if (id == "none") { if (desk.pick in t.fx.indices) { put(FxTrack.remove(t, desk.pick)); desk.pick = -1 } }
            else if (desk.pick in t.fx.indices) change { it.copy(id = id) }
            else { put(FxTrack.add(t, id, at, every)); desk.pick = t.fx.size }
        },
        onStrength = { v -> change { it.copy(strength = (v * 100).roundToInt() / 100.0) } }, onSoon = onSoon,
        onCancel = { onHistory(base); if (desk.pick !in base.present.fx.indices) desk.pick = -1; desk.base = null }, onDone = { desk.base = null }, track = true)
}
