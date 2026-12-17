package org.droidhubworld.timeline.ui

import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import org.droidhubworld.timeline.model.Clip
import org.droidhubworld.timeline.model.Filters

internal fun filterColor(id: String): ColorFilter? = Filters.matrix(id)?.let { m ->
    ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
        m[0], m[1], m[2], 0f, 0f, m[3], m[4], m[5], 0f, 0f, m[6], m[7], m[8], 0f, 0f, 0f, 0f, 0f, 1f, 0f)))
}

/** Filter ke saath Adjust bhi. */
internal fun lookColor(c: Clip): ColorFilter? = Filters.look(c)?.let { m ->
    ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
        m[0], m[1], m[2], 0f, m[9] * 255f, m[3], m[4], m[5], 0f, m[10] * 255f, m[6], m[7], m[8], 0f, m[11] * 255f, 0f, 0f, 0f, 1f, 0f)))
}
