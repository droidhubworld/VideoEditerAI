package org.droidhubworld.timeline.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntSize
import org.droidhubworld.timeline.model.Reveal
import org.droidhubworld.timeline.preview.alphaBitmap

/** Pichhla bana mask: ek hi pal par kai baar draw hota hai. */
private val masks = LinkedHashMap<List<Pair<String, Float>>, ImageBitmap>()
internal fun revealMask(now: List<Pair<String, Float>>): ImageBitmap =
    masks.getOrPut(now) { alphaBitmap(Reveal.SIDE, Reveal.SIDE, Reveal.alphas(now)) }.also { while (masks.size > 12) masks.remove(masks.keys.first()) }

/** `Reveal`: is pal jo hissa khula hai wahi dikhe. `now` draw ke waqt padha jata hai. */
internal fun Modifier.reveal(now: () -> List<Pair<String, Float>>) = graphicsLayer { compositingStrategy = if (now().isEmpty()) CompositingStrategy.Auto else CompositingStrategy.Offscreen }.drawWithContent {
    drawContent()
    now().takeIf { it.isNotEmpty() }?.let { drawImage(revealMask(it), dstSize = IntSize(size.width.toInt() + 1, size.height.toInt() + 1), blendMode = BlendMode.DstIn, filterQuality = FilterQuality.Low) }
}
