package org.droidhubworld.timeline.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*

private enum class Sheet { TEXT, CLIP, MUSIC }

/** Phone (tang) layout: preview, chalane ki patti, beech wale playhead ki timeline, neeche tools. Tool ki sheet timeline ki jagah khulti hai. */
@Composable
internal fun MobileEditor(
    host: TimelineHost, history: History, onHistory: (History) -> Unit, time: Double, selected: Int, zoom: Float, playing: Boolean,
    canExport: Boolean, preview: @Composable (Modifier) -> Unit,
    onZoom: (Float) -> Unit, onSeek: (Double) -> Unit, onSelect: (Int) -> Unit, onPlay: () -> Unit, onExport: () -> Unit,
) {
    val s = LocalEditorLabels.current
    val timeline = history.present
    val current by rememberUpdatedState(history)
    val scope = rememberCoroutineScope()
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    var pick by remember { mutableStateOf(false) }
    fun edit(r: Timeline) = onHistory(current.push(r))
    fun add(clips: List<Clip>) = edit(TimelineModel.append(current.present, clips))
    fun import() { scope.launch { val picked = host.pickClips(current.present); if (picked == null) pick = true else add(picked) } }
    if (pick) host.Picker(MediaKind.CLIP, timeline, { add(listOf(Clip(source = it))); pick = false }, { pick = false })

    Column(Modifier.fillMaxSize()) {
        preview(Modifier.fillMaxWidth().weight(1f))
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${timecode(time).substring(3, 8)} / ${timecode(timeline.totalSeconds).substring(3, 8)}", Modifier.weight(1f), color = Ed.Dim, fontSize = 13.sp)
            IconBtn(Icon.Undo, { onHistory(history.undo()) }, history.past.isNotEmpty())
            IconBtn(Icon.Redo, { onHistory(history.redo()) }, history.future.isNotEmpty())
            IconBtn(if (playing) Icon.Pause else Icon.Play, onPlay, timeline.clips.isNotEmpty(), size = 26.dp)
            Spacer(Modifier.width(8.dp))
            DarkButton(s.export, onExport, filled = true, enabled = canExport)
        }
        val open = sheet
        if (open == null) {
            MobileTimeline(host, timeline, time, selected, zoom, onZoom, onSeek, onSelect, ::edit)
            Row(Modifier.fillMaxWidth().background(Ed.Bg).horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp)) {
                val some = timeline.clips.isNotEmpty()
                Tool(Icon.Plus, s.importMedia, true, ::import)
                Tool(Icon.Cut, s.split, TimelineModel.canSplit(timeline, time)) { edit(TimelineModel.split(timeline, time)) }
                Tool(Icon.Titles, s.titles, some) { sheet = Sheet.TEXT }
                Tool(Icon.Speed, s.speedLabel, some) { sheet = Sheet.CLIP }
                Tool(Icon.Music, s.music, true) { sheet = Sheet.MUSIC }
                Tool(Icon.Prev, s.moveBack, selected > 0) { edit(TimelineModel.move(timeline, selected, selected - 1)); onSelect(selected - 1) }
                Tool(Icon.Next, s.moveForward, selected < timeline.clips.lastIndex) { edit(TimelineModel.move(timeline, selected, selected + 1)); onSelect(selected + 1) }
                Tool(Icon.Copy, s.duplicate, some) { edit(TimelineModel.duplicate(timeline, selected)) }
                Tool(Icon.Trash, s.remove, timeline.clips.size > 1) { edit(TimelineModel.delete(timeline, selected)) }
            }
        } else Column(Modifier.fillMaxWidth().height(300.dp).background(Ed.Bg)) {
            Row(Modifier.fillMaxWidth().background(Ed.Deep).padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(when (open) { Sheet.TEXT -> s.titles; Sheet.CLIP -> s.speedLabel; Sheet.MUSIC -> s.music }, Modifier.weight(1f), color = Ed.Text, fontSize = 14.sp)
                DarkButton("✓", { sheet = null }, filled = true)
            }
            when (open) {
                Sheet.TEXT -> TitlesTab(timeline, selected, ::edit)
                Sheet.CLIP -> EffectsTab(timeline, selected, ::edit)
                Sheet.MUSIC -> AudioTab(host, timeline, ::edit)
            }
        }
    }
}

@Composable
private fun Tool(icon: Icon, label: String, enabled: Boolean, onClick: () -> Unit) {
    Column(Modifier.widthIn(min = 68.dp).clickable(enabled = enabled, onClick = onClick).padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        EdIcon(icon, 22.dp, if (enabled) Ed.Text else Ed.Dim.copy(alpha = 0.45f))
        Text(label, color = if (enabled) Ed.Text else Ed.Dim.copy(alpha = 0.45f), fontSize = 11.sp, maxLines = 1)
    }
}
