package org.droidhubworld.videomaker.ui.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Niyam: chalta kaam bina pooche band nahi hota. Screen chhodne / Stop ka har rasta `leave` se guzre. */
object RunGuard {
    var current: JobRunner? = null
    /** Dialog khula hai to "OK" par ye chalega. */
    var pending by mutableStateOf<(() -> Unit)?>(null)
        private set

    fun leave(action: () -> Unit) {
        val r = current
        if (r?.running == true) pending = { r.stop(); action() } else action()
    }

    fun confirm() { val p = pending; pending = null; p?.invoke() }
    fun dismiss() { pending = null }
}
