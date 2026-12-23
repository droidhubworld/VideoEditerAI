package org.droidhubworld.timeline.ui

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import kotlinx.coroutines.runBlocking
import org.droidhubworld.timeline.model.AppFont
import org.droidhubworld.timeline.model.Fonts

internal actual fun loadFamily(font: AppFont): FontFamily = FontFamily(
    (if (font.bold) listOf(false, true) else listOf(false)).map { b ->
        Font("jugnu-${font.id}-$b", runBlocking { Fonts.bytes(font, b) }, if (b) FontWeight.Bold else FontWeight.Normal)
    },
)
