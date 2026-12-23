package org.droidhubworld.timeline.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import org.droidhubworld.timeline.model.*
import org.jetbrains.compose.resources.decodeToImageBitmap

/**
 * Template gallery ka 9:16 card: `texts` usi renderer se jo preview me chalta hai, peeche template ke rang ka jhukav.
 * `sticker` = (`sticker:...`, x, y, frame ke hisse me chaudai).
 */
@Composable
fun TemplateArt(texts: List<TextItem>, top: Long, bottom: Long, sticker: String?, x: Double, y: Double, width: Double, modifier: Modifier = Modifier) {
    val sheet by produceState<ImageBitmap?>(null, sticker) {
        value = sticker?.let { runCatching { Stickers.bytes(it).decodeToImageBitmap() }.getOrNull() }
    }
    BoxWithConstraints(modifier.clipToBounds().background(Brush.verticalGradient(listOf(Color(top), Color(bottom))))) {
        TextCard(texts, "9:16", 0.0, 3.0, animate = false, Modifier.fillMaxSize())
        sheet?.let {
            val side = maxWidth * width.toFloat()
            StickerImage(it, 0, Modifier.offset(maxWidth * x.toFloat() - side / 2, maxHeight * y.toFloat() - side / 2).size(side))
        }
    }
}
