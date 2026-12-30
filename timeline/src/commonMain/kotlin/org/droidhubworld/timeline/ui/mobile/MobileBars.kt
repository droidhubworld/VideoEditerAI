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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.ui.*

/** Preview ke upar ki tairti cheezein: `shown` na ho to narmi se upar sarak kar gayab, wapas usi raaste. */
@Composable
internal fun TopSlide(shown: Boolean, modifier: Modifier, content: @Composable () -> Unit) = androidx.compose.animation.AnimatedVisibility(shown, modifier,
    enter = androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(240)) { -it } + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(240)),
    exit = androidx.compose.animation.slideOutVertically(androidx.compose.animation.core.tween(200)) { -it } + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160))) { content() }

/** Preview ke upar daayen tairti hui: save (agar baaki), export, ⋮. Alag patti nahi: preview poori screen ke upar tak. */
@Composable
internal fun MobileTopBar(
    onSave: (() -> Unit)?, dirty: Boolean, canExport: Boolean, onExport: () -> Unit,
    onNew: (() -> Unit)?, autoSave: Boolean = false, onAutoSave: ((Boolean) -> Unit)? = null,
    onRec: (() -> Unit)? = null, onBack: (() -> Unit)? = null, onMedia: (() -> Unit)? = null, onFrame: (() -> Unit)? = null, onTemplate: (() -> Unit)? = null,
) {
    val s = LocalEditorLabels.current
    var menu by remember { mutableStateOf(false) }
    val glass = Mo.Glass   // video ke upar bhi saaf dikhe
    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        // sirf debug build: editor-log ka REC (dobara dabane par file ban jaati hai)
        if (onRec != null && org.droidhubworld.timeline.debug.EditorLog.available) {
            val rec = org.droidhubworld.timeline.debug.EditorLog.recording
            var secs by remember { mutableStateOf(0) }
            androidx.compose.runtime.LaunchedEffect(rec) { secs = 0; while (rec) { kotlinx.coroutines.delay(1000); secs++ } }
            Row(Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(if (rec) Color(0xFFD32F2F) else glass).clickable(onClick = onRec).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(if (rec) Color.White else Color(0xFFFF5252)))
                Text(if (rec) "REC ${secs / 60}:${(secs % 60).toString().padStart(2, '0')} ■" else "REC", color = Color.White, fontSize = 13.sp)
            }
        }
        if (onSave != null && dirty) Text(s.save, Modifier.glass().clickable(onClick = onSave).padding(horizontal = 14.dp, vertical = 9.dp), color = Color.White, fontSize = 13.sp)
        Row(Modifier.height(36.dp).glass().clickable(enabled = canExport, onClick = onExport).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val color = Color.White.copy(alpha = if (canExport) 1f else 0.4f)
            EdIcon(Icon.Upload, 15.dp, color)
            Text(s.prop(Prop.PHONE_EXPORT), color = color, fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
        }
        Box {
            Box(Modifier.size(36.dp).glass(CircleShape).clickable { menu = true }, contentAlignment = Alignment.Center) { EdIcon(Icon.More, 20.dp, Color.White) }
            DropdownMenu(menu, { menu = false }, containerColor = Mo.Surface) {
                if (onAutoSave != null) DropdownMenuItem({ Text(s.autoSave, color = Mo.Text) }, { onAutoSave(!autoSave) },
                    leadingIcon = { Checkbox(autoSave, null, Modifier.size(20.dp), colors = androidx.compose.material3.CheckboxDefaults.colors(checkedColor = Mo.Pick, checkmarkColor = Mo.Bg)) })
                if (onMedia != null) DropdownMenuItem({ Text(s.prop(Prop.MEDIA_NAMES).substringBefore(','), color = Mo.Text) }, { menu = false; onMedia() }, leadingIcon = { EdIcon(Icon.Folder, 20.dp, Mo.Text) })
                if (onFrame != null) DropdownMenuItem({ Text(s.prop(Prop.FRAME_SAVE), color = Mo.Text) }, { menu = false; onFrame() }, leadingIcon = { EdIcon(Icon.Picture, 20.dp, Mo.Text) })
                if (onTemplate != null) DropdownMenuItem({ Text(s.prop(Prop.TPL_NAMES).substringBefore('|').substringBefore(','), color = Mo.Text) }, { menu = false; onTemplate() }, leadingIcon = { EdIcon(Icon.Clapper, 20.dp, Mo.Text) })
                if (onBack != null) DropdownMenuItem({ Text(s.prop(Prop.PHONE_HOME), color = Mo.Text) }, { menu = false; onBack() }, leadingIcon = { EdIcon(Icon.Home, 20.dp, Mo.Text) })
                if (onNew != null) DropdownMenuItem({ Text(s.newProject, color = Mo.Text) }, { menu = false; onNew() }, leadingIcon = { EdIcon(Icon.Plus, 20.dp, Mo.Text) })
            }
        }
    }
}

/** Debug-log ke liye: abhi ki timeline (tool tap ke samay). */
internal val LocalLogTimeline = androidx.compose.runtime.compositionLocalOf<org.droidhubworld.timeline.model.Timeline?> { null }

/** Tool-patti ka scroll, popup khulne-band hone par bhi wahin rahe (PopupHost har patti ke liye alag deta hai). */
internal val LocalToolbarScroll = androidx.compose.runtime.compositionLocalOf<androidx.compose.foundation.ScrollState?> { null }

/** Main menu me har tool ki chaudai (0 = apne aap). */
private val LocalToolWidth = androidx.compose.runtime.compositionLocalOf { 0.dp }

/** `fit` = ek nazar me kitne tool (0 = apni chaudai). Oonchai hamesha ek: naam ek line ka ho ya do ka, timeline upar-neeche na uchhle. */
@Composable
internal fun MobileToolbar(onCollapse: (() -> Unit)?, fit: Float = 0f, tools: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().height(64.dp).background(Mo.Surface), verticalAlignment = Alignment.CenterVertically) {
        if (onCollapse != null) Box(Modifier.padding(start = 10.dp).size(40.dp).clip(CircleShape).background(Mo.Bg).clickable(onClick = onCollapse), contentAlignment = Alignment.Center) {
            EdIcon(Icon.Down, 22.dp, Mo.Text)
        }
        val scroll = LocalToolbarScroll.current ?: rememberScrollState()
        // pehle `fit` tool bina scroll ke dikhen; 45dp se tang nahi (usse chhote phone par scroll).
        // Chaudai window se: yahan BoxWithConstraints patti badalne ke animation me crash karata hai ("LayoutNode not found in RectList")
        val window = LocalWindowInfo.current.containerSize.width
        val each = if (fit > 0) with(LocalDensity.current) { maxOf(43.dp, ((window / density).dp - if (onCollapse != null) 52.dp else 0.dp) / fit) } else 0.dp
        CompositionLocalProvider(LocalToolWidth provides each) {
            SmallText { Row(Modifier.weight(1f).fillMaxHeight().horizontalScroll(scroll), verticalAlignment = Alignment.Top, content = tools) }
        }
    }
}

@Composable
internal fun MobileTool(icon: Icon, label: String, enabled: Boolean = true, soon: Boolean = false, onClick: () -> Unit) {
    val labels = LocalEditorLabels.current
    val timelineNow = LocalLogTimeline.current
    val tapped = {
        org.droidhubworld.timeline.debug.EditorLog.tap(label, when (label) { labels.split -> "split"; labels.delete -> "delete"; labels.duplicate -> "duplicate"; else -> null }, timelineNow)
        onClick()
    }
    val color = if (!enabled) Mo.Dim.copy(alpha = 0.45f) else if (soon) Mo.Dim else Mo.Text
    val width = LocalToolWidth.current
    Column((if (width > 0.dp) Modifier.width(width) else Modifier.widthIn(min = 70.dp)).clickable(enabled = enabled, onClick = tapped).padding(horizontal = if (width > 0.dp) 1.dp else 6.dp, vertical = 0.dp).fillMaxHeight().padding(top = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        EdIcon(icon, 22.dp, color)
        Text(label, color = color, fontSize = if (width <= 0.dp) 11.sp else if (width < 47.dp) 9.sp else 10.sp, lineHeight = 12.5.sp, maxLines = 2, textAlign = TextAlign.Center)
    }
}

/** Tools ke samooh ke beech patli lakeer. */
@Composable
internal fun RowScope.ToolDivider() = Box(Modifier.padding(horizontal = 6.dp).align(Alignment.CenterVertically).width(1.dp).height(34.dp).background(Mo.Dim.copy(alpha = 0.4f)))
