package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.droidhubworld.timeline.ui.*

/** Ruler wala ek maan: naam, abhi kitna (poora ank), seema, likhne ka dhang. `dot` = shuru wale maan se badla hua. */
internal class RulerValue(
    val name: String, val value: Int, val low: Int, val top: Int, val unit: String = "%", val dot: Boolean = false,
    val show: (Int) -> String = { "$it$unit" }, val set: (Int) -> Unit,
)

/** Ek waqt me ek maan: upar se chuno, neeche ruler khiskao. `start` = khulte hi kaunsa. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun RulerPick(list: List<RulerValue>, start: String = "") {
    var picked by remember { mutableStateOf(start) }
    val now = list.firstOrNull { it.name == picked } ?: list.firstOrNull() ?: return
    if (list.size > 1) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        list.forEach { v ->
            val seen = remember { BringIntoViewRequester() }
            if (v === now) LaunchedEffect(v.name) { seen.bringIntoView() }
            PaneChip(if (v.dot) v.name + " •" else v.name, v === now, Modifier.bringIntoViewRequester(seen)) { picked = v.name }
        }
    } else Spacer(Modifier.height(20.dp))
    key(now.name) { Ruler(now.value, now.low, now.top, 7f, now.show, { it % 10 == 0 }) { now.set(it) } }
}

/** Popup ki sabse neeche wali qataar: tab baayen, Reset daayen. Yahan sirf dabane wali cheezein (kinare par khinchne se Android app badal deta hai). */
@Composable
internal fun PopupTabs(names: List<String>, picked: Int, onPick: (Int) -> Unit, reset: String?, onReset: () -> Unit, /** Reset ka sirf nishaan. */ short: Boolean = names.size > 3, more: @Composable RowScope.() -> Unit = {}) =
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        // naam lambe hon to chips khisakte hain, Reset hamesha dikhta hai
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            names.forEachIndexed { i, name -> PaneChip(name, i == picked) { onPick(i) } }
            more()
        }
        if (reset != null) SheetPill(if (short) "↺" else "↺  $reset", onReset)   // tab zyada hon to sirf nishaan: naam na katein
    }
