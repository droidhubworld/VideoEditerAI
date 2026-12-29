package org.droidhubworld.timeline.ui.mobile

import org.droidhubworld.timeline.ui.oldFrame
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.EditorLabels
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.host.Prop
import org.droidhubworld.timeline.host.prop
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.preview.passEffect
import kotlin.math.roundToInt

/* Phone ki sheets: Transitions (M112, M113) aur Mask (M148–M150). */

/** Transition ke tab (`Prop.PHONE_TRANS_TABS` ke kram me): pehle wale sab, phir usi samooh ke naye (`JoinPro`). Har `Transitions.ALL` kisi na kisi me hai (test). */
internal val JOIN_TABS: List<List<String>> by lazy {
    fun tab(group: String, vararg old: String) = (listOf("") + old + JoinPro.group(group).map { it.id }).distinct()
    fun all(ids: List<String>) = ids.toTypedArray()
    listOf(
        tab("tr"), tab("ba", "dissolve", "fade", "fadewhite", "slide", "zoom", "circle", "radial", "diamond", "smooth", "crossfade", "crossfade2", "afterimage"),
        tab("", *all(Transitions.SLICE), "shot"), tab("", *all(Transitions.FLASH), *all(Transitions.BLUR - "shot")),
        tab("sl", "slide", "slideup", "slideright", "slidedown", "slidefade", "slidefader", "slidefadel", "sliding", "whippanup", "whippan", "whippanleft", "splitpanel"),
        tab("zo", "zoom", "tunnelzoom", "snapcut", "dynamic", "dynamic2", "camera", "camera2"),
        tab("gl", "tvglitch", "tvglitch2", "pixels", "pixelsorter", "pixelsorter2", "os95"),
        tab("", "wipeup", "wipe", "wipedown", "wiperight", "diagonal", "diagtr", "diagbl", "diagbr", "wiperadial2", "rubber", "eraser", "venetian", "splitv", "grid", "double", "hips", "collage", "tear"),
        tab("li", "cinematic", "celflame", "lightburst", "filmburn", "exposure", "exposure2", "exposure3", "ambient"),
    ) + listOf("di", "ci", "ro", "3d", "sh", "ma", "pa", "br", "sm", "bl", "ds", "vf", "an", "lo", "in", "xm", "mu", "sp", "so", "ho").map { tab(it) }
}

/** `Transitions.IDS` ke naam labels me, `MORE` ke `Prop.JOIN_NAMES` me. */
internal fun joinName(s: org.droidhubworld.timeline.host.EditorLabels, id: String) = JoinPro.name(id) ?: Transitions.MORE.indexOf(id).let { if (it >= 0) s.prop(Prop.JOIN_NAMES).split(',').getOrElse(it) { _ -> id } else s.transitionNames.getOrElse(Transitions.IDS.indexOf(id)) { _ -> id } }

@Composable
internal fun PhoneTransitionSheet(
    clip: Clip, /** Jaati aur aati clip ki tasveer: dabbe inhi par chalte hain. */ from: androidx.compose.ui.graphics.ImageBitmap?, to: androidx.compose.ui.graphics.ImageBitmap?, first: Boolean, all: Boolean, onAll: (Boolean) -> Unit, onPick: (String) -> Unit, onSeconds: (Double) -> Unit,
    onCancel: () -> Unit, onDone: () -> Unit,
) {
    val s = LocalEditorLabels.current
    var tab by remember { mutableStateOf(JOIN_TABS.indexOfFirst { clip.transition.isNotEmpty() && clip.transition in it }.let { if (it < 0) 0 else it }) }
    var side by remember { mutableStateOf(0) }
    val open = if (clip.transition.isEmpty()) 0 else side
    val find = remember { TileFind(Saved.JOIN) }; val hide = hideKeys(); val clock = liveClock()
    ToolSheet(s.transitions, onCancel, onDone, Modifier.fillMaxHeight(), toggle = s.applyAll.takeIf { !first }, on = all, onToggle = onAll) {
        if (first) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { Text(s.firstClipNote, color = Mo.Dim, fontSize = 13.sp) }
            return@ToolSheet
        }
        Column(Modifier.fillMaxWidth().weight(1f)) {
            if (open == 1) {
                Spacer(Modifier.height(20.dp))
                val range = Transitions.SHORT
                Ruler((clip.transitionSeconds * 10).roundToInt(), (range.start * 10).roundToInt(), (range.endInclusive * 10).roundToInt(), 14f, { "${it / 10.0}s" }, { it % 5 == 0 }) { onSeconds(it / 10.0) }
            } else {
                val chips = s.prop(Prop.PHONE_TRANS_TABS).split(',')
                FindChips(find, chips, tab) { tab = it }
                val names = remember(s, find.on) { if (!find.on) emptyMap() else { val every = JOIN_TABS.flatten().distinct() - ""; val en = EditorLabels(); val enChips = en.prop(Prop.PHONE_TRANS_TABS).split(','); val own = every.associateWith { joinName(s, it) }
                    every.associateWith { id -> listOf(own.getValue(id), joinName(en, id)) + JOIN_TABS.indices.filter { it > 0 && id in JOIN_TABS[it] }.flatMap { listOf(chips[it], enChips[it]) } } } }
                val shown = find.query?.let { q -> Finder.match(q, names.keys.toList()) { names.getValue(it) } } ?: if (find.saved) Saved.of(Saved.JOIN).let { all -> val every = JOIN_TABS.flatten().toSet(); all.filter { it in every } } else JOIN_TABS[tab]
                if (shown.isEmpty()) FindNone(find) else Tiles(shown, clip.transition, find.query ?: if (find.saved) "saved" else tab, { joinName(s, it) }, save = Saved.JOIN, crown = { JoinPro.of(it) != null }, grid = true, onPick = { hide(); onPick(it) }) { id ->
                    if (id.isEmpty()) NoneMark() else JoinTile(id, from, to, clock)
                }
            }
        }
        if (!find.typing()) PopupTabs(listOfNotNull(s.transitions, s.prop(Prop.PHONE_DURATION).takeIf { clip.transition.isNotEmpty() }), open, { side = it }, s.reset.takeIf { open == 1 }, { onSeconds(Transitions.SECONDS) })
    }
}

/** Transition apni hi do clip par chalta hua: thoda ruk kar phir se. Chitra sirf banate waqt samay padhta hai, isliye popup dobara nahi banta. */
@Composable
private fun JoinTile(id: String, from: androidx.compose.ui.graphics.ImageBitmap?, to: androidx.compose.ui.graphics.ImageBitmap?, clock: State<Float>) {
    fun p() = ((clock.value % 2f - .35f) / 1.1f).coerceIn(0f, 1f)
    if (from == null || to == null) return Box(Modifier.fillMaxSize().graphicsLayer { renderEffect = Transitions.fx(id, .4f)?.let { passEffect(it, size.width, size.height) } }.tileImage(id, Transitions.pose(id, transitionMoment(id))))
    Box(Modifier.fillMaxSize().graphicsLayer { renderEffect = p().takeIf { it > 0f && it < 1f }?.let { Transitions.fx(id, it) }?.let { passEffect(it, size.width, size.height) }; clip = true }) {
        androidx.compose.foundation.Image(to, null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        androidx.compose.foundation.Image(from, null, Modifier.fillMaxSize().oldFrame { Transitions.pose(id, p()) }, contentScale = androidx.compose.ui.layout.ContentScale.Crop)
        Canvas(Modifier.fillMaxSize()) { val pose = Transitions.pose(id, p()); if (pose.cover > 0f) drawRect((if (pose.white) Color.White else Color.Black).copy(alpha = pose.cover.coerceIn(0f, 1f))) }
    }
}

/** Design ke saat pehle, phir hamare baaki aakar. "" = None. */
internal val PHONE_SHAPE_ORDER = listOf("", Mask.PEN, "line", "mirror", "circle", "rectangle", "heart", "star", "rounded", "diamond", "triangle", "hexagon", "cross", "flower")

/** Mask ka chhota popup: "Shape" aur "Adjust" (ruler) alag tab, taaki preview bada rahe aur upar timeline khiskti rahe. `ease` do ◆ ke beech. */
@Composable
internal fun PhoneMaskSheet(mask: String, onMask: (String) -> Unit, ease: (@Composable () -> Unit)?, onCancel: () -> Unit, onDone: () -> Unit) {
    BlockOutsideDismiss()   // mask preview par khinchte hain
    val s = LocalEditorLabels.current
    val now = Mask.parse(mask)
    val flip = { if (now != null) onMask(now.copy(reverse = !now.reverse).write()) }
    val pen = s.prop(Prop.PEN_NAMES).split(',')
    var tab by remember { mutableStateOf(if (now == null) 0 else if (now.pen) 3 else 1) }
    LaunchedEffect(Unit) { Pen.pick = -1; Pen.drawing = now?.pen == true && now.nodes.size < 3 }
    DisposableEffect(Unit) { onDispose { Pen.drawing = false; Pen.pick = -1; Pen.holding = false } }
    val open = if (now == null || tab == 2 && ease == null || tab == 3 && !now.pen) 0.coerceAtLeast(if (now == null) 0 else 1) else tab
    ToolSheet(s.maskTitle, onCancel, { if (now?.pen == true && now.nodes.size < 3) onMask(""); onDone() }, Modifier.fillMaxHeight(), toggle = s.prop(Prop.PHONE_INVERT), on = now?.reverse == true, onToggle = { flip() }) {
        Box(Modifier.fillMaxWidth().weight(1f)) { Column {
        when (open) {
            0 -> MaskShapes(now) { id ->
                // naya aakar: naram kinara 25% se (design); pehle se chuna ho to uska hi
                if (id == Mask.PEN) { if (now?.pen != true) { Pen.drawing = true; Pen.pick = -1 }; tab = 3 }
                if (id != Mask.PEN || now?.pen != true) onMask(if (id.isEmpty()) "" else Mask.start(id).copy(reverse = now?.reverse ?: false, feather = now?.feather ?: if (id == Mask.PEN) 0.0 else .25).write())
            }
            1 -> MaskRulers(now!!) { onMask(it.write()) }
            3 -> PenPoints(now!!, pen, onMask)
            else -> ease?.invoke()
        }
        } }
        // tab sabse neeche: parde ke kinare par baayen-daayen khinchne se Android app badal deta hai, isliye wahan sirf dabane wali cheezein
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PaneChip(s.prop(Prop.MASK_SHAPE_TAB), open == 0) { tab = 0 }
            if (now?.pen == true) PaneChip(pen[1], open == 3) { tab = 3 }
            if (now != null) PaneChip(s.adjust, open == 1) { tab = 1 }
            if (now != null && ease != null) PaneChip(s.prop(Prop.GRAPHS), open == 2) { tab = 2 }
            Spacer(Modifier.weight(1f))
            // jagah, naap, ghumav aur kinara shuru jaisa
            if (now != null) SheetPill("↺  " + s.reset, { onMask((if (now.pen) now.copy(turn = 0.0, feather = 0.0, round = 0.0, reverse = false) else Mask.start(now.shape).copy(feather = .25)).write()) })
        }
    }
}

/** Pen ke bindu: kya karna hai, aur band / hatane ke button. */
@Composable
private fun PenPoints(now: Mask, names: List<String>, onMask: (String) -> Unit) {
    val count = now.nodes.size; val going = Pen.drawing || count < 3
    // bindu hatane par bacha aakar apni jagah rahe: naap wahi (fit nahi)
    fun set(list: List<Pair<Double, Double>>) { onMask(now.with(list, 1.0, 1.0, fit = false).write()); if (list.size < 3) Pen.drawing = true }
    Text(names[if (going) 2 else 7], Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), color = Mo.Text, fontSize = 13.sp, lineHeight = 18.sp, textAlign = TextAlign.Center)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        if (going && count > 2) PaneChip(names[3], true) { Pen.drawing = false; Pen.pick = -1 }
        if (Pen.pick in 0 until count && !going) PaneChip(names[4], false) { val k = Pen.pick; Pen.pick = -1; set(now.nodes.filterIndexed { i, _ -> i != k }) }
        if (going && count > 0) PaneChip(names[5], false) { Pen.pick = -1; set(now.nodes.dropLast(1)) }
        if (count > 0) PaneChip(names[6], false) { Pen.pick = -1; Pen.drawing = true; onMask(Mask.start(Mask.PEN).copy(reverse = now.reverse, feather = now.feather).write()) }
    }
}

@Composable
private fun MaskShapes(now: Mask?, onPick: (String) -> Unit) {
    val s = LocalEditorLabels.current
    val names = s.maskNames.split(',')
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PHONE_SHAPE_ORDER.forEach { id ->
            val on = if (id == Mask.PEN) now?.pen == true else id == (now?.shape ?: "")
            val name = when (id) { "line" -> s.prop(Prop.PHONE_SPLIT_SHAPE); "mirror" -> s.prop(Prop.PHONE_STRIP); Mask.PEN -> s.prop(Prop.PEN_NAMES).substringBefore(','); else -> names.getOrElse((listOf("") + Mask.SHAPES).indexOf(id)) { id } }
            Column(Modifier.width(52.dp).clickable(interactionSource = null, indication = null) { onPick(id) }, horizontalAlignment = Alignment.CenterHorizontally) {
                val shape = RoundedCornerShape(12.dp)
                Box(Modifier.size(48.dp).clip(shape).background(Color(0xFF26262E)).border(if (on) 2.dp else 0.dp, if (on) Mo.Pick else Color.Transparent, shape), contentAlignment = Alignment.Center) {
                    ShapeMark(id, if (on) Mo.Pick else Color.White)
                }
                Text(name, Modifier.padding(top = 4.dp), color = if (on) Mo.Pick else Mo.Sub, fontSize = 10.sp, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun ShapeMark(id: String, color: Color) = Canvas(Modifier.size(26.dp).clipToBounds()) {
    val line = 2.dp.toPx(); val w = size.width; val h = size.height
    val frame = Stroke(line)
    when (id) {
        "" -> { drawCircle(color, w * .4f, style = frame); drawLine(color, Offset(w * .25f, h * .25f), Offset(w * .75f, h * .75f), line) }
        Mask.PEN -> {
            val c = listOf(Offset(w * .14f, h * .8f), Offset(w * .26f, h * .24f), Offset(w * .7f, h * .14f), Offset(w * .88f, h * .66f))
            c.indices.forEach { drawLine(color, c[it], c[(it + 1) % c.size], line) }; c.forEach { drawCircle(color, w * .1f, it) }
        }
        "line" -> { drawRoundRect(color, Offset(line, line), Size(w - 2 * line, h - 2 * line), CornerRadius(3.dp.toPx()), style = frame); drawLine(color, Offset(w / 2, line), Offset(w / 2, h - line), line) }
        "mirror" -> {
            drawRoundRect(color, Offset(line, line), Size(w - 2 * line, h - 2 * line), CornerRadius(3.dp.toPx()), style = frame)
            for (y in listOf(.32f, .68f)) drawLine(color, Offset(line, h * y), Offset(w - line, h * y), line)
        }
        else -> {
            val points = Mask(id, w = .9, h = .9).points(w.toDouble(), h.toDouble())
            val path = androidx.compose.ui.graphics.Path()
            points.forEachIndexed { i, p -> if (i == 0) path.moveTo(p.first.toFloat(), p.second.toFloat()) else path.lineTo(p.first.toFloat(), p.second.toFloat()) }
            path.close()
            drawPath(path, color, style = frame)
        }
    }
}
