package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.inspector.*
import kotlin.math.roundToInt

private const val BACK_RESET = 4
private val STILLS = setOf("jpg", "jpeg", "png", "webp", "bmp", "heic")
private val LEVELS = listOf(0, 25, 50, 75, 100)
/** `BK_GROUPS` ke hisaab se `CanvasBack.TEXTURES` ke number. */
private val PATTERNS = listOf((0..5).toList(), listOf(3, 5), listOf(0, 2), listOf(2, 4), listOf(1))

/** Phone ka Background (design M76–M93): rang, dhundhla, pattern, tasveer, reset. Poore project ka ek hi background. */
@Composable
internal fun PhoneBackSheet(desk: ProDesk, link: ProLink) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    val timeline = link.history.present
    val back = CanvasBack.parse(timeline.canvas)
    fun set(canvas: String) = now.commit(desk, now.history.present.copy(canvas = canvas))
    PaneSheet(s.prop(Prop.BACK_TITLE), listOf(Icon.Palette, Icon.Backdrop, Icon.Pattern, Icon.Picture, Icon.Loop), s.prop(Prop.BK_TABS).split(','), desk.tab, { i ->
        desk.dropping = false; desk.custom = false
        // Reset: dabate hi hatta hai; "Restore" se wapas
        if (i == BACK_RESET && desk.tab != i && now.history.present.canvas.isNotEmpty()) now.step(desk, now.history.present.copy(canvas = ""))
        desk.tab = i
    }, { now.cancel(desk) }, { desk.close() }) {
        if (back != null && desk.tab != BACK_RESET) Hidden(desk, link)
        when (desk.tab) {
            0 -> if (desk.custom) ColorPage(desk, link, back, ::set) else ColorPane(desk, link, back, ::set)
            1 -> BlurPane(link, back, ::set)
            2 -> PatternPane(link, back, ::set)
            3 -> ImagePane(link, back, ::set)
            else -> PaneMessage(s.prop(Prop.BK_RESET), s.prop(Prop.BK_RESET_SUB)) {
                if (desk.steps.isNotEmpty()) PaneYellow("↺  " + s.prop(Prop.BK_RESTORE)) { if (now.back(desk)) desk.tab = 0 }
            }
        }
        if (desk.tab != BACK_RESET) PaneHead(s.prop(Prop.BK_ALL_SUB))
    }
}

/** Video poora frame dhak raha ho to background dikhega hi nahi: bata do aur "Fit" ka button do. */
@Composable
private fun Hidden(desk: ProDesk, link: ProLink) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    val scope = rememberCoroutineScope()
    val clip = link.history.present.clips.getOrNull(link.clip) ?: return
    if (clip.zoom < 1.0 || clip.place.isNotEmpty() || clip.keys.isNotEmpty() || clip.crop != null) return
    PaneCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(s.prop(Prop.BK_HIDDEN), Modifier.weight(1f), color = Mo.Sub, fontSize = 11.sp, lineHeight = 14.sp)
            PaneYellow(s.prop(Prop.BK_SHOW)) { scope.launch { now.fit(desk, true) { _, _ -> true } } }
        }
    }
}

@Composable
private fun ColorPane(desk: ProDesk, link: ProLink, back: CanvasBack?, set: (String) -> Unit) {
    val s = LocalEditorLabels.current
    fun pick(hex: String) { set(CanvasBack.color(hex, back?.opacity ?: 100)); rememberColor(link.host, hex) }
    PaneHead(s.prop(Prop.SOLID_COLORS))
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        // rangin chakra: apna rang
        Box(Modifier.size(30.dp).clip(CircleShape).background(Brush.sweepGradient(HUE_RAIL)).clickable { desk.custom = true })
        (recentColors(link.host).take(3) + CanvasBack.COLORS).distinct().forEach { c -> PaneSwatch(inkOf(c), c.equals(back?.base, true)) { pick(c) } }
    }
    val names = s.prop(Prop.G_SUNSET, CanvasBack.GRADIENTS.size)
    PaneHead(s.prop(Prop.GRADIENT_PRESETS))
    PaneTiles(CanvasBack.GRADIENTS.size, 3) { i, m ->
        val g = CanvasBack.GRADIENTS[i]
        val on = back?.gradient?.let { it.from == g.from && it.to == g.to } == true
        PaneTile(names[i], on, { set(CanvasBack.gradient(g)) }, m, height = 54.dp) { Canvas(Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp))) { drawRect(gradientBrush(g, size)) } }
    }
    back?.gradient?.let { g -> SheetAmount(s.prop(Prop.BG_ANGLE), "${g.angle}°", g.angle / 359f, { v -> set(CanvasBack.gradient(g.copy(angle = (v * 359).roundToInt()))) }) }
    back?.base?.let { base -> Strength(s.prop(Prop.OPACITY_BACK), back.opacity, 100) { set(CanvasBack.color(base, it)) } }
}

/** 0..`top` ka % slider. */
@Composable
private fun Strength(name: String, value: Int, top: Int, onChange: (Int) -> Unit) = SheetAmount(name, "$value%", value / top.toFloat(), { onChange((it * top).roundToInt()) })

/** Apna rang: chaukor, rang ki patti, hex, dropper. */
@Composable
private fun ColorPage(desk: ProDesk, link: ProLink, back: CanvasBack?, set: (String) -> Unit) {
    val s = LocalEditorLabels.current
    val hex = back?.base ?: "#0D9488"
    val opacity = back?.opacity ?: 100
    org.droidhubworld.timeline.preview.PanelBackHandler(true) { desk.custom = false; desk.dropping = false }
    var hsv by remember { mutableStateOf(hsvOf(hex)) }
    // bahar se badla (hex, dropper): surmai rang par hue yaad rehta hai
    if (hexOf(Color.hsv(hsv.first, hsv.second, hsv.third)) != hex) hsv = hsvOf(hex)
    fun put(h: Float, a: Float, v: Float) { hsv = Triple(h, a, v); set(CanvasBack.color(hexOf(Color.hsv(h, a, v)), opacity)) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PaneIcon(Icon.Back) { desk.custom = false; desk.dropping = false }
        PaneChip(s.prop(Prop.BK_DROPPER), desk.dropping, Modifier.weight(1f)) { if (desk.dropping) rememberColor(link.host, hex); desk.dropping = !desk.dropping }
        PaneHex(hex) { set(CanvasBack.color(it, opacity)); rememberColor(link.host, it) }
        Spacer(Modifier.width(4.dp))
    }
    if (desk.dropping) PaneHead(s.prop(Prop.PHONE_PICK_HINT))
    ColorSquare(hsv, Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(88.dp).clip(RoundedCornerShape(10.dp)), {}) { a, v -> put(hsv.first, a, v) }
    Rail(hsv.first / 360, Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), rail = HUE_RAIL, onBegin = {}, onEnd = { rememberColor(link.host, hexOf(Color.hsv(hsv.first, hsv.second, hsv.third))) }) { v -> put(minOf(359.9f, v * 360), hsv.second, hsv.third) }
    Strength(s.prop(Prop.OPACITY_BACK), opacity, 100) { set(CanvasBack.color(hex, it)) }
    PaneHead(s.prop(Prop.BK_PRESETS))
    PaneSwatches((recentColors(link.host) + CanvasBack.COLORS).distinct(), hex) { set(CanvasBack.color(it, opacity)) }
}

@Composable
private fun BlurPane(link: ProLink, back: CanvasBack?, set: (String) -> Unit) {
    val s = LocalEditorLabels.current
    val names = s.prop(Prop.BK_LEVELS).split(',')
    val picture = still(link)
    val now = back?.blur ?: 0
    fun to(percent: Int) = set(if (percent == 0) "" else CanvasBack.blur(percent))
    PaneTiles(LEVELS.size, 5) { i, m ->
        PaneTile(names[i], LEVELS[i] == now && (i > 0 || back == null), { to(LEVELS[i]) }, m, height = 76.dp) {
            if (i == 0) EdIcon(Icon.Minus, 20.dp, Mo.Text)
            else {
                if (picture != null) Image(picture, null, Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp)).blur((i * 2).dp), contentScale = ContentScale.Crop)
                Text("${LEVELS[i]}%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
    Strength(s.prop(Prop.BK_INTENSITY), now, 100, ::to)
}

/** Playhead wali clip ki ruki hui tasveer. */
@Composable
private fun still(link: ProLink): ImageBitmap? {
    val clip = link.history.present.clips.getOrNull(link.clip) ?: return null
    val path = remember(clip.source) { link.host.resolve(link.history.present, clip.source) }
    return rememberFrame(link.host, path, clip.start)
}

@Composable
private fun PatternPane(link: ProLink, back: CanvasBack?, set: (String) -> Unit) {
    val s = LocalEditorLabels.current
    var group by remember { mutableStateOf(0) }
    val names = s.prop(Prop.T_STUDIO, CanvasBack.TEXTURES.size)
    SheetChips(s.prop(Prop.BK_GROUPS).split(','), group) { group = it }
    val shown = PATTERNS[group]
    PaneTiles(shown.size, 4) { k, m ->
        val id = CanvasBack.TEXTURES[shown[k]]
        PaneTile(names[shown[k]], back?.texture == id, { set(CanvasBack.texture(id)) }, m, height = 76.dp) { key(id) { Photo(rememberPicture(link.host, CanvasBack.texture(id))) } }
    }
}

@Composable
private fun Photo(picture: ImageBitmap?) { if (picture != null) Image(picture, null, Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp)), contentScale = ContentScale.Crop) }

@Composable
private fun ImagePane(link: ProLink, back: CanvasBack?, set: (String) -> Unit) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    val scope = rememberCoroutineScope()
    var picker by remember { mutableStateOf(false) }
    val timeline = link.history.present
    fun use(source: String) = set(CanvasBack.image(source))
    if (picker) link.host.Picker(MediaKind.IMAGE, timeline, { picker = false; use(it) }, { picker = false })
    Row(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
        PaneYellow("＋  " + s.prop(Prop.UPLOAD_IMAGE)) { scope.launch { val picked = now.host.pickImages(now.history.present); if (picked == null) picker = true else picked.firstOrNull()?.let(::use) } }
    }
    val own = (listOfNotNull(back?.image) + timeline.clips.map { it.source } + timeline.overlays.map { it.source }).filter { !Stickers.isSticker(it) && it.substringAfterLast('.').lowercase() in STILLS }.distinct().take(8)
    if (own.isNotEmpty()) {
        PaneHead(s.prop(Prop.BK_FROM_PROJECT))
        PaneTiles(own.size, 4) { i, m -> key(own[i]) { PaneTile(fileTitle(own[i]), own[i] == back?.image, { use(own[i]) }, m, height = 76.dp) { Photo(rememberPicture(link.host, link.host.resolve(timeline, own[i]))) } } }
    }
    val source = back?.image ?: return
    fun change(fit: Boolean = back.fit, blur: Int = back.imageBlur, bright: Int = back.brightness) = set(CanvasBack.image(source, fit, blur, bright))
    PaneHead(s.prop(Prop.IMAGE_SETTINGS))
    PaneSegments(listOf(s.prop(Prop.BG_FILL), s.prop(Prop.BG_FIT)), if (back.fit) 1 else 0) { change(fit = it == 1) }
    Strength(s.prop(Prop.BLUR_TAB), back.imageBlur, 100) { change(blur = it) }
    Strength(s.prop(Prop.BG_BRIGHTNESS), back.brightness, 200) { change(bright = it) }
}

/* ------------------------------------------------------------------------------------------------- Ratio */

/** Frame me poori dikhti clip (Fit). */
private fun small(c: Clip) = c.zoom < 1.0 && c.place.isEmpty()
private val RATIO_CARDS = listOf("", "9:16", "1:1", "16:9", "4:5", "4:3", "21:9", "5:4")

/** Phone ka Ratio (design M94–M97): aakaar, aur video usme kaise baithe. */
@Composable
internal fun PhoneRatioSheet(desk: ProDesk, link: ProLink) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    val scope = rememberCoroutineScope()
    val timeline = link.history.present
    val export = ExportSettings.parse(timeline.export)
    var all by remember { mutableStateOf(true) }
    ToolSheet(s.prop(Prop.RT_TITLE), { now.cancel(desk) }, { desk.close() }) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
            val names = s.prop(Prop.RT_NAMES).split(',')
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RATIO_CARDS.forEachIndexed { i, ratio ->
                    val on = export.ratio == ratio
                    Column(Modifier.width(70.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        val shape = RoundedCornerShape(10.dp)
                        Box(Modifier.size(62.dp).clip(shape).background(PaneFill).border(if (on) 2.dp else 1.dp, if (on) Mo.Pick else PaneEdge, shape).clickable {
                            val t = now.history.present
                            val next = ExportSettings.parse(t.export).copy(ratio = ratio)
                            scope.launch {
                                // "Original" = pehle video jaisa
                                val shaped = t.copy(export = next.encode(), format = if (ratio.isEmpty()) ratioFor(now.host, t, ExportSettings.ORIGINAL) ?: t.format else next.stage(t.format))
                                // frame khade se leta hua: poori dikhne wali clips naye frame me fir se baithein
                                if (shaped.format != t.format && t.clips.any(::small)) now.fit(desk, true, shaped) { _, c -> small(c) } else now.commit(desk, shaped)
                            }
                        }, contentAlignment = Alignment.Center) {
                            val (a, b) = ratio.ifEmpty { timeline.format }.split(':').map { it.toFloat() }
                            val k = 30f / maxOf(a, b)
                            Box(Modifier.size((a * k).dp, (b * k).dp).border(1.5.dp, if (on) Mo.Pick else Mo.Text, RoundedCornerShape(3.dp)))
                        }
                        Text(ratio.ifEmpty { names[0] }, Modifier.padding(top = 4.dp), color = if (on) Mo.Pick else Mo.Text, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        if (ratio.isNotEmpty()) Text(names.getOrElse(i) { "" }, color = Mo.Sub, fontSize = 10.sp, lineHeight = 12.sp, maxLines = 2, textAlign = TextAlign.Center)
                    }
                }
            }
            PaneToggle(s.prop(Prop.PRO_FOLLOW_FACE), s.prop(Prop.FOLLOW_SUB), timeline.clips.getOrNull(link.clip)?.let { Follow.of(it).isNotEmpty() } == true) { now.jobs?.follow(now.clip) }
            PaneHead(s.prop(Prop.RT_FIT))
            val zoom = timeline.clips.getOrNull(link.clip)?.zoom ?: 1.0
            PaneSegments(s.prop(Prop.RT_FITS).split(','), if (desk.fit ?: (zoom < 1.0)) 0 else 1) { i -> scope.launch { now.history.present.let { t -> now.fit(desk, i == 0, t.copy(format = ExportSettings.parse(t.export).stage(t.format))) { k, _ -> all || k == now.clip } } } }
            Spacer(Modifier.height(4.dp))
            PaneToggle(s.prop(Prop.BK_ALL), s.prop(Prop.RT_ALL_SUB), all) { all = !all }
        }
    }
}
