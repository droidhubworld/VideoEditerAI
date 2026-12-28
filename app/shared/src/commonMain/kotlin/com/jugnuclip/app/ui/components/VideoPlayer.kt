package com.jugnuclip.app.ui.components

import com.jugnuclip.app.i18n.LocalStrings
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

/** Poori screen ka player; system Back ya neeche "Close" se band. */
@Composable
fun PlayerScreen(path: String, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Color.Black).windowInsetsPadding(WindowInsets.safeDrawing)) {
            Box(Modifier.fillMaxWidth().weight(1f)) {
                VideoPlayer(path, Modifier.fillMaxSize())
                DialogX(onClose, Modifier.align(Alignment.TopStart).padding(12.dp))
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.End) { DialogCancel(onClose, LocalStrings.current.job.close) }
        }
    }
}
