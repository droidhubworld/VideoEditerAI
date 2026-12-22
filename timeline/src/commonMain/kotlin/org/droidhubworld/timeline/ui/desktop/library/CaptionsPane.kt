package org.droidhubworld.timeline.ui.desktop.library

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.*
import org.droidhubworld.timeline.ui.desktop.*

/** Captions: aawaz se banao ya SRT / VTT lao; neeche bani hui lines, unka roop aur badlaav. */
@Composable
internal fun ColumnScope.CaptionsPane(host: TimelineHost, state: DeskState, run: DeskCommands) {
    val s = LocalEditorLabels.current
    val timeline = state.timeline
    val scope = rememberCoroutineScope()
    val maker = rememberCaptionMaker(host)
    CaptionProgress(maker)
    var language by remember { mutableStateOf((host.recall("captionLanguage")?.toIntOrNull() ?: 0).coerceIn(0, CAPTION_LANGUAGES.size)) }   // 0 = khud pehchano
    var spoken by remember { mutableStateOf(false) }
    var english by remember { mutableStateOf(false) }
    var gaps by remember { mutableStateOf(true) }
    var marks by remember { mutableStateOf(true) }
    val style = timeline.captionStyle.ifEmpty { Captions.styles.first().id }

    fun generate() {
        if (run.now().clips.isEmpty()) return host.message(s.emptyHint)
        maker.start(run.now, language, spoken && run.now().voices.isNotEmpty(), english, style, s, { Captions.tidy(it, gaps, marks) }, run.edit)
    }
    fun import() {
        if (run.now().clips.isEmpty()) return host.message(s.emptyHint)
        scope.launch {
            val file = (host.pickFiles(Subtitles.TYPES) ?: return@launch host.message(s.comingSoon)).firstOrNull() ?: return@launch
            val now = run.now()
            val lines = Subtitles.parse(host.readText(file).orEmpty()).filter { it.start < now.totalSeconds }.map { it.copy(end = minOf(it.end, now.totalSeconds)) }
            if (lines.isEmpty()) host.message(s.shelf(Shelf.BAD_SUBS)) else run.edit(now.copy(captions = lines, captionStyle = style))
        }
    }
    LazyColumn(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 10.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Head(s.shelf(Shelf.AUTO_CAPTIONS), Modifier.weight(1f))
                    // kam badle jane wale do chunav: aawaz kahan se, anuvaad
                    Box {
                        var open by remember { mutableStateOf(false) }
                        IconBtn(Icon.Tune, { open = true }, size = 16.dp, tint = if (spoken || english) Ed.Accent else Ed.Text)
                        if (open) DropMenu(listOf(
                            MenuEntry(s.audioSource, items = listOf(MenuEntry(s.videoSource, checked = !spoken) { spoken = false },
                                MenuEntry(s.voiceover, checked = spoken) { if (run.now().voices.isEmpty()) host.message(s.recordFirst) else spoken = true })),
                            MenuEntry(s.translationLanguage, items = listOf(MenuEntry(s.noTranslation, checked = !english) { english = false }, MenuEntry("English", checked = english) { english = true })),
                        )) { open = false }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(s.spokenLanguage, Modifier.weight(.9f), color = Ed.Dim, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    PickBox(if (language == 0) s.autoDetect else CAPTION_LANGUAGES[language - 1].second, listOf(MenuEntry(s.autoDetect, checked = language == 0) { language = 0; host.keep("captionLanguage", "0") }) +
                        CAPTION_LANGUAGES.mapIndexed { i, l -> MenuEntry(l.second, checked = language == i + 1) { language = i + 1; host.keep("captionLanguage", "${i + 1}") } }, Modifier.weight(1.1f))
                }
                OutlineButton(s.shelf(Shelf.GENERATE), icon = Icon.Sparkle, brush = Brush.horizontalGradient(listOf(Ed.Accent, Ed.Head)), color = Ed.Accent, onClick = ::generate)
                OutlineButton(s.shelf(Shelf.IMPORT_SUBS), icon = Icon.Download, brush = Brush.horizontalGradient(listOf(Color(0xFF3A3A46), Color(0xFF3A3A46))), onClick = ::import)
                Column {
                    CheckRow(s.shelf(Shelf.SILENCE), gaps) { gaps = it }
                    CheckRow(s.shelf(Shelf.PUNCTUATION), marks) { marks = it }
                }
                if (timeline.captions.isNotEmpty()) OutlineButton(s.prop(Prop.CAP_OPEN), icon = Icon.Pencil) { DeskLayout.captions = true; DeskLayout.inspector = true }
            }
        }
        // lines ek hi dabbe me: naam, roop, phir samay ke dot ek khadi lakeer par
        item {
            Column(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)).background(Ed.Field).padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.heightIn(min = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                    Head(s.shelf(Shelf.CAPTION_LIST), Modifier.weight(1f))
                    if (timeline.captions.isNotEmpty()) Tip(s.remove) { IconBtn(Icon.Trash, { run.edit(run.now().copy(captions = emptyList(), captionStyle = "")) }, size = 14.dp, tint = Ed.Dim) }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(Captions.styles, key = { it.id }) { look ->
                        val shape = RoundedCornerShape(6.dp)
                        val on = Captions.base(style) == look.id
                        Box(Modifier.size(78.dp, 32.dp).clip(shape).background(Ed.Bg).border(if (on) 1.5.dp else 1.dp, if (on) Ed.Accent else Ed.Line, shape).clickable { run.edit(run.now().copy(captionStyle = look.id)) }) {
                            CaptionLayer(Captions.frame(listOf(Caption(0.0, 2.0, s.captions)), look, 1.0), look, Modifier.fillMaxSize(), size = with(LocalDensity.current) { 10.dp.toPx() }, center = 0.5f)
                        }
                    }
                }
                if (timeline.captions.isEmpty()) PaneNote(s.shelf(Shelf.NO_CAPTIONS))
            }
        }
        itemsIndexed(timeline.captions) { i, line ->
            val on = state.time >= line.start && state.time < line.end
            Row(Modifier.fillMaxWidth().background(Ed.Field).clickable { run.tracks.seek(line.start) }.drawBehind {
                val x = 14.dp.toPx(); val y = 11.dp.toPx()
                drawLine(Color(0xFF45454F), Offset(x, if (i == 0) y else 0f), Offset(x, if (i == timeline.captions.lastIndex) y else size.height), 1.dp.toPx())
                drawCircle(if (on) Ed.Accent else Color(0xFF6A6A75), 3.5.dp.toPx(), Offset(x, y))
            }.padding(start = 26.dp, top = 3.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${timecode(line.start, false)} – ${timecode(line.end, false)}", color = if (on) Ed.Accent else Ed.Dim, fontSize = 10.sp, lineHeight = 14.sp, maxLines = 1)
                    Text(line.text, color = Ed.Text, fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                IconBtn(Icon.Pencil, { run.tracks.caption(i) }, size = 13.dp, tint = Ed.Dim)
            }
        }
    }
}

@Composable
private fun Head(text: String, modifier: Modifier = Modifier) = Text(text, modifier, color = Ed.Text, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
