package org.droidhubworld.videomaker

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable

@Composable
actual fun SystemBackHandler(enabled: Boolean, onBack: () -> Unit) = BackHandler(enabled = enabled, onBack = onBack)

actual fun showToast(message: String, long: Boolean) {
    val c = NotifierHost.context ?: return
    android.os.Handler(android.os.Looper.getMainLooper()).post { android.widget.Toast.makeText(c, message, if (long) android.widget.Toast.LENGTH_LONG else android.widget.Toast.LENGTH_SHORT).show() }
}
