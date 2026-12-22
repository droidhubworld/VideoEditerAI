package org.droidhubworld.timeline.ui

import androidx.compose.foundation.border
import androidx.compose.ui.window.Dialog
import org.droidhubworld.timeline.model.Filters
import org.droidhubworld.timeline.model.Transitions
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.host.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val COLORS = listOf("gold", "white", "red")
private val ANIMS = listOf("zin", "zout", "fl", "fr")
internal val MOTIONS = listOf("in", "out", "left", "right")

internal enum class Tab(val icon: Icon) { Media(Icon.Folder), Audio(Icon.Music), Titles(Icon.Titles), Transition(Icon.Transition), Effects(Icon.Effects), Elements(Icon.Elements), Split(Icon.Split), Presets(Icon.Sliders) }

/** Upar baayen: tabs + EXPORT, unke neeche chune tab ka saaman. */
@Composable
internal fun LibraryPanel(host: TimelineHost, timeline: Timeline, selected: Int, onChange: (Timeline) -> Unit, canExport: Boolean, onExport: () -> Unit, modifier: Modifier = Modifier,
    onVoiceover: () -> Unit = {}, onVoice: (Int) -> Unit = {}) {
    val s = LocalEditorLabels.current
    var tab by remember { mutableStateOf(Tab.Media) }
    val names = listOf(s.media, s.music, s.titles, s.transition, s.effects, s.elements, s.splitScreen, s.soonPro.substringBefore(','))
    val tabButton: @Composable (Int, Tab) -> Unit = { i, t ->
        val on = t == tab
        Column(Modifier.clickable { tab = t }.padding(horizontal = 14.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            EdIcon(t.icon, 20.dp, if (on) Ed.Accent else Ed.Text)
            Text(names[i], color = if (on) Ed.Accent else Ed.Text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Box(Modifier.width(44.dp).height(2.dp).background(if (on) Ed.Accent else Color.Transparent))
        }
    }
    val content: @Composable ColumnScope.() -> Unit = {
        when (tab) {
            Tab.Media -> MediaTab(host, timeline, selected, onChange)
            Tab.Audio -> AudioTab(host, timeline, onChange)
            Tab.Titles -> TitlesTab(timeline, selected, onChange)
            Tab.Effects -> EffectsTab(timeline, selected, onChange)
            Tab.Elements -> ElementsTab(host, timeline, onChange, onVoiceover, onVoice)
            Tab.Transition -> Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) { TransitionChips(timeline, selected, onChange) }
            else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(s.soon, color = Ed.Dim, fontSize = 14.sp) }
        }
    }
    Column(modifier.background(Ed.Bg)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Tab.entries.forEachIndexed { i, t -> tabButton(i, t) }
            }
            DarkButton(s.export, onExport, filled = true, enabled = canExport)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Ed.Line))
        content()
    }
}

/** Video ke upar tasveerein: jodo, samay / jagah / naap badlo. (Preview par ungli ya mouse se bhi khiskti hain.) */
@Composable
private fun ElementsTab(host: TimelineHost, timeline: Timeline, onChange: (Timeline) -> Unit, onVoiceover: () -> Unit, onVoice: (Int) -> Unit) {
    val s = LocalEditorLabels.current
    val scope = rememberCoroutineScope()
    var pick by remember { mutableStateOf(false) }
    val latest by rememberUpdatedState(timeline)
    fun add(source: String) = onChange(TimelineModel.addOverlay(latest, source, 0.0))
    var stickers by remember { mutableStateOf(false) }
    if (stickers) Dialog(onDismissRequest = { stickers = false }) {
        StickerSheet(host, { onChange(TimelineModel.addOverlay(latest, it.source, 0.0, it.kind.width)); stickers = false }, { stickers = false }, { stickers = false; scope.launch { val got = host.pickImages(latest); if (got == null) pick = true else got.firstOrNull()?.let(::add) } }, Modifier.width(360.dp).height(520.dp))
    }
    var captions by remember { mutableStateOf(false) }
    if (captions) Dialog(onDismissRequest = { captions = false }) {
        CaptionsSheet(host, timeline, onChange, { captions = false }, Modifier.width(400.dp).height(620.dp))
    }
    if (pick) host.Picker(MediaKind.IMAGE, timeline, { add(it); pick = false }, { pick = false })
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        DarkButton(s.addOverlay, { scope.launch { val got = host.pickImages(latest); if (got == null) pick = true else got.firstOrNull()?.let(::add) } },
            enabled = timeline.clips.isNotEmpty())
        DarkButton(s.sticker, { stickers = true }, enabled = timeline.clips.isNotEmpty())
        DarkButton(s.captions, { captions = true }, enabled = timeline.clips.isNotEmpty())
        DarkButton(s.voiceover, onVoiceover, enabled = timeline.clips.isNotEmpty())
        timeline.voices.forEachIndexed { i, v -> DarkButton("🎙 ${i + 1}  ·  ${v.start.toInt()}s – ${(v.start + v.duration).toInt()}s", { onVoice(i) }) }
        val total = maxOf(1.0, timeline.totalSeconds).toFloat()
        timeline.overlays.forEachIndexed { i, o ->
            fun set(n: Overlay) = onChange(TimelineModel.setOverlay(timeline, i, n))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(o.source.substringAfterLast('/').removePrefix(Stickers.PREFIX), Modifier.weight(1f), color = Ed.Text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                DarkButton(s.remove, { onChange(TimelineModel.deleteOverlay(timeline, i)) })
            }
            Setting("Start", o.start.toFloat(), 0f..total, "${o.start}s") { set(o.copy(start = it.toDouble())) }
            Setting(s.durationLabel, o.duration.toFloat(), 0.5f..total, "${o.duration}s") { set(o.copy(duration = it.toDouble())) }
            Setting("Size", o.width.toFloat(), 0.08f..2f, "${(o.width * 100).toInt()}%") { set(o.copy(width = it.toDouble())) }
            Setting("X", o.x.toFloat(), 0f..1f, "${(o.x * 100).toInt()}%") { set(o.copy(x = it.toDouble())) }
            Setting("Y", o.y.toFloat(), 0f..1f, "${(o.y * 100).toInt()}%") { set(o.copy(y = it.toDouble())) }
        }
    }
}

@Composable
private fun MediaTab(host: TimelineHost, timeline: Timeline, selected: Int, onChange: (Timeline) -> Unit) {
    val s = LocalEditorLabels.current
    var query by remember { mutableStateOf("") }
    var pick by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val current by rememberUpdatedState(timeline)
    fun add(clips: List<Clip>) = onChange(TimelineModel.append(current, clips))
    fun import() { scope.launch { val picked = host.pickClips(current); if (picked == null) pick = true else add(picked) } }
    var rawFiles by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(timeline.extra) { rawFiles = runCatching { host.mediaLibrary(timeline) }.getOrNull().orEmpty() }
    val used = timeline.clips.map { it.source }.filter { it.isNotBlank() }.distinct()
    val all = (used + rawFiles.filter { n -> used.none { it.substringAfterLast('/') == n } })
    val shown = all.filter { query.isBlank() || it.substringAfterLast('/').contains(query, ignoreCase = true) }
    // chuni hui clip ka video badlo; koi clip na ho to nayi banao
    fun use(video: String) {
        val c = timeline.clips.getOrNull(selected)
        if (c == null) add(listOf(Clip(source = video))) else onChange(TimelineModel.update(timeline, selected, c.copy(source = video)))
    }
    if (pick) host.Picker(MediaKind.CLIP, timeline, { add(listOf(Clip(source = it))); pick = false }, { pick = false })

    BoxWithConstraints(Modifier.fillMaxSize()) {
    val roomy = maxWidth >= 420.dp
    Row(Modifier.fillMaxSize()) {
        if (roomy) Column(Modifier.width(190.dp).fillMaxHeight().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${s.projectMedia} (${all.size})", color = Ed.Text, fontSize = 13.sp)
            Text("    ${s.inUse} (${used.size})", color = Ed.Accent, fontSize = 13.sp)
            Spacer(Modifier.weight(1f))
            IconBtn(Icon.NewFolder, enabled = false)
        }
        if (roomy) Box(Modifier.width(1.dp).fillMaxHeight().background(Ed.Line))
        Column(Modifier.weight(1f).padding(horizontal = if (roomy) 14.dp else 9.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (roomy) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DarkButton(s.importMedia, ::import)
                Spacer(Modifier.weight(1f))
                DarkInput(query, { query = it }, Modifier.width(180.dp), hint = s.search, icon = Icon.Search)
            } else {
                DarkButton("＋ ${s.importMedia}", ::import)
                DarkInput(query, { query = it }, Modifier.fillMaxWidth(), hint = s.search, icon = Icon.Search)
            }
            Text("⌄  ${s.video} (${shown.size})", color = Ed.Text, fontSize = 13.sp)
            LazyVerticalGrid(GridCells.Adaptive(if (roomy) 128.dp else 84.dp), horizontalArrangement = Arrangement.spacedBy(if (roomy) 16.dp else 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(shown) { v ->
                    val path = host.resolve(timeline, v)
                    val on = timeline.clips.getOrNull(selected)?.source == v
                    Column(Modifier.clickable { use(v) }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(7.dp)).background(Ed.Field).border(1.dp, if (on) Ed.Accent else Ed.Line, RoundedCornerShape(7.dp)), contentAlignment = Alignment.BottomEnd) {
                            rememberFrame(host, path, 0.0)?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                            if (on) Text("✓", Modifier.background(Ed.Accent).padding(horizontal = 5.dp), color = Ed.Deep, fontSize = 13.sp)
                        }
                        Text(v.substringAfterLast('/'), color = if (on) Ed.Accent else Ed.Text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
    }
}

@Composable
internal fun AudioTab(host: TimelineHost, timeline: Timeline, onChange: (Timeline) -> Unit, time: Double = 0.0, picked: Int = -1, onRemoved: () -> Unit = {}) {
    val s = LocalEditorLabels.current
    var pick by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // har nayi aawaz playhead par, khali patti me (pehle wali ke upar nahi chadhti: jagah na ho to nayi patti); kai aawazen / kai pattiyan
    if (pick) host.Picker(MediaKind.MUSIC, timeline, { path ->
        pick = false
        scope.launch {
            val length = host.audioLength(path) ?: 0.0
            val total = timeline.totalSeconds
            val start = time.coerceIn(0.0, maxOf(0.0, total - Voices.SHORTEST))
            val room = total - start
            val duration = if (length > Voices.SHORTEST) minOf(length, room) else room
            // purani ek lambi music ho to use bhi ek aam patti bana do (taaki wo bhi chhoti-badi / kati ja sake)
            var base = timeline
            timeline.music?.takeIf { it.isNotBlank() }?.let { m ->
                val len = host.audioLength(m) ?: 0.0
                val d = if (len > Voices.SHORTEST) minOf(len, total) else total
                base = Voices.add(base.copy(music = null), Voice(m, 0.0, d, total = if (len > 0) len else 0.0))
            }
            if (duration >= Voices.SHORTEST) onChange(Voices.add(base, Voice(path, start, duration, total = if (length > 0) length else 0.0)))
            else if (base !== timeline) onChange(base)
        }
    }, { pick = false })
    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // timeline par lagi har aawaz; chuni hui upar aur ghere me
        if (timeline.music != null || timeline.voices.isEmpty()) Text("🎵 " + (timeline.music?.substringAfterLast('/') ?: s.noMusic), color = Ed.Text, fontSize = 14.sp)
        if (timeline.voices.isNotEmpty()) Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            timeline.voices.indices.sortedBy { if (it == picked) 0 else 1 }.forEach { i ->
                val v = timeline.voices[i]
                val shape = RoundedCornerShape(8.dp)
                Row(Modifier.fillMaxWidth().background(Ed.Deep, shape).border(if (i == picked) 2.dp else 0.dp, if (i == picked) Ed.Accent else Ed.Deep, shape)
                    .padding(start = 10.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    val name = v.source.substringAfterLast('/')
                    val title = if (name.substringAfterLast('.').lowercase() in setOf("mp4", "mov", "mkv", "webm", "m4v", "3gp")) s.extractedAudio
                        else if (name.startsWith("voice-")) s.voiceover else name.substringBeforeLast('.').replace(Regex("^\\d{13}-"), "")
                    Text("♪ $title", Modifier.weight(1f), color = Ed.Text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${TimelineModel.round1(v.start)}s → ${TimelineModel.round1(v.start + v.duration)}s", color = Ed.Text, fontSize = 11.sp)
                    IconBtn(Icon.Trash, { onChange(Voices.delete(timeline, i)); onRemoved() })
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DarkButton(s.chooseFile, { pick = true })
            if (timeline.music != null) DarkButton(s.remove, { onChange(timeline.copy(music = null)) })
        }
    }
}

@Composable
internal fun TitlesTab(timeline: Timeline, selected: Int, onChange: (Timeline) -> Unit) {
    val s = LocalEditorLabels.current
    val sc = timeline.clips.getOrNull(selected) ?: return
    fun set(lines: List<TextItem>) = onChange(TimelineModel.update(timeline, selected, sc.copy(texts = lines)))
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(s.sceneN(selected + 1), color = Ed.Accent, fontSize = 14.sp)
        sc.texts.forEachIndexed { i, ln ->
            fun put(n: TextItem) = set(sc.texts.toMutableList().also { it[i] = n })
            Column(Modifier.fillMaxWidth().background(Ed.Deep, RoundedCornerShape(8.dp)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DarkInput(ln.text, { put(ln.copy(text = it)) }, Modifier.weight(1f))
                    IconBtn(Icon.Trash, { set(sc.texts.filterIndexed { k, _ -> k != i }) })
                }
                Chips(s.colorLabel, COLORS, ln.color, { s.colorName(it) }) { put(ln.copy(color = it)) }
                Chips(s.animLabel, ANIMS, ln.anim, { s.animName(it) }) { put(ln.copy(anim = it)) }
                Setting(s.sizeLabel, ln.size.toFloat(), 60f..180f, "${ln.size}") { put(ln.copy(size = it.toInt())) }
            }
        }
        DarkButton("＋ ${s.addLine}", { set(sc.texts + TextItem()) })
    }
}

@Composable
internal fun EffectsTab(timeline: Timeline, selected: Int, onChange: (Timeline) -> Unit) {
    val s = LocalEditorLabels.current
    val sc = timeline.clips.getOrNull(selected) ?: return
    fun set(n: Clip) = onChange(TimelineModel.update(timeline, selected, n))
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(s.sceneN(selected + 1), color = Ed.Accent, fontSize = 14.sp)
        Chips(s.motionLabel, MOTIONS, sc.motion, { s.motionName(it) }) { set(sc.copy(motion = it)) }
        Setting(s.speedLabel, sc.speed.toFloat(), 0.25f..4f, "${sc.speed}x") { set(sc.copy(curve = "", speed = TimelineModel.round1(it.toDouble()).coerceAtLeast(0.3))) }
        Setting(s.volumeLabel, sc.volume.toFloat(), 0f..1f, "${(sc.volume * 100).roundToInt()}%") { set(sc.copy(volume = (it * 20).roundToInt() / 20.0)) }
        TransitionChips(timeline, selected, onChange)
        Chips(s.filterLabel, Filters.IDS, sc.filter, { s.filterNames.getOrElse(Filters.IDS.indexOf(it)) { _ -> it } }) { set(sc.copy(filter = it)) }
        Setting(s.durationLabel, sc.duration.toFloat(), 1f..15f, "${sc.duration}s") { set(sc.copy(duration = TimelineModel.round1(it.toDouble()))) }
    }
}

@Composable
internal fun TransitionChips(timeline: Timeline, selected: Int, onChange: (Timeline) -> Unit) {
    val s = LocalEditorLabels.current
    val c = timeline.clips.getOrNull(selected) ?: return
    if (selected == 0) Text(s.firstClipNote, color = Ed.Dim, fontSize = 13.sp)
    else Chips(s.transition, Transitions.IDS, c.transition, { s.transitionNames.getOrElse(Transitions.IDS.indexOf(it)) { _ -> it } }) {
        onChange(TimelineModel.update(timeline, selected, c.copy(transition = it)))
    }
    if (selected > 0 && c.transition.isNotEmpty()) Setting(s.durationLabel, c.transitionSeconds.toFloat(),
        Transitions.SHORT.start.toFloat()..Transitions.SHORT.endInclusive.toFloat(), "${c.transitionSeconds}s") {
        onChange(TimelineModel.update(timeline, selected, c.copy(transitionSeconds = TimelineModel.round1(it.toDouble()))))
    }
}

@Composable
private fun Setting(label: String, value: Float, range: ClosedFloatingPointRange<Float>, shown: String, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, Modifier.width(120.dp), color = Ed.Dim, fontSize = 13.sp)
        ThinSlider(value, onChange, range, Modifier.weight(1f))
        Text(shown, Modifier.width(48.dp), color = Ed.Text, fontSize = 13.sp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Chips(label: String, values: List<String>, current: String, name: (String) -> String, onPick: (String) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, Modifier.width(120.dp), color = Ed.Dim, fontSize = 13.sp)
        FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            values.forEach { v -> DarkButton(name(v), { onPick(v) }, filled = v == current) }
        }
    }
}

@Composable
internal fun DarkInput(value: String, onValue: (String) -> Unit, modifier: Modifier, hint: String = "", icon: Icon? = null) {
    Row(modifier.clip(RoundedCornerShape(5.dp)).background(Ed.Field).padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(hint, color = Ed.Dim, fontSize = 13.sp)
            BasicTextField(value, onValue, singleLine = true, textStyle = TextStyle(color = Ed.Text, fontSize = 13.sp), cursorBrush = SolidColor(Ed.Accent), modifier = Modifier.fillMaxWidth())
        }
        if (icon != null) EdIcon(icon, 14.dp, Ed.Dim)
    }
}
