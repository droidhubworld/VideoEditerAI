package org.droidhubworld.timeline.ui.mobile

import org.droidhubworld.timeline.model.ClipAnim
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import kotlin.math.roundToInt

internal enum class Panel { FILTERS, TRANSITION, MOTION, SPEED, VOLUME, TEXT, SOUND, CANVAS, OPACITY, CROP, ADJUST, ANIMATION }

/** Ek tool ki poori sheet: seek, play, naam, saaman, neeche Cancel / Sab par / Ho gaya. */
@Composable
internal fun MobilePanel(
    panel: Panel, host: TimelineHost, timeline: Timeline, selected: Int, time: Double, playing: Boolean,
    onSeek: (Double) -> Unit, onPlay: () -> Unit, onChange: (Timeline) -> Unit, onTransition: (String) -> Unit, onSeconds: (Double) -> Unit, onReset: () -> Unit, onSoon: () -> Unit,
    onCancel: () -> Unit, onDone: () -> Unit, modifier: Modifier,
) {
    val s = LocalEditorLabels.current
    val clip = timeline.clips.getOrNull(selected)
    val start = TimelineModel.starts(timeline).getOrElse(selected) { 0.0 }
    fun set(c: Clip) = onChange(TimelineModel.update(timeline, selected, c))
    fun all(change: (Clip) -> Clip) = onChange(timeline.copy(clips = timeline.clips.map(change)))
    val applyAll: (() -> Unit)? = clip?.let { c ->
        when (panel) {
            Panel.FILTERS -> ({ all { it.copy(filter = c.filter) } })
            Panel.MOTION -> ({ all { it.copy(motion = c.motion) } })
            Panel.SPEED -> ({ all { it.copy(speed = c.speed) } })
            Panel.VOLUME -> ({ all { it.copy(volume = c.volume) } })
            Panel.OPACITY -> ({ all { it.copy(opacity = c.opacity) } })
            Panel.ADJUST -> ({ all { it.copy(brightness = c.brightness, contrast = c.contrast, saturation = c.saturation, warmth = c.warmth) } })
            Panel.ANIMATION -> ({ all { it.copy(animIn = c.animIn, animOut = c.animOut) } })
            Panel.TRANSITION -> ({ onChange(timeline.copy(clips = timeline.clips.mapIndexed { i, it -> if (i == 0) it else it.copy(transition = c.transition, transitionSeconds = c.transitionSeconds) })) })
            else -> null
        }
    }
    val title = when (panel) {
        Panel.FILTERS -> s.filterLabel; Panel.TRANSITION -> s.transition; Panel.MOTION -> s.effects; Panel.SPEED -> s.speedLabel
        Panel.VOLUME -> s.volumeLabel; Panel.TEXT -> s.titles; Panel.SOUND -> s.music; Panel.CANVAS -> s.aspectRatio
        Panel.OPACITY -> s.opacity; Panel.CROP -> s.crop; Panel.ADJUST -> s.adjust; Panel.ANIMATION -> s.animation
    }
    Column(modifier.fillMaxWidth().background(Mo.Bg)) {
        // seek patti, uske neeche beech me play
        // transitions me patti sirf utne hisse ki jitni der transition chalta hai; baaki tools me poora video
        val part = clip?.takeIf { panel == Panel.TRANSITION }?.let { c -> Transitions.seconds(c).takeIf { it > 0 } ?: minOf(c.transitionSeconds, c.duration / 2) }
        val from = if (part != null) start else 0.0
        val length = (part ?: timeline.totalSeconds).toFloat()
        ThinSlider((time - from).toFloat().coerceIn(0f, maxOf(0.1f, length)),
            // bilkul shuru par ruka preview nayi clip dikhata hai, isliye zara aage
            { onSeek(from + if (part != null) maxOf(0.002, it.toDouble()) else it.toDouble()) },
            0f..maxOf(0.1f, length), Modifier.fillMaxWidth().padding(horizontal = 20.dp), color = Mo.Text)
        Box(Modifier.align(Alignment.CenterHorizontally)) { IconBtn(if (playing) Icon.Pause else Icon.Play, onPlay, size = 24.dp, tint = Mo.Text) }
        if (panel == Panel.TRANSITION && clip != null) {
            TransitionSheet(clip, selected == 0, onTransition, onSeconds, { applyAll?.invoke() }, onSoon, onCancel, onReset, onDone, Modifier.fillMaxWidth().weight(1f))
            return@Column
        }
        Text(title, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp), color = Mo.Text, fontSize = 16.sp)
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.CenterStart) {
            when (panel) {
                Panel.FILTERS -> if (clip != null) {
                    val picture = rememberFrame(host, host.resolve(timeline, clip.source), clip.start)
                    Tiles {
                        Filters.IDS.forEachIndexed { i, id -> Tile(s.filterNames.getOrElse(i) { id }, clip.filter == id, picture, filterColor(id)) { set(clip.copy(filter = id)) } }
                    }
                }
                Panel.TRANSITION -> Unit   // apni alag sheet (upar)
                Panel.MOTION -> if (clip != null) Tiles {
                    MOTIONS.forEach { id -> Tile(s.motionName(id), clip.motion == id, icon = Icon.Effects) { set(clip.copy(motion = id)) } }
                }
                Panel.SPEED -> if (clip != null) Amount("${clip.speed}x", clip.speed.toFloat(), 0.25f..4f) { set(clip.copy(speed = TimelineModel.round1(it.toDouble()).coerceAtLeast(0.3))) }
                Panel.VOLUME -> if (clip != null) Amount("${(clip.volume * 100).roundToInt()}%", clip.volume.toFloat(), 0f..1f) { set(clip.copy(volume = (it * 20).roundToInt() / 20.0)) }
                Panel.OPACITY -> if (clip != null) Amount("${(clip.opacity * 100).roundToInt()}%", clip.opacity.toFloat(), 0f..1f) { set(clip.copy(opacity = (it * 20).roundToInt() / 20.0)) }
                // crop: bada karo, phir chuno kaunsa hissa dikhe
                Panel.CROP -> if (clip != null) Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).verticalScroll(rememberScrollState())) {
                    fun step(v: Float) = (v * 100).roundToInt() / 100.0
                    listOf(
                        Triple("${s.zoomLabel}  ${(clip.zoom * 100).roundToInt()}%", clip.zoom.toFloat() to 1f..3f) { v: Float -> set(clip.copy(zoom = step(v))) },
                        Triple("← →", clip.panX.toFloat() to 0f..1f) { v: Float -> set(clip.copy(panX = step(v))) },
                        Triple("↑ ↓", clip.panY.toFloat() to 0f..1f) { v: Float -> set(clip.copy(panY = step(v))) },
                    ).forEach { (label, at, change) ->
                        Row(Modifier.height(36.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(label, Modifier.width(96.dp), color = Mo.Text, fontSize = 13.sp)
                            ThinSlider(at.first, change, at.second, Modifier.weight(1f), color = Mo.Text)
                        }
                    }
                }
                Panel.ADJUST -> if (clip != null) Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).verticalScroll(rememberScrollState())) {
                    fun step(v: Float) = (v * 20).roundToInt() / 20.0
                    listOf<Triple<String, Double, (Double) -> Clip>>(
                        Triple(s.brightnessLabel, clip.brightness) { clip.copy(brightness = it) }, Triple(s.contrastLabel, clip.contrast) { clip.copy(contrast = it) },
                        Triple(s.saturationLabel, clip.saturation) { clip.copy(saturation = it) }, Triple(s.warmthLabel, clip.warmth) { clip.copy(warmth = it) },
                    ).forEach { (label, value, with) ->
                        Row(Modifier.height(36.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("$label  ${(value * 100).roundToInt()}", Modifier.width(120.dp), color = Mo.Text, fontSize = 13.sp, maxLines = 1)
                            ThinSlider(value.toFloat(), { set(with(step(it))) }, -1f..1f, Modifier.weight(1f), color = Mo.Text)
                        }
                    }
                }
                Panel.ANIMATION -> if (clip != null) Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(true, false).forEach { entry ->
                        Text(if (entry) s.animIn else s.animOut, Modifier.padding(horizontal = 16.dp), color = Mo.Dim, fontSize = 12.sp)
                        Tiles {
                            ClipAnim.IDS.forEachIndexed { i, id ->
                                Tile(s.animNames.getOrElse(i) { id }, (if (entry) clip.animIn else clip.animOut) == id, icon = Icon.Motion) { set(if (entry) clip.copy(animIn = id) else clip.copy(animOut = id)) }
                            }
                        }
                    }
                }
                Panel.TEXT -> TitlesTab(timeline, selected, onChange)
                Panel.SOUND -> AudioTab(host, timeline, onChange)
                Panel.CANVAS -> Tiles { listOf("9:16", "16:9").forEach { f -> Tile(f, timeline.format == f, icon = Icon.Crop) { onChange(timeline.copy(format = f)) } } }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Pill(s.cancel, Mo.Surface, Mo.Text, onCancel)
            Spacer(Modifier.weight(1f))
            if (applyAll != null) Pill(s.applyAll, Mo.Surface, Mo.Text, applyAll)
            Pill(s.done, Mo.Text, Mo.Bg, onDone)
        }
    }
}

@Composable
private fun Tiles(content: @Composable RowScope.() -> Unit) =
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), content = content)

@Composable
private fun Tile(label: String, on: Boolean, picture: ImageBitmap? = null, color: ColorFilter? = null, icon: Icon? = null, onClick: () -> Unit) {
    Column(Modifier.width(72.dp).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val shape = RoundedCornerShape(10.dp)
        Box(Modifier.size(72.dp).clip(shape).background(Mo.Surface).border(if (on) 2.dp else 0.dp, if (on) Mo.Text else Mo.Surface, shape), contentAlignment = Alignment.Center) {
            if (picture != null) Image(picture, null, Modifier.fillMaxSize().padding(if (on) 4.dp else 0.dp).clip(RoundedCornerShape(7.dp)), contentScale = ContentScale.Crop, colorFilter = color)
            else if (icon != null) EdIcon(icon, 26.dp, if (on) Mo.Pick else Mo.Text)
        }
        Text(label, color = if (on) Mo.Text else Mo.Dim, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
private fun Amount(shown: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(shown, color = Mo.Text, fontSize = 20.sp)
        ThinSlider(value, onChange, range, Modifier.fillMaxWidth(), color = Mo.Text)
    }
}

@Composable
internal fun Pill(text: String, bg: androidx.compose.ui.graphics.Color, fg: androidx.compose.ui.graphics.Color, onClick: () -> Unit) =
    Text(text, Modifier.clip(RoundedCornerShape(22.dp)).background(bg).clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 9.dp), color = fg, fontSize = 14.sp, maxLines = 1)
