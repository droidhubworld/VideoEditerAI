package org.droidhubworld.timeline.ui.desktop.inspector

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.*
import org.droidhubworld.timeline.ui.desktop.library.*
import kotlin.math.round

internal val TEXT_INKS = listOf("#FFFFFF", "#FFD60A", "#FF3B30", "#00E5FF", "#000000")

/** Clip ka ek text, aur use badalne wale `(Timeline) -> Timeline`. */
internal class TextPick(val timeline: Timeline, val clip: Int, val line: Int) {
    private val all = timeline.clips[clip].texts
    val item = all[line]
    val look = item.style
    val duration = timeline.clips[clip].duration
    val start = TimelineModel.starts(timeline)[clip]
    /** Kahan hai (0..1), apni jagah rakha ho ya kataar me. */
    val x = look.x ?: .5
    val y = look.y ?: TextRich.middles(all, timeline.format)[line]

    private fun texts(change: (List<TextItem>) -> List<TextItem>): (Timeline) -> Timeline = { t -> t.clips.getOrNull(clip)?.let { TimelineModel.update(t, clip, it.copy(texts = change(it.texts))) } ?: t }
    fun item(change: (TextItem) -> TextItem) = texts { it.mapIndexed { k, o -> if (k == line) change(o) else o } }
    fun look(change: (TextLook) -> TextLook) = item { it.styled(change) }
    /** Ek ko hilane se pehle baaki bhi apni jagah pakke. */
    fun move(toX: Double?, toY: Double?) = texts { t -> TextRich.pin(t, timeline.format).mapIndexed { k, o -> if (k != line) o else o.styled { it.copy(x = toX?.coerceIn(-.2, 1.2) ?: it.x, y = toY?.coerceIn(-.2, 1.2) ?: it.y) } } }
}

/** Chune hue text ka Inspector: Basic, Style, Animation. */
@Composable
internal fun TextInspector(state: DeskState, run: DeskCommands, at: Picked) {
    val s = LocalEditorLabels.current
    val p = TextPick(state.timeline, at.clip, at.line)
    val edits = rememberEdits(state, run, at)
    val tab = DeskLayout.textTab
    val reset = {
        edits.once(when (tab) {
            0 -> p.item { t -> t.copy(color = "white", size = TextItem().size, look = t.style.let { l -> TextLook(second = "", stroke = l.stroke, shade = l.shade, plate = l.plate, glow = l.glow, inSeconds = l.inSeconds, out = l.out, outSeconds = l.outSeconds, loop = l.loop) }.write()) }
            1 -> p.item { t -> t.copy(color = "white", look = t.style.copy(second = "", stroke = null, shade = TextShade(), plate = null, glow = null, glitch = false).write()) }
            else -> p.item { t -> t.copy(anim = TextItem().anim, look = t.style.copy(inSeconds = 0.0, out = "", outSeconds = 0.0, loop = "").write()) }
        })
    }
    DeskInspector(s.prop(Prop.TEXT_TITLE), run.deselect, reset, listOf(Prop.BASIC, Prop.STYLE, Prop.MOTION).mapIndexed { i, w -> DeskTab(s.prop(w), i == tab) { DeskLayout.textTab = i } }) {
        key(at, tab) { DeskBody { when (tab) { 0 -> Basic(p, state, edits, run); 1 -> Style(p, edits, run); else -> Motion(p, edits, run) } } }
        Foot(s.prop(Prop.DELETE_TEXT), reset, run)
    }
}

/** Reset aur hatao. */
@Composable
internal fun ColumnScope.Foot(delete: String, reset: () -> Unit, run: DeskCommands) {
    Rule()
    Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ToolChip(Icon.Undo, LocalEditorLabels.current.reset.replace('\n', ' '), onClick = reset)
        ToolChip(Icon.Trash, delete, onClick = run.delete)
    }
}

@Composable
internal fun rememberEdits(state: DeskState, run: DeskCommands, key: Any): Edits {
    val latest by rememberUpdatedState(state.history); val push by rememberUpdatedState(run.push)
    return remember(key) { Edits({ latest }, { push(it) }) }
}

@Composable
private fun ColumnScope.Basic(p: TextPick, state: DeskState, edits: Edits, run: DeskCommands) {
    val s = LocalEditorLabels.current
    Words(p, edits)
    val fonts = s.fontNames(TextLook.FONTS)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Name(s.prop(Prop.FONT))
        PickBox(fonts[TextLook.FONTS.indexOf(p.look.font).coerceAtLeast(0)], TextLook.FONTS.mapIndexed { i, id -> MenuEntry(fonts[i], checked = id == p.look.font) { edits.once(p.look { it.copy(font = id) }) } }, Modifier.weight(0.66f))
    }
    SlideRow(s.prop(Prop.SIZE), p.item.size.toDouble(), 20.0..300.0, edits, "px", rest = 100.0, color = Ed.Accent) { v -> p.item { it.copy(size = round(v).toInt()) } }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        val l = p.look
        Letter(s.prop(Prop.BOLD), "B", l.bold, TextStyle(fontWeight = FontWeight.Black)) { edits.once(p.look { it.copy(bold = !it.bold) }) }
        Letter(s.prop(Prop.ITALIC), "I", l.italic, TextStyle(fontStyle = FontStyle.Italic)) { edits.once(p.look { it.copy(italic = !it.italic) }) }
        Letter(s.prop(Prop.UNDERLINE), "U", l.underline, TextStyle(textDecoration = TextDecoration.Underline)) { edits.once(p.look { it.copy(underline = !it.underline) }) }
        Letter(s.prop(Prop.CAPS), "TT", l.caps, TextStyle()) { edits.once(p.look { it.copy(case = if (it.caps) 0 else 1) }) }
        Spacer(Modifier.weight(1f))
        // ek hi line ho to kinare ka matlab nahi
        val many = '\n' in p.item.text
        s.prop(Prop.LEFT, 3).forEachIndexed { i, name -> Glyph(name, many && l.align == i - 1, many, { edits.once(p.look { it.copy(align = i - 1) }) }) { c -> alignLines(c, i - 1) } }
        Glyph(s.prop(Prop.JUSTIFY), many && l.align == 2, many, { edits.once(p.look { it.copy(align = 2) }) }) { c -> alignLines(c, 2) }
    }
    ColorRow(s.prop(Prop.TEXT_COLOR), if (p.item.color == "white") "#FFFFFF" else p.item.color, TEXT_INKS, edits) { c -> p.item { it.copy(color = c, look = it.style.copy(second = "").write()) } }
    SlideRow(s.opacity.replace('\n', ' '), p.look.opacity * 100, 0.0..100.0, edits, "%", rest = 100.0, color = Ed.Accent) { v -> p.look { it.copy(opacity = v / 100) } }
    Rule()
    Extras(p, edits, details = false)
    Rule()
    val frame = TextRich.wide(state.timeline.format).toFloat() to TextRich.high(state.timeline.format).toFloat()
    Row(Modifier.fillMaxWidth().heightIn(min = 26.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Name(s.prop(Prop.POSITION)) { edits.once(p.move(.5, .5)) }
        Row(Modifier.weight(0.66f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Spot("X", p.x - .5, frame.first, true, edits) { v -> p.move(v + .5, null) }
            Spacer(Modifier.weight(0.05f))
            Spot("Y", p.y - .5, frame.second, true, edits) { v -> p.move(null, v + .5) }
        }
    }
    SlideRow(s.deskItems.split(',')[24], p.look.turn, -180.0..180.0, edits, "°", 1, rest = 0.0) { v -> p.look { it.copy(turn = v) } }
    Rule()
    SlideRow(s.prop(Prop.STARTS), p.look.from, 0.0..p.duration, edits, "s", 1, rest = 0.0) { v -> p.look { it.copy(from = minOf(v, (if (it.till > 0) it.till else p.duration) - .3).coerceAtLeast(0.0)) } }
    SlideRow(s.prop(Prop.ENDS), if (p.look.till > 0) minOf(p.look.till, p.duration) else p.duration, 0.0..p.duration, edits, "s", 1, rest = p.duration) { v -> p.look { it.copy(till = if (v >= p.duration - .05) 0.0 else maxOf(v, it.from + .3)) } }
}

/** Matn ka bada khana; ek baar ka likhna = ek Undo. */
@Composable
private fun Words(p: TextPick, edits: Edits) {
    var field by remember { mutableStateOf(TextFieldValue(p.item.text)) }
    if (field.text != p.item.text) field = TextFieldValue(p.item.text, TextRange(p.item.text.length))
    var focused by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    var asked by remember { mutableStateOf(DeskLayout.typing) }
    LaunchedEffect(DeskLayout.typing) { if (DeskLayout.typing != asked) { asked = DeskLayout.typing; withFrameNanos { }; runCatching { focus.requestFocus() }; field = field.copy(selection = TextRange(0, field.text.length)) } }
    BasicTextField(field, { next -> val typed = next.text != field.text; field = next; if (typed) edits.type(p.item { it.copy(text = next.text) }) },
        Modifier.fillMaxWidth().height(76.dp).clip(BOX).background(Ed.Deep).border(1.dp, if (focused) Ed.Accent else EDGE, BOX).padding(8.dp).focusRequester(focus).onFocusChanged { focused = it.isFocused },
        textStyle = TextStyle(Ed.Text, 13.sp, lineHeight = 18.sp), cursorBrush = SolidColor(Ed.Accent))
}

@Composable
private fun Letter(name: String, text: String, on: Boolean, style: TextStyle, onClick: () -> Unit) = Tip(name) {
    Box(Modifier.size(27.dp).clip(BOX).background(if (on) Ed.Accent.copy(alpha = 0.16f) else Ed.Field).border(1.dp, if (on) Ed.Accent else EDGE, BOX).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(text, style = style.copy(color = if (on) Ed.Accent else Ed.Text, fontSize = 13.sp, lineHeight = 16.sp), maxLines = 1)
    }
}

/** -1 baayen, 0 beech, 1 daayen, 2 dono kinare. */
/** Kinare ka nishan: -1 baayen, 0 beech, 1 daayen, 2 justify (desktop aur phone dono). */
internal fun DrawScope.alignLines(c: Color, side: Int) {
    for (k in 0..3) {
        val w = size.width * if (side == 2 || k % 2 == 0) 1f else .6f
        val x = (size.width - w) * (if (side == 2) 0f else (side + 1) / 2f); val y = size.height * (.14f + k * .24f)
        drawLine(c, Offset(x, y), Offset(x + w, y), 1.4.dp.toPx(), StrokeCap.Round)
    }
}

/** Rekha, chhaya, dabba (aur Style tab me chamak); `details` = har ek ke apne slider bhi. */
@Composable
private fun ColumnScope.Extras(p: TextPick, edits: Edits, details: Boolean) {
    val s = LocalEditorLabels.current
    val l = p.look
    SwitchRow(s.prop(Prop.OUTLINE), l.stroke != null) { on -> edits.once(p.look { it.copy(stroke = if (on) TextStroke() else null) }) }
    if (details) l.stroke?.let { v ->
        ColorRow(s.prop(Prop.COLOR), v.color, TEXT_INKS, edits) { c -> p.look { it.copy(stroke = it.stroke?.copy(color = c)) } }
        SlideRow(s.prop(Prop.MASK_WIDTH), v.width, 1.0..30.0, edits, "px", rest = 8.0) { n -> p.look { it.copy(stroke = it.stroke?.copy(width = n)) } }
        Rule()
    }
    SwitchRow(s.prop(Prop.SHADOW), l.shade != null) { on -> edits.once(p.look { it.copy(shade = if (on) TextShade() else null) }) }
    if (details) l.shade?.let { v ->
        ColorRow(s.prop(Prop.COLOR), v.color, TEXT_INKS, edits) { c -> p.look { it.copy(shade = it.shade?.copy(color = c)) } }
        SlideRow(s.prop(Prop.BLUR), v.blur, 0.0..60.0, edits, "px", rest = 18.0) { n -> p.look { it.copy(shade = it.shade?.copy(blur = n)) } }
        SlideRow(s.prop(Prop.DISTANCE), v.far, 0.0..60.0, edits, "px", rest = 6.0) { n -> p.look { it.copy(shade = it.shade?.copy(far = n)) } }
        SlideRow(s.prop(Prop.ANGLE), v.angle, 0.0..360.0, edits, "°", rest = 90.0) { n -> p.look { it.copy(shade = it.shade?.copy(angle = n)) } }
        SlideRow(s.opacity.replace('\n', ' '), v.alpha * 100, 0.0..100.0, edits, "%", rest = 80.0) { n -> p.look { it.copy(shade = it.shade?.copy(alpha = n / 100)) } }
        Rule()
    }
    SwitchRow(s.prop(Prop.PLATE), l.plate != null) { on -> edits.once(p.look { it.copy(plate = if (on) TextPlate() else null) }) }
    if (details) l.plate?.let { v ->
        val names = s.prop(Prop.TX_BUBBLES).split(',')
        Cards(listOf("") + PlateShape.KINDS) { i, kind, m -> Pick(names[listOf(6, 1, 3, 4, 5)[i]], v.kind == kind, m) { edits.once(p.look { it.copy(plate = it.plate?.copy(kind = kind)) }) } }
        ColorRow(s.prop(Prop.COLOR), v.color, TEXT_INKS, edits) { c -> p.look { it.copy(plate = it.plate?.copy(color = c)) } }
        SlideRow(s.opacity.replace('\n', ' '), v.alpha * 100, 0.0..100.0, edits, "%", rest = 60.0) { n -> p.look { it.copy(plate = it.plate?.copy(alpha = n / 100)) } }
        SlideRow(s.prop(Prop.CORNERS), v.round, 0.0..80.0, edits, "px", rest = 16.0) { n -> p.look { it.copy(plate = it.plate?.copy(round = n)) } }
        SlideRow(s.prop(Prop.PADDING), v.pad, 0.0..80.0, edits, "px", rest = 24.0) { n -> p.look { it.copy(plate = it.plate?.copy(pad = n)) } }
        Rule()
    }
    if (details) {
        SwitchRow(s.prop(Prop.GLOW), l.glow != null) { on -> edits.once(p.look { it.copy(glow = if (on) TextGlow() else null) }) }
        l.glow?.let { v ->
            ColorRow(s.prop(Prop.COLOR), v.color, TEXT_INKS, edits) { c -> p.look { it.copy(glow = it.glow?.copy(color = c)) } }
            SlideRow(s.prop(Prop.SIZE), v.size, 4.0..100.0, edits, "px", rest = 40.0) { n -> p.look { it.copy(glow = it.glow?.copy(size = n)) } }
        }
    }
}

@Composable
private fun ColumnScope.Style(p: TextPick, edits: Edits, run: DeskCommands) {
    val s = LocalEditorLabels.current
    Head(s.prop(Prop.TEXT_PRESETS))
    val names = s.prop(Prop.S_VIRAL, TextRich.STYLES.size)
    Cards(TextRich.STYLES) { i, id, m ->
        val dressed = TextRich.dress(id, p.item)
        val on = dressed.color == p.item.color && dressed.style.write() == p.look.write()
        Box(m.height(46.dp).clip(BOX).background(Color(0xFF3A3A45)).border(if (on) 1.5.dp else 1.dp, if (on) Ed.Accent else EDGE, BOX).clickable { edits.once(p.item { TextRich.dress(id, it) }) }) { Sample(TextRich.dress(id, TextItem(names[i], size = 110))) }
    }
    Rule()
    val fade = textFade(p.item.color, p.look)
    fun flat(c: String) = if (c == "gold") "#F5C24B" else if (c == "white") "#FFFFFF" else if (c == "red") "#FF4433" else c
    Head(s.prop(Prop.FILL)) {
        SegmentTabs(s.prop(Prop.SOLID, 2), if (fade == null) 0 else 1) { k ->
            if (k == 0 && fade != null) edits.once(p.item { it.copy(color = flat(it.color), look = it.style.copy(second = "").write()) })
            else if (k == 1 && fade == null) edits.once(p.item { it.copy(color = flat(it.color), look = it.style.copy(second = "#FF7A00").write()) })
        }
    }
    // sunehra bhi gradient hai: pehla rang badalte hi neeche wala apna
    ColorRow(s.prop(Prop.COLOR), flat(p.item.color), TEXT_INKS, edits) { c -> p.item { it.copy(color = c, look = it.style.let { l -> if (it.color == "gold" && l.second.isEmpty()) l.copy(second = "#B47A17") else l }.write()) } }
    if (fade != null) ColorRow(s.prop(Prop.SECOND_COLOR), p.look.second.ifEmpty { "#B47A17" }, TEXT_INKS, edits) { c -> p.item { it.copy(color = flat(it.color), look = it.style.copy(second = c).write()) } }
    Rule()
    Extras(p, edits, details = true)
    Rule()
    SlideRow(s.prop(Prop.CURVED), p.look.arc, -TextRich.MAX_ARC..TextRich.MAX_ARC, edits, "°", rest = 0.0) { n -> p.look { it.copy(arc = n) } }
    SwitchRow(s.prop(Prop.TX_FX).split(',').last(), p.look.glitch) { on -> edits.once(p.look { it.copy(glitch = on) }) }
}

/** Do-do (chaudai ho to teen-teen) card. */
@Composable
internal fun <T> Cards(ids: List<T>, columns: Int = 3, card: @Composable (Int, T, Modifier) -> Unit) = Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
    ids.indices.chunked(columns).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { row.forEach { i -> card(i, ids[i], Modifier.weight(1f)) }; repeat(columns - row.size) { Spacer(Modifier.weight(1f)) } }
    }
}

/** Text usi tareeke se bana hua jaise video par. */
@Composable
private fun Sample(item: TextItem) = BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
    val wide = 900.0
    val shape = rememberTextShape(item, wide, constraints.maxWidth / wide.toFloat())
    Canvas(Modifier.fillMaxSize()) { drawRichText(shape, center) }
}

@Composable
private fun ColumnScope.Motion(p: TextPick, edits: Edits, run: DeskCommands) {
    val s = LocalEditorLabels.current
    var part by remember { mutableStateOf(0) }
    SegmentTabs(listOf(s.tabIn, s.tabOut, s.prop(Prop.LOOP)), part) { k -> part = k }
    val ids = listOf(TextRich.INS_OLD, TextRich.OUTS_OLD, TextRich.LOOPS_OLD)[part]
    val names = s.textMoves(part)
    val on = listOf(p.item.anim, p.look.out, p.look.loop)[part]
    val clock = rememberInfiniteTransition().animateFloat(0f, 2f, infiniteRepeatable(tween(2000, easing = LinearEasing)))
    val from = p.start + p.look.from; val end = p.start + if (p.look.till > 0) minOf(p.look.till, p.duration) else p.duration
    Head(s.prop(listOf(Prop.ANIM_IN, Prop.ANIM_OUT, Prop.ANIM_LOOP)[part]))
    Cards(ids) { i, id, m ->
        val lit = id == on || part == 0 && on.isEmpty() && id == "zin"
        Column(m.height(66.dp).clip(BOX).background(if (lit) Ed.Accent.copy(alpha = .12f) else Ed.Field).border(if (lit) 1.5.dp else 1.dp, if (lit) Ed.Accent else EDGE, BOX).clickable {
            edits.once(when (part) { 0 -> p.item { it.copy(anim = id) }; 1 -> p.look { it.copy(out = id) }; else -> p.look { it.copy(loop = id) } })
            if (part == 1) run.replay(maxOf(from, end - 1.2), end - 0.02) else run.replay(from, minOf(from + 2.0, end - 0.02))
        }.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().weight(1f).clipToBounds(), contentAlignment = Alignment.Center) {
                Text(if (id == "type") "Abc" else "Aa", Modifier.graphicsLayer {
                    val t = clock.value
                    val q = when (part) { 0 -> TextRich.enter(id, t / .8f); 1 -> TextRich.leave(id, ((t - .8f) / .8f).coerceIn(0f, 1f)); else -> TextRich.repeat(id, t) }
                    alpha = q.alpha; scaleX = q.scale; scaleY = q.scale; renderEffect = if (q.blur > .5f) BlurEffect(q.blur / 3, q.blur / 3) else null; translationX = q.dx * density / 14; translationY = q.dy * density / 14; rotationZ = q.turn
                    if (q.shown < 1f) { clip = true; shape = object : androidx.compose.ui.graphics.Shape { override fun createOutline(size: androidx.compose.ui.geometry.Size, layoutDirection: androidx.compose.ui.unit.LayoutDirection, density: androidx.compose.ui.unit.Density) = Outline.Rectangle(androidx.compose.ui.geometry.Rect(0f, 0f, size.width * kotlin.math.ceil(q.shown * 3) / 3, size.height)) } }
                }, color = if (lit) Ed.Accent else Ed.Text, fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            Text(names[i], color = if (lit) Ed.Accent else Ed.Dim, fontSize = 10.sp, lineHeight = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    if (part < 2 && on != "none") {
        Rule()
        val auto = if (part == 0) TextRich.inSeconds(p.item.anim) else .35
        val now = (if (part == 0) p.look.inSeconds else p.look.outSeconds).takeIf { it > 0 } ?: auto
        SlideRow(s.prop(Prop.LENGTH), now, TextRich.MIN_SECONDS..TextRich.MAX_SECONDS, edits, "s", 1, rest = auto, color = Ed.Accent) { v -> p.look { if (part == 0) it.copy(inSeconds = v) else it.copy(outSeconds = v) } }
    }
}
