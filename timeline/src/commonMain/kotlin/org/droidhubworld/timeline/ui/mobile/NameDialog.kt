package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.ui.DialogButtons

/** Phone par naam poochna. Dialog ka niyam (user, 31 disambar): upar ✕ nahi, daayan-neeche likhe hue button. */
@Composable
internal fun NameDialog(title: String, start: String, onName: (String) -> Unit, onClose: () -> Unit) {
    val s = LocalEditorLabels.current; var value by remember { mutableStateOf(start) }; val focus = remember { FocusRequester() }
    fun done() { if (value.isNotBlank()) { onName(value.trim()); onClose() } }
    Dialog(onDismissRequest = onClose) {
        LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
        Column(Modifier.widthIn(max = 360.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0xFF23232A)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(title, color = Mo.Text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            BasicTextField(value, { value = it.take(40) }, Modifier.fillMaxWidth().focusRequester(focus).clip(RoundedCornerShape(12.dp)).background(PaneFill).border(1.dp, Mo.Pick, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
                textStyle = TextStyle(Mo.Text, 15.sp), cursorBrush = SolidColor(Mo.Pick), singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { done() }))
            DialogButtons(s.cancel to onClose, s.done to ::done)
        }
    }
}
