package com.jugnuclip.app

import com.jugnuclip.app.config.*

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import java.net.InetAddress
import java.net.ServerSocket

/**
 * Apna server har baar naye random port par aur naye random token ke saath chalta hai, sirf 127.0.0.1 par.
 * Isliye browser ki koi website ya doosra program is server ko nahi bula sakta.
 */
private fun freePort(): Int = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { it.localPort }

fun main() {
    com.jugnuclip.app.logging.CrashLog.install() // sabse pehle: crash aur log ka folder
    val port = freePort()
    val token = Config.newToken()
    startServer(host = "127.0.0.1", port = port, token = token)
    com.jugnuclip.app.timeline.VoiceCapture.mic = DesktopMic
    com.jugnuclip.app.timeline.MultiPick.handler = { _, _ -> pickManyMedia() }
    org.droidhubworld.timeline.preview.PreviewSound.create = { DesktopAudioOut() }
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "JugnuClip",
            icon = androidx.compose.ui.res.painterResource("icon.png"),
            state = rememberWindowState(size = DpSize(1100.dp, 780.dp)),
        ) {
            App(serverUrl = "http://127.0.0.1:$port", token = token)
        }
    }
}
