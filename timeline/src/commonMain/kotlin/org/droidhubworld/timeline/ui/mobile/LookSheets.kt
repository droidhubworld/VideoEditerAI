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
    ToolSheet(s.filterLabel, onCancel, onDone, Modifier.fillMaxHeight(), toggle = s.applyAll, on = all, onToggle = onAll) {
        SheetChips(s.prop(Prop.PHONE_FILTER_TABS).split(','), tab) { tab = it }
        SheetAmount(s.intensity, "${(strength * 100).roundToInt()}%", strength, onStrength, enabled = filter.isNotEmpty())
        SheetGrid(FILTER_TABS[tab], Modifier.weight(1f)) { id, cell ->
            SheetTile(s.filterNames.getOrElse(Filters.IDS.indexOf(id)) { id }, filter == id, { onPick(id) }, cell) {
                if (picture != null) Image(picture, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, colorFilter = filterColor(id))
            }
        }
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
    ToolSheet(s.effects, onCancel, onDone, Modifier.fillMaxHeight(), toggle = if (track) s.prop(Prop.FX_EVERY) else s.applyAll, on = all, onToggle = onAll) {
        val tabs = FX_ORDER.filter { !track || it != 2 }   // 2 = insaan wale
        SheetChips(tabs.map { s.prop(Prop.PHONE_FX_TABS).split(',')[it] }, tabs.indexOf(tab)) { tab = tabs[it] }
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
            Row(Modifier.fillMaxWidth()) {
                Text(s.prop(Prop.PHONE_SPEED_INTENSITY), Modifier.weight(1f), color = Mo.Sub, fontSize = 12.sp, maxLines = 1)
                Text("${(strength * 100).roundToInt()}%", color = if (now != "none") Mo.Text else Mo.Dim, fontSize = 12.sp)
            }
            SheetSlider(strength, onStrength, Modifier.fillMaxWidth(), enabled = now != "none")
        }
        val shelf = FX_TABS[tab]
        SheetGrid((Effects.IDS + Effects.MORE + if (track) emptyList() else Effects.BODY).filter { it == "none" || it in shelf }, Modifier.weight(1f)) { id, cell ->
            val soon = id in Effects.PENDING
            SheetTile(s.effectName(id), now == id, { if (soon) onSoon() else onPick(id) }, cell, inside = false, dim = soon) {
                if (id == "none") NoneMark() else if (picture != null) EffectThumb(picture, id, if (Effects.moves(id)) seconds else 0f, false)
            }
        }
    }
}

/** ⊘ : kuchh nahi. */
@Composable
internal fun NoneMark() = Canvas(Modifier.size(26.dp)) {
    val line = 2.dp.toPx()
    drawCircle(Color.White, size.width / 2 - line, style = androidx.compose.ui.graphics.drawscope.Stroke(line))
    drawLine(Color.White, Offset(size.width * .22f, size.height * .22f), Offset(size.width * .78f, size.height * .78f), line)
}

@Composable
internal fun PhoneOpacitySheet(value: Float, all: Boolean, onAll: (Boolean) -> Unit, onValue: (Float) -> Unit, onCancel: () -> Unit, onDone: () -> Unit) {
    val s = LocalEditorLabels.current
    ToolSheet(s.opacity, onCancel, onDone, Modifier.fillMaxHeight(), toggle = s.applyAll, on = all, onToggle = onAll) {
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EdIcon(Icon.Opacity, 16.dp, Mo.Sub)
                Text(s.prop(Prop.PHONE_OPACITY_LEVEL), color = Mo.Sub, fontSize = 12.sp)
            }
            // paardarshi (chaukhane) se safed tak
            Canvas(Modifier.fillMaxWidth().height(14.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(7.dp))) {
                checker(7.dp.toPx())
                drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.White)))
            }
            // beech (50%) par chipakta hai; maan ghundi ke neeche
            Column {
                SheetSlider(value, { onValue(if (abs(it - .5f) < .025f) .5f else it) }, Modifier.fillMaxWidth(), ticks = 40)
                // maan ke paas wala nishaan chhupao (wahi do baar na likhe)
                SheetMarks(listOf(0f to "0%", .5f to "50%", 1f to "100%").filter { abs(it.first - value) > .07f })
                SheetMarks(listOf(value to "${(value * 100).roundToInt()}%"), strong = true)
            }
            SheetPill("↺  " + s.reset, { onValue(1f) }, Modifier.align(Alignment.End))
        }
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

/** Adjust ki image nahi hai: wahi scroll wali qataar, naye dhanche me. */
@Composable
internal fun PhoneAdjustSheet(
    values: Map<String, Double>, ids: List<String>, all: Boolean, onAll: (Boolean) -> Unit,
    onValue: (String, Double) -> Unit, onReset: () -> Unit, onCancel: () -> Unit, onDone: () -> Unit,
) {
    val s = LocalEditorLabels.current
    ToolSheet(s.adjust, onCancel, onDone, Modifier.fillMaxHeight(), toggle = s.applyAll, on = all, onToggle = onAll) {
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 12.dp)) {
            AdjustBody(values, onValue, ids)
            SheetPill("↺  " + s.reset, onReset, Modifier.align(Alignment.End).padding(top = 8.dp, end = 8.dp))
        }
    }
}
