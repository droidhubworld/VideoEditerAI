package org.droidhubworld.timeline.ui.mobile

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import kotlin.math.roundToInt

/*
 * Phone ke Overlay aur Sticker (design M23–M49): ek sheet, neeche chhe tool ki patti.
 * Sara haal yahin, taaki `EditorCore` me ek hi cheez rahe (wo function pehle hi bahut bada hai).
 */

internal const val LAYER_OVERLAY = 1
internal const val LAYER_STICKER = 2

/** Tab: overlay me 0 = main (jodna), 1..6 patti wale tool; sticker me 0..5 patti wale. */
internal const val OV_CHROMA = 1
internal const val OV_BLEND = 2
internal const val OV_MASK = 3
internal const val OV_OPACITY = 4
internal const val OV_REPLACE = 5
internal const val OV_TRANSFORM = 6
internal const val ST_ADD = 0
internal const val ST_ANIMATION = 1
internal const val ST_OPACITY = 2
internal const val ST_TRANSFORM = 3
private const val ST_DUPLICATE = 4
private const val ST_DELETE = 5

/** `open`: LAYER_OVERLAY ya LAYER_STICKER. */
internal class LayerDesk : SheetDesk() {
    fun show(kind: Int, history: History, at: Int) = begin(kind, history, at)
    /** Preview par mask ki rekhayein chahiye? */
    val masking get() = open == LAYER_OVERLAY && tab == OV_MASK
}

/** Sheet ko editor se jo chahiye. */
internal class LayerLink(
    val host: TimelineHost, override val history: History, override val onHistory: (History) -> Unit, val time: Double,
    val at: Int, val onOverlay: (Int) -> Unit, val onSeek: (Double) -> Unit,
    /** Phone se video / photo: -1 = naya, warna kis overlay ko badalna. */
    val addFile: (Int) -> Unit,
    /** Rang preview se chunne wali poori screen. */
    val eyedropper: () -> Unit,
    /** Animation ki poori grid. */
    val moreAnimations: () -> Unit,
    val replay: (Double, Double) -> Unit,
    val soon: () -> Unit,
) : SheetLink

/** Jis par sheet kaam kare: chuni hui (sahi kism ki), warna sabse upar wali usi kism ki. */
internal fun layerAt(timeline: Timeline, at: Int, sticker: Boolean): Int =
    if (timeline.overlays.getOrNull(at)?.let { Stickers.isSticker(it.source) == sticker } == true) at
    else timeline.overlays.indexOfLast { Stickers.isSticker(it.source) == sticker }

private fun percent(x: Double) = (x * 100).roundToInt()

@Composable
internal fun PhoneLayerSheet(desk: LayerDesk, link: LayerLink) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    val sticker = desk.open == LAYER_STICKER
    val timeline = link.history.present
    val index = layerAt(timeline, link.at, sticker)
    // jis par kaam ho raha hai wahi preview par chuni dikhe
    LaunchedEffect(index) { if (index >= 0 && index != now.at) now.onOverlay(index) }
    val layer = timeline.overlays.getOrNull(index)
    fun change(edit: (Overlay) -> Overlay) {
        val t = now.history.present
        val i = layerAt(t, now.at, sticker)
        val o = t.overlays.getOrNull(i) ?: return
        now.commit(desk, TimelineModel.setOverlay(t, i, edit(o)))
    }
    val names = s.prop(if (sticker) Prop.LY_ST_TABS else Prop.LY_OV_TABS).split(',')
    val picked = if (sticker) desk.tab else desk.tab - 1
    val title = if (sticker) s.stickers else s.overlay
    val icons = if (sticker) listOf(Icon.Sticker, Icon.Motion, Icon.Opacity, Icon.Crop, Icon.Copy, Icon.Trash)
        else listOf(Icon.NoBackground, Icon.Join, Icon.Mask, Icon.Opacity, Icon.Replace, Icon.Crop)
    fun tab(i: Int) {
        val tab = if (sticker) i else i + 1
        // Copy / Delete: dabate hi kaam; "Undo" se wapas
        if (sticker && (tab == ST_DUPLICATE || tab == ST_DELETE) && tab != desk.tab) {
            val t = now.history.present
            val k = layerAt(t, now.at, true)
            if (k >= 0) {
                if (tab == ST_DUPLICATE) { now.step(desk, TimelineModel.duplicateOverlay(t, k)); now.onOverlay(t.overlays.size) }
                else { now.step(desk, TimelineModel.deleteOverlay(t, k)); now.onOverlay(-1) }
            }
        }
        desk.tab = tab
    }
    PaneSheet(title, icons, names, picked, ::tab, { now.restore(desk) { t -> if (now.at >= t.overlays.size) now.onOverlay(-1) } }, { desk.close() }) {
        when {
            sticker && desk.tab == ST_ADD -> StickerAdd(desk, link, layer)
            sticker && desk.tab == ST_DELETE -> Deleted(desk, link)
            !sticker && desk.tab == 0 -> Layers(desk, link, index)
            layer == null -> PaneMessage(s.prop(if (sticker) Prop.LY_NEED_STICKER else Prop.LY_NEED_OVERLAY)) {
                PaneYellow("＋  " + s.prop(Prop.LY_ADD)) { desk.tab = if (sticker) ST_ADD else 0 }
            }
            sticker && desk.tab == ST_ANIMATION -> Animations(desk, link, layer, ::change)
            sticker && desk.tab == ST_DUPLICATE -> Duplicated(desk, link, index)
            sticker && desk.tab == ST_OPACITY || !sticker && desk.tab == OV_OPACITY -> OpacityPane(link, layer, ::change)
            sticker || desk.tab == OV_TRANSFORM -> TransformPane(link, layer, ::change)
            desk.tab == OV_CHROMA -> ChromaPane(link, layer, ::change)
            desk.tab == OV_BLEND -> BlendPane(link, layer, ::change)
            desk.tab == OV_MASK -> MaskPane(link, layer, ::change)
            else -> ReplacePane(desk, link, index, layer)
        }
    }
}

/* ------------------------------------------------------------------------------------------------- Overlay: main */

@Composable
private fun Layers(desk: LayerDesk, link: LayerLink, index: Int) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    val timeline = link.history.present
    PaneCard {
        Row(Modifier.fillMaxWidth().clickable { now.addFile(-1) }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            EdIcon(Icon.Pip, 22.dp, Mo.Text)
            Text(s.prop(Prop.LY_ADD_CARD), Modifier.weight(1f), color = Mo.Text, fontSize = 13.sp, maxLines = 2)
            PaneYellow("＋  " + s.prop(Prop.LY_ADD)) { now.addFile(-1) }
        }
    }
    val list = timeline.overlays.indices.filter { !Stickers.isSticker(timeline.overlays[it].source) }
    if (list.isNotEmpty()) {
        PaneHead("${s.prop(Prop.LY_LAYERS)} (${list.size})")
        list.forEach { i ->
            val o = timeline.overlays[i]
            LayerRow(link, o, fileName(o.source), i == index, { now.onOverlay(i); if (!o.shows(now.time)) now.onSeek(o.start) }) {
                if (o.isVideo) PaneIcon(if (o.volume > 0) Icon.Speaker else Icon.Mute) {
                    val t = now.history.present
                    val next = if (o.volume > 0) o.copy(preMute = o.volume, volume = 0.0) else o.copy(volume = if (o.preMute > 0) o.preMute else 1.0, preMute = 0.0)
                    now.commit(desk, TimelineModel.setOverlay(t, i, next))
                }
                PaneIcon(Icon.Trash) { val t = now.history.present; now.step(desk, TimelineModel.deleteOverlay(t, i)); now.onOverlay(-1) }
                PaneIcon(Icon.Replace) { now.onOverlay(i); desk.tab = OV_REPLACE }
            }
        }
    }
    val media = projectMedia(timeline)
    if (media.isNotEmpty()) {
        PaneHead(s.prop(Prop.LY_PROJECT))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            media.forEach { source ->
                MediaTile(link, source, false, null, Modifier.width(92.dp)) {
                    val t = now.history.present
                    val total = t.overlays.firstOrNull { it.source == source }?.total ?: 0.0
                    now.step(desk, TimelineModel.addOverlay(t, source, now.time, length = total))
                    now.onOverlay(t.overlays.size)
                }
            }
        }
    }
}

/** Is project me lagi video / photo (naya overlay ya badalne ke liye). */
private fun projectMedia(t: Timeline) =
    (t.clips.map { it.source } + t.overlays.map { it.source }).filter { it.isNotBlank() && !Stickers.isSticker(it) }.distinct().take(12)

@Composable
private fun MediaTile(link: LayerLink, source: String, on: Boolean, badge: String?, modifier: Modifier, onClick: () -> Unit) {
    val picture = rememberOverlayPicture(link.host, link.history.present, source)
    val shape = RoundedCornerShape(10.dp)
    Box(modifier.height(62.dp).clip(shape).background(PaneFill).border(if (on) 2.dp else 0.dp, if (on) Mo.Pick else Color.Transparent, shape).clickable(onClick = onClick)) {
        if (picture != null) Image(picture, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Text(badge ?: fileName(source), Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color.Black.copy(alpha = .55f)).padding(horizontal = 3.dp, vertical = 1.dp),
            color = if (on) Mo.Pick else Color.White, fontSize = 9.sp, lineHeight = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

@Composable
private fun LayerRow(link: LayerLink, o: Overlay, name: String, on: Boolean, onClick: () -> Unit, end: @Composable RowScope.() -> Unit) {
    val picture = rememberOverlayPicture(link.host, link.history.present, o.source, o.from)
    val shape = RoundedCornerShape(12.dp)
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 3.dp).clip(shape).background(PaneFill).border(if (on) 1.5.dp else 0.dp, if (on) Mo.Pick else Color.Transparent, shape)
        .clickable(onClick = onClick).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(Color.Black), contentAlignment = Alignment.Center) {
            if (picture != null) {
                if (Stickers.isSticker(o.source)) StickerImage(picture, 0, Modifier.fillMaxSize())
                else Image(picture, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(name, color = Mo.Text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(tenths(o.duration), color = Mo.Dim, fontSize = 11.sp, maxLines = 1)
        }
        end()
    }
}

/* ------------------------------------------------------------------------------------------------- Chroma, blend, mask */

@Composable
private fun ChromaPane(link: LayerLink, layer: Overlay, change: ((Overlay) -> Overlay) -> Unit) {
    val s = LocalEditorLabels.current
    val host = link.host
    val latest by rememberUpdatedState(change)
    val key = ChromaKey.parse(layer.chroma)
    val cut = layer.chroma == Cutout.MODE
    var progress by remember { mutableStateOf(-1) }   // -1 = kaam nahi chal raha
    var job by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    var first by remember { mutableStateOf(false) }
    fun toggle() {
        if (cut) return latest { it.copy(chroma = "") }
        val file = host.resolve(link.history.present, layer.source)
        if (file == null || !host.canMakeFiles) return link.soon()
        if (progress >= 0) return
        progress = 0
        job = scope.launch {
            try {
                first = host.cutoutDownload()
                val photo = Cutout.isPhoto(file)
                val done = host.cutout(file, if (photo) 0.0 else layer.from, if (photo) 0.0 else layer.duration * layer.speed) { progress = it }
                if (done == false) host.message(s.cutFailed)
                else { latest { it.copy(chroma = Cutout.MODE) }; if (done == null) host.message(s.cutOnExport) }
            } finally { progress = -1 }
        }
    }
    if (progress >= 0) BusyDialog(s.cuttingTitle, if (first) s.cuttingNote else "", progress) { job?.cancel() }

    PaneCard {
        Row(Modifier.fillMaxWidth().clickable(interactionSource = null, indication = null) { toggle() }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(s.prop(Prop.LY_AUTO), color = Mo.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                Text(s.prop(Prop.LY_AUTO_SUB), color = Mo.Sub, fontSize = 11.sp, maxLines = 2)
            }
            SheetPill(if (cut) "ON" else s.prop(Prop.AU_OFF), { toggle() }, on = cut)
        }
    }
    PaneHead(s.prop(Prop.LY_COLOR))
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).clip(CircleShape).background(PaneFill).clickable { link.eyedropper() }, contentAlignment = Alignment.Center) { androidx.compose.foundation.Canvas(Modifier.size(17.dp)) { dropperIcon() } }
        ColorDot(null, key == null && !cut) { latest { it.copy(chroma = "") } }
        listOf(0x00b140, 0x00ff00, 0x0047bb, 0xff0000).forEach { rgb ->
            ColorDot(rgb, key?.rgb == rgb) { latest { it.copy(chroma = (ChromaKey.parse(it.chroma)?.copy(rgb = rgb) ?: ChromaKey(rgb, 45, edgeBlur = 20)).encode()) } }
        }
    }
    Spacer(Modifier.height(6.dp))
    fun amount(edit: (ChromaKey) -> ChromaKey) = latest { o -> ChromaKey.parse(o.chroma)?.let { o.copy(chroma = edit(it).encode()) } ?: o }
    SheetAmount(s.prop(Prop.LY_STRENGTH), "${key?.intensity ?: 0}%", (key?.intensity ?: 0) / 100f, { v -> amount { it.copy(intensity = (v * 100).roundToInt()) } }, enabled = key != null)
    SheetAmount(s.prop(Prop.LY_SOFT), "${key?.edgeBlur ?: 0}%", (key?.edgeBlur ?: 0) / 100f, { v -> amount { it.copy(edgeBlur = (v * 100).roundToInt()) } }, enabled = key != null)
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)) { SheetPill(s.prop(Prop.LY_FINE), { link.eyedropper() }) }
}

@Composable
private fun ColorDot(rgb: Int?, on: Boolean, onClick: () -> Unit) =
    Box(Modifier.size(30.dp).clip(CircleShape).border(2.dp, if (on) Mo.Pick else Color.Transparent, CircleShape).clickable(onClick = onClick).padding(4.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize().clip(CircleShape).background(if (rgb == null) PaneFill else Color(0xFF000000 or rgb.toLong()))) {
            if (rgb == null) Text("⊘", Modifier.align(Alignment.Center), color = Mo.Sub, fontSize = 13.sp)
        }
    }

/** Neeche ki tasveer se kaise mile, aur kitna. */
private val BLEND_BACK = androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF1B3A6B), Color(0xFFE0A84A)))

@Composable
private fun BlendPane(link: LayerLink, layer: Overlay, change: ((Overlay) -> Overlay) -> Unit) {
    val s = LocalEditorLabels.current
    val picture = rememberOverlayPicture(link.host, link.history.present, layer.source, layer.from)
    PaneHead(s.prop(Prop.LY_BLEND_SUB))
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        s.prop(Prop.LY_BLENDS).split(',').forEachIndexed { i, name ->
            SheetTile(name, i == maxOf(0, Blend.IDS.indexOf(layer.blend)), { change { it.copy(blend = Blend.IDS[i]) } }, Modifier.width(66.dp), inside = false) {
                // namoona: rangeen parde par wahi tasveer, wahi blend
                if (picture != null) Canvas(Modifier.fillMaxSize().background(BLEND_BACK)) {
                    val k = maxOf(size.width / picture.width, size.height / picture.height)
                    val w = (picture.width * k).toInt(); val h = (picture.height * k).toInt()
                    drawPicture(picture, Stickers.isSticker(layer.source), 0, ((size.width - w) / 2).toInt(), ((size.height - h) / 2).toInt(), w, h, blend = blendOf(Blend.IDS[i]))
                }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    SheetAmount(s.opacity, "${percent(layer.opacity)}%", layer.opacity.toFloat(), { v -> change { it.copy(opacity = percent(v.toDouble()) / 100.0) } })
}

/** `Mask.SHAPES` ke kram me nahi: design wale pehle. 0 = koi nahi. */
private val SHAPE_ORDER = listOf("", "line", "mirror", "circle", "rectangle", "heart", "star", "rounded", "diamond", "triangle", "hexagon", "cross", "flower")

@Composable
private fun MaskPane(link: LayerLink, layer: Overlay, change: ((Overlay) -> Overlay) -> Unit) {
    val s = LocalEditorLabels.current
    val local = (link.time - layer.start).coerceIn(0.0, layer.duration)
    val mask = MaskKeys.at(layer.mask, local)
    val names = s.maskNames.split(',')
    PaneHead(s.prop(Prop.LY_SHAPE))
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SHAPE_ORDER.forEach { shape ->
            val on = (mask?.shape ?: "") == shape
            SheetTile(names.getOrElse(if (shape.isEmpty()) 0 else Mask.SHAPES.indexOf(shape) + 1) { shape }, on, {
                change { it.copy(mask = if (shape.isEmpty()) "" else MaskKeys.put(it.mask, local, (MaskKeys.at(it.mask, local)?.to(shape) ?: Mask(shape)).write())) }
            }, Modifier.width(62.dp), inside = false) { ShapePicture(shape) }
        }
    }
    Spacer(Modifier.height(6.dp))
    fun edit(set: (Mask) -> Mask) = change { o -> MaskKeys.at(o.mask, local)?.let { o.copy(mask = MaskKeys.put(o.mask, local, set(it).write())) } ?: o }
    SheetAmount(s.prop(Prop.PHONE_FEATHER), "${percent(mask?.feather ?: 0.0)}%", (mask?.feather ?: 0.0).toFloat(), { v -> edit { it.copy(feather = percent(v.toDouble()) / 100.0) } }, enabled = mask != null)
    if (mask != null) MaskCorner(mask) { new -> edit { new } }
    MaskTurn(mask?.turn ?: 0.0, mask != null) { v -> edit { it.copy(turn = v) } }
    if (mask != null) MaskSize(mask) { new -> edit { new } }
    MaskEase(layer.mask, local) { new -> change { it.copy(mask = new) } }
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SheetPill(s.prop(Prop.PHONE_INVERT_MASK), { edit { it.copy(reverse = !it.reverse) } }, on = mask?.reverse == true)
        SheetPill("↻  90°", { edit { it.copy(turn = Place.wrap(it.turn + 90)) } })
        Spacer(Modifier.weight(1f))
        SheetPill("↺  " + s.reset, { edit { Mask(it.shape) } })
    }
    Text("ⓘ  " + s.prop(Prop.LY_MASK_HINT), Modifier.padding(horizontal = 14.dp, vertical = 6.dp), color = Mo.Dim, fontSize = 11.sp)
}

@Composable
private fun ShapePicture(shape: String) = Canvas(Modifier.fillMaxSize().padding(16.dp)) {
    val ink = Mo.Text
    val stroke = androidx.compose.ui.graphics.drawscope.Stroke(1.6.dp.toPx())
    val cx = size.width / 2; val cy = size.height / 2
    fun p(x: Double, y: Double) = androidx.compose.ui.geometry.Offset(cx + (x * cx).toFloat(), cy + (y * cy).toFloat())
    when (shape) {
        "" -> { drawCircle(ink, cx, style = stroke); drawLine(ink, p(-.7, -.7), p(.7, .7), stroke.width) }
        "line" -> { drawRect(ink, style = stroke); drawLine(ink, p(-1.3, 0.0), p(1.3, 0.0), stroke.width) }
        "mirror" -> { drawRect(ink, style = stroke); drawLine(ink, p(-1.0, -.4), p(1.0, -.4), stroke.width); drawLine(ink, p(-1.0, .4), p(1.0, .4), stroke.width) }
        else -> {
            val points = Mask(shape).unit()
            val path = androidx.compose.ui.graphics.Path()
            points.forEachIndexed { i, (x, y) -> p(x, y).let { if (i == 0) path.moveTo(it.x, it.y) else path.lineTo(it.x, it.y) } }
            path.close()
            drawPath(path, ink, style = stroke)
        }
    }
}

/* ------------------------------------------------------------------------------------------------- Opacity, replace, transform */

@Composable
private fun OpacityPane(link: LayerLink, layer: Overlay, change: ((Overlay) -> Overlay) -> Unit) {
    val s = LocalEditorLabels.current
    // keyframe hon to isi pal wale ka hi maan (clip ki Opacity jaisa), warna poori cheez ka
    val local = (link.time - layer.start).coerceIn(0.0, layer.duration)
    val level = layer.opacity * if (layer.keys.isEmpty()) 1.0 else Keys.value(Keys.parse(layer.keys), local).alpha
    val now = percent(level)
    fun set(v: Double) = change { o -> if (o.keys.isEmpty()) o.copy(opacity = v) else o.copy(keys = Keys.set(o.keys, local) { it.copy(alpha = (v / maxOf(.01, o.opacity)).coerceIn(0.0, 1.0)) }) }
    LayerRow(link, layer, if (Stickers.isSticker(layer.source)) s.sticker else fileName(layer.source), false, {}) {}
    PaneCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(s.opacity, Modifier.weight(1f), color = Mo.Text, fontSize = 13.sp, maxLines = 1)
            Text("$now%", color = Mo.Pick, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        SheetSlider(level.toFloat(), { v -> set(percent(v.toDouble()) / 100.0) }, Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(25, 50, if (Stickers.isSticker(layer.source)) 70 else 65, 75, 100).forEach { v ->
                PaneChip("$v%", now == v, Modifier.weight(1f)) { set(v / 100.0) }
            }
        }
        Text(s.prop(Prop.LY_OPACITY_HINT), Modifier.fillMaxWidth().padding(top = 6.dp), color = Mo.Dim, fontSize = 11.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ReplacePane(desk: LayerDesk, link: LayerLink, index: Int, layer: Overlay) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    var chosen by remember(index, layer.source) { mutableStateOf<String?>(null) }
    val others = projectMedia(link.history.present).filter { it != layer.source }
    PaneHead(s.prop(Prop.LY_PROJECT))
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MediaTile(link, layer.source, false, s.prop(Prop.LY_CURRENT), Modifier.width(92.dp)) { chosen = null }
        others.forEach { source -> MediaTile(link, source, chosen == source, null, Modifier.width(92.dp)) { chosen = source } }
    }
    PaneCard {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            chosen?.let { source ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${s.prop(Prop.LY_WITH)} ${fileName(source)}", Modifier.weight(1f), color = Mo.Sub, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    PaneYellow(s.replace) {
                        val t = now.history.present
                        val old = t.overlays.getOrNull(index) ?: return@PaneYellow
                        val total = t.overlays.firstOrNull { it.source == source }?.total ?: 0.0
                        // jagah, naap, opacity, mask, keyframe wahi; sirf file
                        now.step(desk, TimelineModel.setOverlay(t, index, old.copy(source = source, from = 0.0, total = total, original = "", effects = "")))
                        chosen = null
                    }
                }
            }
            SheetPill("＋  " + s.prop(Prop.LY_FROM_PHONE), { now.addFile(index) })
        }
    }
}

/** Frame me poora dikhne (`fill` = false) ya frame bharne wali chaudai. `ratio` = tasveer ki chaudai / unchai. */
internal fun layerWidth(format: String, ratio: Float, fill: Boolean): Double {
    val tall = if (format == "16:9") 9.0 / 16 else 16.0 / 9   // frame ki unchai / chaudai
    val byHeight = ratio * tall
    return (if (fill) maxOf(1.0, byHeight) else minOf(1.0, byHeight)).coerceIn(0.08, MAX_WIDTH)
}
private const val MAX_WIDTH = 3.2

@Composable
private fun TransformPane(link: LayerLink, layer: Overlay, change: ((Overlay) -> Overlay) -> Unit) {
    val s = LocalEditorLabels.current
    val sticker = Stickers.isSticker(layer.source)
    val format = link.history.present.format
    val picture = rememberOverlayPicture(link.host, link.history.present, layer.source, layer.from)
    val ratio = if (sticker || picture == null) 1f else picture.width.toFloat() / picture.height
    val place = Place.parse(layer.place)
    fun turn(degrees: Double) = change { it.copy(place = Place.parse(it.place).copy(turn = degrees).write()) }
    fun size(width: Double) = change { it.copy(width = width.coerceIn(0.08, MAX_WIDTH)) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        SheetLabel(s.prop(Prop.LY_SCALE), "${percent(layer.width)}%", Modifier.weight(1f))
        PaneRound("−") { size((percent(layer.width) - 5) / 100.0) }
        Spacer(Modifier.width(8.dp))
        PaneRound("＋") { size((percent(layer.width) + 5) / 100.0) }
    }
    SheetSlider(((layer.width - 0.08) / (2.0 - 0.08)).toFloat(), { size(percent(0.08 + it * (2.0 - 0.08)) / 100.0) }, Modifier.fillMaxWidth().padding(horizontal = 8.dp))
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        SheetLabel(s.prop(Prop.LY_ROTATION), "${place.turn.roundToInt()}°", Modifier.weight(1f))
        SheetPill(s.prop(Prop.LY_ROT90), { turn(Place.wrap(place.turn + 90)) })
    }
    SheetSlider(((place.turn + 180) / 360).toFloat(), { turn((it * 360 - 180).roundToInt().toDouble().let { v -> if (kotlin.math.abs(v) < 4) 0.0 else v }) },
        Modifier.fillMaxWidth().padding(horizontal = 8.dp), from = 0.5f)
    // beech se doori, final video ke pixel me
    val (w, h) = if (format == "16:9") 1920 to 1080 else 1080 to 1920
    fun signed(v: Int) = if (v > 0) "+$v" else "$v"
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp)) {
        SheetLabel(s.prop(Prop.LY_POSITION), "X ${signed(((layer.x - .5) * w).roundToInt())}   Y ${signed(((layer.y - .5) * h).roundToInt())}")
    }
    // poora frame ke bahar tak (slide-in / slide-out)
    val (roomX, roomY) = Framing.reach((layer.width * w).toFloat(), (layer.width * w / ratio).toFloat(), place.turn.toDouble(), w.toFloat(), h.toFloat())
    @Composable fun slide(name: String, value: Double, room: ClosedFloatingPointRange<Double>, set: (Overlay, Double) -> Overlay) =
        SheetAmount(name, "${percent(value - .5)}%", ((value - room.start) / (room.endInclusive - room.start)).toFloat(),
            { v -> change { o -> set(o, (room.start + v * (room.endInclusive - room.start)).let { at -> if (kotlin.math.abs(at - .5) < .015) .5 else at }) } })
    val names = s.prop(Prop.LY_QUICK).split(',')
    val actions = listOf<() -> Unit>(
        { change { it.copy(x = .5, y = .5, width = layerWidth(format, ratio, false)) } },
        { change { it.copy(x = .5, y = .5, width = layerWidth(format, ratio, true)) } },
        { change { it.copy(x = .5, y = .5) } },
        { change { it.copy(x = .5, y = .5, width = if (sticker) Stickers.all.firstOrNull { k -> k.source == it.source }?.kind?.width ?: .45 else .5, place = "") } },
        { change { it.copy(place = Place.parse(it.place).let { p -> p.copy(flipX = !p.flipX) }.write()) } },
        { change { it.copy(place = Place.parse(it.place).let { p -> p.copy(flipY = !p.flipY) }.write()) } },
    )
    names.indices.chunked(3).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { i ->
                val on = i == 4 && place.flipX || i == 5 && place.flipY
                PaneChip(names[i], on, Modifier.weight(1f)) { actions.getOrNull(i)?.invoke() }
            }
        }
    }
    s.prop(Prop.KF_XY).split(',').let { (x, y) ->
        slide(x, layer.x, roomX) { o, v -> o.copy(x = v) }
        slide(y, layer.y, roomY) { o, v -> o.copy(y = v) }
    }
}

/* ------------------------------------------------------------------------------------------------- Sticker */

@Composable
private fun StickerAdd(desk: LayerDesk, link: LayerLink, layer: Overlay?) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    var query by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(0) }
    var frame by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        var first = -1L
        while (true) withFrameNanos { if (first < 0) first = it; frame = Stickers.frameAt((it - first) / 1e9) }
    }
    PaneSearch(query, s.prop(Prop.LY_SEARCH)) { query = it }
    SheetChips(listOf(s.prop(Prop.LY_ALL), s.stickers, s.gifs, s.emoji), kind) { kind = it }
    val shown = Stickers.all.filter { (kind == 0 || it.kind.ordinal == kind - 1) && (query.isBlank() || it.words.contains(query.trim(), ignoreCase = true)) }
    PaneTiles(shown.size, 4) { i, m ->
        val sticker = shown[i]
        key(sticker.id) {
            val sheet = rememberPicture(link.host, sticker.source)
            val on = layer?.source == sticker.source
            val shape = RoundedCornerShape(10.dp)
            Box(m.aspectRatio(1.2f).clip(shape).background(PaneFill).border(if (on) 2.dp else 0.dp, if (on) Mo.Pick else Color.Transparent, shape).clickable {
                val t = now.history.present
                now.step(desk, TimelineModel.addOverlay(t, sticker.source, now.time, sticker.kind.width))
                now.onOverlay(t.overlays.size)
            }.padding(6.dp)) { if (sheet != null) StickerImage(sheet, frame, Modifier.fillMaxSize()) }
        }
    }
}

private val IN_OUT = listOf("", "fade", "pop", "up", "bounce", "spin", "zoom", "wobble")
private val IN_OUT_MARKS = listOf("⊘", "◐", "✦", "↑", "∿", "↻", "⤢", "≈")
private val LOOPS = listOf("", "c_pulse", "c_sway", "c_float", "c_heart", "c_wobble", "c_bob", "c_breathe")
private val LOOP_MARKS = listOf("⊘", "◎", "↔", "☁", "♥", "≈", "↕", "○")

@Composable
private fun Animations(desk: LayerDesk, link: LayerLink, layer: Overlay, change: ((Overlay) -> Overlay) -> Unit) {
    val s = LocalEditorLabels.current
    val loops = layer.animIn.startsWith("c_")
    var side by remember { mutableStateOf(if (loops) 2 else 0) }
    SheetChips(s.prop(Prop.LY_ANIM_TABS).split(','), side) { side = it }
    val ids = if (side == 2) LOOPS else IN_OUT
    val names = s.prop(if (side == 2) Prop.LY_LOOPS else Prop.LY_ANIMS).split(',')
    val now = when (side) { 0 -> if (loops) "" else layer.animIn; 1 -> if (loops) "" else layer.animOut; else -> if (loops) layer.animIn else "" }
    PaneTiles(ids.size, 4) { i, m ->
        val id = ids[i]
        val on = id == now
        PaneTile(names.getOrElse(i) { id }, on, {
            change { o ->
                val combo = o.animIn.startsWith("c_")
                when (side) {
                    0 -> o.copy(animIn = id)
                    1 -> o.copy(animIn = if (combo) "" else o.animIn, animOut = id)
                    else -> if (id.isEmpty()) o.copy(animIn = if (combo) "" else o.animIn) else o.copy(animIn = id, animOut = "")
                }
            }
            // chunte hi wahi hissa chalakar dikhao
            val end = layer.start + layer.duration
            val from = if (side == 1) maxOf(layer.start, end - 1.0) else layer.start
            if (id.isNotEmpty()) link.replay(from, minOf(from + if (side == 2) 2.0 else 1.0, end - 0.02))
        }, m, height = 52.dp) { Text((if (side == 2) LOOP_MARKS else IN_OUT_MARKS)[i], color = if (on) Mo.Pick else Mo.Text, fontSize = 16.sp, lineHeight = 20.sp) }
    }
    Spacer(Modifier.height(4.dp))
    // Loop poori lambai par chalta hai: tab ye nahi lagta
    val long = ClipAnim.RANGE.endInclusive - ClipAnim.RANGE.start
    SheetAmount(s.prop(Prop.LY_DURATION), "${TimelineModel.round1(ClipAnim.seconds(layer.duration, layer.animSeconds))}s", ((layer.animSeconds - ClipAnim.RANGE.start) / long).toFloat(),
        { v -> change { o -> o.copy(animSeconds = TimelineModel.round1(ClipAnim.RANGE.start + v * long)) } }, enabled = side != 2)
    Row(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) { SheetPill(s.prop(Prop.LY_MORE_ANIM), { link.moreAnimations() }) }
}

@Composable
private fun Duplicated(desk: LayerDesk, link: LayerLink, index: Int) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    val timeline = link.history.present
    val layer = timeline.overlays.getOrNull(index) ?: return
    val picture = rememberPicture(link.host, layer.source)
    PaneCard {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(52.dp)) { if (picture != null) StickerImage(picture, 0, Modifier.fillMaxSize()) }
            Text(s.prop(Prop.LY_COPIED), color = Mo.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(s.prop(Prop.LY_COPIED_SUB), color = Mo.Sub, fontSize = 12.sp, textAlign = TextAlign.Center)
            PaneYellow("＋  " + s.prop(Prop.LY_AGAIN)) {
                val t = now.history.present
                val k = layerAt(t, now.at, true)
                if (k >= 0) { now.step(desk, TimelineModel.duplicateOverlay(t, k)); now.onOverlay(t.overlays.size) }
            }
            Text("${s.prop(Prop.LY_COUNT)} ${timeline.overlays.count { Stickers.isSticker(it.source) }}", color = Mo.Dim, fontSize = 11.sp)
        }
    }
}

@Composable
private fun Deleted(desk: LayerDesk, link: LayerLink) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    PaneDeleted(s.prop(Prop.LY_DELETED), s.prop(Prop.AU_DELETED_SUB), if (desk.steps.isEmpty()) null else ({ if (now.back(desk)) desk.tab = ST_OPACITY }),
        s.prop(Prop.LY_ST_TABS).substringBefore(',')) { desk.tab = ST_ADD }
}
