package org.droidhubworld.timeline.ui.desktop

import org.droidhubworld.timeline.host.AppHelp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.DesktopProject
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.host.MenuEntry
import org.droidhubworld.timeline.host.NativeMenu
import org.droidhubworld.timeline.ui.Ed
import org.droidhubworld.timeline.ui.EdIcon
import org.droidhubworld.timeline.ui.Icon

/** Editor ke tukde (phone wale hi): desktop inhe sirf alag jagah rakhta hai, isliye dono me ek se option. */
internal class DesktopSlots(
    val stage: @Composable BoxScope.() -> Unit,
    val stageTop: @Composable () -> Unit,
    val transport: @Composable () -> Unit,
    val tracks: @Composable (Modifier) -> Unit,
    val inspector: @Composable () -> Unit,
    val panelLayer: @Composable () -> Unit,
)

/** Design jaisa gol, ghera hua panel. */
internal fun Modifier.deskPanel() = clip(RoundedCornerShape(10.dp)).background(Ed.Bg).border(1.dp, Ed.Line, RoundedCornerShape(10.dp))

/** Upar header; beech me library, preview, inspector; neeche toolbar aur poori chaudai ki timeline. */
@Composable
internal fun DesktopFrame(
    slots: DesktopSlots, full: Boolean, recording: Boolean, library: @Composable (Modifier) -> Unit,
    menus: List<Pair<String, List<MenuEntry>>>, export: MenuEntry, project: DesktopProject?, dirty: Boolean, onSoon: () -> Unit, onShortcuts: () -> Unit, onSettings: () -> Unit,
    /** Inspector me koi tool khula hai: band kiya hua ho to bhi dikhao. */
    tool: Boolean, toolbar: @Composable () -> Unit,
    /** Panel ka naap khinch kar chhoda gaya. */
    onSized: () -> Unit = {},
) {
    // app ke apne menu bar me bhejo; editor band ho to khali
    if (NativeMenu.available) {
        SideEffect { NativeMenu.publish(menus) }
        DisposableEffect(Unit) { onDispose { NativeMenu.publish(emptyList()) } }
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Ed.Deep)) {
        // khinch kar chuna naap, warna khidki ke hisaab se
        val widest = maxOf(300.dp, maxWidth * 0.40f)
        val tallest = maxOf(220.dp, maxHeight * 0.62f)
        val left = DeskLayout.leftWidth.takeIf { it > 0 }?.dp?.coerceIn(260.dp, widest) ?: (maxWidth * 0.30f).coerceIn(320.dp, 460.dp)
        val right = DeskLayout.rightWidth.takeIf { it > 0 }?.dp?.coerceIn(280.dp, widest) ?: (maxWidth * 0.28f).coerceIn(310.dp, 400.dp)
        val below = DeskLayout.belowHeight.takeIf { it > 0 }?.dp?.coerceIn(160.dp, tallest) ?: (maxHeight * 0.36f).coerceIn(220.dp, 360.dp)
        // View / Window menu se band kiye panel: baaki unki jagah le lete hain
        val media = DeskLayout.media && !full
        val stage = DeskLayout.preview || full
        val inspector = (DeskLayout.inspector || tool) && !full
        val timeline = DeskLayout.timeline && !full
        val top = media || stage || inspector
        Column(Modifier.fillMaxSize().padding(6.dp)) {
            if (!full) Column(Modifier.padding(bottom = 6.dp).locked(recording)) {
                if (!NativeMenu.available) MenuRow(menus)
                Header(project, dirty, export, onSoon, onShortcuts, onSettings)
            }
            if (top) Row(Modifier.fillMaxWidth().weight(1f)) {
                if (media) library((if (stage) Modifier.width(left) else Modifier.weight(1f)).fillMaxHeight().deskPanel().locked(recording))
                if (media && stage) Splitter(false, { d -> DeskLayout.leftWidth = (left.value + d).coerceIn(260f, widest.value) }, onSized)
                else if (media && inspector) Spacer(Modifier.width(6.dp))
                if (stage) Column(Modifier.weight(1f).fillMaxHeight().deskPanel().locked(recording)) {
                    if (!full) slots.stageTop()
                    Box(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 8.dp).clipToBounds()) {
                        // zoom: poora preview (chaukhate, handle samet) bada-chhota
                        Box(Modifier.matchParentSize().graphicsLayer { scaleX = DeskLayout.view; scaleY = DeskLayout.view }) { slots.stage(this) }
                    }
                    slots.transport()
                }
                if (inspector && stage) Splitter(false, { d -> DeskLayout.rightWidth = (right.value - d).coerceIn(280f, widest.value) }, onSized)
                if (inspector) Box((if (stage || media) Modifier.width(right) else Modifier.weight(1f)).fillMaxHeight().deskPanel().locked(recording)) {
                    slots.inspector()
                    slots.panelLayer()
                }
            }
            if (timeline && top) Splitter(true, { d -> DeskLayout.belowHeight = (below.value - d).coerceIn(160f, tallest.value) }, onSized)
            if (timeline) Column(Modifier.fillMaxWidth().then(if (top) Modifier else Modifier.weight(1f)).deskPanel()) {
                Box(Modifier.locked(recording)) { toolbar() }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Ed.Line))
                slots.tracks(Modifier.fillMaxWidth().then(if (top) Modifier.height(below) else Modifier.weight(1f)).locked(recording))
            }
        }
    }
}

/** Record ke dauran: is hisse par kuchh na dabe (record ka dabba in sabke upar tairta hai). */
private fun Modifier.locked(on: Boolean) = if (!on) this else pointerInput(Unit) {
    awaitPointerEventScope { while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() } }
}

/** Naam, project, save ki halat ... workspace, shortcuts, settings, account, Export. */
@Composable
private fun Header(project: DesktopProject?, dirty: Boolean, export: MenuEntry, onSoon: () -> Unit, onShortcuts: () -> Unit, onSettings: () -> Unit) {
    val s = LocalEditorLabels.current
    val n = s.deskItems.split(',')
    Row(Modifier.fillMaxWidth().deskPanel().padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        project?.onBack?.let { back -> Box(Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = back).padding(4.dp)) { EdIcon(Icon.Back, 18.dp, Ed.Text) } }
        EdIcon(Icon.Scissors, 22.dp, Ed.Accent)
        Text("JugnuClip Pro", color = Ed.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Box(Modifier.width(1.dp).height(20.dp).background(Ed.Line))
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (project != null) {
                Text(project.name, Modifier.weight(1f, fill = false), color = Ed.Text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                // dabao: abhi save karo
                Text("• " + if (dirty) s.unsaved else if (project.autoSave) n[26] else s.saved,
                    Modifier.clip(RoundedCornerShape(6.dp)).clickable(enabled = dirty, onClick = project.onSave).padding(4.dp), color = if (dirty) Ed.Accent else Ed.Dim, fontSize = 12.sp, maxLines = 1)
                project.onAutoSave?.let { set -> Text((if (project.autoSave) "☑ " else "☐ ") + s.autoSave,
                    Modifier.clip(RoundedCornerShape(6.dp)).clickable { set(!project.autoSave) }.padding(4.dp), color = Ed.Dim, fontSize = 12.sp, maxLines = 1) }
                project.onNew?.let { Chip("＋ ${s.newProject}", onClick = it) }
            }
        }
        Box {
            var open by remember { mutableStateOf(false) }
            val names = spaces(s)
            Chip("${names[DeskLayout.space]}  ▾", border = true) { open = true }
            if (open) DropMenu(names.mapIndexed { i, name -> MenuEntry(name, checked = DeskLayout.space == i) { DeskLayout.workspace(i) } }, { open = false })
        }
        Chip(n[5], Icon.Keyboard, onClick = onShortcuts)
        Chip(n[6], Icon.Gear, onClick = onSettings)
        Box(Modifier.size(28.dp).clip(CircleShape).background(Ed.Field).border(1.dp, Ed.Line, CircleShape).clickable { project?.help?.invoke(AppHelp.ACCOUNT) ?: onSoon() }, contentAlignment = Alignment.Center) { EdIcon(Icon.User, 16.dp, Ed.Dim) }
        Text("${export.label}  ↗", Modifier.clip(RoundedCornerShape(7.dp)).background(if (export.enabled) Ed.Accent else Ed.Line)
            .clickable(enabled = export.enabled, onClick = export.onClick).padding(horizontal = 18.dp, vertical = 7.dp), color = Ed.Deep, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
internal fun Chip(text: String, icon: Icon? = null, border: Boolean = false, color: androidx.compose.ui.graphics.Color = Ed.Text, onClick: () -> Unit) {
    val shape = RoundedCornerShape(7.dp)
    Row(Modifier.clip(shape).then(if (border) Modifier.border(1.dp, Ed.Line, shape) else Modifier).clickable(onClick = onClick).padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(text, color = color, fontSize = 12.sp, maxLines = 1)
        if (icon != null) EdIcon(icon, 15.dp, color)
    }
}
