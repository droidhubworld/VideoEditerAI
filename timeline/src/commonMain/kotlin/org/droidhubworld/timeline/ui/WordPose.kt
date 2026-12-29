package org.droidhubworld.timeline.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import org.droidhubworld.timeline.model.*
import kotlin.math.roundToInt

/** `words[i]` ke keyframe, mask aur blend uske likhe par: pehle mask (text ke beech se bandha), phir naap / ghumav / khiskav / halkapan. `at` = text ke shuru se second. Export dono jagah yahi kram. */
@Composable
internal fun WordPose(t: Timeline, i: Int, at: Double, content: @Composable () -> Unit) {
    val w = t.words[i]
    if (w.keys.isEmpty() && w.mask.isEmpty() && w.blend.isEmpty()) return content()
    val (px, py) = Words.pivot(t, i); val k = Keys.value(Keys.parse(w.keys), at)
    val now = MaskKeys.now(w.mask, at); val ratio = if (t.format == "16:9") 16f / 9f else 9f / 16f
    val shape = if (now.isEmpty()) null else rememberMasked(now, ratio, null); val outside = Mask.parse(now)?.reverse == true
    Box(Modifier.fillMaxSize().then(if (w.blend.isEmpty()) Modifier else Modifier.drawWithContent {   // sabse bahar: taiyar text neeche ki tasveer se mile
        drawIntoCanvas { c -> c.saveLayer(Rect(Offset.Zero, size), Paint().apply { blendMode = blendOf(w.blend) }); drawContent(); c.restore() }
    }).graphicsLayer {
        transformOrigin = TransformOrigin(px.toFloat(), py.toFloat()); scaleX = k.scale.toFloat(); scaleY = k.scale.toFloat(); rotationZ = k.turn.toFloat()
        translationX = (k.x * size.width).toFloat(); translationY = (k.y * size.height).toFloat(); alpha = k.alpha.toFloat().coerceIn(0f, 1f)
        if (shape != null) compositingStrategy = CompositingStrategy.Offscreen
    }.then(if (shape == null) Modifier else Modifier.drawWithContent {
        drawContent()
        // mask ka dabba frame jitna, beech text par; dabbe ke bahar: ulta mask ho to dikhe, warna nahi
        val left = ((px - .5) * size.width).roundToInt(); val top = ((py - .5) * size.height).roundToInt(); val box = IntSize(size.width.roundToInt(), size.height.roundToInt())
        drawIntoCanvas { c ->
            c.saveLayer(Rect(Offset.Zero, size), Paint().apply { blendMode = BlendMode.DstIn })
            if (outside) drawRect(Color.White)
            drawImage(shape, dstOffset = IntOffset(left, top), dstSize = box, blendMode = BlendMode.Src)
            c.restore()
        }
    })) { content() }
}
