package org.droidhubworld.timeline.ui.mobile

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.host.Prop
import org.droidhubworld.timeline.host.prop
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.desktop.inspector.effectName
import org.droidhubworld.timeline.ui.*
import kotlin.math.abs
import kotlin.math.roundToInt

/* Phone ki sheets: Filters (M101, M103), Effects (M106, M107), Opacity (M108, M109), Adjust. */

/** Filter ke chips; har chip me "None" sabse pehle. Kram `Prop.PHONE_FILTER_TABS` jaisa. */
internal val FILTER_TABS: List<List<String>> = listOf(
    Filters.IDS, listOf("", "warm", "sepia"), listOf("", "cool"), listOf("", "bw"), listOf("", "sepia"), listOf("", "vivid", "bright"), listOf("", "dark"),
)

/** `strength` 0..1 = filter kitna gehra. */
@Composable
internal fun PhoneFilterSheet(
    picture: ImageBitmap?, filter: String, strength: Float, all: Boolean, onAll: (Boolean) -> Unit,
    onPick: (String) -> Unit, onStrength: (Float) -> Unit, onCancel: () -> Unit, onDone: () -> Unit,
) {
    val s = LocalEditorLabels.current
    var tab by remember { mutableStateOf(0) }
    var side by remember { mutableStateOf(0) }
    val open = if (filter.isEmpty()) 0 else side
    ToolSheet(s.filterLabel, onCancel, onDone, Modifier.fillMaxHeight(), toggle = s.applyAll, on = all, onToggle = onAll) {
        Column(Modifier.fillMaxWidth().weight(1f)) {
            if (open == 1) RulerPick(listOf(RulerValue(s.intensity, (strength * 100).roundToInt(), 0, 100) { onStrength(it / 100f) }))
            else {
                SheetChips(s.prop(Prop.PHONE_FILTER_TABS).split(','), tab) { tab = it }
                TileRow(FILTER_TABS[tab], filter, tab, { s.filterNames.getOrElse(Filters.IDS.indexOf(it)) { _ -> it } }, onPick = onPick) { id ->
                    if (picture != null) Image(picture, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, colorFilter = filterColor(id))
                }
            }
        }
        PopupTabs(listOfNotNull(s.filterLabel, s.intensity.takeIf { filter.isNotEmpty() }), open, { side = it }, s.reset.takeIf { open == 1 }, { onStrength(1f) })
    }
}

/** Effects ke chips ka saaman (`Prop.PHONE_FX_TABS` ke kram me). */
internal val FX_TABS: List<Set<String>> = listOf(
    Shelves.EFFECTS[0], Effects.IDS.toSet(), Effects.BODY.toSet(), Shelves.EFFECTS[2], Shelves.EFFECTS[5], Shelves.EFFECTS[3], Shelves.EFFECTS[1], Shelves.EFFECTS[4], Effects.BEAT.toSet(),
)
/** Chips dikhne ka kram: naye samooh Trending ke theek baad. */
private val FX_ORDER = listOf(0, 8, 1, 2, 3, 4, 5, 6, 7)

@Composable
internal fun PhoneEffectsSheet(
    picture: ImageBitmap?, picked: String, strength: Float, all: Boolean, onAll: (Boolean) -> Unit,
    onPick: (String) -> Unit, onStrength: (Float) -> Unit, onSoon: () -> Unit, onCancel: () -> Unit, onDone: () -> Unit,
    /** Patti ka effect: switch = sab layer par; insaan wale effect yahan nahi. */
    track: Boolean = false,
) {
    val s = LocalEditorLabels.current
    val now = picked.ifEmpty { "none" }
    var tab by remember { mutableStateOf(if (now in Effects.BODY) 2 else if (now in Effects.BEAT) 8 else if (now == "none" || now in Shelves.EFFECTS[0]) 0 else 1) }
    val seconds by rememberInfiniteTransition().animateFloat(0f, 2f, infiniteRepeatable(tween(2000, easing = LinearEasing)))
    var side by remember { mutableStateOf(0) }
    val open = if (now == "none") 0 else side
    ToolSheet(s.effects, onCancel, onDone, Modifier.fillMaxHeight(), toggle = if (track) s.prop(Prop.FX_EVERY) else s.applyAll, on = all, onToggle = onAll) {
        Column(Modifier.fillMaxWidth().weight(1f)) {
            if (open == 1) RulerPick(listOf(RulerValue(s.prop(Prop.PHONE_SPEED_INTENSITY), (strength * 100).roundToInt(), 0, 100) { onStrength(it / 100f) }))
            else {
                val tabs = FX_ORDER.filter { !track || it != 2 }   // 2 = insaan wale
                SheetChips(tabs.map { s.prop(Prop.PHONE_FX_TABS).split(',')[it] }, tabs.indexOf(tab)) { tab = tabs[it] }
                val shelf = FX_TABS[tab]
                TileRow((Effects.IDS + Effects.MORE + if (track) emptyList() else Effects.BODY).filter { it == "none" || it in shelf }, now, tab, { s.effectName(it) }, { it in Effects.PENDING },
                    { if (it in Effects.PENDING) onSoon() else onPick(it) }) { id ->
                    if (id == "none") NoneMark() else if (picture != null) EffectThumb(picture, id, if (Effects.moves(id)) seconds else 0f, false)
                }
            }
        }
        PopupTabs(listOfNotNull(s.effects, s.prop(Prop.PHONE_SPEED_INTENSITY).takeIf { now != "none" }), open, { side = it }, s.reset.takeIf { open == 1 }, { onStrength(1f) })
    }
}

/** ⊘ : kuchh nahi. */
@Composable
internal fun NoneMark() = Canvas(Modifier.size(26.dp)) {
    val line = 2.dp.toPx()
    drawCircle(Color.White, size.width / 2 - line, style = androidx.compose.ui.graphics.drawscope.Stroke(line))
    drawLine(Color.White, Offset(size.width * .22f, size.height * .22f), Offset(size.width * .78f, size.height * .78f), line)
}

/** Chhota popup: ek ruler; asli timeline upar khuli. ◆ chalane wali patti me. */
@Composable
internal fun PhoneOpacitySheet(value: Float, all: Boolean, onAll: (Boolean) -> Unit, onValue: (Float) -> Unit, onCancel: () -> Unit, onDone: () -> Unit) {
    val s = LocalEditorLabels.current
    ToolSheet(s.opacity, onCancel, onDone, Modifier.fillMaxHeight(), toggle = s.applyAll, on = all, onToggle = onAll) {
        Column(Modifier.fillMaxWidth().weight(1f)) { RulerPick(listOf(RulerValue(s.opacity, (value * 100).roundToInt(), 0, 100) { onValue(it / 100f) })) }
        PopupTabs(emptyList(), -1, {}, s.reset, { onValue(1f) })
    }
}

/** Chaukhane: paardarshi hisse ki pehchaan. */
internal fun androidx.compose.ui.graphics.drawscope.DrawScope.checker(cell: Float) {
    drawRect(Color(0xFF232329))
    var y = 0f; var row = 0
    while (y < size.height) {
        var x = if (row % 2 == 0) 0f else cell
        while (x < size.width) { drawRect(Color(0xFF34343C), Offset(x, y), Size(minOf(cell, size.width - x), minOf(cell, size.height - y))); x += 2 * cell }
        y += cell; row++
    }
}

/** Adjust: upar se cheez chuno (badli hui par "•"), neeche ruler. */
@Composable
internal fun PhoneAdjustSheet(
    values: Map<String, Double>, ids: List<String>, all: Boolean, onAll: (Boolean) -> Unit,
    onValue: (String, Double) -> Unit, onReset: () -> Unit, onCancel: () -> Unit, onDone: () -> Unit,
) {
    val s = LocalEditorLabels.current
    fun name(id: String) = s.adjustNames.getOrElse(Adjust.IDS.indexOf(id)) { id }
    // kisi khaas cheez (Face retouch, Motion blur) ke button se khula ho to wahi chuni hui
    val start = remember { AdjustAt.id.takeIf { it in ids }?.let(::name).orEmpty() }
    LaunchedEffect(Unit) { AdjustAt.id = "" }
    ToolSheet(s.adjust, onCancel, onDone, Modifier.fillMaxHeight(), toggle = s.applyAll, on = all, onToggle = onAll) {
        Column(Modifier.fillMaxWidth().weight(1f)) {
            RulerPick(ids.map { id ->
                val v = ((values[id] ?: 0.0) * 100).roundToInt()
                RulerValue(name(id), v, if (id in Adjust.ONE_SIDED) 0 else -100, 100, "", v != 0) { onValue(id, it / 100.0) }
            }, start)
        }
        PopupTabs(emptyList(), -1, {}, s.reset, onReset)
    }
}
