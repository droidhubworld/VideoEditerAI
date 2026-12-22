package org.droidhubworld.timeline.ui.desktop

import org.droidhubworld.timeline.ui.CloseCircle
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.ui.*

/** Desktop ka gehra dialog: upar ✕ aur naam. */
@Composable
internal fun DeskDialog(title: String, onClose: () -> Unit, width: Dp = 380.dp, focus: Boolean = true, content: @Composable ColumnScope.() -> Unit) =
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        val keys = remember { FocusRequester() }
        if (focus) LaunchedEffect(Unit) { runCatching { keys.requestFocus() } }   // andar likhne ka khana ho to keyboard uske paas
        Column(Modifier.onPreviewKeyEvent { (it.key == Key.Escape).also { esc -> if (esc && it.type == KeyEventType.KeyDown) onClose() } }.focusRequester(keys).focusable().width(width).heightIn(max = 620.dp).clip(RoundedCornerShape(12.dp)).background(Ed.Bg).border(1.dp, Ed.Line, RoundedCornerShape(12.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CloseCircle(onClose)
                Text(title, Modifier.weight(1f), color = Ed.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            content()
        }
    }

/** Saare shortcut: menu wale menu se hi, baaki `more` se. Is system ki keys me. */
@Composable
internal fun ShortcutsDialog(menus: List<Pair<String, List<MenuEntry>>>, more: Pair<String, List<Pair<String, String>>>, onClose: () -> Unit) {
    val groups = menus.map { (title, items) -> title to items.mapNotNull { e -> e.key?.let { e.label to it.label() } } }.filter { it.second.isNotEmpty() }
    val columns = listOf(groups.filterIndexed { i, _ -> i != 1 }, listOfNotNull(groups.getOrNull(1)), listOf(more))   // Edit sabse lamba: apna khana
    DeskDialog(LocalEditorLabels.current.menuItems.split(',')[15], onClose, 860.dp) {
        Row(Modifier.verticalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            columns.forEach { column -> Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                column.forEachIndexed { i, (title, rows) ->
                    Text(title, Modifier.padding(top = if (i > 0) 12.dp else 0.dp), color = Ed.Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    rows.forEach { (name, key) ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(name, Modifier.weight(1f), color = Ed.Text, fontSize = 12.sp, lineHeight = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(key, Modifier.clip(RoundedCornerShape(5.dp)).background(Ed.Field).border(1.dp, Ed.Line, RoundedCornerShape(5.dp)).padding(horizontal = 7.dp, vertical = 2.dp), color = Ed.Text, fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }
            } }
        }
    }
}

@Composable
internal fun AboutDialog(onClose: () -> Unit) {
    val s = LocalEditorLabels.current
    DeskDialog(s.word(Word.ABOUT), onClose, 320.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            EdIcon(Icon.Scissors, 34.dp, Ed.Accent)
            Column {
                Text("JugnuClip Pro", color = Ed.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                if (DeskSystem.version.isNotEmpty()) Text("${s.word(Word.VERSION)} ${DeskSystem.version}", color = Ed.Dim, fontSize = 12.sp)
            }
        }
    }
}

/** Media ka naam badalna; Enter = theek. */
@Composable
internal fun RenameDialog(name: String, onName: (String) -> Unit, title: String? = null, onClose: () -> Unit) {
    val s = LocalEditorLabels.current
    var value by remember { mutableStateOf(name) }
    val focus = remember { FocusRequester() }
    fun done() { onName(value.trim()); onClose() }
    DeskDialog(title ?: s.word(Word.RENAME), onClose, focus = false) {
        LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }   // dialog ke andar: bahar se khana abhi bana hi nahi hota
        DarkInput(value, { value = it }, Modifier.fillMaxWidth().focusRequester(focus).onPreviewKeyEvent { (it.key == Key.Enter || it.key == Key.NumPadEnter).also { hit -> if (hit && it.type == KeyEventType.KeyDown) done() } })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            Text(s.done, Modifier.clip(RoundedCornerShape(7.dp)).background(Ed.Accent).clickable(onClick = ::done).padding(horizontal = 16.dp, vertical = 6.dp), color = Ed.Deep, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}
