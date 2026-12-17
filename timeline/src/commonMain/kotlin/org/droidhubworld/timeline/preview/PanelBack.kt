package org.droidhubworld.timeline.preview

import androidx.compose.runtime.Composable

/** Phone ka back: khuli sheet band kare (screen nahi). */
@Composable
expect fun PanelBackHandler(enabled: Boolean, onBack: () -> Unit)
