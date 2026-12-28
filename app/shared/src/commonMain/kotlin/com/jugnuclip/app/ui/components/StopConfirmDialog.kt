package com.jugnuclip.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.jugnuclip.app.i18n.LocalStrings
import com.jugnuclip.app.ui.state.RunGuard

/** `RunGuard` ka dialog: OK = kaam roko, Cancel (desktop par ✕) = wahi raho. */
@Composable
fun StopConfirmDialogHost() {
    if (RunGuard.pending == null) return
    val s = LocalStrings.current
    AlertDialog(
        onDismissRequest = RunGuard::dismiss,
        title = { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { DialogX(RunGuard::dismiss); Text(s.job.stopAskTitle) } }, text = { Text(s.job.stopAskText) },
        confirmButton = { TextButton(onClick = RunGuard::confirm) { Text(s.job.ok) } },
        dismissButton = { DialogCancel(RunGuard::dismiss) },
    )
}
