package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.*
import kotlin.math.roundToInt

/** Kis bhasha ki aawaz pehle: likhe me Devanagari ho to Hindi, warna English. */
internal fun speechLang(text: String) = if (text.any { it in '\u0900'..'\u097F' }) "hi" else "en"
private val TONGUES = mapOf("hi" to "हिन्दी", "en" to "English", "mr" to "मराठी", "gu" to "ગુજરાતી", "bn" to "বাংলা", "ta" to "தமிழ்", "te" to "తెలుగు", "kn" to "ಕನ್ನಡ", "ml" to "മലയാളം", "pa" to "ਪੰਜਾਬੀ", "ur" to "اردو")

/** Chune text ko aawaz me: aawaz chuno, raftaar, Suno, aur Done par timeline me text ki jagah par. `onAdd` = (file, lambai). */
@Composable
internal fun SpeakSheet(host: TimelineHost, text: String, onAdd: (String, Double) -> Unit, onClose: () -> Unit) {
    val s = LocalEditorLabels.current; val names = s.prop(Prop.SPEAK_NAMES).split(','); val scope = rememberCoroutineScope()
    val list by produceState<List<Speaker>?>(null) { value = host.speakers() }
    var pick by remember { mutableStateOf<String?>(null) }; var rate by remember { mutableStateOf(100) }; var busy by remember { mutableStateOf<Job?>(null) }; var stop by remember { mutableStateOf<(() -> Unit)?>(null) }
    val order = remember(list) { val own = speechLang(text); list.orEmpty().groupBy { it.lang }.toList().sortedBy { (l, _) -> if (l == own) 0 else 1 }.flatMap { (l, v) -> v.mapIndexed { i, x -> x to "${TONGUES[l] ?: l} ${i + 1}" } } }
    val now = pick ?: order.firstOrNull()?.first?.id
    fun hush() { stop?.invoke(); stop = null }
    DisposableEffect(Unit) { onDispose { stop?.invoke() } }
    fun make(then: suspend (String) -> Unit) { val id = now ?: return; if (busy != null) return; hush()
        busy = scope.launch { try { val file = host.speak(text, id, rate / 100.0); if (file == null) host.message(names[3]) else then(file) } finally { busy = null } } }
    ToolSheet(names[0], { busy?.cancel(); onClose() }, { if (now == null) onClose() else make { f -> onAdd(f, host.audioLength(f) ?: 1.0); onClose() } }) {
        when {
            list == null -> Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) { CircularProgressIndicator(Modifier.size(24.dp), color = Mo.Pick, strokeWidth = 2.dp) }
            order.isEmpty() -> Text(names[2], Modifier.fillMaxWidth().padding(20.dp), color = Mo.Text, fontSize = 14.sp, lineHeight = 20.sp)
            else -> {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 7.dp), Arrangement.spacedBy(8.dp)) { for ((v, name) in order) PaneChip(name + if (v.online) " ☁" else "", v.id == now) { pick = v.id } }
                RulerPick(listOf(RulerValue(names[4], rate, 50, 200, show = { "${(it / 10.0).roundToInt() / 10.0}×" }) { rate = it }))
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.Center, Alignment.CenterVertically) {
                    if (busy != null) CircularProgressIndicator(Modifier.size(22.dp), color = Mo.Pick, strokeWidth = 2.dp)
                    else SheetPill(if (stop != null) "■" else "▶  " + names[1], { if (stop != null) hush() else make { f -> stop = host.hear(f) { stop = null } } }) }
            }
        }
    }
}
