package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import org.droidhubworld.timeline.host.*
import androidx.compose.ui.graphics.ImageBitmap
import org.droidhubworld.timeline.model.*
import kotlin.math.roundToInt

/** Effects ki patti ka haal: `pick` = chuna effect (-1 = koi nahi), `base` = popup khulte waqt ki halat (null = band). */
@Stable
internal class FxDesk {
    var pick by mutableStateOf(-1)
    var base by mutableStateOf<History?>(null)
    /** Effects mode: timeline me sirf main video aur effects; main menu ka Effects isme laata hai, ⌄ bahar. */
    var mode by mutableStateOf(false)
    /** "Kis par lage" wala chhota popup: khulte waqt ki halat. */
    var aim by mutableStateOf<History?>(null)
    /** Popup seedhe "kitna gehra" par khule. */
    var deep by mutableStateOf(false)
    /** Keyframe wala chhota popup: khulte waqt ki halat. */
    var keying by mutableStateOf<History?>(null)
    /** Khula popup rang ka hai (Filters / Adjust), effect ka nahi; `tune` = Adjust wala tab. */
    var look by mutableStateOf(false)
    var tune by mutableStateOf(false)
    private var home = 0.0
    fun open(now: History, time: Double) { look = now.present.fx.getOrNull(pick)?.isLook == true; home = time; base = now }
    /** Filter ya Adjust: chuni patti ko badalna, ya nayi (kuchh na chuna ho). */
    fun openLook(now: History, time: Double, adjust: Boolean) { open(now, time); look = true; tune = adjust }
    /** Popup band: effect dikhane me playhead aage gaya tha, wapas wahin jahan se khola tha (agla effect galat jagah na jude). */
    fun close(seek: (Double) -> Unit) { base = null; seek(home) }
    fun leave() { mode = false; pick = -1; base = null; aim = null; keying = null }
}

/** Naya effect jodna, chune hue ko badalna, kitna gehra aur kis par. Pehla effect dabate hi playhead par ban jata hai; poora popup ek Undo. */
@Composable
internal fun FxSheet(desk: FxDesk, history: History, onHistory: (History) -> Unit, time: Double, picture: ImageBitmap?, onSoon: () -> Unit, onClose: (Double) -> Unit, onShow: (Fx) -> Unit) {
    val base = desk.base ?: return
    if (desk.look) return FxLookSheet(desk, history, onHistory, time, picture, onClose)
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
            else if (desk.pick in t.fx.indices) { change { it.copy(id = id, adjust = it.adjust.filterKeys { k -> k in FxTune.of(id) }) }; onShow(t.fx[desk.pick]) }
            else { val next = FxTrack.add(t, id, at, every); put(next); desk.pick = t.fx.size; next.fx.lastOrNull()?.let(onShow) }
        },
        onStrength = { v -> change { it.copy(strength = (v * 100).roundToInt() / 100.0) } }, onSoon = onSoon,
        onCancel = { onHistory(base); if (desk.pick !in base.present.fx.indices) desk.pick = -1; desk.close(onClose) }, onDone = { desk.close(onClose) }, track = true, deep = desk.deep,
        tune = fx?.adjust.orEmpty(), onTune = { k, v -> change { it.copy(adjust = if (v == 0.0) it.adjust - k else it.adjust + (k to v)) } })
}

/** Timeline ki filter / Adjust patti: wahi popup jo clip ka hai (Filters, Adjust). Pehla filter ya sudhaar chunte hi playhead par patti ban jati hai; poora popup ek Undo. */
@Composable
private fun FxLookSheet(desk: FxDesk, history: History, onHistory: (History) -> Unit, time: Double, picture: ImageBitmap?, onClose: (Double) -> Unit) {
    val base = desk.base ?: return
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(history); val at by rememberUpdatedState(time)
    val f = history.present.fx.getOrNull(desk.pick)
    var every by remember { mutableStateOf(f?.all ?: false) }
    fun put(t: Timeline) = onHistory(base.push(t))
    fun change(edit: (Fx) -> Fx) { val t = now.present
        if (desk.pick in t.fx.indices) put(FxTrack.set(t, desk.pick, edit))
        else { val next = FxTrack.addLook(t, "", at, every); if (next.fx.size > t.fx.size) { put(FxTrack.set(next, t.fx.size, edit)); desk.pick = t.fx.size } } }
    /** Na filter bacha na sudhaar: khaali patti nahi rakhte. */
    fun tidy() { val one = now.present.fx.getOrNull(desk.pick) ?: return; if (one.isLook && one.filter.isEmpty() && one.adjust.none { it.value != 0.0 }) { val t = FxTrack.remove(now.present, desk.pick); onHistory(if (t == base.present) base else base.push(t)); desk.pick = -1 } }
    val shut = { onHistory(base); if (desk.pick !in base.present.fx.indices) desk.pick = -1; desk.close(onClose) }; val keep = { tidy(); desk.close(onClose) }
    CompositionLocalProvider(LocalLookHead provides { LookHead(listOf(s.filterLabel, s.adjust), if (desk.tune) 1 else 0) { desk.tune = it == 1 } }) {
        if (desk.tune) PhoneAdjustSheet(f?.adjust.orEmpty(), FxTrack.TUNES, f?.all ?: every, onAll = { every = it; if (f != null) change { x -> x.copy(all = it) } }, onValue = { id, v -> change { it.copy(adjust = if (v == 0.0) it.adjust - id else it.adjust + (id to v)) } },
            onReset = { if (f != null) change { it.copy(adjust = emptyMap()) } }, onCancel = shut, onDone = keep, every = s.prop(Prop.FX_EVERY))
        else PhoneFilterSheet(picture, f?.filter.orEmpty(), (f?.strength ?: 1.0).toFloat(), f?.all ?: every, onAll = { every = it; if (f != null) change { x -> x.copy(all = it) } },
            onPick = { id -> if (id.isNotEmpty() || f != null) change { it.copy(id = FxTrack.LOOK + id) } }, onStrength = { v -> change { it.copy(strength = (v * 100).roundToInt() / 100.0) } }, onCancel = shut, onDone = keep, every = s.prop(Prop.FX_EVERY))
    }
}

/** Chuni patti (effect, filter ya Adjust) samay ke saath kitni lage: playhead par ◆, beech me apne aap badalta hai. */
@Composable
internal fun FxKeySheet(desk: FxDesk, history: History, onHistory: (History) -> Unit, time: Double, onSeek: (Double) -> Unit) {
    val base = desk.keying ?: return
    val s = LocalEditorLabels.current; val names = s.prop(Prop.FX_KEY_NAMES).split(','); val now by rememberUpdatedState(history)
    val f = history.present.fx.getOrNull(desk.pick) ?: return
    val local = (time - f.start).coerceIn(0.0, f.duration); val keys = FxKeys.parse(f.keys); val here = FxKeys.near(f, local); val inside = time >= f.start - .02 && time <= f.start + f.duration + .02   // theek ant par bhi
    fun change(edit: (Fx) -> Fx) = onHistory(base.push(FxTrack.set(now.present, desk.pick, edit)))
    ToolSheet(names[0], { onHistory(base); desk.keying = null }, { desk.keying = null }) {
        RulerPick(listOf(RulerValue(names[1], (FxKeys.at(f, local) * 100).roundToInt(), 0, 100) { v -> if (inside) change { FxKeys.put(it, local, v / 100.0) } }))
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            val before = keys.lastOrNull { it.first < local - FxKeys.NEAR / 2 }; val after = keys.firstOrNull { it.first > local + FxKeys.NEAR / 2 }
            SheetPill("‹", { before?.let { onSeek(f.start + it.first) } }, Modifier.alpha(if (before != null) 1f else .35f))
            SheetPill(if (here != null) "◆ " + names[3] else "◇ " + names[2], { if (!inside) Unit else if (here != null) change { FxKeys.drop(it, local) } else change { FxKeys.put(it, local, FxKeys.at(it, local)) } }, Modifier.alpha(if (inside) 1f else .35f))
            SheetPill("›", { after?.let { onSeek(f.start + it.first) } }, Modifier.alpha(if (after != null) 1f else .35f))
            if (keys.isNotEmpty()) SheetPill("↺", { change { it.copy(keys = "") } })
        }
    }
}

/** Effect kis par lage: sab layer ya sirf main video. Chhota popup, timeline upar chalti rahe. */
@Composable
internal fun FxAimSheet(desk: FxDesk, history: History, onHistory: (History) -> Unit, picture: ImageBitmap?) {
    val base = desk.aim ?: return
    val s = LocalEditorLabels.current
    val f = history.present.fx.getOrNull(desk.pick); val all = f?.all == true
    fun set(v: Boolean) = onHistory(base.push(FxTrack.set(history.present, desk.pick) { it.copy(all = v, level = 0) }))
    ToolSheet(s.prop(Prop.FX_OBJECT), { onHistory(base); desk.aim = null }, { desk.aim = null }) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally)) {
            SheetTile(s.prop(Prop.FX_ALL), all, { set(true) }, Modifier.width(60.dp), inside = false) { org.droidhubworld.timeline.ui.EdIcon(org.droidhubworld.timeline.ui.Icon.Sort, 24.dp, Mo.Text) }
            SheetTile(s.prop(Prop.FX_MAIN), !all && f?.level == 0, { set(false) }, Modifier.width(60.dp), inside = false) { if (picture != null) androidx.compose.foundation.Image(picture, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop) }
        }
    }
}

/** Effect kis par lagta hai: "All", "Main" ya "Layers" (overlay ke beech, `Fx.level`). */
internal fun EditorLabels.fxAim(f: Fx?) = prop(if (f?.all == true) Prop.FX_ALL else if ((f?.level ?: 0) > 0) Prop.FX_LAYERS else Prop.FX_MAIN)
