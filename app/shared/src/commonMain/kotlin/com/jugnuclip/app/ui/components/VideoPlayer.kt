package com.jugnuclip.app.ui.components

import org.droidhubworld.timeline.ui.CloseCircle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/** Phone ka video player (system ka VideoView). Baaki platform par kuchh nahi (wahan "Open folder" hai). */
@Composable
expect fun VideoPlayer(path: String, modifier: Modifier)

/** Poori screen ka player; system Back ya "✕" se band. */
@Composable
fun PlayerScreen(path: String, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            VideoPlayer(path, Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing))
            Box(Modifier.align(Alignment.TopStart).windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp)) {
                CloseCircle(onClose)
            }
        }
    }
}
