package org.droidhubworld.timeline.ui.mobile

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.model.Effects
import org.droidhubworld.timeline.preview.alphaBitmap
import org.droidhubworld.timeline.preview.bodyEffect
import org.droidhubworld.timeline.preview.fxEffect
import org.droidhubworld.timeline.ui.desktop.inspector.effectName
import kotlin.math.hypot
import org.droidhubworld.timeline.ui.*

private const val COLUMNS = 4

/** Effects ki grid: har tile par usi tasveer par effect. Jo bane nahi wo dhundhle, chunne par "jald aayega". */
@Composable
internal fun EffectsSheet(picture: ImageBitmap?, picked: String, all: Boolean, onAll: (Boolean) -> Unit, onPick: (String) -> Unit, onSoon: () -> Unit, onDone: () -> Unit, body: Boolean = false) {
    val s = LocalEditorLabels.current
    val seconds by rememberInfiniteTransition().animateFloat(0f, 2f, infiniteRepeatable(tween(2000, easing = LinearEasing)))
    SheetCard(s.effects.replace('\n', ' '), all, onAll, onDone) {
        Column(Modifier.fillMaxWidth().heightIn(max = 262.dp).verticalScroll(rememberScrollState()).padding(top = 12.dp, end = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            (if (body) Effects.IDS + Effects.BODY else Effects.IDS).chunked(COLUMNS).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { id ->
                        val soon = id in Effects.PENDING
                        val on = picked == id || (id == "none" && picked.isEmpty())
                        Column(Modifier.weight(1f).clickable(interactionSource = null, indication = null) { if (soon) onSoon() else onPick(id) }, horizontalAlignment = Alignment.CenterHorizontally) {
                            val shape = RoundedCornerShape(16.dp)
                            val ring = if (on) Modifier.border(2.dp, Color.White, shape).padding(4.dp) else Modifier
                            Box(Modifier.fillMaxWidth().aspectRatio(1f).then(ring).clip(RoundedCornerShape(13.dp)).background(Color(0xFF3F3F3F)), contentAlignment = Alignment.Center) {
                                if (id == "none") Canvas(Modifier.size(22.dp)) {
                                    val line = 2.dp.toPx()
                                    drawCircle(Color.White, size.width / 2 - line, style = androidx.compose.ui.graphics.drawscope.Stroke(line))
                                    drawLine(Color.White, Offset(size.width * .2f, size.height * .3f), Offset(size.width * .8f, size.height * .7f), line)
                                } else if (picture != null) EffectThumb(picture, id, if (Effects.moves(id)) seconds else 0f, soon)
                            }
                            Text(s.effectName(id), Modifier.padding(top = 6.dp), color = if (soon) Mo.Dim else Color.White, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** Body effect ke namoone ka insaan (sar aur kandhe): asli mask lagane par banta hai. */
private val SOMEONE by lazy {
    val w = 96; val h = 96
    alphaBitmap(w, h, IntArray(w * h) { i ->
        val x = (i % w + .5f) / w - .5f; val y = (i / w + .5f) / h
        val head = hypot(x / .15f, (y - .34f) / .19f); val chest = hypot(x / .32f, (y - 1f) / .46f)
        ((1.06f - minOf(head, chest)) / .06f).coerceIn(0f, 1f).let { (it * 255).toInt() }
    })
}

/** `picture` par effect ka ek pal. */
@Composable
internal fun EffectThumb(picture: ImageBitmap, id: String, seconds: Float, soon: Boolean) {
    val look = Effects.color(null, id, seconds.toDouble())
    val color = look?.let { m ->
        ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
            m[0], m[1], m[2], 0f, m[9] * 255f, m[3], m[4], m[5], 0f, m[10] * 255f, m[6], m[7], m[8], 0f, m[11] * 255f, 0f, 0f, 0f, 1f, 0f)))
    }
    val kind = Effects.kind(id); val body = Effects.body(id)
    Image(picture, null, Modifier.fillMaxSize().clipToBounds().graphicsLayer {
        if (kind > 0) renderEffect = ((seconds * 15).toInt() / 15f).let { fxEffect(kind, it, size.width, size.height, left = 2f - it) }   // pixel effect usi tile par
        if (body > 0) renderEffect = bodyEffect(body, (seconds * 15).toInt() / 15f, size.width, size.height, 1f, SOMEONE)
        if (id in Effects.MOTION) {
            val (z, x, y) = Effects.camera(id, seconds / 2.0, seconds.toDouble(), punch = false)
            // tile chhoti hai, isliye harkat thodi badhakar
            val zoom = (1 + (z - 1) * 2).toFloat()
            scaleX = zoom; scaleY = zoom
            translationX = (0.5f - x.toFloat()) * (zoom - 1) * size.width
            translationY = (0.5f - y.toFloat()) * (zoom - 1) * size.height
        }
    }, contentScale = ContentScale.Crop, colorFilter = color, alpha = if (soon) 0.35f else 1f)
}
