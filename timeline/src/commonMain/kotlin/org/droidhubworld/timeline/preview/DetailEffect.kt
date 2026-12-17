package org.droidhubworld.timeline.preview

import androidx.compose.ui.graphics.RenderEffect

/** Preview me highlights / shadows (-1..1) aur sharpen (0..1). null = is platform / Android version par nahi dikhta (export me lagta hai). */
internal expect fun detailEffect(highlights: Float, shadows: Float, sharpen: Float): RenderEffect?
