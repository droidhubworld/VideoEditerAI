package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.inspector.DotPad
import org.droidhubworld.timeline.ui.desktop.inspector.diamond
import kotlin.math.abs
import kotlin.math.roundToInt

/** `KF_EASES` ke kram me: pehle design ke paanch. */
internal val EASES = listOf("", "cubein", "cubeout", "cubeinout", "bounce", "quadin", "quadout", "quadinout", "back", "overshoot", "elastic", "sinein", "sineout", "sineinout", "expoin", "expoout") + Ease.MORE
internal const val KEY_VOLUME = 4
internal const val KEY_GRAPHS = 5
private val KEY_PHOTOS = setOf("jpg", "jpeg", "png", "webp", "heic", "bmp", "gif")

/** Phone ka Keyframe: ek waqt me ek maan ka ruler; Graphs aur Volume alag tab; ◆ asli timeline par dikhte hain. Slider hilate hi is pal ka keyframe ban jata hai. */
@Composable
internal fun PhoneKeySheet(desk: ProDesk, link: ProLink) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    val aim = link.aim
    val (start, length) = aim?.let { link.history.present.span(it) } ?: (0.0 to 0.0)
    val keys = link.history.present.keysOf(aim); val text = aim?.first == AIM_WORD   // text ki aawaz nahi
    val list = Keys.parse(keys)
    val local = (link.time - start).coerceIn(0.0, length)
    val here = Keys.at(keys, local)
    fun change(step: Boolean = false, edit: (String) -> String) {
        val next = now.history.present.withKeys(aim ?: return, edit)
        if (step) now.step(desk, next) else now.commit(desk, next)
    }
    fun go(at: Double) = now.onSeek(start + at.coerceIn(0.0, maxOf(0.0, length - 0.02)))
    val volume = desk.tab == KEY_VOLUME
    val (source, sound) = link.history.present.let { t -> if (aim == null || text) "" to "" else if (aim.first == 1) t.overlays[aim.second].let { it.source to it.sound } else t.clips[aim.second].let { it.source to it.sound } }
    val silent = text || source.substringAfterLast('.').lowercase() in KEY_PHOTOS || aim?.first == 1 && !link.history.present.overlays[aim.second].isVideo
    val tune = SoundTune.parse(sound)
    fun retune(step: Boolean = false, edit: (SoundTune) -> SoundTune) {
        val (kind, i) = aim ?: return
        now.history.present.withTune(kind, i, edit).let { if (step) now.step(desk, it) else now.commit(desk, it) }
    }
    val times = if (volume) tune.points.map { it.first } else list.map { it.t }
    val on = if (volume) tune.at(local) >= 0 else here >= 0
    ToolSheet(s.prop(Prop.KF_TITLE), { now.cancel(desk) }, { desk.close() }, Modifier.fillMaxHeight(), extra = {
        if (aim != null && !(volume && silent)) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PaneChip("◀", false) { times.lastOrNull { it < local - Keys.NEAR }?.let(::go) }
            PaneChip("▶", false) { times.firstOrNull { it > local + Keys.NEAR }?.let(::go) }
            PaneChip(if (on) "− ◆" else "＋ ◇", true) { if (volume) retune(true) { it.toggle(local) } else change(true) { Keys.toggle(it, local) } }
        }
    }) {
        val names = s.prop(Prop.KF_TABS).split(',')
        Column(Modifier.weight(1f).fillMaxWidth()) {
            if (aim == null) return@Column PaneHead(s.keySelect)
            fun percent(v: Double) = (v * 100).roundToInt()
            if (volume) {
                if (silent) return@Column PaneHead(s.onlyVideo)
                RulerPick(listOf(
                    RulerValue(s.prop(Prop.TN_HERE), percent(tune.level(local)), 0, percent(Loudness.MAX)) { v -> retune { it.set(local, v / 100.0) } },
                    RulerValue(s.prop(Prop.PRO_PAN), tune.pan, -100, 100, "", tune.pan != 0) { v -> retune { it.copy(pan = v) } },
                ))
                return@Column
            }
            val segment = Keys.between(keys, local).let { if (it >= 0) it else if (list.size < 2) -1 else if (local < list[0].t) 0 else list.lastIndex - 1 }
            if (desk.tab == KEY_GRAPHS) {
                if (segment < 0) PaneHead(s.prop(if (list.isEmpty()) Prop.KF_NONE else Prop.KF_TWO)) else EaseTiles(list[segment].ease) { id -> change { Keys.ease(it, segment, id) } }
                return@Column
            }
            val key = Keys.value(list, local)
            fun set(edit: (Key) -> Key) = change { Keys.set(it, local, edit) }
            val (x, y) = s.prop(Prop.KF_XY).split(',')
            RulerPick(listOf(
                RulerValue(x, percent(key.x), -150, 150) { v -> set { it.copy(x = v / 100.0) } },
                RulerValue(y, percent(key.y), -150, 150) { v -> set { it.copy(y = v / 100.0) } },
                RulerValue(names[1], percent(key.scale), 10, 300) { v -> set { it.copy(scale = v / 100.0) } },
                RulerValue(names[2], key.turn.roundToInt(), -180, 180, "°") { v -> set { it.copy(turn = v.toDouble()) } },
                RulerValue(s.opacity, percent(key.alpha), 0, 100) { v -> set { it.copy(alpha = v / 100.0) } },
            ), start = when (desk.tab) { 1 -> names[1]; 2 -> names[2]; 3 -> s.opacity; else -> "" })
        }
        PopupTabs(listOf(s.adjust, s.prop(Prop.GRAPHS)) + if (text) emptyList() else listOf(names[KEY_VOLUME]), if (volume) 2 else if (desk.tab == KEY_GRAPHS) 1 else 0, { desk.tab = listOf(0, KEY_GRAPHS, KEY_VOLUME)[it] }, s.reset,
            { if (volume) retune(true) { it.copy(points = emptyList()) } else change(true) { "" } })
    }
}

/** Chaal ka naam user ki bhasha me; apni khinchi ho to "Custom". */
internal fun easeName(s: EditorLabels, id: String) = if (id.startsWith("b:")) s.prop(Prop.SAVED_NAMES).split(',')[2] else s.prop(Prop.KF_EASES).split(',').getOrElse(EASES.indexOf(id)) { id }

/** Graphs: har chaal ka chitra aur naam ek khisakne wali patti me; chuni hui dikhti rahe. */
@Composable
internal fun EaseTiles(on: String, onPick: (String) -> Unit) {
    val names = LocalEditorLabels.current.prop(Prop.KF_EASES).split(','); val mine = LocalEditorLabels.current.prop(Prop.SAVED_NAMES).split(',')
    var editing by remember { mutableStateOf(false) }
    // apni curve khinchne ko jagah chahiye: popup poori timeline ke upar
    DisposableEffect(editing) { AdjustAt.tall = editing; onDispose { AdjustAt.tall = false } }
    val hands = Ease.handles(on); val own = on.startsWith("b:")
    if (editing && hands == null) editing = false
    val scroll = rememberScrollState()
    val step = with(LocalDensity.current) { 62.dp.toPx() }
    LaunchedEffect(on.startsWith("b:"), if (own) "" else on) {
        val i = if (own) 0 else EASES.indexOf(on) + 1
        if (i >= 0 && (i * step < scroll.value || (i + 1) * step > scroll.value + 4 * step)) scroll.animateScrollTo(((i - 1.5f) * step).roundToInt().coerceAtLeast(0))
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(scroll).padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        // "Apni": na bani ho to seedhi si dheemi chaal se shuru; chuni hui par dobara dabao = Edit
        (listOf(OWN) + EASES).forEachIndexed { k, id ->
            val i = k - 1; val picked = if (id == OWN) own else id == on; val edit = picked && hands != null; val ink = if (picked) Mo.Pick else Mo.Text; val shape = RoundedCornerShape(10.dp)
            Column(Modifier.width(54.dp).clickable(interactionSource = null, indication = null) { if (edit) editing = !editing else if (id == OWN) { onPick(Ease.custom(hands?.takeIf { on.isNotEmpty() } ?: listOf(.42, 0.0, .58, 1.0))); editing = true } else { editing = false; onPick(id) } }, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(contentAlignment = Alignment.Center) { Canvas(Modifier.size(54.dp, 40.dp).clip(shape).background(Color(0xFF26262E)).border(if (picked) 2.dp else 0.dp, if (picked) Mo.Pick else Color.Transparent, shape)) {
                    val top = size.height * .26f; val low = size.height * .74f
                    listOf(top, low).forEach { drawLine(PaneEdge, Offset(0f, it), Offset(size.width, it), 1f) }   // shuru aur ant ki seema; Rebound inse bahar jata hai
                    easeLine(if (id == OWN) on.takeIf { own } ?: "b:0.8:0:0.2:1" else id, if (edit) ink.copy(alpha = .3f) else ink, Rect(size.width * .16f, top, size.width * .84f, low))
                }
                    if (edit) Column(horizontalAlignment = Alignment.CenterHorizontally) { EdIcon(Icon.Pencil, 14.dp, Mo.Pick); Text(mine[3], color = Mo.Pick, fontSize = 9.sp, lineHeight = 11.sp, maxLines = 1) }
                }
                Text(if (id == OWN) mine[2] else names.getOrElse(i) { id }, Modifier.padding(top = 3.dp), color = if (picked) Mo.Pick else Mo.Sub, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    if (editing && hands != null) EasePad(hands, onPick)
}

private const val OWN = "own"

/** Apni curve: do haindal khincho. Oopar-neeche ki seema ke bahar bhi (aage nikal kar lautna). */
@Composable
private fun EasePad(hands: List<Double>, onEase: (String) -> Unit) {
    val now by rememberUpdatedState(hands); val change by rememberUpdatedState(onEase)
    // 0..1 beech ke 60% me, upar-neeche 1/3 bahar ki jagah
    fun up(v: Double) = (.8 - v * .6).toFloat()
    fun down(y: Float) = ((.8 - y) / .6).coerceIn(-.33, 1.33)
    DotPad(listOf(Offset(hands[0].toFloat(), up(hands[1])), Offset(hands[2].toFloat(), up(hands[3]))), Modifier.fillMaxWidth().height(180.dp).padding(horizontal = 14.dp, vertical = 6.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF1B1B20)),
        inset = 14.dp, reach = 26.dp, onBegin = {}, onHold = {}, onMove = { k, p -> val x = p.x.toDouble().coerceIn(0.0, 1.0); val y = down(p.y); change(Ease.custom(if (k == 0) listOf(x, y, now[2], now[3]) else listOf(now[0], now[1], x, y))) }) { picked ->
        val wide = size.width; val tall = size.height   // kinare ki jagah `DotPad` chhod chuka hai
        fun at(x: Double, y: Double) = Offset(wide * x.toFloat(), tall * up(y))
        listOf(0.0, .5, 1.0).forEach { drawLine(PaneEdge, at(0.0, it), at(1.0, it), 1f) }
        for (i in 0..4) drawLine(PaneEdge, at(i / 4.0, 0.0), at(i / 4.0, 1.0), 1f)
        easeLine(Ease.custom(hands), Mo.Pick, Rect(at(0.0, 1.0), at(1.0, 0.0)))
        listOf(at(0.0, 0.0) to at(hands[0], hands[1]), at(1.0, 1.0) to at(hands[2], hands[3])).forEachIndexed { k, (from, to) ->
            drawLine(Color.White.copy(alpha = .6f), from, to, 1.5.dp.toPx()); drawCircle(Mo.Pick, 4.dp.toPx(), from); drawCircle(Color.White, 8.dp.toPx(), to); if (picked == k) drawCircle(Color.Black, 3.dp.toPx(), to) }
    }
}

/** Chaal `id` ki rekha `area` me: baayen-neeche se daayen-upar. */
internal fun DrawScope.easeLine(id: String, color: Color, area: Rect) {
    val path = Path()
    for (i in 0..48) {
        val x = area.left + area.width * i / 48; val y = area.bottom - area.height * Ease.at(id, i / 48.0).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    drawPath(path, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
}
