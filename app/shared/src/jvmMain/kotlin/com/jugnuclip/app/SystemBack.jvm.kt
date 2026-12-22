package com.jugnuclip.app

import androidx.compose.runtime.Composable

@Composable
actual fun SystemBackHandler(enabled: Boolean, onBack: () -> Unit) { /* yahan system Back nahi hota */ }

actual fun showToast(message: String, long: Boolean) = DesktopToast.show(message, long)
