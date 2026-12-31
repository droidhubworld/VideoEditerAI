package org.droidhubworld.timeline.ui.mobile

import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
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
internal val FILTER_TABS: List<List<String>> by lazy {
    fun tab(group: String, vararg old: String) = (listOf("") + old + FilterPro.group(group)).distinct()
    listOf(tab("tr"), Filters.ALL, tab("ba", *(Filters.IDS - "").toTypedArray()),
        tab("rd", "red", "crimson", "cyanred", "redlips"), tab("wa", "warm", "golden", "sunset", "backlight", "goldennight", "moodyfall", "sepia"), tab("co", "cool", "bluesky", "moonlight", "nightlight", "lavender"), tab("bw", "bw", "noir"),
        tab("re", "film", "retroprint", "matte", "olive", "burntcoffee", "renoir", "moodyfall", "sepia"), tab("vv", "vivid", "candy", "neonfire", "glam", "lightboost", "redlips", "bright"), tab("ci", "tealorange", "moonlight", "goldennight", "nightlight", "crimson", "dark"),
    ) + listOf("po", "fo", "tv", "sc", "ni", "lo", "st", "ig", "vi", "id", "sp", "au", "wi", "xm", "ho", "in").map { tab(it) }
}

/** `Filters.IDS` ke naam labels me, `MORE` ke `Prop.FILTER_MORE` me. */
internal fun filterTitle(s: org.droidhubworld.timeline.host.EditorLabels, id: String) = FilterPro.of(id)?.name ?: Filters.MORE.indexOf(id).let { if (it >= 0) s.prop(Prop.FILTER_MORE).split(',').getOrElse(it) { _ -> id } else s.filterNames.getOrElse(Filters.IDS.indexOf(id)) { _ -> id } }

/** `strength` 0..1 = filter kitna gehra. */
@Composable
internal fun PhoneFilterSheet(
    picture: ImageBitmap?, filter: String, strength: Float, all: Boolean, onAll: (Boolean) -> Unit,
    onPick: (String) -> Unit, onStrength: (Float) -> Unit, onCancel: () -> Unit, onDone: () -> Unit, /** "Apply to all" ki jagah (patti: sab layer par). */ every: String? = null,
) {
    val s = LocalEditorLabels.current
    // chune hue ka samooh samne; "sab" aur "saade" tabhi jab kahin aur na ho
    var tab by remember { mutableStateOf(if (filter.isEmpty()) 0 else (FILTER_TABS.indices.drop(3) + 2).firstOrNull { filter in FILTER_TABS[it] } ?: 0) }
    val find = remember { TileFind(Saved.FILTER) }; val hide = hideKeys(); val clock = liveClock()
    ToolSheet(s.filterLabel, onCancel, onDone, Modifier.fillMaxHeight(), head = LocalLookHead.current) {
        Column(Modifier.fillMaxWidth().weight(1f)) {
            val chips = s.prop(Prop.PHONE_FILTER_TABS).split(',')
            FindChips(find, chips, tab) { tab = it }
            val names = remember(s, find.on) { if (!find.on) emptyMap() else { val en = EditorLabels(); val enChips = en.prop(Prop.PHONE_FILTER_TABS).split(',')
                (Filters.ALL - "").associateWith { id -> listOf(filterTitle(s, id), filterTitle(en, id)) + FILTER_TABS.indices.filter { it > 1 && id in FILTER_TABS[it] }.flatMap { listOf(chips[it], enChips[it]) } } } }
            val shown = find.query?.let { q -> Finder.match(q, names.keys.toList()) { names.getValue(it) } } ?: if (find.saved) Saved.of(Saved.FILTER).filter { it in Filters.ALL } else FILTER_TABS[tab]
            if (shown.isEmpty()) FindNone(find) else Tiles(shown, filter, find.query ?: if (find.saved) "saved" else tab, { filterTitle(s, it) }, save = Saved.FILTER, crown = { FilterPro.of(it) != null }, grid = true, onPick = { hide(); onPick(it) }) { id ->
                if (id.isEmpty()) NoneMark() else if (picture != null) SweepLook(picture, remember(id) { filterColor(id) }, clock, id.hashCode())
            }
        }
        // kitna gehra: chunte hi saamne, alag tab nahi
        if (!find.typing()) Row(Modifier.fillMaxWidth().padding(end = 12.dp, top = 3.dp, bottom = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { SheetAmount(s.intensity, "${(strength * 100).roundToInt()}%", strength, onStrength, enabled = filter.isNotEmpty()) }
            SheetPill(every ?: s.applyAll, { onAll(!all) }, on = all)
        }
    }
}

/** Filter ke dabbe ki rekha kahan (0 = poori asli, 1 = poori filter wali): thodi der asli, phir baayen se daayen (beech me dheemi, taaki farq dikhe), thodi der filter wali. */
internal fun sweepAt(seconds: Float): Float {
    val t = seconds % SWEEP; if (t < .5f) return 0f; if (t > SWEEP - .5f) return 1f
    val u = 2 * (t - .5f) / (SWEEP - 1f) - 1; return .5f + .5f * u * u * u
}
internal const val SWEEP = 3.4f
/** Pehle / baad ki chalti jhalak, user ki recording (12.02.54) jaisi: rekha ke baayen filter, daayen asli tasveer. Har dabba apne samay par (`seed`). */
@Composable
internal fun SweepLook(picture: ImageBitmap, look: ColorFilter?, clock: State<Float>, seed: Int) = Box(Modifier.fillMaxSize()) {
    val phase = (seed and 0xFFFF) % 340 / 100f
    Image(picture, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    Image(picture, null, Modifier.fillMaxSize().drawWithContent {
        val x = sweepAt(clock.value + phase) * size.width
        if (x > 0f) clipRect(right = x) { this@drawWithContent.drawContent() }
        if (x > 0f && x < size.width) drawRect(Color.White.copy(alpha = .85f), Offset(x - .5f.dp.toPx(), 0f), Size(1.dp.toPx(), size.height))
    }, contentScale = ContentScale.Crop, colorFilter = look)
}

/** Filters, Presets, Adjust ek hi popup ke teen tab: naam ki jagah ye patti (`null` = popup akela khula hai). */
internal val LocalLookHead = compositionLocalOf<(@Composable () -> Unit)?> { null }
@Composable
internal fun LookHead(names: List<String>, picked: Int, onPick: (Int) -> Unit) = Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
    names.forEachIndexed { i, name -> Text(name.replace('\n', ' '), Modifier.clip(RoundedCornerShape(14.dp)).background(if (i == picked) Mo.Pick.copy(alpha = .16f) else Color.Transparent).clickable { if (i != picked) onPick(i) }.padding(horizontal = 9.dp, vertical = 6.dp),
        color = if (i == picked) Mo.Pick else Mo.Sub, fontSize = 13.sp, fontWeight = if (i == picked) FontWeight.Bold else FontWeight.Normal, maxLines = 1) }
}

/** Dabaye rakho = filter, preset aur Adjust ke bina (pehle jaisa). Preview isi se poochta hai. */
internal object Compare {
    var on by mutableStateOf(false)
    fun plain(t: Timeline) = t.copy(clips = t.clips.map { it.copy(filter = "", adjust = it.adjust.filterKeys { k -> k == Filters.SPACE || k == MotionBlur.AMOUNT }, lut = "", preset = "", grade = "") }, overlays = t.overlays.map { it.copy(filter = "", grade = "", adjust = emptyMap()) }, fx = t.fx.filterNot { it.isLook })
}
@Composable
internal fun CompareButton(name: String, modifier: Modifier) = Row(modifier.clip(RoundedCornerShape(16.dp)).background(if (Compare.on) Mo.Pick else Color(0xB3000000)).pointerInput(Unit) { detectTapGestures(onPress = { Compare.on = true; tryAwaitRelease(); Compare.on = false }) }
    .padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
    val ink = if (Compare.on) Color.Black else Color.White
    DisposableEffect(Unit) { onDispose { Compare.on = false } }
    Canvas(Modifier.size(15.dp)) { val l = 1.5.dp.toPx(); drawRoundRect(ink, Offset(l, l * 2), Size(size.width - 2 * l, size.height - 4 * l), androidx.compose.ui.geometry.CornerRadius(3 * l), style = androidx.compose.ui.graphics.drawscope.Stroke(l)); drawRect(ink, Offset(l, l * 2), Size(size.width / 2 - l, size.height - 4 * l)); drawLine(ink, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), l) }
    Text(name, color = ink, fontSize = 11.sp, maxLines = 1)
}

/** Effects ke chips ka saaman (`Prop.PHONE_FX_TABS` ke kram me). */
internal val FX_TABS: List<Set<String>> = run { val pro = org.droidhubworld.timeline.model.Pro.LIST.groupBy({ it.group }, { it.id }); fun own(name: String) = pro[name].orEmpty().toSet()
    val base = listOf(
    Shelves.EFFECTS[0], Effects.IDS.toSet(), Effects.BODY.toSet(), Shelves.EFFECTS[2], Shelves.EFFECTS[5], Shelves.EFFECTS[3] + Effects.SOFT, Shelves.EFFECTS[1] + setOf("heatimprint", "astral", "technicolor", "sunset"), Shelves.EFFECTS[4] + Effects.LIGHT + setOf("reflectlight", "figureglare"), Effects.BEAT.toSet(), Effects.FILM.toSet() + "silentfilm", Effects.MONO.toSet() + "chalky",
    Effects.CUTS.toSet(), Effects.DECOR.toSet(), Effects.FRAMES.toSet(),
    )
    val joined = mapOf(3 to "glitch", 4 to "retro", 5 to "blur", 6 to "tone", 7 to "light", 8 to "flash", 13 to "frame")
    base.mapIndexed { i, set -> joined[i]?.let { set + own(it) } ?: set } + listOf("open", "zoom", "shake", "energy", "bits").map(::own)
}
/** Chips dikhne ka kram: naye samooh Trending ke theek baad. */
private val FX_ORDER = listOf(0, 14, 15, 16, 17, 18, 11, 12, 13, 8, 9, 10, 5, 7, 1, 2, 3, 4, 6)

@Composable
internal fun PhoneEffectsSheet(
    picture: ImageBitmap?, picked: String, strength: Float, all: Boolean, onAll: (Boolean) -> Unit,
    onPick: (String) -> Unit, onStrength: (Float) -> Unit, onSoon: () -> Unit, onCancel: () -> Unit, onDone: () -> Unit,
    /** Patti ka effect: switch = sab layer par; insaan wale effect yahan nahi. */
    track: Boolean = false, deep: Boolean = false,
    /** Effect ke apne slider (`FxTune`): maan -1..1. */ tune: Map<String, Double> = emptyMap(), onTune: (String, Double) -> Unit = { _, _ -> },
) {
    val s = LocalEditorLabels.current
    val now = picked.ifEmpty { "none" }
    // chune hue ka samooh samne; 1 = "sab" (kahin aur na ho to)
    var tab by remember { mutableStateOf(if (now == "none" || now in FX_TABS[0]) 0 else FX_TABS.indices.firstOrNull { it > 1 && now in FX_TABS[it] } ?: 1) }
    val seconds by rememberInfiniteTransition().animateFloat(0f, 2f, infiniteRepeatable(tween(2000, easing = LinearEasing)))
    var side by remember { mutableStateOf(if (deep) 1 else 0) }
    val open = if (now == "none") 0 else side
    val find = remember { TileFind(Saved.EFFECT) }; val hide = hideKeys()
    ToolSheet(s.effects, onCancel, onDone, Modifier.fillMaxHeight(), toggle = if (track) s.prop(Prop.FX_EVERY) else s.applyAll, on = all, onToggle = onAll) {
        Column(Modifier.fillMaxWidth().weight(1f)) {
            if (open == 1) RulerPick(listOf(RulerValue(if (track) s.intensity else s.prop(Prop.PHONE_SPEED_INTENSITY), (strength * 100).roundToInt(), 0, 100, dot = strength < 1f) { onStrength(it / 100f) }) +
                if (!track) emptyList() else org.droidhubworld.timeline.model.FxTune.of(now).map { key -> val v = ((tune[key] ?: 0.0) * 100).roundToInt(); val name = s.prop(Prop.FX_TUNE_NAMES).split(',')[org.droidhubworld.timeline.model.FxTune.KEYS.indexOf(key)]
                    RulerValue(name, v, if (key == org.droidhubworld.timeline.model.FxTune.GLOW) 0 else -100, 100, "", dot = v != 0,
                        show = { x -> when (key) { org.droidhubworld.timeline.model.FxTune.SPEED -> "${(timesOf(x / 100.0) * 10).roundToInt() / 10.0}×"; else -> "$x" } }) { onTune(key, it / 100.0) } })
            else {
                val tabs = FX_ORDER.filter { !track || it != 2 }   // 2 = insaan wale
                val every = Effects.IDS + Effects.MORE + org.droidhubworld.timeline.model.Pro.IDS + if (track) emptyList() else Effects.BODY
                val chips = s.prop(Prop.PHONE_FX_TABS).split(',')
                FindChips(find, tabs.map { chips[it] }, tabs.indexOf(tab)) { tab = tabs[it] }
                val shelf = FX_TABS[tab]
                // naam: apni bhasha, English, aur samooh (Trending aur "sab" ke bina)
                val names = remember(s, find.on) { if (!find.on) emptyMap() else { val en = EditorLabels(); val enChips = en.prop(Prop.PHONE_FX_TABS).split(','); val own = every.associateWith { s.effectName(it) }
                    every.associateWith { id -> listOf(own.getValue(id), en.effectName(id)) + FX_TABS.indices.filter { it > 1 && id in FX_TABS[it] }.flatMap { listOf(chips[it], enChips[it]) } } } }
                val shown = find.query?.let { q -> Finder.match(q, every - "none" - Effects.PENDING.toSet()) { names[it] ?: listOf(it) } } ?: if (find.saved) Saved.of(Saved.EFFECT).filter { it in every } else every.filter { it == "none" || it in shelf }
                if (shown.isEmpty()) FindNone(find) else Tiles(shown, now, find.query ?: if (find.saved) "saved" else tab, { s.effectName(it) }, { it in Effects.PENDING }, save = Saved.EFFECT, crown = org.droidhubworld.timeline.model.Pro::has, grid = true, onPick =
                    { hide(); if (it in Effects.PENDING) onSoon() else onPick(it) }) { id ->
                    if (id == "none") NoneMark() else if (picture != null) EffectThumb(picture, id, if (Effects.moves(id)) seconds else 0f, false)
                }
            }
        }
        if (!find.typing()) PopupTabs(listOfNotNull(s.effects, (if (track) s.adjust.replace('\n', ' ') else s.prop(Prop.PHONE_SPEED_INTENSITY)).takeIf { now != "none" }), open, { side = it }, s.reset.takeIf { open == 1 }, { onStrength(1f); tune.keys.forEach { onTune(it, 0.0) } })
    }
}

/** Speed slider ka maan -> kitne guna. */
private fun timesOf(v: Double) = org.droidhubworld.timeline.model.FxTune.speed(org.droidhubworld.timeline.model.Fx("", adjust = mapOf(org.droidhubworld.timeline.model.FxTune.SPEED to v)))

/** ⊘ : kuchh nahi. */
@Composable
internal fun NoneMark() = Canvas(Modifier.size(26.dp)) {
    val line = 2.dp.toPx()
    drawCircle(Color.White, size.width / 2 - line, style = androidx.compose.ui.graphics.drawscope.Stroke(line))
    drawLine(Color.White, Offset(size.width * .22f, size.height * .22f), Offset(size.width * .78f, size.height * .78f), line)
}

/** Main clip ki Opacity: wahi jo overlay ke popup me (`OpacityControls`). ◆ chalane wali patti me. */
@Composable
internal fun PhoneOpacitySheet(value: Double, onValue: (Double) -> Unit, onCancel: () -> Unit, onDone: () -> Unit) =
    PaneSheet(LocalEditorLabels.current.opacity, emptyList(), emptyList(), -1, {}, onCancel, onDone) { OpacityControls(value, onValue) }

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

private const val A_HSL = 1; private const val A_GRAPH = 2; private const val A_WHEEL = 3; private const val A_SMART = 4

/** Adjust: upar se cheez chuno (badli hui par "•"), neeche ruler. */
@Composable
internal fun PhoneAdjustSheet(
    values: Map<String, Double>, ids: List<String>, all: Boolean, onAll: (Boolean) -> Unit,
    onValue: (String, Double) -> Unit, onReset: () -> Unit, onCancel: () -> Unit, onDone: () -> Unit, hsl: Boolean = false, onHslReset: () -> Unit = {}, onBlurReset: () -> Unit = {}, every: String? = null,
    /** Graphs aur Color wheel (null = is cheez par nahi: rang wali patti). */ grade: Grade? = null, onGrade: (Grade) -> Unit = {}, onSmart: (Int) -> Unit = {}, onSmartReset: () -> Unit = {},
) {
    val s = LocalEditorLabels.current
    var tab by remember { mutableStateOf(0) }; val more = s.prop(Prop.SMART_NAMES).split(',')
    // rekha aur pahiye ko jagah chahiye: popup poori timeline ke upar
    LaunchedEffect(tab) { AdjustAt.tall = tab == A_GRAPH || tab == A_WHEEL }; DisposableEffect(Unit) { onDispose { AdjustAt.tall = false } }
    // Motion blur apne button se khulta hai: uska apna panna
    val blur = remember { AdjustAt.id == MotionBlur.AMOUNT }
    if (blur) { LaunchedEffect(Unit) { AdjustAt.id = "" }; return MotionBlurSheet(values, all, onAll, onValue, onBlurReset, onCancel, onDone) }
    fun name(id: String) = listOf("whitePoint", "blackPoint", "warmth").indexOf(id).takeIf { it >= 0 }?.let { more[12 + it] } ?: Adjust.MORE.indexOf(id).let { if (it >= 0) s.prop(Prop.ADJUST_MORE).split(',').getOrElse(it) { _ -> id } else s.adjustNames.getOrElse(Adjust.IDS.indexOf(id)) { _ -> id } }
    // kisi khaas cheez (Face retouch, Motion blur) ke button se khula ho to wahi chuni hui
    val start = remember { AdjustAt.id.takeIf { it in ids }?.let(::name).orEmpty() }
    LaunchedEffect(Unit) { AdjustAt.id = "" }
    val head = LocalLookHead.current
    ToolSheet(s.adjust, onCancel, onDone, Modifier.fillMaxHeight(), toggle = s.applyAll.takeIf { head == null }, on = all, onToggle = onAll, head = head) {
        when (tab) {
            A_HSL -> HslPane(values, onValue, Modifier.weight(1f)); A_GRAPH -> CurvePane(grade!!, onGrade, Modifier.weight(1f)) { if (head != null) SheetPill(every ?: s.applyAll, { onAll(!all) }, on = all) }; A_WHEEL -> WheelPane(grade!!, onGrade, more.subList(6, 9), Modifier.weight(1f)); A_SMART -> SmartPane(more.subList(3, 6), onSmart, Modifier.weight(1f))
            else -> Column(Modifier.fillMaxWidth().weight(1f)) {
            IconSlides(ids, ids.map { id ->
                val way = if (id == Adjust.FLIPPED) -1 else 1; val v = ((values[id] ?: 0.0) * 100).roundToInt() * way
                RulerValue(name(id), v, if (id in Adjust.ONE_SIDED) 0 else -100, 100, "", v != 0) { onValue(id, it * way / 100.0) }
            }, start)
        } }
        // sab par: tab zyada hain, isliye neeche ki patti me nahi chhupta (HSL me jagah nahi, wahan patti me hi; Graphs me rangon wali qataar me)
        if ((head != null) && tab != A_HSL && tab != A_GRAPH) Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.End) { SheetPill(every ?: s.applyAll, { onAll(!all) }, on = all) }
        val tabs = listOfNotNull(0 to s.adjust, (A_SMART to more[0]).takeIf { grade != null }, (A_HSL to "HSL" + if (Hsl.numbers(values) != null) " •" else "").takeIf { hsl },
            grade?.let { A_GRAPH to more[1] + if (it.curves.any { c -> c.isNotEmpty() }) " •" else "" }, grade?.let { A_WHEEL to more[2] + if (it.wheels.any { w -> w != Wheel() }) " •" else "" })
        PopupTabs(if (tabs.size > 1) tabs.map { it.second } else emptyList(), tabs.indexOfFirst { it.first == tab }, { tab = tabs[it].first }, s.reset, {
            when (tab) { A_HSL -> onHslReset(); A_GRAPH -> onGrade(grade!!.copy(curves = List(4) { emptyList() })); A_WHEEL -> onGrade(grade!!.copy(wheels = List(3) { Wheel() })); A_SMART -> onSmartReset(); else -> onReset() } }, more = { if ((head != null) && tab == A_HSL) SheetPill(every ?: s.applyAll, { onAll(!all) }, on = all) })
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
