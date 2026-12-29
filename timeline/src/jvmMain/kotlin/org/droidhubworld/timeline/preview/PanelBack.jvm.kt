package org.droidhubworld.timeline.preview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/** Desktop par system Back nahi hota; test ke liye wahi kram jo Android ka hai: sabse baad me juda aur chalu wala pehle. */
@Composable
actual fun PanelBackHandler(enabled: Boolean, onBack: () -> Unit) {
    val on = rememberUpdatedState(enabled); val run = rememberUpdatedState(onBack)
    val entry = remember { BackEntry({ on.value }, { run.value() }) }
    DisposableEffect(entry) { BACKS += entry; onDispose { BACKS -= entry } }
}

internal class BackEntry(val on: () -> Boolean, val run: () -> Unit)
private val BACKS = java.util.concurrent.CopyOnWriteArrayList<BackEntry>()
/** Back dabaya; false = kisi ne nahi pakda (app pichhli screen par chali jati). */
internal fun pressBack(): Boolean = BACKS.lastOrNull { it.on() }?.also { it.run() } != null
