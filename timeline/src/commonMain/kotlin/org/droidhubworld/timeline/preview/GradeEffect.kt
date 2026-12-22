package org.droidhubworld.timeline.preview

import androidx.compose.ui.graphics.RenderEffect

/** Preview me Curves / Wheels: `table` = R, G, B ke 256 ank (0..1), `under` ke baad. null = is platform / Android version par nahi dikhta (export me lagta hai). */
internal expect fun gradeEffect(table: List<FloatArray>, under: RenderEffect?): RenderEffect?
