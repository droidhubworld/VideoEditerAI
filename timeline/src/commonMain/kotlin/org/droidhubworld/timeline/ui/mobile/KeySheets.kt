package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.inspector.diamond
import kotlin.math.abs
import kotlin.math.roundToInt

/** `KF_EASES` ke kram me: pehle design ke paanch. */
private val EASES = listOf("", "cubein", "cubeout", "cubeinout", "bounce", "quadin", "quadout", "quadinout", "back", "overshoot", "elastic", "sinein", "sineout", "sineinout", "expoin", "expoout")
private const val KEY_VOLUME = 4
private val KEY_PHOTOS = setOf("jpg", "jpeg", "png", "webp", "heic", "bmp", "gif")

/** Phone ka Keyframe (design M158, M161): jagah, naap, ghumav, opacity; keyframe ki patti, chaal. Slider hilate hi is pal ka keyframe ban jata hai. */
@Composable
internal fun PhoneKeySheet(desk: ProDesk, link: ProLink) {
    val s = LocalEditorLabels.current
    val now by rememberUpdatedState(link)
    val aim = link.aim
    val (start, length) = aim?.let { link.history.present.span(it) } ?: (0.0 to 0.0)
    val keys = aim?.let { (kind, i) -> if (kind == 1) link.history.present.overlays[i].keys else link.history.present.clips[i].keys }.orEmpty()
    val list = Keys.parse(keys)
    val local = (link.time - start).coerceIn(0.0, length)
    val here = Keys.at(keys, local)
    fun change(step: Boolean = false, edit: (String) -> String) {
        val next = now.history.present.withKeys(aim ?: return, edit)
        if (step) now.step(desk, next) else now.commit(desk, next)
    }
    fun go(at: Double) = now.onSeek(start + at.coerceIn(0.0, maxOf(0.0, length - 0.02)))
    ToolSheet(s.prop(Prop.KF_TITLE), { now.cancel(desk) }, { desk.close() }, extra = {
        if (aim != null && desk.tab != KEY_VOLUME) PaneChip(if (here >= 0) "− " + s.prop(Prop.KF_REMOVE) + " ◆" else "＋ " + s.prop(Prop.AU_ADD) + " ◇", true, Modifier.widthIn(min = 76.dp)) { change(true) { Keys.toggle(it, local) } }
    }) {
        PaneTabs(s.prop(Prop.KF_TABS).split(','), desk.tab, spread = false) { desk.tab = it }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 4.dp)) {
            if (aim == null) return@Column PaneMessage(s.keySelect)
            if (desk.tab == KEY_VOLUME) {
                val (source, sound) = link.history.present.let { t -> if (aim.first == 1) t.overlays[aim.second].let { it.source to it.sound } else t.clips[aim.second].let { it.source to it.sound } }
                if (source.substringAfterLast('.').lowercase() in KEY_PHOTOS || aim.first == 1 && !link.history.present.overlays[aim.second].isVideo) return@Column PaneMessage(s.onlyVideo)
                PaneCard { KeyRail(SoundTune.parse(sound).points.map { Key(it.first) }, length, local, ::go) }
                TunePane(sound, local, ::go) { step, edit -> now.history.present.withTune(aim.first, aim.second, edit).let { if (step) now.step(desk, it) else now.commit(desk, it) } }
                return@Column
            }
            val segment = Keys.between(keys, local).let { if (it >= 0) it else if (list.size < 2) -1 else if (local < list[0].t) 0 else list.lastIndex - 1 }
            PaneCard {
                KeyRail(list, length, local) { at -> go(list.minByOrNull { abs(it.t - at) }?.t?.takeIf { abs(it - at) < length * .04 } ?: at) }
                if (segment >= 0) Canvas(Modifier.fillMaxWidth().height(54.dp).padding(top = 6.dp)) {
                    val area = Rect(8.dp.toPx(), 8.dp.toPx(), size.width - 8.dp.toPx(), size.height - 8.dp.toPx())
                    for (i in 0..4) drawLine(PaneEdge, Offset(area.left + area.width * i / 4, 0f), Offset(area.left + area.width * i / 4, size.height), 1f)
                    easeLine(list[segment].ease, Mo.Pick, area)
                    listOf(area.bottomLeft, area.topRight).forEach { drawCircle(Mo.Pick, 3.5.dp.toPx(), it) }
                }
            }
            val key = Keys.value(list, local)
            fun set(edit: (Key) -> Key) = change { Keys.set(it, local, edit) }
            when (desk.tab) {
                0 -> s.prop(Prop.KF_XY).split(',').let { (x, y) ->
                    PaneAmount(x, key.x, -1.0..1.0, "${(key.x * 100).roundToInt()}%") { v -> set { it.copy(x = v) } }
                    PaneAmount(y, key.y, -1.0..1.0, "${(key.y * 100).roundToInt()}%") { v -> set { it.copy(y = v) } }
                }
                1 -> PaneAmount(s.prop(Prop.KF_TABS).split(',')[1], key.scale, 0.1..3.0, "${(key.scale * 100).roundToInt()}%") { v -> set { it.copy(scale = v) } }
                2 -> PaneAmount(s.prop(Prop.KF_TABS).split(',')[2], key.turn, -180.0..180.0, "${key.turn.roundToInt()}°") { v -> set { it.copy(turn = v.roundToInt().toDouble()) } }
                else -> PaneAmount(s.opacity, key.alpha, 0.0..1.0, "${(key.alpha * 100).roundToInt()}%") { v -> set { it.copy(alpha = v) } }
            }
            if (segment < 0) PaneHead(s.prop(if (list.isEmpty()) Prop.KF_NONE else Prop.KF_TWO))
            else SheetChips(s.prop(Prop.KF_EASES).split(','), EASES.indexOf(list[segment].ease)) { i -> change { Keys.ease(it, segment, EASES[i]) } }
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SheetPill("◀ " + s.prop(Prop.KF_PREV) + " ◇", { list.lastOrNull { it.t < local - Keys.NEAR }?.let { go(it.t) } })
                SheetPill(s.prop(Prop.KF_NEXT) + " ◇ ▶", { list.firstOrNull { it.t > local + Keys.NEAR }?.let { go(it.t) } })
                Spacer(Modifier.weight(1f))
                SheetPill("↺ " + s.reset, { change(true) { "" } })
            }
        }
    }
}

/** Clip ki lambai par keyframe ◆ aur playhead; dabao ya khincho = wahan jao. */
@Composable
private fun KeyRail(list: List<Key>, length: Double, local: Double, onSeek: (Double) -> Unit) {
    val seek by rememberUpdatedState(onSeek)
    val whole by rememberUpdatedState(length)
    Canvas(Modifier.fillMaxWidth().height(34.dp)
        .pointerInput(Unit) { val k = 10.dp.toPx(); detectTapGestures { seek(((it.x - k) / (size.width - 2 * k)).coerceIn(0f, 1f) * whole) } }
        .pointerInput(Unit) { val k = 10.dp.toPx(); detectHorizontalDragGestures { move, _ -> move.consume(); seek(((move.position.x - k) / (size.width - 2 * k)).coerceIn(0f, 1f) * whole) } }) {
        val k = 10.dp.toPx(); val y = size.height / 2; val w = size.width - 2 * k
        fun x(t: Double) = k + w * (t / length.coerceAtLeast(0.01)).toFloat()
        drawRoundRect(Color(0xFF1A1A20), Offset(0f, y - 12.dp.toPx()), Size(size.width, 24.dp.toPx()), CornerRadius(6.dp.toPx()))
        if (list.size > 1) drawRect(Mo.Pick.copy(alpha = .28f), Offset(x(list.first().t), y - 8.dp.toPx()), Size(x(list.last().t) - x(list.first().t), 16.dp.toPx()))
        for (i in 0..16) drawLine(PaneEdge, Offset(k + w * i / 16, y - (if (i % 4 == 0) 6 else 3).dp.toPx()), Offset(k + w * i / 16, y + (if (i % 4 == 0) 6 else 3).dp.toPx()), 1.dp.toPx())
        list.forEach { diamond(Offset(x(it.t), y), 6.dp.toPx(), true, Mo.Pick) }
        drawLine(Color.White, Offset(x(local), 0f), Offset(x(local), size.height), 2.dp.toPx())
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
