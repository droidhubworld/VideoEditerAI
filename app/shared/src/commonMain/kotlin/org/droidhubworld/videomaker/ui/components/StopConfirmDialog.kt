package org.droidhubworld.videomaker.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import org.droidhubworld.videomaker.i18n.LocalStrings
import org.droidhubworld.videomaker.ui.state.RunGuard

/** `RunGuard` ka dialog: OK = kaam roko, Close = wahi raho. */
@Composable
fun StopConfirmDialogHost() {
    if (RunGuard.pending == null) return
    val s = LocalStrings.current
    AlertDialog(
        onDismissRequest = RunGuard::dismiss,
        title = { Text(s.job.stopAskTitle) }, text = { Text(s.job.stopAskText) },
        confirmButton = { TextButton(onClick = RunGuard::confirm) { Text(s.job.ok) } },
        dismissButton = { TextButton(onClick = RunGuard::dismiss) { Text(s.job.close) } },
    )
}
