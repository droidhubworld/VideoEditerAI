package org.droidhubworld.timeline.ui.mobile

import org.droidhubworld.timeline.ui.CloseCircle
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import kotlin.math.*

/* Phone ka text (design M1–M16, M151–M157): "Add Text" sheet, "Titles" sheet aur preview par text ka dabba. */

private val Line = Color(0xFF3A3A44)
private val Card = Color(0xFF26262E)
private val Cyan = Color(0xFF38BDF8)

private val SWATCHES = listOf("#FFFFFF", "#FFF1C9", "#FFD60A", "#FF8A00", "#FF3B30", "#FF6F61", "#FF75A0", "#FF2D87", "#D426D9", "#8332D9", "#4F46C8",
    "#00B8E6", "#009999", "#30C45A", "#A0D020", "#8A8A1A", "#7A4A30", "#3A3A3A", "#000000")
internal val FEW = listOf("#FFFFFF", "#FFD60A", "#FF8A00", "#FF3B30", "#D426D9", "#00D4F0", "#4CD030", "#000000")
private val SHADES = listOf("#000000", "#2A2A2A", "#1B2A4A", "#7A4A20", "#6A1A2A", "#0F4A4A", "#FFFFFF")
private val GRADIENTS = listOf("#FF8A5C" to "#FF2D87", "#6FD3FF" to "#2D5BFF", "#FF4DB8" to "#35E6FF", "#B6F36A" to "#0F8A4A", "#FF3B30" to "#35E6FF")
/** Download wale font (abhi nahi aaye). */
private val MORE_FONTS = listOf("Hind", "Rozha One", "Teko", "Khand", "Yatra One", "Inter", "Bebas Neue", "Montserrat", "Playfair Display")

/** `hex` ko `amount` (0..2, 1 = waisa hi) se ujla ya gehra. */
private fun lit(hex: String, amount: Float): String {
    val c = textInk(hex)
    return "#" + listOf(16, 8, 0).joinToString("") { shift ->
        val v = ((c shr shift) and 255).toInt()
        val n = if (amount <= 1f) v * amount else v + (255 - v) * (amount - 1f)
        n.roundToInt().coerceIn(0, 255).toString(16).padStart(2, '0')
    }.uppercase()
}

/** Sirf akshar: rekha, dabba, chamak sab hata kar halki chhaya. */
private fun TextItem.bare(color: String) = copy(color = color, look = style.copy(second = "", stroke = null, shade = TextShade(), plate = null, glow = null, glitch = false).write())

/** Design ke chhe tayyar roop (kram `TX_PRESET_NAMES` jaisa), phir app ke apne do. */
private fun preset(i: Int, t: TextItem): TextItem = when (i) {
    0 -> t.bare("#FFFFFF").styled { it.copy(bold = true) }
    1 -> t.bare("#111111").styled { it.copy(shade = null, plate = TextPlate("#FFD60A", 1.0, 8.0, 18.0)) }
    2 -> t.bare("#FFFFFF").styled { it.copy(shade = null, plate = TextPlate("#000000", 1.0, 80.0, 22.0)) }
    3 -> t.bare("#35E6FF").styled { it.copy(shade = null, glow = TextGlow()) }
    4 -> t.bare("#FFFFFF").styled { it.copy(stroke = TextStroke("#FF3B30", 8.0)) }
    5 -> t.bare("#FFD60A").styled { it.copy(second = "#FF3B6B") }
    6 -> TextRich.dress("viral", t)
    else -> TextRich.dress("box", t)
}

/** Text usi tareeke se bana hua jaise video par. */
@Composable
private fun Sample(item: TextItem, modifier: Modifier = Modifier) = BoxWithConstraints(modifier.clipToBounds()) {
    val wide = 620.0
    val shape = rememberTextShape(item, wide, constraints.maxWidth / wide.toFloat())
    Canvas(Modifier.fillMaxSize()) { drawRichText(shape, center) }
}

/** Font: phone me jo hain, aur aane wale. */
@Composable
private fun FontTab(item: TextItem, change: ((TextItem) -> TextItem) -> Unit, soon: () -> Unit) {
    val s = LocalEditorLabels.current
    var query by remember { mutableStateOf("") }
    PaneSearch(query, s.prop(Prop.TX_SEARCH)) { query = it }
    fun fits(name: String) = query.isBlank() || name.contains(query.trim(), ignoreCase = true)
    val names = s.prop(Prop.FONT_SANS, TextLook.FONTS.size)
    Text(s.prop(Prop.TX_INSTALLED), Modifier.padding(horizontal = 14.dp, vertical = 4.dp), color = Mo.Sub, fontSize = 11.sp)
    TextLook.FONTS.forEachIndexed { i, id ->
        if (fits(names[i])) Row(Modifier.fillMaxWidth().clickable { change { t -> t.styled { it.copy(font = id) } } }.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            val on = item.style.font == id
            Text(names[i], Modifier.width(96.dp), color = if (on) Mo.Pick else Mo.Text, fontSize = 12.sp, maxLines = 1)
            Text("नमस्ते / Hello", Modifier.weight(1f), color = if (on) Mo.Pick else Mo.Text, fontSize = 16.sp, fontFamily = textFamily(id), maxLines = 1)
            if (on) Text("✓", color = Mo.Pick, fontSize = 14.sp)
        }
    }
    Text(s.prop(Prop.TX_MORE_FONTS), Modifier.padding(horizontal = 14.dp, vertical = 4.dp), color = Mo.Sub, fontSize = 11.sp)
    MORE_FONTS.filter(::fits).forEach { name ->
        Row(Modifier.fillMaxWidth().clickable(onClick = soon).padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(name, Modifier.weight(1f), color = Mo.Dim, fontSize = 12.sp, maxLines = 1)
            Text("⤓", color = Mo.Dim, fontSize = 16.sp)
        }
    }
}

@Composable
private fun StyleTab(item: TextItem, change: ((TextItem) -> TextItem) -> Unit) {
    val s = LocalEditorLabels.current
    val look = item.style
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        fun look(next: (TextLook) -> TextLook) = change { it.styled(next) }
        @Composable fun key(text: String, on: Boolean, style: TextStyle = TextStyle(), click: () -> Unit) =
            Box(Modifier.weight(1f).height(32.dp).clip(RoundedCornerShape(8.dp)).background(if (on) Mo.Pick.copy(alpha = .16f) else Card).clickable(onClick = click), contentAlignment = Alignment.Center) {
                Text(text, style = style.copy(color = if (on) Mo.Pick else Mo.Text, fontSize = 14.sp))
            }
        key("⇤", look.align == -1) { look { it.copy(align = -1) } }
        key("≡", look.align == 0) { look { it.copy(align = 0) } }
        key("⇥", look.align == 1) { look { it.copy(align = 1) } }
        key("B", look.bold, TextStyle(fontWeight = FontWeight.Black)) { look { it.copy(bold = !it.bold) } }
        key("I", look.italic, TextStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)) { look { it.copy(italic = !it.italic) } }
        key("U", look.underline, TextStyle(textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline)) { look { it.copy(underline = !it.underline) } }
        key("aA", look.caps) { look { it.copy(caps = !it.caps) } }
    }
    Text(s.prop(Prop.TX_PRESETS), Modifier.padding(horizontal = 14.dp), color = Mo.Sub, fontSize = 11.sp)
    val names = s.prop(Prop.TX_PRESET_NAMES).split(',') + s.prop(Prop.S_VIRAL, TextRich.STYLES.size).let { listOf(it[0], it[5]) }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        names.forEachIndexed { i, name ->
            val dressed = preset(i, item)
            PaneTile(name, dressed.color == item.color && dressed.style.write() == look.write(), { change { preset(i, it) } }, Modifier.width(78.dp)) { Sample(dressed.copy(text = "Aa", size = 190), Modifier.fillMaxSize()) }
        }
    }
    PaneSwatches(FEW, item.color) { c -> change { it.copy(color = c, look = it.style.copy(second = "").write()) } }
    // px render ke hain (1080 chaudai); design ke pt = px / 3
    PaneAmount(s.prop(Prop.TX_SIZE), item.size / 3.0, 12.0..100.0, "${(item.size / 3.0).roundToInt()} pt") { v -> change { it.copy(size = (v * 3).roundToInt()) } }
    val back = look.plate?.alpha ?: 0.0
    PaneAmount(s.prop(Prop.TX_BG_OPACITY), back * 100, 0.0..100.0, "${(back * 100).roundToInt()}%") { v ->
        change { t -> t.styled { it.copy(plate = if (v < 1) null else (it.plate ?: TextPlate()).copy(alpha = v.roundToInt() / 100.0)) } }
    }
    val edge = look.stroke?.width ?: 0.0
    PaneAmount(s.prop(Prop.TX_OUTLINE), edge, 0.0..20.0, "${edge.roundToInt()} px") { v -> change { t -> t.styled { it.copy(stroke = if (v < .5) null else (it.stroke ?: TextStroke()).copy(width = v.roundToInt().toDouble())) } } }
}

@Composable
private fun ColorTab(item: TextItem, change: ((TextItem) -> TextItem) -> Unit) {
    val s = LocalEditorLabels.current
    val look = item.style
    var part by remember { mutableStateOf(if (look.second.isNotEmpty()) 1 else 0) }
    var base by remember { mutableStateOf(if (item.color.startsWith("#")) item.color else "#FFFFFF") }   // Brightness isi se ginta hai
    var bright by remember { mutableStateOf(1f) }
    fun flat(c: String) { base = c; bright = 1f; change { it.copy(color = c, look = it.style.copy(second = "").write()) } }
    SheetChips(s.prop(Prop.TX_COLOR_TABS).split(','), part) { part = it }
    when (part) {
        0 -> PaneTiles(SWATCHES.size, 8) { i, m -> Box(m, contentAlignment = Alignment.Center) { PaneSwatch(inkOf(SWATCHES[i]), SWATCHES[i].equals(item.color, true) && look.second.isEmpty()) { flat(SWATCHES[i]) } } }
        1 -> {
            val names = s.prop(Prop.TX_GRADIENTS).split(',')
            PaneTiles(GRADIENTS.size, 3) { i, m ->
                val (a, b) = GRADIENTS[i]
                PaneTile(names[i], item.color == a && look.second == b, { base = a; change { it.copy(color = a, look = it.style.copy(second = b).write()) } }, m) {
                    Box(Modifier.fillMaxWidth().height(28.dp).clip(RoundedCornerShape(6.dp)).background(Brush.horizontalGradient(listOf(inkOf(a), inkOf(b)))))
                }
            }
        }
        else -> {
            Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(s.prop(Prop.TX_HEX), color = Mo.Sub, fontSize = 12.sp)
                PaneHex(base, ::flat)
            }
        }
    }
    PaneAmount(s.opacity.replace('\n', ' '), look.opacity * 100, 0.0..100.0, "${(look.opacity * 100).roundToInt()}%") { v -> change { t -> t.styled { it.copy(opacity = v.roundToInt() / 100.0) } } }
    PaneAmount(s.prop(Prop.TX_BRIGHTNESS), bright * 100.0, 0.0..200.0, "${(bright * 100).roundToInt()}%") { v -> bright = (v / 100).toFloat(); change { it.copy(color = lit(base, bright)) } }
}

private val IN_IDS = listOf("none", "fade", "zout", "up", "type", "bounce", "zin", "blur", "fl", "fr")

/** Aane / jaane / baar-baar ki harkat. */
@Composable
private fun MotionTab(item: TextItem, change: ((TextItem) -> TextItem) -> Unit) {
    val s = LocalEditorLabels.current
    var part by remember { mutableStateOf(0) }
    val look = item.style
    SheetChips(listOf(s.tabIn, s.tabOut, s.prop(Prop.LOOP)), part) { part = it }
    val ids = when (part) { 0 -> IN_IDS; 1 -> TextRich.OUTS; else -> TextRich.LOOPS }
    val names = s.textMoves(part)
    val on = listOf(item.anim, look.out, look.loop)[part]
    PaneTiles(ids.size, 4) { i, m ->
        val id = ids[i]
        val name = names[(if (part == 0) TextRich.INS else ids).indexOf(id)]
        PaneTile(name, id == on, {
            change { t -> when (part) { 0 -> t.copy(anim = id); 1 -> t.styled { it.copy(out = id) }; else -> t.styled { it.copy(loop = id) } } }
        }, m) {
            val art = when (id) { "none", "" -> "⊘"; "fade" -> "◐"; "zout" -> "⤢"; "up" -> "↑"; "down" -> "↓"; "type" -> "T|"; "bounce" -> "∿"; "zin" -> "⊕"; "small" -> "⊖"
                "fl" -> "→"; "fr" -> "←"; "pulse" -> "◉"; "shake" -> "≋"; "wave" -> "∼"; "swing" -> "↺"; "blink" -> "✦"; "blur" -> "◍"; else -> "◌" }
            Text(art, color = if (id == on) Mo.Pick else Mo.Text, fontSize = 20.sp)
        }
    }
    if (part < 2 && on != "none" && !(part == 1 && on == "")) {
        val auto = if (part == 0) TextRich.inSeconds(item.anim) else .35
        val now = (if (part == 0) look.inSeconds else look.outSeconds).takeIf { it > 0 } ?: auto
        PaneAmount(s.durationShort, now, TextRich.MIN_SECONDS..TextRich.MAX_SECONDS, "${(now * 10).roundToInt() / 10.0}s") { v ->
            val secs = (v * 10).roundToInt() / 10.0
            change { t -> t.styled { if (part == 0) it.copy(inSeconds = secs) else it.copy(outSeconds = secs) } }
        }
    }
}

/** Design ke chhe (kram `TX_BUBBLES` jaisa) aur app ke do. */
private val BUBBLES: List<(TextPlate?) -> TextPlate?> = listOf(
    { null }, { (it ?: TextPlate("#FFFFFF", 1.0)).copy(round = 40.0, kind = "speech") }, { (it ?: TextPlate()).copy(round = 80.0, kind = "") },
    { (it ?: TextPlate("#E5392E", 1.0)).copy(round = 16.0, kind = "comic") }, { (it ?: TextPlate("#E5392E", 1.0)).copy(round = 0.0, kind = "banner") }, { (it ?: TextPlate("#FF2D87")).copy(round = 24.0, kind = "neon") },
    { (it ?: TextPlate()).copy(round = 16.0, kind = "") }, { TextPlate("#FFFFFF", 1.0, 6.0, 22.0) },
)
/** Upar ke chips me kaunse dikhein: Sab, Saade, Comic, Cute, Retro, Labels. */
private val BUBBLE_SETS = listOf((0..7).toList(), listOf(0, 2, 6), listOf(0, 1, 3), listOf(0, 1), listOf(0, 4), listOf(0, 4, 7))

@Composable
private fun BubbleTab(item: TextItem, change: ((TextItem) -> TextItem) -> Unit) {
    val s = LocalEditorLabels.current
    var group by remember { mutableStateOf(0) }
    val plate = item.style.plate
    SheetChips(s.prop(Prop.TX_BUBBLE_GROUPS).split(','), group) { group = it }
    val names = s.prop(Prop.TX_BUBBLES).split(',')
    val shown = BUBBLE_SETS[group]
    PaneTiles(shown.size, 3) { k, m ->
        val i = shown[k]
        val make = BUBBLES[i]
        val on = if (i == 0) plate == null else plate != null && plate == make(plate)
        PaneTile(names[i], on, {
            change { t -> t.styled { it.copy(plate = make(it.plate)) }.let { n -> if (n.style.plate?.color == "#FFFFFF" && textInk(n.color) == 0xFFFFFFFF) n.copy(color = "#111111") else n } }
        }, m) {
            val ink = Mo.Text
            if (i == 0) Text("⬚", color = ink, fontSize = 20.sp)
            else if (i in listOf(1, 3, 4, 5)) Sample(TextItem("Aa", "white", size = 150, look = TextLook(shade = null, plate = make(null)?.copy(pad = 30.0)).write()).let { if (i == 1) it.copy(color = "#111111") else it }, Modifier.fillMaxSize())
            else Box(Modifier.size(46.dp, 20.dp).clip(RoundedCornerShape(if (i == 2) 10.dp else 4.dp)).background(ink.copy(alpha = if (i == 7) .9f else .35f)))
        }
    }
    fun set(next: (TextPlate) -> TextPlate) = change { t -> t.styled { it.copy(plate = next(it.plate ?: TextPlate())) } }
    Text(s.prop(Prop.TX_BUBBLE_COLOR), Modifier.padding(horizontal = 14.dp, vertical = 2.dp), color = Mo.Sub, fontSize = 11.sp)
    PaneSwatches(FEW, plate?.color.orEmpty()) { c -> set { it.copy(color = c) } }
    val now = plate ?: TextPlate()
    PaneAmount(s.prop(Prop.PADDING), now.pad, 0.0..80.0, "${now.pad.roundToInt()} px") { v -> set { it.copy(pad = v.roundToInt().toDouble()) } }
    PaneAmount(s.prop(Prop.CORNERS), now.round, 0.0..80.0, "${now.round.roundToInt()} px") { v -> set { it.copy(round = v.roundToInt().toDouble()) } }
    PaneAmount(s.opacity.replace('\n', ' '), now.alpha * 100, 0.0..100.0, "${(now.alpha * 100).roundToInt()}%") { v -> set { it.copy(alpha = v.roundToInt() / 100.0) } }
}

/** Kram `TX_FX` jaisa. */
private val EFFECTS: List<(TextItem) -> TextItem> = listOf(
    { it.bare(if (it.color == "gold") "#FFFFFF" else it.color) },
    { it.bare("#35E6FF").styled { l -> l.copy(shade = null, glow = TextGlow()) } },
    { TextRich.dress("gold", it) },
    { it.bare("#FFFFFF").styled { l -> l.copy(stroke = TextStroke(width = 14.0)) } },
    { TextRich.dress("comic", it) },
    { it.bare("#FFFFFF").styled { l -> l.copy(shade = null, glitch = true) } },
)
private val EFFECT_SETS = listOf((0..5).toList(), listOf(0, 1, 2), listOf(0, 3), listOf(0, 4, 5), listOf(0), listOf(0, 4))

@Composable
private fun EffectsTab(item: TextItem, change: ((TextItem) -> TextItem) -> Unit) {
    val s = LocalEditorLabels.current
    var group by remember { mutableStateOf(0) }
    val look = item.style
    SheetChips(s.prop(Prop.TX_FX_GROUPS).split(','), group) { group = it }
    val names = s.prop(Prop.TX_FX).split(',')
    val shown = EFFECT_SETS[group]
    PaneTiles(shown.size, 3) { k, m ->
        val i = shown[k]
        val make = EFFECTS[i]
        val dressed = make(item)
        val on = i != 0 && dressed.color == item.color && dressed.style.write() == look.write()
        PaneTile(names[i], on, { change { make(it) } }, m) {
            if (i == 0) Text("⬚", color = Mo.Text, fontSize = 20.sp)
            else Sample(dressed.copy(text = "Aa", size = 200), Modifier.fillMaxSize())
        }
    }
    val glow = look.glow?.size ?: 0.0
    PaneAmount(s.prop(Prop.TX_GLOW_POWER), glow, 0.0..100.0, "${glow.roundToInt()}%") { v -> change { t -> t.styled { it.copy(glow = if (v < 1) null else (it.glow ?: TextGlow()).copy(size = v.roundToInt().toDouble())) } } }
    val edge = look.stroke?.width ?: 0.0
    PaneAmount(s.prop(Prop.TX_OUTLINE), edge, 0.0..30.0, "${edge.roundToInt()} px") { v -> change { t -> t.styled { it.copy(stroke = if (v < .5) null else (it.stroke ?: TextStroke()).copy(width = v.roundToInt().toDouble())) } } }
    PaneAmount(s.prop(Prop.TX_ARC), look.arc, -TextRich.MAX_ARC..TextRich.MAX_ARC, "${look.arc.roundToInt()}°") { v -> change { t -> t.styled { it.copy(arc = if (kotlin.math.abs(v) < 6) 0.0 else v.roundToInt().toDouble()) } } }
    Text(s.prop(Prop.TX_FX_COLOR), Modifier.padding(horizontal = 14.dp, vertical = 2.dp), color = Mo.Sub, fontSize = 11.sp)
    PaneSwatches(FEW, look.glow?.color ?: look.stroke?.color.orEmpty()) { c ->
        change { t -> t.styled { l -> if (l.glow != null) l.copy(glow = l.glow.copy(color = c)) else l.copy(stroke = (l.stroke ?: TextStroke()).copy(color = c)) } }
    }
}

/** Kram `TX_SHADOWS` jaisa. */
private val SHADOWS = listOf(null, TextShade(), TextShade(blur = 0.0, far = 10.0, alpha = 1.0), TextShade("#FF2D87", 40.0, 0.0, 90.0, 1.0), TextShade(blur = 6.0, far = 24.0, angle = 45.0))

@Composable
private fun ShadowTab(item: TextItem, change: ((TextItem) -> TextItem) -> Unit) {
    val s = LocalEditorLabels.current
    val shade = item.style.shade
    Text(s.prop(Prop.TX_PRESETS), Modifier.padding(horizontal = 14.dp, vertical = 6.dp), color = Mo.Sub, fontSize = 11.sp)
    val names = s.prop(Prop.TX_SHADOWS).split(',')
    PaneTiles(SHADOWS.size, 5) { i, m ->
        PaneTile(names[i], shade == SHADOWS[i], { change { t -> t.styled { it.copy(shade = SHADOWS[i]) } } }, m) {
            Sample(TextItem("Aa", "#FFFFFF", size = 220, look = TextLook(shade = SHADOWS[i]).write()), Modifier.fillMaxSize())
        }
    }
    fun set(next: (TextShade) -> TextShade) = change { t -> t.styled { it.copy(shade = next(it.shade ?: TextShade())) } }
    Text(s.prop(Prop.TX_SHADOW_COLOR), Modifier.padding(horizontal = 14.dp, vertical = 2.dp), color = Mo.Sub, fontSize = 11.sp)
    PaneSwatches(SHADES, shade?.color.orEmpty()) { c -> set { it.copy(color = c) } }
    val now = shade ?: TextShade(alpha = 0.0)
    PaneAmount(s.opacity.replace('\n', ' '), now.alpha * 100, 0.0..100.0, "${(now.alpha * 100).roundToInt()}%") { v -> set { it.copy(alpha = v.roundToInt() / 100.0) } }
    PaneAmount(s.prop(Prop.BLUR), now.blur, 0.0..60.0, "${now.blur.roundToInt()} px") { v -> set { it.copy(blur = v.roundToInt().toDouble()) } }
    PaneAmount(s.prop(Prop.DISTANCE), now.far, 0.0..60.0, "${now.far.roundToInt()} px") { v -> set { it.copy(far = v.roundToInt().toDouble()) } }
    PaneAmount(s.prop(Prop.ANGLE), now.angle, 0.0..360.0, "${now.angle.roundToInt()}°") { v -> set { it.copy(angle = v.roundToInt().toDouble()) } }
}

/** Likhne ka khana. `fresh` = abhi tak apna matn nahi likha (dabate hi poora chun jaye). */
@Composable
private fun Words(line: Int, item: TextItem, fresh: Boolean, change: ((TextItem) -> TextItem) -> Unit) {
    val s = LocalEditorLabels.current
    var field by remember(line) { mutableStateOf(TextFieldValue(item.text, TextRange(item.text.length))) }
    if (field.text != item.text) field = TextFieldValue(item.text, TextRange(item.text.length))
    var all by remember { mutableStateOf(false) }   // focus milte hi chunna (dabane ki jagah ke baad)
    if (all) { all = false; field = field.copy(selection = TextRange(0, field.text.length)) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp).clip(RoundedCornerShape(10.dp)).border(1.dp, Line, RoundedCornerShape(10.dp)).padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicTextField(field, { next -> val typed = next.text != field.text; field = next; if (typed) change { it.copy(text = next.text) } },
            Modifier.weight(1f).padding(vertical = 10.dp).onFocusChanged { if (it.isFocused && fresh) all = true }, maxLines = 2,
            textStyle = TextStyle(Mo.Text, 14.sp, lineHeight = 19.sp), cursorBrush = SolidColor(Cyan),
            decorationBox = { inner -> Box { if (field.text.isEmpty()) Text(s.prop(Prop.TX_HINT), color = Mo.Dim, fontSize = 14.sp); inner() } })
        Box(Modifier.size(32.dp).clip(CircleShape).clickable { change { it.copy(text = "") } }, contentAlignment = Alignment.Center) { Text("✕", color = Mo.Sub, fontSize = 13.sp) }
    }
}

@Composable
private fun RoundKey(mark: String, back: Color, ink: Color, onClick: () -> Unit) =
    Box(Modifier.size(34.dp).clip(CircleShape).background(back).clickable(onClick = onClick), contentAlignment = Alignment.Center) { Text(mark, color = ink, fontSize = 15.sp, fontWeight = FontWeight.Bold) }

@Composable
internal fun PhoneAddTextSheet(line: Int, item: TextItem, fresh: Boolean, change: ((TextItem) -> TextItem) -> Unit, soon: () -> Unit, onCancel: () -> Unit, onDone: () -> Unit) {
    RegisterDismiss(onDone)
    val s = LocalEditorLabels.current
    var tab by remember { mutableStateOf(1) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).background(Mo.Surface).pointerInput(Unit) { }) {
        Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp).size(36.dp, 4.dp).clip(RoundedCornerShape(2.dp)).background(Mo.Dim))
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 12.dp, top = 4.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CloseCircle(onCancel)
            Text(s.prop(Prop.TX_ADD), Modifier.weight(1f), color = Mo.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            RoundKey("✓", Mo.Pick, Color.Black, onDone)
        }
        Words(line, item, fresh, change)
        PaneTabs(s.prop(Prop.TX_TABS).split(','), tab, spread = false) { tab = it }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = .07f)))
        key(tab) {
            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 10.dp)) {
                when (tab) {
                    0 -> FontTab(item, change, soon)
                    1 -> StyleTab(item, change)
                    2 -> ColorTab(item, change)
                    3 -> MotionTab(item, change)
                    4 -> BubbleTab(item, change)
                    5 -> EffectsTab(item, change)
                    else -> ShadowTab(item, change)
                }
            }
        }
    }
}

/** Titles sheet: tayyar namune, font, rang aur harkat. `onTemplate` = namuna aur uske shabd. */
@Composable
internal fun PhoneTitlesSheet(
    item: TextItem, all: Boolean, onAll: (Boolean) -> Unit, change: ((TextItem) -> TextItem) -> Unit, onTemplate: (TitleStyle, List<String>) -> Unit,
    onAdd: () -> Unit, onReset: () -> Unit, soon: () -> Unit, onCancel: () -> Unit, onDone: () -> Unit,
) {
    val s = LocalEditorLabels.current
    var tab by remember { mutableStateOf(0) }
    var part by remember { mutableStateOf(0) }
    val look = item.style
    ToolSheet(s.titles, onCancel, onDone, toggle = s.applyAll, on = all, onToggle = onAll) {
        PaneTabs(s.prop(Prop.TX_TITLE_TABS).split(','), tab, spread = true) { tab = it }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = .07f)))
        key(tab) {
            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 6.dp)) {
                when (tab) {
                    0 -> {
                        // sticker wale namune Sticker tool me hain
                        val titles = TitleStyles.TITLES
                        val templates = TitleStyles.TEMPLATES
                        val names = s.shelf(Shelf.T_BOLD, titles.size) + s.shelf(Shelf.M_NEON, templates.size)
                        val styles = (titles + templates)
                        val lines = mapOf("pair" to Shelf.L_PAIR, "chapter" to Shelf.L_CHAPTER, "outro" to Shelf.L_OUTRO, "myvlog" to Shelf.L_VLOG, "offer" to Shelf.L_OFFER)
                        val shown = styles.indices.filter { styles[it].lines.isNotEmpty() }
                        PaneTiles(shown.size, 3) { k, m ->
                            val i = shown[k]
                            val style = styles[i]
                            val words = lines[style.id]?.let { s.shelf(it).split('/') } ?: listOf(names[i])
                            PaneTile(names[i], false, { onTemplate(style, words) }, m) { Sample(style.lines.first().copy(text = words.first(), size = 130), Modifier.fillMaxSize()) }
                        }
                    }
                    1 -> FontTab(item, change, soon)
                    2 -> {
                        SheetChips(s.prop(Prop.TX_STYLE_PARTS).split(','), part) { part = it }
                        val now = when (part) { 0 -> item.color; 1 -> look.stroke?.color; 2 -> look.shade?.color; else -> look.plate?.color }.orEmpty()
                        PaneSwatches(if (part == 2) SHADES else FEW, now) { c ->
                            when (part) {
                                0 -> change { it.copy(color = c, look = it.style.copy(second = "").write()) }
                                1 -> change { t -> t.styled { it.copy(stroke = (it.stroke ?: TextStroke()).copy(color = c)) } }
                                2 -> change { t -> t.styled { it.copy(shade = (it.shade ?: TextShade()).copy(color = c)) } }
                                else -> change { t -> t.styled { it.copy(plate = (it.plate ?: TextPlate(alpha = 1.0)).copy(color = c)) } }
                            }
                        }
                        val edge = look.stroke?.width ?: 0.0
                        PaneAmount(s.prop(Prop.TX_OUTLINE), edge, 0.0..30.0, "${edge.roundToInt()} px") { v -> change { t -> t.styled { it.copy(stroke = if (v < .5) null else (it.stroke ?: TextStroke()).copy(width = v.roundToInt().toDouble())) } } }
                        val dark = look.shade?.alpha ?: 0.0
                        PaneAmount(s.prop(Prop.SHADOW), dark * 100, 0.0..100.0, "${(dark * 100).roundToInt()}%") { v -> change { t -> t.styled { it.copy(shade = if (v < 1) null else (it.shade ?: TextShade()).copy(alpha = v.roundToInt() / 100.0)) } } }
                    }
                    else -> MotionTab(item, change)
                }
            }
        }
        if (tab < 3) PaneAmount(s.prop(Prop.TX_SIZE), item.size / 3.0, 12.0..100.0, "${(item.size / 3.0).roundToInt()} pt") { v -> change { it.copy(size = (v * 3).roundToInt()) } }
        BottomRow {
            SheetPill("＋ " + s.prop(Prop.TX_ADD), onAdd)
            Spacer(Modifier.weight(1f))
            SheetPill("↺  " + s.reset, onReset)
        }
    }
}

/** Preview me frame kahan hai (beech me, `shape` = chaudai / unchai). */
private fun fitted(area: Size, shape: Float): Size = if (area.width / area.height > shape) Size(area.height * shape, area.height) else Size(area.width, area.width / shape)

/**
 * Preview par text ka neela dabba: andar khincho = jagah, kone = aakaar, upar ka gola = ghumav, do ungli = dono.
 * `onChange` ko khinchav shuru ke haal se poora badlav milta hai (frame ke hisse me, guna, degree).
 */
@Composable
internal fun TextHandles(
    texts: List<TextItem>, line: Int, format: String, outer: Float, modifier: Modifier,
    onStart: (Int) -> Unit, onChange: (Double, Double, Double, Double) -> Unit, onOutside: () -> Unit,
) {
    val ratio = if (format == "16:9") 16f / 9f else 9f / 16f
    val wide = TextRich.wide(format)
    BoxWithConstraints(modifier) {
        val density = androidx.compose.ui.platform.LocalDensity.current
        val area = with(density) { Size(maxWidth.toPx(), maxHeight.toPx()) }
        val frame = fitted(fitted(area, outer), ratio)
        val corner = Offset((area.width - frame.width) / 2, (area.height - frame.height) / 2)
        val middles = TextRich.middles(texts, format)
        /** Har text ka (beech, naap); khali line ka dabba nahi. */
        val boxes = texts.mapIndexed { k, t ->
            if (t.text.isBlank()) null else key(k) {
                val shape = rememberTextShape(t, wide, frame.width / wide.toFloat())
                val grow = shape.pad + with(density) { 6.dp.toPx() }
                Offset(corner.x + (t.style.x ?: .5).toFloat() * frame.width, corner.y + middles[k].toFloat() * frame.height) to Size(shape.width + 2 * grow, shape.height + 2 * grow)
            }
        }
        val shown by rememberUpdatedState(boxes)
        val looks by rememberUpdatedState(texts)
        val picked by rememberUpdatedState(line)
        val start by rememberUpdatedState(onStart)
        val changed by rememberUpdatedState(onChange)
        val outside by rememberUpdatedState(onOutside)
        val span by rememberUpdatedState(frame)
        /** `at` ko dabbe ke seedhe roop me (ghumav hata kar), beech se. */
        fun local(at: Offset, k: Int): Offset {
            val d = at - (shown.getOrNull(k)?.first ?: at)
            val a = -(looks.getOrNull(k)?.style?.turn ?: 0.0) * PI / 180
            return Offset((d.x * cos(a) - d.y * sin(a)).toFloat(), (d.x * sin(a) + d.y * cos(a)).toFloat())
        }
        fun turner(size: Size, gap: Float) = Offset(size.width / 2, -size.height / 2 - gap)
        Canvas(Modifier.fillMaxSize().pointerInput(Unit) {
            val reach = 18.dp.toPx(); val gap = 14.dp.toPx()
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var mode = 0   // 1 = jagah, 2 = aakaar, 3 = ghumav
                var target = -1
                shown.getOrNull(picked)?.let { (_, size) ->
                    val p = local(down.position, picked)
                    mode = if ((p - turner(size, gap)).getDistance() < reach) 3
                        else if ((Offset(abs(p.x), abs(p.y)) - Offset(size.width / 2, size.height / 2)).getDistance() < reach) 2 else 0
                    if (mode != 0) target = picked
                }
                if (mode == 0) (listOf(picked) + shown.indices.reversed()).firstOrNull { k ->
                    val size = shown.getOrNull(k)?.second ?: return@firstOrNull false
                    val p = local(down.position, k)
                    abs(p.x) <= size.width / 2 && abs(p.y) <= size.height / 2
                }?.let { mode = 1; target = it }
                if (mode == 0) {
                    // bahar sirf dabaya (khincha nahi) to sheet band
                    var moved = false
                    do { val e = awaitPointerEvent(); moved = moved || e.changes.any { (it.position - down.position).getDistance() > viewConfiguration.touchSlop }; e.changes.forEach { it.consume() } }
                    while (e.changes.any { it.pressed })
                    if (!moved) outside()
                    return@awaitEachGesture
                }
                down.consume()
                start(target)
                val centre = shown[target]!!.first
                var dx = 0.0; var dy = 0.0; var grow = 1.0; var turn = 0.0
                var last = down.position
                var live = false
                while (true) {
                    val event = awaitPointerEvent()
                    val touching = event.changes.filter { it.pressed }
                    if (touching.isEmpty()) break
                    if (touching.size > 1) {
                        grow *= event.calculateZoom(); turn += event.calculateRotation(); live = true
                        last = Offset.Unspecified
                    } else {
                        val now = touching[0].position
                        if (last == Offset.Unspecified) last = now
                        live = live || (now - down.position).getDistance() > viewConfiguration.touchSlop
                        if (live) {
                            when (mode) {
                                1 -> { dx += (now.x - last.x) / span.width; dy += (now.y - last.y) / span.height }
                                2 -> grow *= ((now - centre).getDistance() / maxOf(1f, (last - centre).getDistance()))
                                else -> turn += (atan2(now.y - centre.y, now.x - centre.x) - atan2(last.y - centre.y, last.x - centre.x)) * 180 / PI
                            }
                            last = now
                        }
                    }
                    event.changes.forEach { it.consume() }
                    if (live) changed(dx, dy, grow, turn)
                }
            }
        }) {
            val (centre, size) = boxes.getOrNull(line) ?: return@Canvas
            rotate((texts[line].style.turn).toFloat(), centre) {
                val at = Offset(centre.x - size.width / 2, centre.y - size.height / 2)
                drawRect(Cyan, at, size, style = Stroke(1.5.dp.toPx()))
                for (x in listOf(0f, size.width)) for (y in listOf(0f, size.height)) { drawCircle(Cyan, 6.dp.toPx(), at + Offset(x, y)); drawCircle(Color.White, 3.dp.toPx(), at + Offset(x, y)) }
                val knob = centre + turner(size, 14.dp.toPx())
                drawCircle(Color.White, 9.dp.toPx(), knob)
                drawArc(Color.Black, -60f, 290f, false, knob - Offset(5.dp.toPx(), 5.dp.toPx()), Size(10.dp.toPx(), 10.dp.toPx()), style = Stroke(1.5.dp.toPx()))
            }
        }
    }
}
