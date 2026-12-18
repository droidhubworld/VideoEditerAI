package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.ui.*

/** Preview ke upar daayen tairti hui: save (agar baaki), export, ⋮. Alag patti nahi: preview poori screen ke upar tak. */
@Composable
internal fun MobileTopBar(
    onSave: (() -> Unit)?, dirty: Boolean, canExport: Boolean, onExport: () -> Unit,
    onNew: (() -> Unit)?, autoSave: Boolean = false, onAutoSave: ((Boolean) -> Unit)? = null,
) {
    val s = LocalEditorLabels.current
    var menu by remember { mutableStateOf(false) }
    val glass = Color.Black.copy(alpha = 0.42f)   // video ke upar bhi saaf dikhe
    Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (onSave != null && dirty) Text(s.save, Modifier.clip(RoundedCornerShape(16.dp)).background(glass).clickable(onClick = onSave).padding(horizontal = 14.dp, vertical = 8.dp), color = Color.White, fontSize = 13.sp)
        Box(Modifier.size(40.dp).clip(CircleShape).background(glass), contentAlignment = Alignment.Center) { IconBtn(Icon.Upload, onExport, canExport, size = 24.dp, tint = Color.White) }
        Box {
            Box(Modifier.size(40.dp).clip(CircleShape).background(glass), contentAlignment = Alignment.Center) { IconBtn(Icon.More, { menu = true }, size = 22.dp, tint = Color.White) }
            DropdownMenu(menu, { menu = false }, containerColor = Mo.Surface) {
                if (onAutoSave != null) DropdownMenuItem({ Text(s.autoSave, color = Mo.Text) }, { onAutoSave(!autoSave) },
                    leadingIcon = { Checkbox(autoSave, null, Modifier.size(20.dp)) })
                if (onNew != null) DropdownMenuItem({ Text(s.newProject, color = Mo.Text) }, { menu = false; onNew() }, leadingIcon = { EdIcon(Icon.Plus, 20.dp, Mo.Text) })
            }
        }
    }
}

/** Neeche ke tools; chuni clip ho to baayen "chhodo" wala gol button. */
/** Tool-patti ka scroll, popup khulne-band hone par bhi wahin rahe (PopupHost har patti ke liye alag deta hai). */
internal val LocalToolbarScroll = androidx.compose.runtime.compositionLocalOf<androidx.compose.foundation.ScrollState?> { null }

@Composable
internal fun MobileToolbar(onCollapse: (() -> Unit)?, tools: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().background(Mo.Surface).padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onCollapse != null) Box(Modifier.padding(start = 10.dp).size(40.dp).clip(CircleShape).background(Mo.Bg).clickable(onClick = onCollapse), contentAlignment = Alignment.Center) {
            EdIcon(Icon.Down, 22.dp, Mo.Text)
        }
        Row(Modifier.weight(1f).horizontalScroll(LocalToolbarScroll.current ?: rememberScrollState()), verticalAlignment = Alignment.Top, content = tools)
    }
}

@Composable
internal fun MobileTool(icon: Icon, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    val color = if (enabled) Mo.Text else Mo.Dim.copy(alpha = 0.45f)
    Column(Modifier.widthIn(min = 70.dp).clickable(enabled = enabled, onClick = onClick).padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        EdIcon(icon, 22.dp, color)
        Text(label, color = color, fontSize = 11.sp, lineHeight = 13.sp, maxLines = 2, textAlign = TextAlign.Center)
    }
}

/** Tools ke samooh ke beech patli lakeer. */
@Composable
internal fun RowScope.ToolDivider() = Box(Modifier.padding(horizontal = 6.dp).align(Alignment.CenterVertically).width(1.dp).height(34.dp).background(Mo.Dim.copy(alpha = 0.4f)))
