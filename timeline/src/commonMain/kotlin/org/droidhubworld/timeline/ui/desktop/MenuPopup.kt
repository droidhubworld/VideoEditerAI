package org.droidhubworld.timeline.ui.desktop

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.ui.Ed
import org.droidhubworld.timeline.ui.EdIcon

/** Do hisson ke beech ki lakeer. */
internal val MENU_LINE get() = MenuEntry("")

/** `at` (poori window me) par khulne wala menu; jagah kam ho to ulti taraf. `strong` = peela ghera (timeline ki clip). */
@Composable
internal fun ContextMenu(at: Offset, items: List<MenuEntry>, onClose: () -> Unit, strong: Boolean = false) {
    val place = remember(at) { object : PopupPositionProvider {
        override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize) = IntOffset(
            at.x.toInt().coerceAtMost(windowSize.width - popupContentSize.width - 4).coerceAtLeast(0),
            (if (at.y + popupContentSize.height + 4 > windowSize.height && at.y > popupContentSize.height) at.y.toInt() - popupContentSize.height else at.y.toInt())
                .coerceAtMost(windowSize.height - popupContentSize.height - 4).coerceAtLeast(0))
    } }
    Popup(place, onClose, PopupProperties(focusable = true)) { MenuCard(items, onClose, strong) }
}

/** Kisi button / naam ke theek neeche khulne wala menu. */
@Composable
internal fun DropMenu(items: List<MenuEntry>, onClose: () -> Unit) = Popup(BELOW, onClose, PopupProperties(focusable = true)) { MenuCard(items, onClose) }

private val BELOW = object : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize) =
        IntOffset(anchorBounds.left.coerceAtMost(windowSize.width - popupContentSize.width).coerceAtLeast(0), anchorBounds.bottom)
}
private val BESIDE = object : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize) =
        IntOffset(if (anchorBounds.right + popupContentSize.width <= windowSize.width) anchorBounds.right else maxOf(0, anchorBounds.left - popupContentSize.width),
            anchorBounds.top.coerceAtMost(windowSize.height - popupContentSize.height).coerceAtLeast(0))
}

@Composable
private fun MenuCard(items: List<MenuEntry>, onClose: () -> Unit, strong: Boolean = false, focus: Boolean = true) {
    val keys = remember { FocusRequester() }
    if (focus) LaunchedEffect(Unit) { runCatching { keys.requestFocus() } }   // Esc = band
    val shape = RoundedCornerShape(8.dp)
    var inner by remember { mutableStateOf(-1) }   // kaun sa andar ka menu khula hai
    val icons = items.any { it.icon != null }
    val checks = items.any { it.checked != null }
    Column(Modifier.then(if (focus) Modifier.onPreviewKeyEvent { (it.key == Key.Escape).also { esc -> if (esc && it.type == KeyEventType.KeyDown) onClose() } }.focusRequester(keys).focusable() else Modifier).padding(2.dp).shadow(12.dp, shape).clip(shape).background(Ed.Bg).border(1.dp, if (strong) Ed.Accent else Color(0xFF3A3A46), shape)
        .width(IntrinsicSize.Max).widthIn(min = 190.dp).verticalScroll(rememberScrollState()).padding(5.dp)) {
        items.forEachIndexed { i, item ->
            if (item.label.isEmpty()) { Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp).background(Color(0xFF3A3A46))); return@forEachIndexed }
            val source = remember { MutableInteractionSource() }
            val over by source.collectIsHoveredAsState()
            LaunchedEffect(over) { if (over) inner = if (item.items != null && item.enabled) i else -1 }
            val color = if (!item.enabled || item.soon) Ed.Dim.copy(alpha = if (item.enabled) 1f else 0.5f) else Ed.Text
            Box {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp)).background(if ((over || inner == i) && item.enabled) Color(0xFF34343F) else Color.Transparent).hoverable(source)
                    .clickable(enabled = item.enabled) { if (item.items != null) inner = i else { onClose(); item.onClick() } }.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    if (checks) Text(if (item.checked == true) "✓" else "", Modifier.width(18.dp), color = Ed.Accent, fontSize = 12.sp, maxLines = 1)
                    if (icons) Box(Modifier.width(24.dp)) { item.icon?.let { EdIcon(it, 15.dp, color) } }
                    Text(item.label, color = color, fontSize = 13.sp, maxLines = 1)
                    Spacer(Modifier.weight(1f).widthIn(min = 28.dp))
                    if (item.soon) Text("•", color = Ed.Accent, fontSize = 13.sp)
                    item.key?.let { Text(it.label(), Modifier.padding(start = 8.dp), color = Ed.Dim, fontSize = 12.sp, maxLines = 1) }
                    if (item.items != null) Text("›", color = Ed.Dim, fontSize = 16.sp, lineHeight = 13.sp)
                }
                if (inner == i && item.items != null) Popup(BESIDE) { MenuCard(item.items, onClose, focus = false) }
            }
        }
    }
}

/**
 * Mac ka menu bar na ho (Windows, Ubuntu): window ke andar wahi menu. Ek khula ho to doosre naam par mouse le jaane se wahi khulta hai;
 * isliye popup keyboard nahi leta aur Esc `deskPress` sambhalta hai (`DeskLayout.menu`).
 */
@Composable
internal fun MenuRow(menus: List<Pair<String, List<MenuEntry>>>) {
    var over by remember { mutableStateOf(-1) }
    var closed by remember { mutableStateOf(-1) }   // khule naam par dobara click = band (popup pehle hi band kar chuka hota hai)
    DisposableEffect(Unit) { onDispose { DeskLayout.menu = -1 } }
    org.droidhubworld.timeline.preview.PanelBackHandler(DeskLayout.menu >= 0) { DeskLayout.menu = -1 }   // tablet ka Back
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 4.dp)) {
        menus.forEachIndexed { i, (title, items) ->
            val on = DeskLayout.menu == i
            Box {
                Text(title, Modifier.clip(RoundedCornerShape(6.dp)).background(if (on) Ed.Accent else Color.Transparent)
                    .pointerInput(i) {
                        awaitPointerEventScope {
                            while (true) when (awaitPointerEvent(PointerEventPass.Initial).type) {
                                PointerEventType.Enter -> { over = i; if (DeskLayout.menu >= 0) DeskLayout.menu = i }
                                PointerEventType.Exit -> { if (over == i) over = -1; closed = -1 }
                            }
                        }
                    }.clickable { if (closed != i) DeskLayout.menu = i; closed = -1 }.padding(horizontal = 11.dp, vertical = 4.dp),
                    color = if (on) Ed.Deep else Ed.Text, fontSize = 13.sp)
                if (on) Popup(BELOW, { DeskLayout.menu = -1; closed = if (over == i) i else -1 }) { MenuCard(items, { DeskLayout.menu = -1 }, focus = false) }
            }
        }
    }
}

/**
 * Mouse ka daayan button (Mac par Ctrl + click bhi). `deep` = andar walon se pehle; false = tabhi jab andar kisi ne na liya ho.
 * Tablet par: der tak dabao aur bina hilaye chhodo (hilane par khinchna, `mouseDrag`).
 * `onMenu` ko poori window me jagah milti hai; baayen wale kaam us click par nahi chalte.
 */
@Composable
internal fun Modifier.rightClick(deep: Boolean = true, onMenu: (inside: Offset, window: Offset) -> Unit): Modifier {
    val act by rememberUpdatedState(onMenu)
    val box = remember { arrayOfNulls<LayoutCoordinates>(1) }
    return onGloballyPositioned { box[0] = it }.pointerInput(Unit) {
        awaitPointerEventScope {
            var press: PointerInputChange? = null   // ungli jo abhi hili nahi
            var held = false   // chhodne tak neeche ke khinchne / click wale kaam kuchh na dekhein
            while (true) {
                val e = awaitPointerEvent(if (deep) PointerEventPass.Initial else PointerEventPass.Main)
                val change = e.changes.firstOrNull() ?: continue
                if (change.type == PointerType.Touch) {
                    val first = press
                    when {
                        e.type == PointerEventType.Press -> press = change.takeIf { e.changes.size == 1 && (deep || !change.isConsumed) }
                        first == null -> Unit
                        (change.position - first.position).getDistance() > viewConfiguration.touchSlop -> press = null
                        e.type == PointerEventType.Release -> {
                            press = null
                            if (change.uptimeMillis - first.uptimeMillis >= viewConfiguration.longPressTimeoutMillis) {
                                change.consume(); act(change.position, box[0]?.takeIf { it.isAttached }?.localToWindow(change.position) ?: change.position)
                            }
                        }
                    }
                    continue
                }
                if (e.type == PointerEventType.Press && (deep || !change.isConsumed) && (e.buttons.isSecondaryPressed || DeskSystem.os == DeskOs.MAC && e.buttons.isPrimaryPressed && e.keyboardModifiers.isCtrlPressed)) {
                    held = true
                    act(change.position, box[0]?.takeIf { it.isAttached }?.localToWindow(change.position) ?: change.position)
                }
                if (held) e.changes.forEach { it.consume() }
                if (e.type == PointerEventType.Release) held = false
            }
        }
    }
}
