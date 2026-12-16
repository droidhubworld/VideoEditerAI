package org.droidhubworld.videomaker.ui.editor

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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.videomaker.engine.Engine
import org.droidhubworld.videomaker.i18n.LocalStrings
import org.droidhubworld.videomaker.model.Line
import org.droidhubworld.videomaker.model.Reel
import org.droidhubworld.videomaker.model.Scene
import org.droidhubworld.videomaker.ui.components.PickerDialog
import org.droidhubworld.videomaker.ui.screens.ANIMS
import org.droidhubworld.videomaker.ui.screens.COLORS
import org.droidhubworld.videomaker.ui.screens.MOTIONS
import org.droidhubworld.videomaker.ui.screens.clipPath

internal enum class Tab(val icon: Icon) { Media(Icon.Folder), Audio(Icon.Music), Titles(Icon.Titles), Transition(Icon.Transition), Effects(Icon.Effects), Elements(Icon.Elements), Split(Icon.Split) }

/** Upar baayen: tabs + EXPORT, unke neeche chune tab ka saaman. */
@Composable
internal fun LibraryPanel(engine: Engine, reel: Reel, selected: Int, onChange: (Reel) -> Unit, canExport: Boolean, onExport: () -> Unit, modifier: Modifier = Modifier) {
    val s = LocalStrings.current
    var tab by remember { mutableStateOf(Tab.Media) }
    val names = listOf(s.tl.media, s.tl.music, s.tl.titles, s.tl.transition, s.tl.effects, s.tl.elements, s.tl.splitScreen)
    Column(modifier.background(Ed.Bg)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Tab.entries.forEachIndexed { i, t ->
                    val on = t == tab
                    Column(Modifier.clickable { tab = t }.padding(horizontal = 14.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        EdIcon(t.icon, 20.dp, if (on) Ed.Accent else Ed.Text)
                        Text(names[i], color = if (on) Ed.Accent else Ed.Text, fontSize = 13.sp, maxLines = 1)
                        Box(Modifier.width(44.dp).height(2.dp).background(if (on) Ed.Accent else Color.Transparent))
                    }
                }
            }
            DarkButton(s.tl.export, onExport, filled = true, enabled = canExport)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Ed.Line))
        when (tab) {
            Tab.Media -> MediaTab(engine, reel, selected, onChange)
            Tab.Audio -> AudioTab(engine, reel, onChange)
            Tab.Titles -> TitlesTab(reel, selected, onChange)
            Tab.Effects -> EffectsTab(reel, selected, onChange)
            else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(s.tl.soon, color = Ed.Dim, fontSize = 14.sp) }
        }
    }
}

@Composable
private fun MediaTab(engine: Engine, reel: Reel, selected: Int, onChange: (Reel) -> Unit) {
    val s = LocalStrings.current
    var query by remember { mutableStateOf("") }
    var pick by remember { mutableStateOf(false) }
    var rawFiles by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(reel.raw) {
        rawFiles = reel.raw?.let { runCatching { engine.listFiles(it).items.filter { f -> f.kind == "video" }.map { f -> f.name } }.getOrNull() }.orEmpty()
    }
    val used = reel.scenes.map { it.video }.filter { it.isNotBlank() }.distinct()
    val all = (used + rawFiles.filter { n -> used.none { it.substringAfterLast('/') == n } })
    val shown = all.filter { query.isBlank() || it.substringAfterLast('/').contains(query, ignoreCase = true) }
    fun use(video: String) { reel.scenes.getOrNull(selected)?.let { onChange(TimelineModel.update(reel, selected, it.copy(video = video))) } }
    if (pick) PickerDialog(engine, false, setOf("video", "image"), reel.raw, { p ->
        val raw = reel.raw?.trimEnd('/')
        use(if (raw != null && p.startsWith("$raw/")) p.removePrefix("$raw/") else p); pick = false
    }, { pick = false })

    Row(Modifier.fillMaxSize()) {
        Column(Modifier.width(190.dp).fillMaxHeight().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${s.tl.projectMedia} (${all.size})", color = Ed.Text, fontSize = 13.sp)
            Text("    ${s.tl.inUse} (${used.size})", color = Ed.Accent, fontSize = 13.sp)
            Spacer(Modifier.weight(1f))
            IconBtn(Icon.NewFolder, enabled = false)
        }
        Box(Modifier.width(1.dp).fillMaxHeight().background(Ed.Line))
        Column(Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DarkButton(s.tl.importMedia, { pick = true }, enabled = reel.scenes.isNotEmpty())
                Spacer(Modifier.weight(1f))
                DarkInput(query, { query = it }, Modifier.width(180.dp), hint = s.tl.search, icon = Icon.Search)
            }
            Text("⌄  ${s.tl.video} (${shown.size})", color = Ed.Text, fontSize = 13.sp)
            LazyVerticalGrid(GridCells.Adaptive(128.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(shown) { v ->
                    val path = clipPath(reel, Scene(video = v)) ?: reel.raw?.let { it.trimEnd('/') + "/" + v }
                    val on = reel.scenes.getOrNull(selected)?.video == v
                    Column(Modifier.clickable { use(v) }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Ed.Field).border(1.dp, if (on) Ed.Accent else Ed.Line), contentAlignment = Alignment.BottomEnd) {
                            rememberFrame(engine, path, 0.0)?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                            if (on) Text("✓", Modifier.background(Ed.Accent).padding(horizontal = 5.dp), color = Ed.Deep, fontSize = 13.sp)
                        }
                        Text(v.substringAfterLast('/'), color = if (on) Ed.Accent else Ed.Text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioTab(engine: Engine, reel: Reel, onChange: (Reel) -> Unit) {
    val s = LocalStrings.current
    var pick by remember { mutableStateOf(false) }
    if (pick) PickerDialog(engine, false, setOf("audio"), reel.music, { p -> onChange(reel.copy(music = p)); pick = false }, { pick = false })
    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("🎵 " + (reel.music?.substringAfterLast('/') ?: s.noMusic), color = Ed.Text, fontSize = 14.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DarkButton(s.chooseFile, { pick = true })
            if (reel.music != null) DarkButton(s.remove, { onChange(reel.copy(music = null)) })
        }
    }
}

@Composable
private fun TitlesTab(reel: Reel, selected: Int, onChange: (Reel) -> Unit) {
    val s = LocalStrings.current
    val sc = reel.scenes.getOrNull(selected) ?: return
    fun set(lines: List<Line>) = onChange(TimelineModel.update(reel, selected, sc.copy(lines = lines)))
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(s.sceneN(selected + 1), color = Ed.Accent, fontSize = 14.sp)
        sc.lines.forEachIndexed { i, ln ->
            fun put(n: Line) = set(sc.lines.toMutableList().also { it[i] = n })
            Column(Modifier.fillMaxWidth().background(Ed.Deep, RoundedCornerShape(8.dp)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DarkInput(ln.text, { put(ln.copy(text = it)) }, Modifier.weight(1f))
                    IconBtn(Icon.Trash, { set(sc.lines.filterIndexed { k, _ -> k != i }) })
                }
                Chips(s.colorLabel, COLORS, ln.color, { s.colorName(it) }) { put(ln.copy(color = it)) }
                Chips(s.animLabel, ANIMS, ln.anim, { s.animName(it) }) { put(ln.copy(anim = it)) }
                Setting(s.sizeLabel, ln.size.toFloat(), 60f..180f, "${ln.size}") { put(ln.copy(size = it.toInt())) }
            }
        }
        DarkButton("＋ ${s.addLine}", { set(sc.lines + Line()) })
    }
}

@Composable
private fun EffectsTab(reel: Reel, selected: Int, onChange: (Reel) -> Unit) {
    val s = LocalStrings.current
    val sc = reel.scenes.getOrNull(selected) ?: return
    fun set(n: Scene) = onChange(TimelineModel.update(reel, selected, n))
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(s.sceneN(selected + 1), color = Ed.Accent, fontSize = 14.sp)
        Chips(s.motionLabel, MOTIONS, sc.motion, { s.motionName(it) }) { set(sc.copy(motion = it)) }
        Setting(s.speedLabel, sc.speed.toFloat(), 0.5f..2f, "${sc.speed}x") { set(sc.copy(speed = TimelineModel.round1(it.toDouble()))) }
        Setting(s.durationLabel, sc.duration.toFloat(), 1f..15f, "${sc.duration}s") { set(sc.copy(duration = TimelineModel.round1(it.toDouble()))) }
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
private fun DarkInput(value: String, onValue: (String) -> Unit, modifier: Modifier, hint: String = "", icon: Icon? = null) {
    Row(modifier.clip(RoundedCornerShape(5.dp)).background(Ed.Field).padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(hint, color = Ed.Dim, fontSize = 13.sp)
            BasicTextField(value, onValue, singleLine = true, textStyle = TextStyle(color = Ed.Text, fontSize = 13.sp), cursorBrush = SolidColor(Ed.Accent), modifier = Modifier.fillMaxWidth())
        }
        if (icon != null) EdIcon(icon, 14.dp, Ed.Dim)
    }
}
