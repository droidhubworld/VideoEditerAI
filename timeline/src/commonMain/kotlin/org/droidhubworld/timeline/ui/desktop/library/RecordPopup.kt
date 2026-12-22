package org.droidhubworld.timeline.ui.desktop.library

import org.droidhubworld.timeline.ui.CloseCircle
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.Chip
import org.droidhubworld.timeline.ui.desktop.MENU_LINE
import org.droidhubworld.timeline.ui.mobile.Teleprompter

private val RED = Color(0xFFE5484D)

/** Voiceover ki haalat jo desktop ko chahiye; `leave` = popup band (chalu record rakh kar). */
internal class DeskVoice(val session: VoiceSession, val prompter: Teleprompter, val leave: () -> Unit)

/**
 * Timeline ke upar tairta record ka dabba. ✓ / Esc = band (record ho rahi ho to rakh li jati hai), Cancel = chalu record fenk do.
 * Mic sirf record ke dauran khulta hai, isliye aawaz ki patti bhi tabhi hilti hai.
 */
@Composable
internal fun RecordPopup(host: TimelineHost, voice: DeskVoice, modifier: Modifier = Modifier) {
    val s = LocalEditorLabels.current
    val session = voice.session
    val recorder = host.recorder
    val recording = session.recording
    var countdown by remember { mutableStateOf(host.recall("countdown") != "0") }
    var left by remember { mutableStateOf(0) }   // ginti chal rahi hai: 3, 2, 1
    var input by remember { mutableStateOf(recorder?.input.orEmpty()) }
    val inputs by produceState(emptyList<String>()) { value = withContext(Dispatchers.Default) { recorder?.inputs.orEmpty() } }
    var level by remember { mutableStateOf(0f) }
    LaunchedEffect(recording) { while (recording) { level = maxOf(recorder?.level ?: 0f, level * .8f); delay(60) }; level = 0f }
    LaunchedEffect(left) { if (left > 0) { delay(1000); left--; if (left == 0) session.start() } }
    fun press() { if (recording) session.stop() else if (left > 0) left = 0 else if (countdown) left = 3 else session.start() }
    val keys = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { keys.requestFocus() } }
    val shape = RoundedCornerShape(12.dp)
    val standard = s.shelf(Shelf.DEFAULT_MIC)

    Column(modifier.width(500.dp).shadow(16.dp, shape).clip(shape).background(Ed.Bg).border(1.dp, Color(0xFF3A3A46), shape).pointerInput(Unit) { detectTapGestures { } }
        .onPreviewKeyEvent { e -> (e.key == Key.Escape).also { esc ->
            if (esc && e.type == KeyEventType.KeyDown) { if (left > 0) left = 0 else if (recording) session.stop() else voice.leave() }
        } }
        .focusRequester(keys).focusable().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CloseCircle({ left = 0; session.cancel(); voice.leave() })   // chalti recording phenk do; rakhni ho to ✓ Done
            EdIcon(Icon.Mic, 18.dp, RED)
            Text(s.shelf(Shelf.RECORD_TITLE), Modifier.weight(1f), color = Ed.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            fun use(name: String) { input = name; recorder?.input = name }
            Text(s.shelf(Shelf.INPUT), color = Ed.Dim, fontSize = 12.sp, lineHeight = 15.sp, maxLines = 1)
            PickBox(input.ifEmpty { standard }, listOf(MenuEntry(standard, checked = input.isEmpty()) { use("") }) + (if (inputs.isEmpty()) emptyList() else listOf(MENU_LINE)) + inputs.map { MenuEntry(it, checked = input == it) { use(it) } }, Modifier.weight(1f))
            CheckRow(s.shelf(Shelf.COUNTDOWN), countdown, Ed.Accent) { countdown = it; host.keep("countdown", if (it) "1" else "0") }
            Box(Modifier.width(1.dp).height(16.dp).background(Ed.Line))
            SwitchRow(s.teleprompter, voice.prompter.shown, Modifier.width(IntrinsicSize.Max)) { voice.prompter.shown = it }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { LevelBar(level); LevelBar(level * .94f) }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Ed.Field).border(1.dp, if (recording) RED else Color(0xFF3A3A46), RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.fillMaxWidth()) {
                Row(Modifier.align(Alignment.Center).clip(RoundedCornerShape(7.dp)).background(Color(0xFF33333C)).clickable(onClick = ::press).padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (left > 0) Text("$left", color = Ed.Accent, fontSize = 15.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold)
                    else Box(Modifier.size(11.dp).clip(if (recording) RoundedCornerShape(2.dp) else CircleShape).background(RED))
                    Text(if (recording) s.shelf(Shelf.STOP) else if (left > 0) s.cancel else s.shelf(Shelf.START), color = Ed.Text, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                Text(clockText(session.seconds.takeIf { recording } ?: 0), Modifier.align(Alignment.CenterEnd), color = if (recording) RED else Ed.Dim, fontSize = 13.sp, lineHeight = 16.sp, maxLines = 1)
            }
            Text(s.shelf(Shelf.RECORD_HINT), Modifier.fillMaxWidth(), color = Ed.Dim, fontSize = 11.sp, lineHeight = 14.sp, textAlign = TextAlign.Center)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            Text("✓  ${s.done}", Modifier.clip(RoundedCornerShape(7.dp)).background(Color(0xFF45454F)).clickable { left = 0; voice.leave() }.padding(horizontal = 14.dp, vertical = 6.dp), color = Ed.Text, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

private fun clockText(t: Int) = listOf(t / 3600, t / 60 % 60, t % 60).joinToString(":") { it.toString().padStart(2, '0') }

/** Hare se peele (tez ho to laal) tak aawaz. */
@Composable
private fun LevelBar(level: Float) = Canvas(Modifier.fillMaxWidth().height(6.dp)) {
    val round = CornerRadius(4.dp.toPx())
    drawRoundRect(Color(0xFF33333C), cornerRadius = round)
    // kaan jaisa sunta hai: dheemi aawaz bhi dikhe
    val wide = size.width * kotlin.math.sqrt(level.coerceIn(0f, 1f))
    if (wide > 1f) drawRoundRect(Brush.horizontalGradient(0f to Color(0xFF39C36B), .7f to Ed.Accent, 1f to RED, endX = size.width), size = Size(wide, size.height), cornerRadius = round)
    drawLine(Color(0xFF39C36B), Offset(size.width * .77f, 0f), Offset(size.width * .77f, size.height), 1.5.dp.toPx())   // yahan tak theek; aage phatne lagti hai
}
