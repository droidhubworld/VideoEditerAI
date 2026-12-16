package org.droidhubworld.videomaker.ui.editor

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.videomaker.engine.Engine
import org.droidhubworld.videomaker.model.Reel
import org.droidhubworld.videomaker.ui.screens.clipPath

internal fun lineColor(name: String) = when (name) { "gold" -> Color(0xFFFFD35A); "red" -> Color(0xFFFF4D4D); else -> Color.White }

/** Playhead wale pal ki tasveer + us scene ka text (andaaza; asli animation render me banta hai). */
@Composable
fun PreviewPane(engine: Engine, reel: Reel, time: Double, modifier: Modifier = Modifier, live: ImageBitmap? = null) {
    val i = TimelineModel.sceneAt(reel, time)
    val sc = reel.scenes.getOrNull(i)
    val local = if (sc == null) 0.0 else (time - TimelineModel.starts(reel)[i]).coerceIn(0.0, sc.duration)
    // chalte waqt (`live`) har pal ka thumbnail na mangao: scene ki shuruaat wala kaafi hai
    val still = rememberFrame(engine, sc?.let { clipPath(reel, it) }, sc?.let { TimelineModel.sourceTime(it, if (live != null) 0.0 else local) } ?: 0.0)
    val frame = live ?: still
    val ratio = if (reel.format == "16:9") 16f / 9f else 9f / 16f
    Box(modifier, contentAlignment = Alignment.Center) {
        BoxWithConstraints(Modifier.aspectRatio(ratio).background(Color.Black), contentAlignment = Alignment.Center) {
            frame?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } ?: Text("🎬", fontSize = 34.sp)
            // reel.json ka size 1080 (ya 1920) chaudai ke hisaab se hai
            val scale = maxWidth.value / if (reel.format == "16:9") 1920f else 1080f
            Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                sc?.lines?.forEach { l ->
                    Text(l.text, color = lineColor(l.color), textAlign = TextAlign.Center,
                        style = TextStyle(fontSize = (l.size * scale).coerceAtLeast(9f).sp, lineHeight = (l.size * scale * 1.2f).coerceAtLeast(11f).sp,
                            fontWeight = FontWeight.ExtraBold, shadow = Shadow(Color.Black, blurRadius = 8f)))
                }
            }
        }
    }
}
