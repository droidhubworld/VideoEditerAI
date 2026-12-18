package org.droidhubworld.timeline.ui.mobile

import androidx.compose.runtime.*

/**
 * Khule popup ki satah: har popup apna "band karo" (X / Cancel) yahan darj karta hai, khulne ke kram me.
 * Popup ke bahar dabane par sabse upar wala (aakhri) hi band hota hai; uske neeche wala tab tak khula rehta hai.
 */
internal class DismissStack {
    val entries = mutableStateListOf<() -> Unit>()
    /** Jin popup ko preview chahiye (mask, chroma dropper), unke saath bahar dabane se band nahi hota. */
    var blockers by mutableStateOf(0)
    val outsideCloses get() = entries.isNotEmpty() && blockers == 0
    fun dismissTop() { entries.lastOrNull()?.invoke() }
}

internal val LocalDismiss = compositionLocalOf { DismissStack() }

/** Is popup ko satah me jodo; jab tak ye dikh raha hai tab tak. */
@Composable
internal fun RegisterDismiss(onDismiss: () -> Unit) {
    val stack = LocalDismiss.current
    val latest = rememberUpdatedState(onDismiss)
    DisposableEffect(stack) {
        val entry: () -> Unit = { latest.value() }
        stack.entries.add(entry)
        onDispose { stack.entries.remove(entry) }
    }
}

/** Is popup ke khule rehte bahar dabane se band na ho (preview par kaam karna ho). */
@Composable
internal fun BlockOutsideDismiss() {
    val stack = LocalDismiss.current
    DisposableEffect(stack) { stack.blockers++; onDispose { stack.blockers-- } }
}
