package org.droidhubworld.timeline.ui.mobile

import androidx.compose.runtime.*
import org.droidhubworld.timeline.model.History
import org.droidhubworld.timeline.model.Timeline

/**
 * Tab wali phone sheet ka haal (Sound / Voiceover, Overlay / Sticker, Captions ... sab isi se bante hain).
 * ✕ = `base` wapas; har badlav usi par, isliye poori sheet ka Undo ek hi kadam.
 */
internal abstract class SheetDesk {
    /** Kaunsi sheet khuli hai; 0 = band. */
    var open by mutableStateOf(0)
        private set
    var tab by mutableStateOf(0)
    var base: History? = null
        private set
    val steps = mutableStateListOf<Timeline>()   // sheet ke andar "Undo" ke liye

    protected fun begin(kind: Int, history: History, at: Int) { base = history; steps.clear(); tab = at; open = kind }
    open fun close() { open = 0; base = null }
}

/** Sheet ko editor se jo chahiye uska saanjha hissa. */
internal interface SheetLink {
    val history: History
    val onHistory: (History) -> Unit
}

/** Sheet ke andar badlav: `base` par ek kadam. */
internal fun SheetLink.commit(desk: SheetDesk, next: Timeline) {
    val base = desk.base ?: history
    onHistory(if (next == base.present) base else base.push(next))
}
/** `commit`, par sheet ke andar ke Undo se wapas aa sakta hai. */
internal fun SheetLink.step(desk: SheetDesk, next: Timeline) { desk.steps.add(history.present); commit(desk, next) }
/** Sheet ke andar ka Undo; kuch na ho to false. */
internal fun SheetLink.back(desk: SheetDesk): Boolean {
    commit(desk, desk.steps.removeLastOrNull() ?: return false)
    return true
}
/** ✕: khulne se pehle ka haal. `after` ko wahi haal milta hai (chunav theek karne ke liye). */
internal fun SheetLink.restore(desk: SheetDesk, after: (Timeline) -> Unit = {}) {
    val base = desk.base
    desk.close()
    base?.let { onHistory(it); after(it.present) }
}
