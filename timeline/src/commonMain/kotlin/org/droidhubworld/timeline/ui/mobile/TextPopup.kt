package org.droidhubworld.timeline.ui.mobile

import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.inspector.*
import org.droidhubworld.timeline.ui.editor.*
import kotlin.math.abs
import kotlin.math.roundToInt

/*
 * Phone ka Text popup (user ki 29 disambar wali recordings jaisa): upar ✕, likhne ka khana, Done; neeche Style, Font, Template, Art, Animation.
 * Likhne ka khana har tab me saath rehta hai. Naam sab `Prop.TEXT_NAMES` me, neeche wale kram se.
 */
/** Style ka "Blend" hissa: naam `LY_OV_TABS` se. */
internal const val PART_BLEND = 7
private const val N_PARTS = 5; private const val N_CASE = 12; private const val N_NONE = 16; private const val N_GAP = 17; private const val N_ROW = 18; private const val N_WIDTH = 19; private const val N_HEIGHT = 20
private const val N_RADIUS = 21; private const val N_THICK = 22; private const val N_SPOTS = 23; private const val N_MINE = 33; private const val N_ALL = 34; private const val N_POWER = 35; private const val N_CURVE = 36; private const val N_COLOR = 37
/** Surmai se rangin tak, reference ke kram me. */
private val INKS = listOf("#FFFFFF", "#D4D4D4", "#9E9E9E", "#4A4A4A", "#000000", "#F8D5E3", "#DE837F", "#FF3B30", "#FF8A00", "#FFD60A", "#FFF1C9", "#A0D020", "#30C45A", "#009999", "#00B8E6", "#5591E0", "#4F46C8", "#8332D9", "#D426D9", "#FF2D87", "#7A4A30", "#8A8A1A")
private const val MINE = "text.myColors"
private fun mine(host: TimelineHost) = host.recall(MINE)?.split(',')?.filter { it.length == 7 }.orEmpty()
private typealias Change = ((TextItem) -> TextItem) -> Unit

@Composable
internal fun PhoneTextPopup(desk: TextDesk, timeline: Timeline, host: TimelineHost) {
    val open = desk.writing ?: return
    val item = timeline.words.getOrNull(open.word)?.item ?: desk.newText()
    val s = LocalEditorLabels.current
    val names = s.prop(Prop.TEXT_NAMES).split(',')
    if (desk.mix >= 0) return ColorPage(desk, item, host, names)
    val focus = LocalFocusManager.current
    ToolSheet(names[open.tab], { focus.clearFocus(); desk.closeText(false) }, { focus.clearFocus(); desk.closeText(true) }, Modifier.fillMaxHeight(),
        head = { Words(desk, open, item, item.text == desk.yourText) }) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).widthIn(min = 360.dp).padding(horizontal = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            names.take(N_PARTS).forEachIndexed { i, name ->
                val on = i == open.tab
                Column(Modifier.clickable(interactionSource = null, indication = null) { focus.clearFocus(); desk.turnTo(i) }.padding(horizontal = 9.dp).padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(name, color = if (on) Mo.Text else Mo.Sub, fontSize = 13.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                    Box(Modifier.padding(top = 5.dp).size(18.dp, 2.dp).background(if (on) Mo.Pick else Color.Transparent))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = .07f)))
        if (open.tab == TAB_TEMPLATE) TemplatePane(desk, Modifier.weight(1f))
        else if (open.tab == TAB_ART) ArtPane(item, item.text == desk.yourText, desk::editText, Modifier.weight(1f))
        else key(open.tab) {
            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 18.dp)) {
                when (open.tab) {
                    TAB_STYLE -> StylePane(desk, item, timeline, host, names)
                    TAB_FONT -> FontTab(item, desk::editText)
                    else -> MotionTab(item, desk::editText, desk::preview)
                }
                Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) { SheetPill(names[N_ALL], { desk.writeEverywhere(!desk.writeAll) }, on = desk.writeAll) }
            }
        }
    }
}

/** Likhne ka khana. `fresh` = abhi tak apna matn nahi likha (dabate hi poora chun jaye). Ek saath kai text hon to ⇅ se agla. */
@Composable
private fun Words(desk: TextDesk, open: TextJob, item: TextItem, fresh: Boolean) {
    val s = LocalEditorLabels.current
    var field by remember(open.word) { mutableStateOf(TextFieldValue(item.text, TextRange(item.text.length))) }
    if (field.text != item.text) field = TextFieldValue(item.text, TextRange(item.text.length))
    var all by remember { mutableStateOf(false) }   // focus milte hi chunna (dabane ki jagah ke baad)
    if (all) { all = false; field = field.copy(selection = TextRange(0, field.text.length)) }
    val asked = remember { FocusRequester() }
    LaunchedEffect(open.type, open.word) { if (open.type) runCatching { asked.requestFocus() } }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(PaneFill).padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicTextField(field, { next -> val typed = next.text != field.text; field = next; if (typed) desk.editText { it.copy(text = next.text) } },
            Modifier.weight(1f).padding(vertical = 5.dp).focusRequester(asked).onFocusChanged { if (it.isFocused && fresh) all = true }, maxLines = 2,
            textStyle = TextStyle(Mo.Text, 14.sp, lineHeight = 18.sp), cursorBrush = SolidColor(Mo.Pick),
            decorationBox = { inner -> Box { if (field.text.isEmpty()) Text(s.prop(Prop.TX_HINT), color = Mo.Dim, fontSize = 14.sp); inner() } })
        if (desk.hasMore) Box(Modifier.size(30.dp).clip(CircleShape).clickable(onClick = desk::nextLine), contentAlignment = Alignment.Center) { EdIcon(Icon.Sort, 16.dp, Mo.Text) }
        Box(Modifier.size(30.dp).clip(CircleShape).clickable { desk.editText { it.copy(text = "") } }, contentAlignment = Alignment.Center) { Text("✕", color = Mo.Sub, fontSize = 12.sp) }
    }
}

/* ---- Style ---- */

@Composable
private fun StylePane(desk: TextDesk, item: TextItem, timeline: Timeline, host: TimelineHost, names: List<String>) {
    val s = LocalEditorLabels.current
    val look = item.style
    val change: Change = desk::editText
    fun look(next: (TextLook) -> TextLook) = change { it.styled(next) }
    fun word(p: Prop) = s.prop(p)
    val clear = s.opacity.replace('\n', ' ')
    val worn = remember(item) { TextReady.worn(item) }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(TextReady.count) { i ->
            val shape = RoundedCornerShape(9.dp)
            Box(Modifier.size(38.dp).clip(shape).background(PaneFill).border(if (i == worn) 2.dp else 0.dp, if (i == worn) Mo.Pick else Color.Transparent, shape).clickable { change { TextReady.dress(i, it) } }, contentAlignment = Alignment.Center) {
                Sample(remember(i) { TextReady.dress(i, TextItem("A", size = 330, look = TextLook().write())) }, Modifier.fillMaxSize())
            }
        }
    }
    val row = rememberScrollState()
    LaunchedEffect(desk.part, row.maxValue) { if (desk.part >= 5) row.animateScrollTo(row.maxValue) }   // aakhri hisse (Blend) chune ho to naam dikhe
    Row(Modifier.fillMaxWidth().horizontalScroll(row).padding(horizontal = 6.dp)) {
        (names.subList(N_PARTS, N_CASE) + word(Prop.LY_OV_TABS).split(',')[OV_BLEND - 1].substringBefore(' ')).forEachIndexed { i, name ->
            Text(name, Modifier.clickable(interactionSource = null, indication = null) { desk.part = i; desk.drop = -1 }.padding(horizontal = 8.dp, vertical = 6.dp), color = if (i == desk.part) Mo.Text else Mo.Sub, fontSize = 12.sp,
                fontWeight = if (i == desk.part) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
        }
    }
    when (desk.part) {
        0 -> {
            InkRow(desk, item, TextReady.TEXT, host)
            GradientRow(item, change)
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("⊘", "AA", "aa", "Aa").forEachIndexed { i, mark -> PaneTile(names[if (i == 0) N_NONE else N_CASE + i], look.case == i, { look { it.copy(case = i) } }, Modifier.weight(1f), height = 50.dp) { Text(mark, color = if (look.case == i) Mo.Pick else Mo.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold) } }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Key("B", look.bold, TextStyle(fontWeight = FontWeight.Black)) { look { it.copy(bold = !it.bold) } }
                Key("I", look.italic, TextStyle(fontStyle = FontStyle.Italic)) { look { it.copy(italic = !it.italic) } }
                Key("U", look.underline, TextStyle(textDecoration = TextDecoration.Underline)) { look { it.copy(underline = !it.underline) } }
            }
            // naap render ke px ka teesra hissa (design ke pt)
            PaneAmount(word(Prop.TX_SIZE), item.size / 3.0, 8.0..107.0, "${(item.size / 3.0).roundToInt()}") { v -> change { it.copy(size = (v * 3).roundToInt()) } }
            Percent(clear, look.opacity) { v -> look { it.copy(opacity = v) } }
        }
        1 -> {
            InkRow(desk, item, TextReady.EDGE, host)
            val now = look.stroke ?: TextStroke(width = 0.0)
            fun set(next: (TextStroke) -> TextStroke) = look { it.copy(art = "", stroke = next(it.stroke ?: TextStroke(width = TextReady.edge(item.size))).takeIf { e -> e.width >= .5 }) }
            PaneAmount(names[N_THICK], now.width, 0.0..40.0, "${now.width.roundToInt()}") { v -> set { it.copy(width = v.roundToInt().toDouble()) } }
            Percent(clear, now.alpha) { v -> set { it.copy(alpha = v) } }
        }
        2 -> {
            InkRow(desk, item, TextReady.PLATE, host)
            val now = look.plate ?: TextPlate(alpha = 1.0)
            fun set(next: (TextPlate) -> TextPlate) = look { it.copy(plate = next(it.plate ?: TextPlate(alpha = 1.0))) }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (listOf("") + PlateShape.KINDS).forEach { kind ->
                    val on = look.plate != null && now.kind == kind; val shape = RoundedCornerShape(9.dp)
                    Box(Modifier.size(56.dp, 38.dp).clip(shape).background(PaneFill).border(if (on) 2.dp else 0.dp, if (on) Mo.Pick else Color.Transparent, shape).clickable { set { it.copy(kind = kind) } }) {
                        Sample(TextItem("Aa", "#FFFFFF", size = 150, look = TextLook(shade = null, plate = TextPlate("#8A5CF6", 1.0, 40.0, 60.0, kind, 20.0)).write()), Modifier.fillMaxSize())
                    }
                }
            }
            PaneAmount(names[N_RADIUS], now.round, 0.0..80.0, "${now.round.roundToInt()}") { v -> set { it.copy(round = v.roundToInt().toDouble()) } }
            Percent(clear, now.alpha) { v -> set { it.copy(alpha = v) } }
            PaneAmount(names[N_WIDTH], now.pad, 0.0..120.0, "${now.pad.roundToInt()}") { v -> set { it.copy(pad = v.roundToInt().toDouble(), tall = it.high) } }
            PaneAmount(names[N_HEIGHT], now.high, 0.0..120.0, "${now.high.roundToInt()}") { v -> set { it.copy(tall = v.roundToInt().toDouble()) } }
        }
        3 -> {
            InkRow(desk, item, TextReady.SHADE, host)
            val now = look.shade ?: TextShade(alpha = 0.0)
            fun set(next: (TextShade) -> TextShade) = look { it.copy(art = "", shade = next(it.shade ?: TextShade())) }
            PaneAmount(word(Prop.DISTANCE), now.far, 0.0..80.0, "${now.far.roundToInt()}") { v -> set { it.copy(far = v.roundToInt().toDouble()) } }
            PaneAmount(word(Prop.BLUR), now.blur, 0.0..60.0, "${now.blur.roundToInt()}") { v -> set { it.copy(blur = v.roundToInt().toDouble()) } }
            PaneAmount(word(Prop.ANGLE), now.angle, 0.0..360.0, "${now.angle.roundToInt()}°") { v -> set { it.copy(angle = v.roundToInt().toDouble()) } }
            Percent(clear, now.alpha) { v -> set { it.copy(alpha = v) } }
        }
        4 -> {
            InkRow(desk, item, TextReady.GLOW, host)
            val now = look.glow?.size ?: 0.0
            PaneAmount(names[N_POWER], now, 0.0..100.0, "${now.roundToInt()}") { v -> look { it.copy(art = "", glow = if (v < 1) null else (it.glow ?: TextGlow()).copy(size = v.roundToInt().toDouble())) } }
        }
        5 -> {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (side in -1..2) KeyBox(look.align == side, { look { it.copy(align = side) } }) { Canvas(Modifier.size(16.dp)) { alignLines(if (look.align == side) Mo.Pick else Mo.Text, side) } }
            }
            PaneAmount(names[N_GAP], look.gap * 100, -20.0..100.0, "${(look.gap * 100).roundToInt()}") { v -> look { it.copy(gap = still(v) / 100) } }
            PaneAmount(names[N_ROW], look.row * 100, -40.0..100.0, "${(look.row * 100).roundToInt()}") { v -> look { it.copy(row = still(v) / 100) } }
            PaneAmount(names[N_CURVE], look.arc, -TextRich.MAX_ARC..TextRich.MAX_ARC, "${look.arc.roundToInt()}°") { v -> look { it.copy(arc = if (abs(v) < 6) 0.0 else v.roundToInt().toDouble()) } }
        }
        PART_BLEND -> Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            word(Prop.LY_BLENDS).split(',').forEachIndexed { i, name ->
                SheetTile(name, i == maxOf(0, Blend.IDS.indexOf(desk.blend)), { desk.mingle(Blend.IDS[i]) }, Modifier.width(74.dp), inside = false) {
                    Box(Modifier.fillMaxSize().background(BLEND_BACK).drawWithContent { drawContent() }) {   // namoona: rangeen parde par yahi rang, yahi blend
                        Box(Modifier.fillMaxSize().drawWithContent { drawIntoCanvas { c -> c.saveLayer(androidx.compose.ui.geometry.Rect(Offset.Zero, size), Paint().apply { blendMode = blendOf(Blend.IDS[i]) }); drawContent(); c.restore() } }) {
                            Sample(item.copy(text = "Aa", size = 420).styled { it.copy(x = null, y = null, turn = 0.0, arc = 0.0) }, Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
        else -> SpotPane(item, timeline.format, names) { x, y -> look { it.copy(x = x, y = y) } }
    }
}

/** 0 ke paas = theek 0 (ungli se shoonya par rukna aasan). */
private fun still(v: Double) = if (abs(v) < 2) 0.0 else v.roundToInt().toDouble()

@Composable
private fun Percent(name: String, value: Double, onChange: (Double) -> Unit) = PaneAmount(name, value * 100, 0.0..100.0, "${(value * 100).roundToInt()}%") { onChange(it.roundToInt() / 100.0) }

@Composable
private fun RowScope.KeyBox(on: Boolean, onClick: () -> Unit, inside: @Composable () -> Unit) =
    Box(Modifier.weight(1f).height(34.dp).clip(RoundedCornerShape(8.dp)).background(if (on) Mo.Pick.copy(alpha = .16f) else PaneFill).clickable(onClick = onClick), contentAlignment = Alignment.Center) { inside() }

@Composable
private fun RowScope.Key(text: String, on: Boolean, style: TextStyle, onClick: () -> Unit) = KeyBox(on, onClick) { Text(text, style = style.copy(color = if (on) Mo.Pick else Mo.Text, fontSize = 15.sp)) }

/** Rang ki qataar: ⊘ (hatao), dropper, rang ka chaukor, phir rang. */
@Composable
private fun InkRow(desk: TextDesk, item: TextItem, part: Int, host: TimelineHost) {
    val now = TextReady.ink(item, part)
    val saved = remember { mine(host) }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
        fun edge(on: Boolean) = Modifier.size(32.dp).clip(CircleShape).background(PaneFill).border(if (on) 2.dp else 0.dp, if (on) Mo.Pick else Color.Transparent, CircleShape)
        if (part != TextReady.TEXT) Box(edge(now.isEmpty()).clickable { desk.drop = -1; desk.editText { TextReady.bare(it, part) } }, contentAlignment = Alignment.Center) { Text("⊘", color = Mo.Text, fontSize = 17.sp) }
        val live = desk.drop == part
        Box(edge(live).background(if (live && now.isNotEmpty() && inkOf(now).luminance() < .7f) inkOf(now) else PaneFill).clickable { desk.drop = if (live) -1 else part }, contentAlignment = Alignment.Center) { Canvas(Modifier.size(16.dp)) { dropperIcon() } }
        Box(edge(false).background(Brush.sweepGradient(HUE_RAIL)).clickable { desk.openMix(part) })
        Box(Modifier.size(1.dp, 20.dp).background(Mo.Dim))
        (saved + INKS).distinct().forEach { c -> PaneSwatch(inkOf(c), c.equals(now, true)) { desk.drop = -1; desk.paint(part, c) } }
    }
}

/** Do rang wale akshar. */
@Composable
private fun GradientRow(item: TextItem, change: Change) =
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GRADIENTS.forEach { (a, b) ->
            val on = item.color == a && item.style.second == b && item.style.art.isEmpty(); val shape = RoundedCornerShape(8.dp)
            Box(Modifier.size(52.dp, 24.dp).clip(shape).background(Brush.horizontalGradient(listOf(inkOf(a), inkOf(b)))).border(if (on) 2.dp else 0.dp, if (on) Mo.Pick else Color.Transparent, shape)
                .clickable { change { it.copy(color = a, look = it.style.copy(second = b, art = "").write()) } })
        }
    }

/** Das jagah: "Free" (jahan ungli se rakha tha) aur nau taiyar. */
@Composable
private fun SpotPane(item: TextItem, format: String, names: List<String>, put: (Double, Double) -> Unit) {
    val wide = TextRich.wide(format); val high = TextRich.high(format)
    val shape = rememberTextShape(item, wide, 1f)
    val spots = List(TextReady.SPOTS.size) { TextReady.spot(it, (shape.width + 2 * shape.pad).toDouble(), (shape.height + 2 * shape.padY).toDouble(), wide, high) }
    val x = item.style.x ?: .5; val y = item.style.y ?: .5
    val at = spots.indexOfFirst { abs(it.first - x) < .002 && abs(it.second - y) < .002 }
    var free by remember { mutableStateOf(x to y) }
    if (at < 0) free = x to y
    PaneTiles(spots.size + 1, 5) { i, m ->
        PaneTile(names[N_SPOTS + i], i == at + 1, { if (i == 0) put(free.first, free.second) else spots[i - 1].let { put(it.first, it.second) } }, m, height = 56.dp) {
            Canvas(Modifier.size(24.dp)) {
                val ink = if (i == at + 1) Mo.Pick else Mo.Text; val w = size.width; val line = 1.7.dp.toPx()
                drawRoundRect(ink, Offset(line / 2, line / 2), Size(w - line, w - line), CornerRadius(w * .22f), Stroke(line))
                if (i == 0) for (a in listOf(-1, 1)) for (b in listOf(-1, 1)) drawLine(ink, center + Offset(a * w * .1f, b * w * .1f), center + Offset(a * w * .24f, b * w * .24f), line, StrokeCap.Round)
                else { val (sx, sy) = TextReady.SPOTS[i - 1]; val c = center + Offset(sx * w * .2f, sy * w * .26f); drawLine(ink, c - Offset(w * .12f, 0f), c + Offset(w * .12f, 0f), line * 1.3f, StrokeCap.Round) }
            }
        }
    }
}

/* ---- Template, Art ---- */

@Composable
private fun TemplatePane(desk: TextDesk, modifier: Modifier) {
    val s = LocalEditorLabels.current
    val groups = s.prop(Prop.TEMPLATE_NAMES).split(',')
    var group by remember { mutableStateOf(0) }
    val find = remember { TileFind() }
    var grid by remember { mutableStateOf<androidx.compose.foundation.lazy.grid.LazyGridState?>(null) }
    val clock = liveClock { grid?.isScrollInProgress == true }
    val lines = desk.lines.map { desk.timelineItem(it) }
    val worn = remember(lines) { TextTemplates.worn(lines) }
    val shown = remember(group, find.query, groups) { val q = find.query
        if (q.isNullOrBlank()) TextTemplates.of(group) else { val by = TextTemplates.ALL.associateBy { it.id }
            Finder.match(q, TextTemplates.ALL.map { it.id }) { id -> by.getValue(id).let { t -> listOf(t.name) + t.groups.map { g -> groups[TextTemplates.GROUPS.indexOf(g)] } + t.lines.map { it.item.text } } }.map(by::getValue) } }
    Column(modifier) {
        FindChips(find, groups, group) { group = it }
        if (shown.isEmpty()) return@Column FindNone()
        val hide = hideKeys()
        LookGrid(group to find.query, shown.size + 1, { grid = it }) { k ->
            val one = shown.getOrNull(k - 1)
            LookTile(if (one == null) worn == null && lines.size < 2 else one === worn, one != null, { hide(); desk.useTemplate(one) }, one?.name.orEmpty()) {
                if (one == null) Text("⊘", color = Mo.Text, fontSize = 20.sp) else LiveText(one.lines, clock, one.ready.toFloat(), Modifier.fillMaxSize())
            }
        }
    }
}

/** Art aur Template ki jaali: 4 khane, sirf dikhne wale bante hain; samooh badle to upar se. */
@Composable
internal fun LookGrid(top: Any, count: Int, onGrid: (androidx.compose.foundation.lazy.grid.LazyGridState) -> Unit = {}, tile: @Composable (Int) -> Unit) =
    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(androidx.compose.foundation.lazy.grid.GridCells.Fixed(4), Modifier.fillMaxSize(), remember(top) { androidx.compose.foundation.lazy.grid.LazyGridState().also(onGrid) },
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { items(count) { tile(it) } }
@Composable
internal fun LookTile(on: Boolean, crown: Boolean, onClick: () -> Unit, name: String = "", inside: @Composable BoxScope.() -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Box(Modifier.fillMaxWidth().height(58.dp).clip(shape).background(PaneFill).border(if (on) 2.dp else 0.dp, if (on) Mo.Pick else Color.Transparent, shape).semantics { if (name.isNotEmpty()) contentDescription = name }.clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        inside(); if (crown) Crown(Modifier.align(Alignment.TopEnd).padding(3.dp).size(13.dp))
    }
}

/** Saje hue akshar, samooh-samooh; har dabbe me user ka apna shabd. Pehle do (sunehra, glitch) ki apni harkat hai. */
@Composable
private fun ArtPane(item: TextItem, fresh: Boolean, change: Change, modifier: Modifier) {
    val s = LocalEditorLabels.current
    var group by remember { mutableStateOf(0) }
    val names = s.prop(Prop.ART_NAMES).split(',')
    val word = remember(item.text, fresh) { item.text.trim().substringBefore('\n').substringBefore(' ').let { t -> if (fresh || t.isEmpty()) "Text" else TextRich.steps(t).let { k -> if (k.size > 5) t.take(k[4]) else t } } }
    val look = item.style
    Column(modifier) {
        SheetChips(names, group) { group = it }
        val shown = remember(group) { TextArts.of(group) }
        val extra = if (group == 0) 2 else 0   // sunehra aur glitch
        LookGrid(group, shown.size + 1 + extra) { k ->
            val one = shown.getOrNull(k - 1 - extra); val own = if (k in 1..extra) EFFECTS[if (k == 1) 2 else 5] else null
            val on = if (one != null) look.art == one.art else if (own != null) own(item).let { it.color == item.color && it.look == look.write() } else look.art.isEmpty() && !look.glitch && item.color != "gold"
            LookTile(on, one != null || own != null, { change { t -> if (one != null) TextArts.wear(t, one) else if (own != null) own(t) else TextReady.dress(0, t) } }) {
                if (one == null && own == null) Text("⊘", color = Mo.Text, fontSize = 20.sp)
                else {
                    val show = remember(word, one, own, look.font, look.bold, look.italic) { TextItem(word, "#FFFFFF", size = 230, look = TextLook(font = look.font, bold = look.bold, italic = look.italic).write()).let { t -> if (one != null) TextArts.wear(t, one) else own!!(t) } }
                    Sample(show, Modifier.fillMaxSize().padding(horizontal = 3.dp))
                }
            }
        }
    }
}

/* ---- rang ka chaukor ---- */

@Composable
private fun ColorPage(desk: TextDesk, item: TextItem, host: TimelineHost, names: List<String>) {
    val part = desk.mix
    val hex = TextReady.ink(item, part).ifEmpty { "#FFD60A" }
    var hsv by remember { mutableStateOf(hsvOf(hex)) }
    // bahar se badla (hex, saheja rang): surmai rang par hue yaad rehta hai
    if (hexOf(Color.hsv(hsv.first, hsv.second, hsv.third)) != hex) hsv = hsvOf(hex)
    fun put(h: Float, a: Float, v: Float) { hsv = Triple(h, a, v); desk.paint(part, hexOf(Color.hsv(h, a, v))) }
    var saved by remember { mutableStateOf(mine(host)) }
    ToolSheet(names[N_COLOR], { desk.closeMix(false) }, { desk.closeMix(true) }, Modifier.fillMaxHeight()) {
        ColorSquare(hsv, Modifier.fillMaxWidth().weight(1f).padding(horizontal = 14.dp).padding(top = 8.dp).clip(RoundedCornerShape(10.dp)), {}) { a, v -> put(hsv.first, a, v) }
        Rail(hsv.first / 360, Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp), rail = HUE_RAIL, onBegin = {}) { put(it * 359.9f, hsv.second, hsv.third) }
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(bottom = 14.dp).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PaneHex(hex) { desk.paint(part, it) }
            SheetPill("＋ " + names[N_MINE], { saved = (listOf(hex) + saved).distinct().take(8); host.keep(MINE, saved.joinToString(",")) })
            saved.forEach { c -> PaneSwatch(inkOf(c), c.equals(hex, true)) { desk.paint(part, c) } }
        }
    }
}
