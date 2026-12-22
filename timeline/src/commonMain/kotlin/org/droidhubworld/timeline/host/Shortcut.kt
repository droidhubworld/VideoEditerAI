package org.droidhubworld.timeline.host

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key

enum class DeskOs { MAC, WINDOWS, LINUX }

/** Desktop app shuru hote hi bharta hai: kaun sa system, app ka version. */
object DeskSystem {
    var os = DeskOs.WINDOWS
    var version = ""
}

/** Ek keyboard shortcut. `cmd` = Mac par ⌘, Windows / Ubuntu par Ctrl; baaki dono system ke tareeke se dikhte hain. */
data class Shortcut(val key: Key, val name: String, val cmd: Boolean = false, val shift: Boolean = false, val alt: Boolean = false) {

    /** "⇧⌘S" ya "Ctrl+Shift+S". */
    fun label(os: DeskOs = DeskSystem.os): String = if (os == DeskOs.MAC)
        (if (alt) "⌥" else "") + (if (shift) "⇧" else "") + (if (cmd) "⌘" else "") + (if (key == Key.Delete) "⌫" else name)
    else (if (cmd) "Ctrl+" else "") + (if (alt) "Alt+" else "") + (if (shift) "Shift+" else "") + name

    fun matches(e: KeyEvent, os: DeskOs = DeskSystem.os): Boolean =
        same(e.key) && e.mainPressed(os) == cmd && !e.otherPressed(os) && e.isShiftPressed == shift && e.isAltPressed == alt || key == Key.Plus && cmd && e.key == Key.Equals && e.mainPressed(os) && !e.isAltPressed

    private fun same(k: Key) = k == key || key == Key.Delete && k == Key.Backspace || key == Key.Plus && k == Key.NumPadAdd || key == Key.Minus && k == Key.NumPadSubtract
}

/** Is system ki mukhya key (Mac ⌘, baaki Ctrl) dabi hai? */
internal fun KeyEvent.mainPressed(os: DeskOs = DeskSystem.os) = if (os == DeskOs.MAC) isMetaPressed else isCtrlPressed

/** Doosre system wali key (Mac par Ctrl, baaki par Windows key): us ke saath hamare shortcut nahi chalte. */
internal fun KeyEvent.otherPressed(os: DeskOs = DeskSystem.os) = if (os == DeskOs.MAC) isCtrlPressed else isMetaPressed
