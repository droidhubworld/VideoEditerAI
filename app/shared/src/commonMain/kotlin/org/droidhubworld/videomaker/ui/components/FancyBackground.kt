package org.droidhubworld.videomaker.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Halka rangeen, chalta hua peeche ka drishya: gradient, tairte rangeen gole, bindiyon ki jaali, upar uthte filmi emoji aur neeche lehrati lahar.
 * Sab kuch halka rakha hai taaki upar ke 3D cards saaf dikhen. `content` isi ke upar banta hai.
 */
@Composable
fun FancyBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val t = rememberInfiniteTransition(label = "bg")
    val a by t.animateFloat(0f, 1f, infiniteRepeatable(tween(14_000, easing = LinearEasing)), label = "a")
    val b by t.animateFloat(0f, 1f, infiniteRepeatable(tween(22_000, easing = LinearEasing)), label = "b")
    Box(modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFFEAE3FF), Color(0xFFFCEFF8), Color(0xFFE6F6FF))))) {
        // jaali (bindiyan)
        Canvas(Modifier.fillMaxSize()) {
            val step = 34.dp.toPx()
            var y = step / 2
            while (y < size.height) { var x = step / 2; while (x < size.width) { drawCircle(Brand.Violet.copy(alpha = 0.07f), 2.2f, Offset(x, y)); x += step }; y += step }
        }
        // tairte gole
        Orb(Brand.Cyan, 380.dp, Alignment.TopStart, a, 0f, 60f)
        Orb(Brand.Magenta, 420.dp, Alignment.TopEnd, b, 1.7f, 50f)
        Orb(Brand.Amber, 340.dp, Alignment.BottomEnd, a, 3.1f, 70f)
        Orb(Brand.Violet, 300.dp, Alignment.BottomStart, b, 4.4f, 55f)
        // filmi emoji ooper uthte hain
        listOf("🎬" to 0.08f, "✨" to 0.24f, "🎵" to 0.41f, "⭐" to 0.57f, "🎞️" to 0.73f, "🔥" to 0.9f).forEachIndexed { i, (e, x) ->
            val p = (a + i / 6f) % 1f
            BoxWithConstraints(Modifier.fillMaxSize()) {
                Text(
                    e, fontSize = (22 + (i % 3) * 8).sp,
                    modifier = Modifier.offset(x = maxWidth * x, y = maxHeight * (1.05f - p * 1.2f)).graphicsLayer { alpha = 0.22f * sin(p * PI.toFloat()); rotationZ = (p - 0.5f) * 40f },
                )
            }
        }
        // neeche ki lahar (do parat)
        Canvas(Modifier.fillMaxSize()) {
            fun wave(phase: Float, amp: Float, base: Float, color: Color) {
                val path = Path().apply {
                    moveTo(0f, size.height)
                    var x = 0f
                    while (x <= size.width + 8) { lineTo(x, size.height * base + amp * sin((x / size.width) * 2f * PI.toFloat() * 1.5f + phase)); x += 8f }
                    lineTo(size.width, size.height); close()
                }
                drawPath(path, color)
            }
            wave(a * 2f * PI.toFloat(), 14f, 0.9f, Brand.Violet.copy(alpha = 0.08f))
            wave(-b * 2f * PI.toFloat(), 18f, 0.94f, Brand.Magenta.copy(alpha = 0.08f))
        }
        content()
    }
}

@Composable
private fun BoxScope.Orb(color: Color, size: androidx.compose.ui.unit.Dp, at: Alignment, phase: Float, shift: Float, travel: Float) {
    Box(
        Modifier.align(at).size(size).offset(x = (size.value * -0.25f).dp, y = (size.value * -0.25f).dp)
            .graphicsLayer {
                val ang = (phase * 2f * PI.toFloat()) + shift
                translationX = cos(ang) * travel * density; translationY = sin(ang) * travel * density
                scaleX = 1f + 0.08f * sin(ang); scaleY = scaleX
            }
            .background(Brush.radialGradient(listOf(color.copy(alpha = 0.30f), Color.Transparent)), androidx.compose.foundation.shape.CircleShape),
    )
}

/** Rangeen (gradient) card ke andar ki halki jhilmil: safed gole tairte hain aur chhote emoji ooper uthte hain. Base transparent. */
@Composable
fun CardSparkle(modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "sparkle")
    val a by t.animateFloat(0f, 1f, infiniteRepeatable(tween(9_000, easing = LinearEasing)), label = "a")
    BoxWithConstraints(modifier) {
        listOf(0.15f to 0f, 0.55f to 2.1f, 0.85f to 4.2f).forEachIndexed { i, (x, sh) ->
            Box(
                Modifier.offset(x = maxWidth * x - 60.dp, y = maxHeight * 0.1f).size(120.dp)
                    .graphicsLayer { val ang = a * 2f * PI.toFloat() + sh; translationX = cos(ang) * 30f * density; translationY = sin(ang) * 18f * density }
                    .background(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.22f - i * 0.04f), Color.Transparent)), androidx.compose.foundation.shape.CircleShape),
            )
        }
        listOf("🎬" to 0.35f, "✨" to 0.62f, "🎵" to 0.8f, "⭐" to 0.48f).forEachIndexed { i, (e, x) ->
            val p = (a + i / 4f) % 1f
            Text(e, fontSize = (14 + (i % 2) * 6).sp, modifier = Modifier.offset(x = maxWidth * x, y = maxHeight * (1.1f - p * 1.3f)).graphicsLayer { alpha = 0.35f * sin(p * PI.toFloat()); rotationZ = (p - 0.5f) * 30f })
        }
    }
}
