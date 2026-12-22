package org.droidhubworld.timeline.ui.desktop

import org.droidhubworld.timeline.host.*
import androidx.compose.runtime.*
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.host.Shortcut
import org.droidhubworld.timeline.ui.*
import kotlin.math.exp
import kotlin.math.ln

/** Preview ke upar: ratio baayen; fit aur export ka naap daayen. */
@Composable
internal fun DeskStageTop(ratio: String, size: String, fit: String, onRatio: () -> Unit, onZoom: (Offset) -> Unit, onGuides: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Chip("$ratio  ▾", border = true, onClick = onRatio)
        Spacer(Modifier.weight(1f))
        Chip(LocalEditorLabels.current.prop(Prop.GUIDES), border = true, color = if (DeskLayout.safe) Ed.Accent else Ed.Text, onClick = onGuides)
        var at by remember { mutableStateOf(Offset.Zero) }
        Box(Modifier.onGloballyPositioned { at = it.positionInRoot() + Offset(0f, it.size.height + 4f) }) {
            Chip(if (DeskLayout.view == 1f) "$fit  ▾" else "${(DeskLayout.view * 100).toInt()}%  ▾", border = true) { onZoom(at) }
        }
        Chip(size, border = true, onClick = onRatio)
    }
}

/** Preview ke neeche: khiskane ki patti, phir loop / awaaz, chalane ke button, samay, aur poori screen. */
@Composable
internal fun DeskTransport(
    time: Double, total: Double, playing: Boolean, onSeek: (Double) -> Unit, onPlay: () -> Unit, onPrev: () -> Unit, onNext: () -> Unit,
    onFull: () -> Unit, onSnapshot: () -> Unit, thumb: @Composable (Double) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
        SeekBar(time, total, onSeek, thumb, Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconBtn(Icon.Loop, { DeskLayout.loop = !DeskLayout.loop }, size = 17.dp, tint = if (DeskLayout.loop) Ed.Accent else Ed.Dim)
            IconBtn(if (DeskLayout.mute) Icon.Mute else Icon.Volume, { DeskLayout.mute = !DeskLayout.mute }, size = 17.dp, tint = if (DeskLayout.mute) Ed.Accent else Ed.Text)
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(8.dp))
                IconBtn(Icon.Prev, onPrev, size = 17.dp)
                IconBtn(if (playing) Icon.Pause else Icon.Play, onPlay, total > 0, size = 20.dp)
                IconBtn(Icon.Next, onNext, size = 17.dp)
                Spacer(Modifier.width(8.dp))
                Row(Modifier.clip(RoundedCornerShape(7.dp)).background(Ed.Field).padding(horizontal = 10.dp, vertical = 5.dp)) {
                    Text(timecode(time), color = Ed.Text, fontSize = 12.sp, maxLines = 1)
                    Text("  /  ${timecode(total)}", color = Ed.Dim, fontSize = 12.sp, maxLines = 1)
                }
            }
            Tip(LocalEditorLabels.current.prop(Prop.SNAPSHOT)) { IconBtn(Icon.Camera, onSnapshot, total > 0, size = 17.dp) }
            IconBtn(Icon.Full, onFull, size = 17.dp)
        }
    }
}

/** `EditorLabels.deskTools` ke number. */
internal const val DESK_ALL = 17
internal const val DESK_IMPORT = 18
internal const val DESK_SORT = 19   // iske aage teen kram
internal const val DESK_BROLL = 23
internal const val DESK_EXPORT = 24
internal const val DESK_MUSIC = 28

/** Toolbar ka ek button. `key` = keyboard; `on` = chalu wala peela; `lead` = isse pehle ek lakeer. */
internal class DeskTool(val icon: Icon, val name: String, val key: Shortcut? = null, val enabled: Boolean = true, val on: Boolean = false, val lead: Boolean = false, val onClick: () -> Unit)

/** Mouse rukne par naam. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Tip(name: String, key: Shortcut? = null, content: @Composable () -> Unit) = TooltipBox(
    TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
    { PlainTooltip(containerColor = Ed.Field, contentColor = Ed.Text) { Text(if (key == null) name else "$name  (${key.label()})", color = Ed.Text, fontSize = 12.sp) } },
    rememberTooltipState(), focusable = false, content = content)

@Composable
private fun ToolButton(t: DeskTool) {
    if (t.lead) Box(Modifier.padding(horizontal = 4.dp).width(1.dp).height(18.dp).background(Ed.Line))
    Tip(t.name, t.key) {
        Box(Modifier.clip(RoundedCornerShape(6.dp)).background(if (t.on) Ed.Accent.copy(alpha = 0.14f) else Color.Transparent)) {
            IconBtn(t.icon, t.onClick, t.enabled, size = 17.dp, tint = if (t.on) Ed.Accent else Ed.Text)
        }
    }
}

/** Timeline ke upar: baayen kaatne wale auzaar; daayen chipakna, beat, zoom, fit. */
@Composable
internal fun DeskTimelineBar(left: List<DeskTool>, right: List<DeskTool>, onFit: () -> Unit, zoom: Float, least: Float, onZoom: (Float) -> Unit) {
    val names = LocalEditorLabels.current.deskTools.split(',')
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) { left.forEach { ToolButton(it) } }
        right.forEach { ToolButton(it) }
        Box(Modifier.padding(horizontal = 4.dp).width(1.dp).height(18.dp).background(Ed.Line))
        Tip(names[14], DeskKey.ZOOM_OUT) { IconBtn(Icon.Minus, { onZoom((zoom * 0.8f).coerceAtLeast(least)) }, size = 17.dp) }
        // guna ke hisaab se: chhote aur bade dono zoom par barabar chale
        ThinSlider(ln(zoom), { onZoom(exp(it).coerceIn(least, DESK_ZOOM_MAX)) }, ln(least)..ln(DESK_ZOOM_MAX), Modifier.width(110.dp), color = Ed.Text)
        Tip(names[15], DeskKey.ZOOM_IN) { IconBtn(Icon.Plus, { onZoom((zoom * 1.25f).coerceAtMost(DESK_ZOOM_MAX)) }, size = 17.dp) }
        Tip(names[16], DeskKey.FIT) { IconBtn(Icon.Fit, onFit, size = 17.dp) }
    }
}

/** Preview par: teen-teen hisson ki jaali, aur wo ghera jiske andar text har screen par poora dikhta hai (90% / 80%). */
@Composable
internal fun SafeZone() = Canvas(Modifier.fillMaxSize()) {
    val thin = 1.dp.toPx()
    for (k in 1..2) {
        drawLine(Color(0x66FFFFFF), Offset(size.width * k / 3, 0f), Offset(size.width * k / 3, size.height), thin)
        drawLine(Color(0x66FFFFFF), Offset(0f, size.height * k / 3), Offset(size.width, size.height * k / 3), thin)
    }
    for ((part, color) in listOf(0.9f to Color(0xCCFFFFFF), 0.8f to Ed.Accent))
        drawRect(color, Offset(size.width * (1 - part) / 2, size.height * (1 - part) / 2), Size(size.width * part, size.height * part), style = Stroke(thin * 1.5f))
}
