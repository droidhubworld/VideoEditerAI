package com.jugnuclip.app

import com.jugnuclip.app.config.*

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.input.key.KeyShortcut
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.MenuBar
import androidx.compose.ui.window.MenuScope
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.ui.window.WindowPosition
import com.jugnuclip.app.ui.state.QuitGuard
import org.droidhubworld.timeline.host.*
import java.awt.Desktop
import java.awt.EventQueue
import java.awt.event.KeyEvent
import java.net.InetAddress
import java.net.ServerSocket

/**
 * Apna server har baar naye random port par aur naye random token ke saath chalta hai, sirf 127.0.0.1 par.
 * Isliye browser ki koi website ya doosra program is server ko nahi bula sakta.
 */
private fun freePort(): Int = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { it.localPort }

fun main() {
    val system = System.getProperty("os.name").lowercase()
    DeskSystem.os = if ("mac" in system) DeskOs.MAC else if ("win" in system) DeskOs.WINDOWS else DeskOs.LINUX
    DeskSystem.version = System.getProperty("jpackage.app-version") ?: "1.0.0"
    // macOS: menu window ke andar nahi, screen ke upar wali patti me (AWT shuru hone se pehle). Windows / Ubuntu: editor ke andar gehri patti
    System.setProperty("apple.laf.useScreenMenuBar", "true")
    System.setProperty("apple.awt.application.name", "JugnuClip")
    NativeMenu.available = DeskSystem.os == DeskOs.MAC
    installDeskShot()
    com.jugnuclip.app.logging.CrashLog.install() // sabse pehle: crash aur log ka folder
    val port = freePort()
    val token = Config.newToken()
    startServer(host = "127.0.0.1", port = port, token = token)
    com.jugnuclip.app.timeline.VoiceCapture.mic = DesktopMic
    com.jugnuclip.app.timeline.MultiPick.handler = { _, _ -> pickManyMedia() }
    com.jugnuclip.app.timeline.MultiPick.files = { types -> pickManyMedia(types) }
    org.droidhubworld.timeline.preview.PreviewSound.create = { DesktopAudioOut() }
    org.droidhubworld.timeline.host.FileDrop.modifier = { hover, files -> fileDrop(hover, files) }
    application {
        QuitGuard.exit = ::exitApplication
        // Mac ka apna "Quit JugnuClip" (⌘Q) aur Dock ka Quit bhi wahi raasta le
        LaunchedEffect(Unit) {
            runCatching { Desktop.getDesktop().setQuitHandler { _, answer -> answer.cancelQuit(); EventQueue.invokeLater { QuitGuard.quit() } } }
        }
        Window(
            onCloseRequest = QuitGuard::quit,
            title = "JugnuClip",
            icon = androidx.compose.ui.res.painterResource("icon.png"),
            state = rememberWindowState(size = remember { roomy() }, position = WindowPosition(Alignment.Center)),
        ) {
            if (NativeMenu.available) MenuBar { NativeMenu.shape.forEachIndexed { m, (title, items) -> Menu(title) { Items(items, listOf(m)) } } }
            App(serverUrl = "http://127.0.0.1:$port", token = token)
            DesktopToastHost()
        }
    }
}

/** Shuruaati khidki: screen ka 92%, par 1600x1000 se badi nahi. Chhoti khidki me daayan panel do-teen khane hi dikha pata tha. */
private fun roomy(): DpSize {
    val b = runCatching { java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().maximumWindowBounds }.getOrNull() ?: return DpSize(1100.dp, 780.dp)
    return DpSize((b.width * 0.92f).coerceIn(1000f, 1600f).dp, (b.height * 0.92f).coerceIn(700f, 1000f).dp)
}

/**
 * Mac ke menu bar ke khane. Shortcut ⌘ / ⌥ ke saath ho to system ka asli; bina uske (F, ⌫, ⇧Z) sirf naam ke saath likha,
 * warna system unhe khane me likhte waqt bhi pakad leta.
 */
@Composable
private fun MenuScope.Items(items: List<MenuShape>, path: List<Int>) {
    items.forEachIndexed { i, item ->
        val here = path + i
        val real = item.key?.takeIf { it.cmd || it.alt }
        val label = item.label + (if (item.soon) "  •" else "") + (item.key?.takeIf { real == null }?.let { "  (${it.label()})" } ?: "")
        val inner = item.items
        val click = { NativeMenu.click(here, byKey = EventQueue.getCurrentEvent() is KeyEvent) }
        if (item.label.isEmpty()) Separator()
        else if (inner != null) Menu(label, enabled = item.enabled) { Items(inner, here) }
        else if (item.checked != null) CheckboxItem(label, item.checked == true, enabled = item.enabled, shortcut = real?.let(::systemKey)) { click() }
        else Item(label, enabled = item.enabled, shortcut = real?.let(::systemKey), onClick = click)
    }
}

private fun systemKey(k: Shortcut) = KeyShortcut(k.key, meta = k.cmd, shift = k.shift, alt = k.alt)
