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
import org.droidhubworld.timeline.host.EditorLabels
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
    Filters.ALL, listOf("", "red", "crimson", "cyanred", "redlips"), listOf("", "warm", "golden", "sunset", "backlight", "goldennight", "moodyfall", "sepia"), listOf("", "cool", "bluesky", "moonlight", "nightlight", "lavender"), listOf("", "bw", "noir"),
    listOf("", "film", "retroprint", "matte", "olive", "burntcoffee", "renoir", "moodyfall", "sepia"), listOf("", "vivid", "candy", "neonfire", "glam", "lightboost", "redlips", "bright"), listOf("", "tealorange", "moonlight", "goldennight", "nightlight", "crimson", "dark"),
)

/** `Filters.IDS` ke naam labels me, `MORE` ke `Prop.FILTER_MORE` me. */
internal fun filterTitle(s: org.droidhubworld.timeline.host.EditorLabels, id: String) = Filters.MORE.indexOf(id).let { if (it >= 0) s.prop(Prop.FILTER_MORE).split(',').getOrElse(it) { _ -> id } else s.filterNames.getOrElse(Filters.IDS.indexOf(id)) { _ -> id } }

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
    val find = remember { TileFind() }; val hide = hideKeys()
    ToolSheet(s.filterLabel, onCancel, onDone, Modifier.fillMaxHeight(), toggle = s.applyAll, on = all, onToggle = onAll) {
        Column(Modifier.fillMaxWidth().weight(1f)) {
            if (open == 1) RulerPick(listOf(RulerValue(s.intensity, (strength * 100).roundToInt(), 0, 100) { onStrength(it / 100f) }))
            else {
                val chips = s.prop(Prop.PHONE_FILTER_TABS).split(',')
                FindChips(find, chips, tab) { tab = it }
                val names = remember(s, find.on) { if (!find.on) emptyMap() else { val en = EditorLabels(); val enChips = en.prop(Prop.PHONE_FILTER_TABS).split(',')
                    (Filters.ALL - "").associateWith { id -> listOf(filterTitle(s, id), filterTitle(en, id)) + FILTER_TABS.indices.filter { it > 0 && id in FILTER_TABS[it] }.flatMap { listOf(chips[it], enChips[it]) } } } }
                val shown = find.query?.let { q -> Finder.match(q, names.keys.toList()) { names.getValue(it) } } ?: FILTER_TABS[tab]
                if (shown.isEmpty()) FindNone() else TileRow(shown, filter, find.query ?: tab, { filterTitle(s, it) }, onPick = { hide(); onPick(it) }) { id ->
                    if (picture != null) Image(picture, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, colorFilter = filterColor(id))
                }
            }
        }
        if (!find.typing()) PopupTabs(listOfNotNull(s.filterLabel, s.intensity.takeIf { filter.isNotEmpty() }), open, { side = it }, s.reset.takeIf { open == 1 }, { onStrength(1f) })
    }
}

/** Effects ke chips ka saaman (`Prop.PHONE_FX_TABS` ke kram me). */
internal val FX_TABS: List<Set<String>> = listOf(
    Shelves.EFFECTS[0], Effects.IDS.toSet(), Effects.BODY.toSet(), Shelves.EFFECTS[2], Shelves.EFFECTS[5], Shelves.EFFECTS[3] + Effects.SOFT, Shelves.EFFECTS[1] + setOf("heatimprint", "astral", "technicolor", "sunset"), Shelves.EFFECTS[4] + Effects.LIGHT + setOf("reflectlight", "figureglare"), Effects.BEAT.toSet(), Effects.FILM.toSet() + "silentfilm", Effects.MONO.toSet() + "chalky",
    Effects.CUTS.toSet(), Effects.DECOR.toSet(), Effects.FRAMES.toSet(),
)
/** Chips dikhne ka kram: naye samooh Trending ke theek baad. */
private val FX_ORDER = listOf(0, 11, 12, 13, 8, 9, 10, 5, 7, 1, 2, 3, 4, 6)

@Composable
internal fun PhoneEffectsSheet(
    picture: ImageBitmap?, picked: String, strength: Float, all: Boolean, onAll: (Boolean) -> Unit,
    onPick: (String) -> Unit, onStrength: (Float) -> Unit, onSoon: () -> Unit, onCancel: () -> Unit, onDone: () -> Unit,
    /** Patti ka effect: switch = sab layer par; insaan wale effect yahan nahi. */
    track: Boolean = false,
) {
    val s = LocalEditorLabels.current
    val now = picked.ifEmpty { "none" }
    // chune hue ka samooh samne; 1 = "sab" (kahin aur na ho to)
    var tab by remember { mutableStateOf(if (now == "none" || now in FX_TABS[0]) 0 else FX_TABS.indices.firstOrNull { it > 1 && now in FX_TABS[it] } ?: 1) }
    val seconds by rememberInfiniteTransition().animateFloat(0f, 2f, infiniteRepeatable(tween(2000, easing = LinearEasing)))
    var side by remember { mutableStateOf(0) }
    val open = if (now == "none") 0 else side
    val find = remember { TileFind() }; val hide = hideKeys()
    ToolSheet(s.effects, onCancel, onDone, Modifier.fillMaxHeight(), toggle = if (track) s.prop(Prop.FX_EVERY) else s.applyAll, on = all, onToggle = onAll) {
        Column(Modifier.fillMaxWidth().weight(1f)) {
            if (open == 1) RulerPick(listOf(RulerValue(s.prop(Prop.PHONE_SPEED_INTENSITY), (strength * 100).roundToInt(), 0, 100) { onStrength(it / 100f) }))
            else {
                val tabs = FX_ORDER.filter { !track || it != 2 }   // 2 = insaan wale
                val every = Effects.IDS + Effects.MORE + if (track) emptyList() else Effects.BODY
                val chips = s.prop(Prop.PHONE_FX_TABS).split(',')
                FindChips(find, tabs.map { chips[it] }, tabs.indexOf(tab)) { tab = tabs[it] }
                val shelf = FX_TABS[tab]
                // naam: apni bhasha, English, aur samooh (Trending aur "sab" ke bina)
                val names = remember(s, find.on) { if (!find.on) emptyMap() else { val en = EditorLabels(); val enChips = en.prop(Prop.PHONE_FX_TABS).split(','); val own = every.associateWith { s.effectName(it) }
                    every.associateWith { id -> listOf(own.getValue(id), en.effectName(id)) + FX_TABS.indices.filter { it > 1 && id in FX_TABS[it] }.flatMap { listOf(chips[it], enChips[it]) } } } }
                val shown = find.query?.let { q -> Finder.match(q, every - "none" - Effects.PENDING.toSet()) { names[it] ?: listOf(it) } } ?: every.filter { it == "none" || it in shelf }
                if (shown.isEmpty()) FindNone() else Tiles(shown, now, find.query ?: tab, { s.effectName(it) }, { it in Effects.PENDING },
                    { hide(); if (it in Effects.PENDING) onSoon() else onPick(it) }) { id ->
                    if (id == "none") NoneMark() else if (picture != null) EffectThumb(picture, id, if (Effects.moves(id)) seconds else 0f, false)
                }
            }
        }
        if (!find.typing()) PopupTabs(listOfNotNull(s.effects, s.prop(Prop.PHONE_SPEED_INTENSITY).takeIf { now != "none" }), open, { side = it }, s.reset.takeIf { open == 1 }, { onStrength(1f) })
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
    onValue: (String, Double) -> Unit, onReset: () -> Unit, onCancel: () -> Unit, onDone: () -> Unit, hsl: Boolean = false, onHslReset: () -> Unit = {}, onBlurReset: () -> Unit = {},
) {
    val s = LocalEditorLabels.current
    var tab by remember { mutableStateOf(0) }
    // Motion blur apne button se khulta hai: uska apna panna
    val blur = remember { AdjustAt.id == MotionBlur.AMOUNT }
    if (blur) { LaunchedEffect(Unit) { AdjustAt.id = "" }; return MotionBlurSheet(values, all, onAll, onValue, onBlurReset, onCancel, onDone) }
    fun name(id: String) = Adjust.MORE.indexOf(id).let { if (it >= 0) s.prop(Prop.ADJUST_MORE).split(',').getOrElse(it) { _ -> id } else s.adjustNames.getOrElse(Adjust.IDS.indexOf(id)) { _ -> id } }
    // kisi khaas cheez (Face retouch, Motion blur) ke button se khula ho to wahi chuni hui
    val start = remember { AdjustAt.id.takeIf { it in ids }?.let(::name).orEmpty() }
    LaunchedEffect(Unit) { AdjustAt.id = "" }
    ToolSheet(s.adjust, onCancel, onDone, Modifier.fillMaxHeight(), toggle = s.applyAll, on = all, onToggle = onAll) {
        if (tab == 1) HslPane(values, onValue, Modifier.weight(1f))
        else Column(Modifier.fillMaxWidth().weight(1f)) {
            RulerPick(ids.map { id ->
                val v = ((values[id] ?: 0.0) * 100).roundToInt()
                RulerValue(name(id), v, if (id in Adjust.ONE_SIDED) 0 else -100, 100, "", v != 0) { onValue(id, it / 100.0) }
            }, start)
        }
        PopupTabs(if (hsl) listOf(s.adjust, "HSL" + if (Hsl.numbers(values) != null) " •" else "") else emptyList(), tab, { tab = it }, s.reset, if (tab == 1) onHslReset else onReset)
    }
}

/** Phone ka Motion blur: Blur, Blend; Direction, Times. Chalti tasveer par hi dikhta hai. */
@Composable
private fun MotionBlurSheet(values: Map<String, Double>, all: Boolean, onAll: (Boolean) -> Unit, onValue: (String, Double) -> Unit, onReset: () -> Unit, onCancel: () -> Unit, onDone: () -> Unit) {
    val s = LocalEditorLabels.current
    val names = s.prop(Prop.MB_NAMES).split(',')
    var tab by remember { mutableStateOf(0) }
    val set by rememberUpdatedState(onValue)
    fun at(id: String) = ((values[id] ?: 0.0) * 100).roundToInt()
    ToolSheet(s.prop(Prop.MOTION_BLUR), onCancel, onDone, Modifier.fillMaxHeight(), toggle = s.applyAll, on = all, onToggle = onAll) {
        Column(Modifier.fillMaxWidth().weight(1f)) {
            if (tab == 0) {
                RulerPick(listOf(MotionBlur.AMOUNT, MotionBlur.BLEND).mapIndexed { i, id -> RulerValue(names[i], at(id), 0, 100, "", at(id) != 0) { set(id, it / 100.0) } })
                Text(names[8], Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), color = Mo.Dim, fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            } else {
                BlurChoice(names[2], names.subList(3, 6), MotionBlur.SIDES.indexOf((values[MotionBlur.SIDE] ?: 0.0).toInt())) { set(MotionBlur.SIDE, MotionBlur.SIDES[it].toDouble()) }
                BlurChoice(names[6], MotionBlur.REPEATS.map { "$it×" }, MotionBlur.REPEATS.indexOf((values[MotionBlur.TIMES] ?: 1.0).toInt())) { set(MotionBlur.TIMES, if (it == 0) 0.0 else MotionBlur.REPEATS[it].toDouble()) }
            }
        }
        PopupTabs(listOf(names[0], names[7]), tab, { tab = it }, s.reset, onReset)
    }
}

@Composable
private fun BlurChoice(name: String, all: List<String>, on: Int, onPick: (Int) -> Unit) =
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(name, Modifier.width(62.dp), color = Mo.Sub, fontSize = 12.sp, maxLines = 1)
        all.forEachIndexed { i, one -> PaneChip(one, i == on, Modifier.weight(1f)) { onPick(i) } }
    }

/** Parde par aath rang (`Hsl.CENTRES` ke kram me). */
private val HSL_DOTS = listOf(0xFFFF3B30, 0xFFFF9500, 0xFFFFD60A, 0xFF34C759, 0xFF32D2E0, 0xFF2D7DFF, 0xFFA259FF, 0xFFFF4DB8).map { Color(it) }

/** Ek rang chuno, phir uska Hue, Saturation, Lightness. Badle hue rang par bindu. */
@Composable
private fun HslPane(values: Map<String, Double>, onValue: (String, Double) -> Unit, modifier: Modifier) {
    val names = LocalEditorLabels.current.prop(Prop.HSL_NAMES).split(',')
    var at by remember { mutableStateOf(HSL_DOTS.indices.firstOrNull { i -> "hsl".any { (values[Hsl.key(i, it)] ?: 0.0) != 0.0 } } ?: 0) }
    Column(modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            HSL_DOTS.forEachIndexed { i, c -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PaneSwatch(c, i == at) { at = i }
                Box(Modifier.padding(top = 3.dp).size(4.dp).background(if ("hsl".any { (values[Hsl.key(i, it)] ?: 0.0) != 0.0 }) Mo.Pick else Color.Transparent, androidx.compose.foundation.shape.CircleShape))
            } }
        }
        RulerPick("hsl".mapIndexed { k, what -> val id = Hsl.key(at, what); val v = ((values[id] ?: 0.0) * 100).roundToInt(); RulerValue(names.getOrElse(k) { "" }, v, -100, 100, "", v != 0) { onValue(id, it / 100.0) } })
    }
}
