package org.droidhubworld.timeline.ui

import org.droidhubworld.timeline.model.Filters
import org.droidhubworld.timeline.preview.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.host.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal fun lineColor(name: String) = when (name) { "gold" -> Color(0xFFFFD35A); "red" -> Color(0xFFFF4D4D); else -> Color.White }

/** Playhead wale pal ki tasveer + us scene ka text (andaaza; asli animation render me banta hai). */
@Composable
fun PreviewPane(host: TimelineHost, timeline: Timeline, time: Double, modifier: Modifier = Modifier, live: ImageBitmap? = null,
    playing: Boolean = false, onTime: (Double) -> Unit = {}, onEnd: () -> Unit = {},
    selectedOverlay: Int = -1, onPickOverlay: ((Int) -> Unit)? = null, onChangeOverlay: ((Int, Overlay) -> Unit)? = null,
    muted: Boolean = false,   // record karte waqt: koi aawaz mic me na jaye
) {
    val i = TimelineModel.sceneAt(timeline, time)
    val sc = timeline.clips.getOrNull(i)
    val local = if (sc == null) 0.0 else (time - TimelineModel.starts(timeline)[i]).coerceIn(0.0, sc.duration)
    val playClips = if (hasNativePlayer) timeline.clips.map { PlayClip(host.resolve(timeline, it.source), it.start, it.speed, it.duration, if (muted) 0.0 else it.volume) } else emptyList()
    val native = playClips.getOrNull(i)?.isVideo() == true
    // chalte waqt (`live`) har pal ka thumbnail na mangao: scene ki shuruaat wala kaafi hai
    val still = rememberFrame(host, sc?.takeIf { !native }?.let { host.resolve(timeline, it.source) }, sc?.let { TimelineModel.sourceTime(it, if (live != null) 0.0 else local) } ?: 0.0, full = true)
    val frame = live ?: still
    // transition ke liye pichhli aur abhi wali clip ka aakhri frame (cut se pehle hi taiyar)
    val ends = listOf(i - 1, i).associateWith { k ->
        key(k) {
            timeline.clips.getOrNull(k)?.takeIf { timeline.clips.getOrNull(k + 1)?.let(Transitions::seconds) ?: 0.0 > 0 }?.let { c ->
                rememberFrame(host, host.resolve(timeline, c.source), TimelineModel.sourceTime(c, c.duration - 0.05), exact = true)
            }
        }
    }
    val length = if (i > 0) sc?.let(Transitions::seconds) ?: 0.0 else 0.0
    // ruke hue clip ke bilkul shuru par pichhla frame na chhaye
    val changing = local < length && (playing || local > 0.001)
    val ratio = if (timeline.format == "16:9") 16f / 9f else 9f / 16f
    Box(modifier, contentAlignment = Alignment.Center) {
        BoxWithConstraints(Modifier.aspectRatio(ratio).clipToBounds().background(Color.Black), contentAlignment = Alignment.Center) {
            // ruke hue clip ke bilkul shuru par harkat na lagayein (warna parda khali dikhe)
            Framed(sc, if (playing || local > 0.001) sc?.let { ClipAnim.pose(it.animIn, it.animOut, local, it.duration) } ?: AnimPose() else AnimPose()) {
            if (hasNativePlayer) NativePlayer(playClips, timeline.music.takeIf { !muted }, time, playing, onTime, onEnd, Modifier.fillMaxSize(), sc?.let(Filters::look),
                if (muted) emptyList() else timeline.voices.mapNotNull { v -> host.resolve(timeline, v.source)?.let { v.copy(source = it) } })
            if (!native) frame?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, colorFilter = sc?.let(::lookColor)) } ?: Text("🎬", fontSize = 34.sp)
            }
            if (changing) {
                val pose = Transitions.pose(sc!!.transition, (local / length).toFloat())
                ends[i - 1]?.let { old ->
                    Box(Modifier.fillMaxSize().oldFrame(pose).background(Color.Black)) {
                        Framed(timeline.clips[i - 1]) { Image(old, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, colorFilter = lookColor(timeline.clips[i - 1])) }
                    }
                }
                if (pose.cover > 0f) Box(Modifier.fillMaxSize().background((if (pose.white) Color.White else Color.Black).copy(alpha = pose.cover.coerceIn(0f, 1f))))
            }
            sc?.let { TextCard(it.texts, timeline.format, local, it.duration, animate = playing, modifier = Modifier.fillMaxSize()) }
            OverlayLayer(host, timeline, time, if (playing) -1 else selectedOverlay, onPickOverlay, onChangeOverlay, Modifier.fillMaxSize())
            if (timeline.captionStyle.isNotEmpty()) Captions.style(timeline.captionStyle).let { CaptionLayer(Captions.frame(timeline.captions, it, time), it, Modifier.fillMaxSize()) }
        }
    }
}

/** Clip ka ghumav, crop aur opacity. 90/270 par andar ka khana ulta (chaudai↔unchai) taki ghumne ke baad frame bhara rahe. */
@Composable
private fun Framed(clip: Clip?, pose: AnimPose = AnimPose(), content: @Composable BoxScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds(), contentAlignment = Alignment.Center) {
        val turn = clip?.rotate ?: 0
        val side = turn % 180 != 0
        val w = maxWidth; val h = maxHeight
        Box(Modifier.fillMaxSize().graphicsLayer {
            val z = (clip?.zoom ?: 1.0).toFloat()
            scaleX = z * pose.scale; scaleY = z * pose.scale
            translationX = ((z - 1f) * (0.5f - (clip?.panX ?: 0.5).toFloat()) + pose.dx) * size.width
            translationY = ((z - 1f) * (0.5f - (clip?.panY ?: 0.5).toFloat()) + pose.dy) * size.height
            alpha = (clip?.opacity ?: 1.0).toFloat() * pose.alpha
        }, contentAlignment = Alignment.Center) {
            Box(Modifier.requiredSize(if (side) h else w, if (side) w else h).graphicsLayer { rotationZ = turn.toFloat() }, contentAlignment = Alignment.Center, content = content)
        }
    }
}

/** Pichhle frame par transition ka is pal wala roop. */
internal fun Modifier.oldFrame(pose: TransitionPose) = graphicsLayer {
    alpha = pose.alpha; translationX = pose.shiftX * size.width; translationY = pose.shiftY * size.height; scaleX = pose.scale; scaleY = pose.scale
}.drawWithContent {
    val xy = Transitions.region(pose, size.width, size.height)
    if (xy == null) drawContent() else {
        val path = Path().apply {
            moveTo(xy[0], xy[1]); for (i in 2 until xy.size step 2) lineTo(xy[i], xy[i + 1]); close()
        }
        clipPath(path) { this@drawWithContent.drawContent() }
    }
}
