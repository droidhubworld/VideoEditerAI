package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.debug.EditorLog
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.EditorTest
import org.droidhubworld.timeline.preview.PanelBackHandler
import org.droidhubworld.timeline.ui.EdIcon
import org.droidhubworld.timeline.ui.Icon

/** Maalik ke khate me REC: pehle test ki suchi, phir chuna test card me, bolkar. */
internal object TestDesk {
    var open by mutableStateOf(false); var now by mutableStateOf<EditorTest?>(null); var step by mutableStateOf(0); var small by mutableStateOf(false)
    /** Isi baar mile nateeje: suchi dobara mangaye bina nishaan badle. */
    val fresh = mutableStateMapOf<String, String>()
    fun pick(t: EditorTest?) { now = t; step = 0; small = false; open = false }
}
private fun names(s: EditorLabels) = s.prop(Prop.TEST_NAMES).split(';')
private val MARK = mapOf("ok" to ("✓" to Color(0xFF6EE7A0)), "bad" to ("✕" to Color(0xFFFCA5A5)), "change" to ("✎" to Color(0xFF67E8F9)), "retest" to ("↻" to Color(0xFFFDE047)))

/** Poori screen ki suchi; `onStart` = record shuru karo. Band karne ke button neeche. */
@Composable
internal fun TestList(host: TimelineHost, onStart: (EditorTest?) -> Unit) {
    if (!TestDesk.open) return
    val s = LocalEditorLabels.current; val n = names(s); val hi = n[18] == "hi"; var again by remember { mutableStateOf(0) }; var find by remember { mutableStateOf("") }; var left by remember { mutableStateOf(true) }
    val got by produceState<Result<List<EditorTest>>?>(null, again) { value = null; value = host.tests()?.let { Result.success(it) } ?: Result.failure(IllegalStateException()) }
    fun close() { TestDesk.open = false }
    PanelBackHandler(true) { close() }
    Column(Modifier.fillMaxSize().background(Mo.Bg).pointerInput(Unit) { detectTapGestures { } }.padding(top = 14.dp)) {
        Text(n[0], Modifier.padding(horizontal = 16.dp), color = Mo.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        BasicTextField(find, { find = it }, Modifier.padding(horizontal = 16.dp, vertical = 10.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(PaneFill).padding(horizontal = 14.dp, vertical = 12.dp), textStyle = TextStyle(Mo.Text, 15.sp),
            cursorBrush = SolidColor(Mo.Pick), singleLine = true, decorationBox = { f -> Box { if (find.isEmpty()) Text(n[2], color = Mo.Sub, fontSize = 15.sp); f() } })
        val all = got?.getOrNull().orEmpty().map { t -> TestDesk.fresh[t.id]?.let { t.copy(status = it) } ?: t }
        Row(Modifier.padding(horizontal = 16.dp), Arrangement.spacedBy(8.dp)) { PaneChip("${n[13]} ${all.count { it.todo }}", left) { left = true }; PaneChip("${n[16]} ${all.size}", !left) { left = false } }
        val shown = all.filter { (!left || it.todo) && (find.isBlank() || listOf(it.name.hi, it.name.en, it.where.hi, it.where.en, it.group.hi, it.group.en).any { w -> w.contains(find.trim(), true) }) }
        Box(Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp)) {
            when {
                got == null -> CircularProgressIndicator(Modifier.align(Alignment.Center).size(28.dp), color = Mo.Pick, strokeWidth = 2.dp)
                got?.isFailure == true -> Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) { Text(n[12], color = Mo.Text, fontSize = 15.sp); SheetPill(n[17], { again++ }) }
                shown.isEmpty() -> Text(n[23], Modifier.align(Alignment.Center), color = Mo.Sub, fontSize = 15.sp)
                else -> LazyColumn(Modifier.fillMaxSize()) { for ((g, rows) in shown.groupBy { it.group }) {
                    item(g.en) { Text(g[hi], Modifier.padding(start = 16.dp, top = 14.dp, bottom = 4.dp), color = Mo.Pick, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
                    items(rows, { it.id }) { t -> Row(Modifier.fillMaxWidth().clickable { onStart(t) }.padding(horizontal = 16.dp, vertical = 11.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                        val m = MARK[t.status]; Box(Modifier.size(26.dp).border(1.5.dp, m?.second ?: Mo.Sub, CircleShape), Alignment.Center) { if (m != null) Text(m.first, color = m.second, fontSize = 13.sp, lineHeight = 14.sp) }
                        Column(Modifier.weight(1f)) { Text(t.name[hi], color = Mo.Text, fontSize = 16.sp, lineHeight = 21.sp); Text(t.where[hi], color = Mo.Sub, fontSize = 13.sp, lineHeight = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    } }
                } }
            }
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), Arrangement.spacedBy(10.dp, Alignment.End), Alignment.CenterVertically) { SheetPill(s.cancel, ::close); SheetPill(n[1], { onStart(null) }) }
    }
}

/** Preview ke upar tairta card: kadam bolta hai, wahi dobara sunata hai, nateeja leta hai. `onStop` = record band. */
@Composable
internal fun TestCard(host: TimelineHost, modifier: Modifier, onStop: () -> Unit) {
    val t = TestDesk.now ?: return; val s = LocalEditorLabels.current; val n = names(s); val hi = n[18] == "hi"; val scope = rememberCoroutineScope()
    val i = TestDesk.step.coerceIn(0, t.pages - 1); var again by remember(t.id) { mutableStateOf(0) }; var quiet by remember(t.id, i, again) { mutableStateOf(false) }; var talking by remember(t.id) { mutableStateOf(false) }; var sending by remember(t.id) { mutableStateOf(false) }
    LaunchedEffect(t.id, i) { EditorLog.event("TEST", "${t.id}: ${if (i < t.steps.size) "step ${i + 1}" else "expected"}: ${t.page(i, false)}") }
    LaunchedEffect(t.id, i, again, quiet) {
        talking = false; if (quiet) return@LaunchedEffect
        try { talking = true; if (!host.say(t.spoken(i, hi, n[14], n[15], n[4]), hi)) host.message(n[10]) } finally { talking = false }
    }
    fun result(kind: String) { if (sending) return; sending = true; scope.launch { try {
        EditorLog.event("TEST", "${t.id}: result $kind")
        if (!host.testResult(t.id, kind)) { host.message(n[9]); return@launch }
        TestDesk.fresh[t.id] = kind; if (kind == "ok") { host.message(n[8]); onStop() } else { quiet = true; host.message(n[11]) }
    } finally { sending = false } } }
    val shape = RoundedCornerShape(16.dp)
    if (TestDesk.small) { Row(modifier.clip(shape).background(Color(0xF023232A)).clickable { TestDesk.small = false }.padding(horizontal = 14.dp, vertical = 9.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Text("${t.name[hi]} · ${i + 1}/${t.pages}", color = Mo.Text, fontSize = 13.sp, fontWeight = FontWeight.Medium); EdIcon(Icon.Down, 14.dp, Mo.Text) }; return }
    @Composable fun key(icon: Icon, name: String, on: Boolean = true, main: Boolean = false, run: () -> Unit) = Box(Modifier.size(42.dp).clip(CircleShape).background(if (main) Mo.Pick else Color(0xFF34343D)).clickable(enabled = on, onClick = run).semantics { contentDescription = name }, Alignment.Center) {
        EdIcon(icon, 19.dp, if (main) Color.Black else Mo.Text.copy(alpha = if (on) 1f else .3f)) }
    Column(modifier.widthIn(max = 460.dp).fillMaxWidth().clip(shape).background(Color(0xF023232A)).border(1.dp, Color(0xFF45454F), shape).pointerInput(Unit) { detectTapGestures { } }.padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Text("${t.name[hi]} · ${i + 1}/${t.pages}", Modifier.weight(1f), color = Mo.Sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Box(Modifier.size(30.dp).clip(CircleShape).clickable { TestDesk.small = true }.semantics { contentDescription = n[19] }, Alignment.Center) { EdIcon(Icon.Minus, 16.dp, Mo.Text) } }
        Column(Modifier.heightIn(max = 104.dp).verticalScroll(rememberScrollState())) {
            if (i == t.steps.size) Text(n[4], color = Color(0xFF6EE7A0), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(t.page(i, hi), color = Mo.Text, fontSize = 16.sp, lineHeight = 23.sp)
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Row(Modifier.height(42.dp).clip(RoundedCornerShape(21.dp)).background(Mo.Pick).clickable { if (talking) quiet = true else { quiet = false; again++ } }.padding(horizontal = 16.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                EdIcon(if (talking) Icon.Pause else Icon.Loop, 17.dp, Color.Black); Text(if (talking) n[20] else n[3], color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.weight(1f))
            key(Icon.Prev, n[21], i > 0) { TestDesk.step = i - 1 }; key(Icon.Next, n[22], i < t.pages - 1) { TestDesk.step = i + 1 }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { for ((k, name) in listOf("ok" to n[5], "bad" to n[6], "change" to n[7])) { val m = MARK.getValue(k); val on = TestDesk.fresh[t.id] == k
            Box(Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(12.dp)).background(if (on) m.second else m.second.copy(alpha = .14f)).clickable(enabled = !sending) { result(k) }, Alignment.Center) { Text("${m.first}  $name", color = if (on) Color.Black else m.second, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1) } } }
    }
}
