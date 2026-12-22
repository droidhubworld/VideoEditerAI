package org.droidhubworld.timeline.ui.desktop

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.InterceptPlatformTextInput
import org.droidhubworld.timeline.host.*

/** Editor ke saare shortcut ek jagah: menu, right-click, toolbar aur keyboard sab yahin se lete hain. */
internal object DeskKey {
    private fun cmd(key: Key, name: String, shift: Boolean = false) = Shortcut(key, name, cmd = true, shift = shift)

    val NEW = cmd(Key.N, "N"); val OPEN = cmd(Key.O, "O"); val SAVE = cmd(Key.S, "S"); val SAVE_AS = cmd(Key.S, "S", shift = true)
    val IMPORT = cmd(Key.I, "I"); val EXPORT = cmd(Key.E, "E")
    /** Windows par app Alt+F4 se band hoti hai; baaki dono par ⌘Q / Ctrl+Q. */
    val QUIT get() = if (DeskSystem.os == DeskOs.WINDOWS) Shortcut(Key.F4, "F4", alt = true) else cmd(Key.Q, "Q")
    val UNDO = cmd(Key.Z, "Z")
    /** Har system par Shift ke saath Z (⇧⌘Z / Ctrl+Shift+Z); purani aadat wala Y bhi chup-chaap chalta hai. */
    val REDO = cmd(Key.Z, "Z", shift = true)
    val REDO_Y = cmd(Key.Y, "Y")
    val CUT = cmd(Key.X, "X"); val COPY = cmd(Key.C, "C"); val PASTE = cmd(Key.V, "V"); val ALL = cmd(Key.A, "A")
    val SPLIT = cmd(Key.B, "B"); val DUPLICATE = cmd(Key.D, "D"); val DELETE = Shortcut(Key.Delete, "Del")
    val ZOOM_IN = cmd(Key.Plus, "+"); val ZOOM_OUT = cmd(Key.Minus, "-"); val FIT = Shortcut(Key.Z, "Z", shift = true); val FULL = Shortcut(Key.F, "F")
    val DETACH = cmd(Key.A, "A", shift = true); val COMPOUND = Shortcut(Key.G, "G", alt = true); val FREEZE = Shortcut(Key.F, "F", shift = true)
    val REPLACE = Shortcut(Key.R, "R", shift = true); val LINK = cmd(Key.L, "L"); val RIPPLE = Shortcut(Key.Delete, "Del", shift = true)
    // sirf keyboard / toolbar
    val SELECT = Shortcut(Key.V, "V"); val CUT_HERE = Shortcut(Key.C, "C"); val MARK = Shortcut(Key.M, "M"); val VOICE = Shortcut(Key.R, "R"); val SNAP = Shortcut(Key.S, "S")
}

/**
 * Editor ke keyboard shortcut. Kisi khane me likhte waqt `press` ko `typing` milta hai; dialog khula ho to uski keys yahan aati hi nahi.
 * Kahin bhi click = keyboard wapas editor ke paas (warna khoj ke baad shortcut band rehte).
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun DeskKeys(press: (KeyEvent, typing: Boolean) -> Boolean, content: @Composable BoxScope.() -> Unit) {
    val focus = remember { FocusRequester() }
    var typing by remember { mutableStateOf(0) }
    val act by rememberUpdatedState(press)
    // jis button/khane ke paas keyboard tha wo hat jaye (jaise record ka dabba band) to keyboard wapas editor ko
    var here by remember { mutableStateOf(false) }
    LaunchedEffect(here) { if (!here) { withFrameNanos { }; runCatching { focus.requestFocus() } } }
    InterceptPlatformTextInput({ request, next -> typing++; try { next.startInputMethod(request) } finally { typing-- } }) {
        Box(Modifier.fillMaxSize()
            .onPreviewKeyEvent { it.type == KeyEventType.KeyDown && act(it, typing > 0) }
            .onFocusChanged { here = it.hasFocus }.focusRequester(focus).focusable()
            .pointerInput(Unit) { awaitPointerEventScope { while (true) if (awaitPointerEvent(PointerEventPass.Initial).type == PointerEventType.Press) runCatching { focus.requestFocus() } } },
            content = content)
    }
}

/** Kaun si key kya karti hai; true = kaam ho gaya. Pehle `entries` (menu aur right-click) ke shortcut, phir sirf keyboard wale. */
internal fun deskPress(e: KeyEvent, typing: Boolean, entries: List<MenuEntry>, state: DeskState, run: DeskCommands, snap: () -> Unit, marker: () -> Unit): Boolean {
    if (DeskLayout.menu >= 0) { DeskLayout.menu = -1; if (e.key == Key.Escape) return true }
    entries.firstOrNull { it.key?.matches(e) == true && (it.anywhere || !typing) }?.let { if (it.enabled) it.onClick(); return true }
    if (typing || state.recording || state.voice) return false
    val timeline = state.timeline
    fun go(at: Double): Boolean { run.tracks.seek(at.coerceIn(0.0, timeline.totalSeconds)); return true }
    if (DeskKey.REDO.matches(e) || DeskKey.REDO_Y.matches(e)) { if (state.history.future.isNotEmpty()) run.redo(); return true }
    if (e.isMetaPressed || e.isCtrlPressed || e.isAltPressed) return false
    return when (e.key) {
        Key.Spacebar -> { if (timeline.totalSeconds > 0) run.play(); true }
        Key.V -> { run.closeSheets(); true }
        Key.C -> { if (state.canSplit) run.split(); true }
        Key.M -> { marker(); true }
        Key.R -> { if (timeline.clips.isNotEmpty()) run.voiceover(); true }
        Key.S -> { snap(); true }
        Key.DirectionLeft -> go(state.time - if (e.isShiftPressed) 1.0 else 1.0 / 30)
        Key.DirectionRight -> go(state.time + if (e.isShiftPressed) 1.0 else 1.0 / 30)
        Key.MoveHome -> go(0.0)
        Key.MoveEnd -> go(timeline.totalSeconds)
        Key.Escape -> { run.deselect(); true }
        else -> false
    }
}
