package org.droidhubworld.timeline.ui.mobile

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

/** Transition ke tab (`Prop.PHONE_TRANS_TABS` ke kram me). Har `Transitions.ALL` kisi na kisi me hai (test). */
internal val JOIN_TABS: List<List<String>> = listOf(
    listOf("", "dissolve", "fade", "fadewhite", "slide", "zoom", "circle", "radial", "diamond", "smooth", "crossfade", "crossfade2", "afterimage"),
    listOf("") + Transitions.SLICE + "shot", listOf("") + Transitions.FLASH + (Transitions.BLUR - "shot"),
    listOf("", "slide", "slideup", "slideright", "slidedown", "slidefade", "slidefader", "slidefadel", "sliding", "whippanup", "whippan", "whippanleft", "splitpanel"),
    listOf("", "zoom", "tunnelzoom", "snapcut", "dynamic", "dynamic2", "camera", "camera2"),
    listOf("", "tvglitch", "tvglitch2", "pixels", "pixelsorter", "pixelsorter2", "os95"),
    listOf("", "wipeup", "wipe", "wipedown", "wiperight", "diagonal", "diagtr", "diagbl", "diagbr", "wiperadial2", "rubber", "eraser", "venetian", "splitv", "grid", "double", "hips", "collage", "tear"),
    listOf("", "cinematic", "celflame", "lightburst", "filmburn", "exposure", "exposure2", "exposure3", "ambient"),
)

/** `Transitions.IDS` ke naam labels me, `MORE` ke `Prop.JOIN_NAMES` me. */
internal fun joinName(s: org.droidhubworld.timeline.host.EditorLabels, id: String) = Transitions.MORE.indexOf(id).let { if (it >= 0) s.prop(Prop.JOIN_NAMES).split(',').getOrElse(it) { _ -> id } else s.transitionNames.getOrElse(Transitions.IDS.indexOf(id)) { _ -> id } }

@Composable
internal fun PhoneTransitionSheet(
    clip: Clip, first: Boolean, all: Boolean, onAll: (Boolean) -> Unit, onPick: (String) -> Unit, onSeconds: (Double) -> Unit,
    onCancel: () -> Unit, onDone: () -> Unit,
) {
    val s = LocalEditorLabels.current
    var tab by remember { mutableStateOf(JOIN_TABS.indexOfFirst { clip.transition in it }.coerceAtLeast(0)) }
    var side by remember { mutableStateOf(0) }
    val open = if (clip.transition.isEmpty()) 0 else side
    val find = remember { TileFind() }; val hide = hideKeys()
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
                val shown = find.query?.let { q -> Finder.match(q, names.keys.toList()) { names.getValue(it) } } ?: JOIN_TABS[tab]
                if (shown.isEmpty()) FindNone() else TileRow(shown, clip.transition, find.query ?: tab, { joinName(s, it) }, onPick = { hide(); onPick(it) }) { id ->
                    if (id.isEmpty()) NoneMark() else Box(Modifier.fillMaxSize().graphicsLayer { renderEffect = Transitions.fx(id, .4f)?.let { passEffect(it, size.width, size.height) } }.tileImage(id, Transitions.pose(id, transitionMoment(id))))
                }
            }
        }
        if (!find.typing()) PopupTabs(listOfNotNull(s.transitions, s.prop(Prop.PHONE_DURATION).takeIf { clip.transition.isNotEmpty() }), open, { side = it }, s.reset.takeIf { open == 1 }, { onSeconds(Transitions.SECONDS) })
    }
}

/** Design ke saat pehle, phir hamare baaki aakar. "" = None. */
internal val PHONE_SHAPE_ORDER = listOf("", "line", "mirror", "circle", "rectangle", "heart", "star", "rounded", "diamond", "triangle", "hexagon", "cross", "flower")

/** Mask ka chhota popup: "Shape" aur "Adjust" (ruler) alag tab, taaki preview bada rahe aur upar timeline khiskti rahe. `ease` do ◆ ke beech. */
@Composable
internal fun PhoneMaskSheet(mask: String, onMask: (String) -> Unit, ease: (@Composable () -> Unit)?, onCancel: () -> Unit, onDone: () -> Unit) {
    BlockOutsideDismiss()   // mask preview par khinchte hain
    val s = LocalEditorLabels.current
    val now = Mask.parse(mask)
    val flip = { if (now != null) onMask(now.copy(reverse = !now.reverse).write()) }
    var tab by remember { mutableStateOf(if (now == null) 0 else 1) }
    val open = if (now == null || tab == 2 && ease == null) 0.coerceAtLeast(if (now == null) 0 else 1) else tab
    ToolSheet(s.maskTitle, onCancel, onDone, Modifier.fillMaxHeight(), toggle = s.prop(Prop.PHONE_INVERT), on = now?.reverse == true, onToggle = { flip() }) {
        Box(Modifier.fillMaxWidth().weight(1f)) { Column {
        when (open) {
            0 -> MaskShapes(now) { id ->
                // naya aakar: naram kinara 25% se (design); pehle se chuna ho to uska hi
                onMask(if (id.isEmpty()) "" else Mask.start(id).copy(reverse = now?.reverse ?: false, feather = now?.feather ?: .25).write())
            }
            1 -> MaskRulers(now!!) { onMask(it.write()) }
            else -> ease?.invoke()
        }
        } }
        // tab sabse neeche: parde ke kinare par baayen-daayen khinchne se Android app badal deta hai, isliye wahan sirf dabane wali cheezein
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PaneChip(s.prop(Prop.MASK_SHAPE_TAB), open == 0) { tab = 0 }
            if (now != null) PaneChip(s.adjust, open == 1) { tab = 1 }
            if (now != null && ease != null) PaneChip(s.prop(Prop.GRAPHS), open == 2) { tab = 2 }
            Spacer(Modifier.weight(1f))
            // jagah, naap, ghumav aur kinara shuru jaisa
            if (now != null) SheetPill("↺  " + s.reset, { onMask(Mask.start(now.shape).copy(feather = .25).write()) })
        }
    }
}

@Composable
private fun MaskShapes(now: Mask?, onPick: (String) -> Unit) {
    val s = LocalEditorLabels.current
    val names = s.maskNames.split(',')
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PHONE_SHAPE_ORDER.forEach { id ->
            val on = id == (now?.shape ?: "")
            val name = when (id) { "line" -> s.prop(Prop.PHONE_SPLIT_SHAPE); "mirror" -> s.prop(Prop.PHONE_STRIP); else -> names.getOrElse((listOf("") + Mask.SHAPES).indexOf(id)) { id } }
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
