package org.droidhubworld.timeline.ui.mobile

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

internal enum class Panel { FILTERS, TRANSITION, TEXT, SOUND, CANVAS }

/** Ek tool ki poori sheet: seek, play, naam, saaman, neeche Cancel / Sab par / Ho gaya. */
@Composable
internal fun MobilePanel(
    panel: Panel, host: TimelineHost, timeline: Timeline, selected: Int, time: Double, playing: Boolean,
    onSeek: (Double) -> Unit, onPlay: () -> Unit, onChange: (Timeline) -> Unit, onTransition: (String) -> Unit, onSeconds: (Double) -> Unit, onReset: () -> Unit, onSoon: () -> Unit,
    onCancel: () -> Unit, onDone: () -> Unit, modifier: Modifier, voice: Int = -1, onVoiceRemoved: () -> Unit = {},
) {
    RegisterDismiss(onCancel)
    val s = LocalEditorLabels.current
    val clip = timeline.clips.getOrNull(selected)
    val start = TimelineModel.starts(timeline).getOrElse(selected) { 0.0 }
    fun set(c: Clip) = onChange(TimelineModel.update(timeline, selected, c))
    fun all(change: (Clip) -> Clip) = onChange(timeline.copy(clips = timeline.clips.map(change)))
    val applyAll: (() -> Unit)? = clip?.let { c ->
        when (panel) {
            Panel.FILTERS -> ({ all { it.copy(filter = c.filter) } })
            Panel.TRANSITION -> ({ onChange(timeline.copy(clips = timeline.clips.mapIndexed { i, it -> if (i == 0) it else it.copy(transition = c.transition, transitionSeconds = c.transitionSeconds) })) })
            else -> null
        }
    }
    val title = when (panel) {
        Panel.FILTERS -> s.filterLabel; Panel.TRANSITION -> s.transition
        Panel.TEXT -> s.titles; Panel.SOUND -> s.music; Panel.CANVAS -> s.aspectRatio
    }
    Column(modifier.fillMaxWidth().background(Mo.Bg)) {
        // seek patti, uske neeche beech me play
        // transitions me patti sirf utne hisse ki jitni der transition chalta hai; baaki tools me poora video
        val part = clip?.takeIf { panel == Panel.TRANSITION }?.let { c -> Transitions.seconds(c).takeIf { it > 0 } ?: minOf(c.transitionSeconds, c.duration / 2) }
        val from = if (part != null) start else 0.0
        val length = (part ?: timeline.totalSeconds).toFloat()
        if (panel != Panel.TEXT) ThinSlider((time - from).toFloat().coerceIn(0f, maxOf(0.1f, length)),
            // bilkul shuru par ruka preview nayi clip dikhata hai, isliye zara aage
            { onSeek(from + if (part != null) maxOf(0.002, it.toDouble()) else it.toDouble()) },
            0f..maxOf(0.1f, length), Modifier.fillMaxWidth().padding(horizontal = 20.dp), color = Mo.Text)
        if (panel != Panel.TEXT) Box(Modifier.align(Alignment.CenterHorizontally)) { IconBtn(if (playing) Icon.Pause else Icon.Play, onPlay, size = 24.dp, tint = Mo.Text) }
        if (panel == Panel.TRANSITION && clip != null) {
            TransitionSheet(clip, selected == 0, onTransition, onSeconds, { applyAll?.invoke() }, onSoon, onCancel, onReset, onDone, Modifier.fillMaxWidth().weight(1f))
            return@Column
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            CloseCircle(onCancel)
            Text(title, color = Mo.Text, fontSize = 16.sp)
        }
        if (panel == Panel.TEXT) SoonRow(s.soonText.split(','))
        if (panel == Panel.SOUND) SoonRow(s.soonSound.split(','))
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.CenterStart) {
            when (panel) {
                Panel.FILTERS -> if (clip != null) {
                    val picture = rememberFrame(host, host.resolve(timeline, clip.source), clip.start)
                    Tiles {
                        Filters.IDS.forEachIndexed { i, id -> Tile(s.filterNames.getOrElse(i) { id }, clip.filter == id, picture, filterColor(id)) { set(clip.copy(filter = id)) } }
                    }
                }
                Panel.TRANSITION -> Unit   // apni alag sheet (upar)
                // crop: bada karo, phir chuno kaunsa hissa dikhe
                Panel.TEXT -> TitlesTab(timeline, selected, onChange)
                Panel.SOUND -> AudioTab(host, timeline, onChange, time, voice, onVoiceRemoved)
                Panel.CANVAS -> Tiles { listOf("9:16", "16:9").forEach { f -> Tile(f, timeline.format == f, icon = Icon.Crop) { onChange(timeline.copy(format = f)) } } }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
