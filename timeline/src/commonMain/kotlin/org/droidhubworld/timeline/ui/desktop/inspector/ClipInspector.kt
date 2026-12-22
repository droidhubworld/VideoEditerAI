package org.droidhubworld.timeline.ui.desktop.inspector

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.*

/** Chuni clip / overlay ka Inspector: Basic, Animation, Adjust, Speed, Mask. Kaun sa tab khula hai wo `DeskLayout.inspect`. */
@Composable
internal fun ClipInspector(host: TimelineHost, state: DeskState, run: DeskCommands, title: String) {
    val s = LocalEditorLabels.current
    val timeline = state.timeline
    val target = timeline.overlays.getOrNull(state.overlay)
    val clip = if (target != null) null else timeline.clips.getOrNull(state.selected)
    // namune ki tasveer: overlay ki apni, clip ka playhead wala (ya pehla) frame
    val picture = if (target != null) rememberOverlayPicture(host, timeline, target.source, target.from) else rememberFrame(host, clip?.let { host.resolve(timeline, it.source) }, clip?.start ?: 0.0)
    val it = Subject(timeline, state.selected, state.overlay, state.time, picture?.takeIf { target == null || !Stickers.isSticker(target.source) }?.let { p -> p.width.toFloat() / p.height })
    if (!it.some) return
    val latest by rememberUpdatedState(state.history); val push by rememberUpdatedState(run.push)
    val edits = remember(it.id) { Edits({ latest }, { h -> push(h) }) }
    val sticker = target != null && Stickers.isSticker(target.source)
    val tabs = if (sticker) listOf(Inspect.BASIC, Inspect.MOTION) else Inspect.entries.filter { t -> t != Inspect.SPEED || !it.photo }
    val tab = DeskLayout.inspect.takeIf { t -> t in tabs } ?: Inspect.BASIC
    val reset = {
        edits.once(when (tab) {
            Inspect.BASIC -> { t -> it.sound(1.0, 0.0, 0.0)(it.resetPlace()(t)).let { done -> val usual = Stickers.all.firstOrNull { k -> k.source == it.source }?.kind?.width; if (sticker && usual != null) it.put(over = { o -> o.copy(width = usual) })(done) else done } }
            Inspect.MOTION -> it.resetMotion(); Inspect.ADJUST -> it.resetColor(); Inspect.SPEED -> it.speed(1.0); Inspect.MASK -> it.mask("")
        })
    }
    DeskInspector(if (sticker) s.prop(Prop.STICKER_TITLE) else title, run.deselect, reset, tabs.map { t -> DeskTab(s.prop(Prop.entries[Prop.BASIC.ordinal + t.ordinal]), t == tab) { DeskLayout.inspect = t } }, { Tip(s.prop(Prop.ON_HINT)) { OnOff(!it.off) { on -> edits.once(it.off(!on)) } } }) {
        key(it.id, tab) {
            DeskBody {
                if (it.off) Text(s.prop(Prop.IS_OFF), Modifier.fillMaxWidth().clip(BOX).background(Ed.Accent.copy(alpha = 0.10f)).padding(8.dp), color = Ed.Text, fontSize = 11.sp, lineHeight = 15.sp)
                when (tab) {
                    Inspect.BASIC -> if (sticker) StickerTab(it, picture, edits, run) else BasicTab(it, edits, run)
                    Inspect.MOTION -> MotionTab(it, picture, edits, run)
                    Inspect.ADJUST -> ColorTab(it, picture, edits, run)
                    Inspect.SPEED -> SpeedTab(it, edits, run)
                    Inspect.MASK -> MaskTab(it, edits)
                }
            }
        }
        Rule()
        Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolChip(Icon.Undo, s.reset, onClick = reset)
            if (state.canDelete) ToolChip(Icon.Trash, s.prop(if (sticker) Prop.DELETE_STICKER else Prop.DELETE_CLIP), onClick = run.delete)
        }
    }
}

/** ON | OFF ki goli. */
@Composable
internal fun OnOff(on: Boolean, onChange: (Boolean) -> Unit) {
    val s = LocalEditorLabels.current
    val shape = RoundedCornerShape(9.dp)
    Row(Modifier.clip(shape).background(Ed.Deep).border(1.dp, EDGE, shape).clickable { onChange(!on) }.padding(2.dp)) {
        listOf(true, false).forEach { side ->
            Text(s.prop(if (side) Prop.ON else Prop.OFF), Modifier.clip(shape).background(if (side != on) Color.Transparent else if (on) Ed.Accent else Color(0xFF5A5A66)).padding(horizontal = 7.dp, vertical = 1.dp),
                color = if (side != on) Ed.Dim else if (on) Ed.Deep else Ed.Text, fontSize = 10.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** `off` = halka, aur click nahi lete. */
@Composable
internal fun Shade(off: Boolean, content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().then(if (!off) Modifier else Modifier.alpha(0.4f).pointerInput(Unit) { awaitPointerEventScope { while (true) { val e = awaitPointerEvent(PointerEventPass.Initial); if (e.type != PointerEventType.Scroll) e.changes.forEach { it.consume() } } } }),
        verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
