package org.droidhubworld.timeline.ui

import org.droidhubworld.timeline.ui.CloseCircle
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.*

private val BACK = Color(0xFF212121)
private val CELL = Color(0xFF383838)
private val DIM = Color(0xFFBBBBBB)

/**
 * Captions: aawaz ka source, boli ki bhasha, anuvaad, aur roop. "Generate" host se bol sunwata hai.
 * Captions pehle se hon to roop badalna turant lagta hai (dobara sunna nahi padta).
 */
@Composable
internal fun CaptionsSheet(host: TimelineHost, timeline: Timeline, onChange: (Timeline) -> Unit, onClose: () -> Unit, modifier: Modifier) {
    org.droidhubworld.timeline.ui.mobile.RegisterDismiss(onClose)
    val s = LocalEditorLabels.current
    val maker = rememberCaptionMaker(host)
    var language by remember { mutableStateOf(0) }   // 0 = auto, warna CAPTION_LANGUAGES[i-1]
    var spoken by remember { mutableStateOf(false) }   // aawaz: voiceover (nahi to video)
    var english by remember { mutableStateOf(false) }   // anuvaad
    var style by remember { mutableStateOf(timeline.captionStyle.ifEmpty { Captions.styles.first().id }) }
    var none by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf(0) }
    var chooser by remember { mutableStateOf<Int?>(null) }   // 0 source, 1 bhasha, 2 anuvaad
    var clock by remember { mutableStateOf(0.0) }
    val latest by rememberUpdatedState(timeline)
    // namune dheere badalte hain (har frame par nahi); sunte waqt bilkul band, taaki phone ka poora zor Whisper ko mile
    LaunchedEffect(maker.progress == null) {
        while (maker.progress == null) { delay(150); clock += 0.15 }
    }

    fun generate() = maker.start({ latest }, language, spoken, english, style, s) { onChange(it); onClose() }
    fun apply() {   // bani hui captions par naya roop / hatao
        onChange(if (none) latest.copy(captions = emptyList(), captionStyle = "") else latest.copy(captionStyle = style))
        onClose()
    }

    // sunte waqt sheet hat jati hai aur sirf chhota dialog rehta hai
    if (maker.progress != null) { CaptionProgress(maker); return }

    Box(modifier.clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)).background(BACK).pointerInput(Unit) { detectTapGestures { } }) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Box(Modifier.align(Alignment.CenterHorizontally).clickable(onClick = onClose).padding(horizontal = 30.dp, vertical = 10.dp)) {
                Box(Modifier.width(44.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF777777)))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { CloseCircle(onClose); Text(s.captions, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
            Pick(s.audioSource, if (spoken) s.voiceover else s.videoSource) { chooser = 0 }
            Pick(s.spokenLanguage, if (language == 0) s.autoDetect else CAPTION_LANGUAGES[language - 1].second) { chooser = 1 }
            Pick(s.translationLanguage, if (english) "English" else s.noTranslation) { chooser = 2 }
            Text(s.presetStyles, Modifier.padding(vertical = 8.dp), color = Color.White, fontSize = 15.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                listOf(s.allStyles, s.wordByWord, s.lineByLine).forEachIndexed { i, name ->
                    Column(Modifier.width(IntrinsicSize.Max).clickable { tab = i }.padding(vertical = 6.dp)) {
                        Text(name, color = if (tab == i) Color.White else DIM, fontSize = 15.sp, maxLines = 1)
                        Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(2.dp).background(if (tab == i) Color.White else Color.Transparent))
                    }
                }
            }
            LazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Tile(none, { none = true }) { Text(s.noTranslation, color = Color.White, fontSize = 14.sp) }
                }
                items(Captions.styles.filter { tab == 0 || it.word == (tab == 1) }, key = { it.id }) { look ->
                    Tile(!none && Captions.base(style) == look.id, { style = look.id; none = false }) {
                        val sample = Caption(0.0, 1.8, "Use this style")
                        val px = with(LocalDensity.current) { 17.dp.toPx() }
                        CaptionLayer(Captions.frame(listOf(sample), look, clock % 2.0 * 0.9), look, Modifier.fillMaxSize(), size = px, center = 0.5f)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (timeline.captions.isNotEmpty()) Round(s.applyStyle, true, Modifier.weight(1f), ::apply)
                Round(s.generate, timeline.captions.isEmpty(), Modifier.weight(1f)) { if (none) apply() else generate() }
            }
        }

        // source / bhasha chunne wali chhoti sheet
        chooser?.let { which ->
            Box(Modifier.fillMaxSize().background(Color(0x99000000)).pointerInput(Unit) { detectTapGestures { chooser = null } })
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(if (which == 0) 0.3f else 0.78f)
                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)).background(Color(0xFF262626)).pointerInput(Unit) { detectTapGestures { } }.padding(16.dp)) {
                Text(listOf(s.audioSource, s.spokenLanguage, s.translationLanguage)[which], Modifier.align(Alignment.CenterHorizontally).padding(bottom = 12.dp),
                    color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                var query by remember(which) { mutableStateOf("") }
                if (which > 0) Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(CELL).padding(horizontal = 18.dp, vertical = 12.dp)) {
                    if (query.isEmpty()) Text(s.search, color = DIM, fontSize = 15.sp)
                    BasicTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 15.sp), cursorBrush = SolidColor(Color.White))
                }
                // (naam, chuna hua?, chunne par)
                val options: List<Triple<String, Boolean, () -> Unit>> = when (which) {
                    0 -> listOf(Triple(s.videoSource, !spoken, { spoken = false }),
                        Triple(s.voiceover, spoken, { if (latest.voices.isEmpty()) host.message(s.recordFirst) else spoken = true }))
                    1 -> listOf(Triple(s.autoDetect, language == 0, { language = 0 })) +
                        CAPTION_LANGUAGES.mapIndexed { i, l -> Triple(l.second, language == i + 1, { language = i + 1 }) }
                    // Whisper anuvaad sirf English me karta hai; baaki baad me
                    else -> listOf(Triple(s.noTranslation, !english, { english = false }), Triple("English", english, { english = true })) +
                        CAPTION_LANGUAGES.filter { it.first != "en" }.map { l -> Triple(l.second, false, { host.message(s.comingSoon) }) }
                }
                LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                    items(options.filter { query.isBlank() || it.first.contains(query.trim(), ignoreCase = true) }) { (name, on, pick) ->
                        Row(Modifier.fillMaxWidth().clickable { pick(); chooser = null }.padding(vertical = 14.dp, horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(20.dp).border(2.dp, if (on) Color(0xFF64A8FF) else DIM, CircleShape), contentAlignment = Alignment.Center) {
                                if (on) Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF64A8FF)))
                            }
                            Text(name, Modifier.padding(start = 18.dp), color = Color.White, fontSize = 15.sp)
                        }
                    }
                }
            }
        }

    }
}

@Composable
private fun Pick(name: String, value: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, Modifier.weight(1f), color = Color.White, fontSize = 15.sp)
        Text("$value  ⌄", color = Color.White, fontSize = 15.sp)
    }
}

@Composable
private fun Tile(on: Boolean, onClick: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(8.dp)).background(CELL)
        .border(2.dp, if (on) Color.White else Color.Transparent, RoundedCornerShape(8.dp)).clickable(onClick = onClick), contentAlignment = Alignment.Center, content = content)
}

@Composable
private fun Round(text: String, filled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.clip(RoundedCornerShape(24.dp)).background(if (filled) Color.White else CELL).clickable(onClick = onClick).padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
        Text(text, color = if (filled) Color.Black else Color.White, fontSize = 14.sp, maxLines = 1)
    }
}

/** Ek caption line theek karo ya hatao (Whisper kabhi galat sunta hai). */
@Composable
internal fun CaptionEdit(timeline: Timeline, index: Int, onChange: (Timeline) -> Unit, onClose: () -> Unit) {
    val s = LocalEditorLabels.current
    val line = timeline.captions.getOrNull(index) ?: return
    var text by remember(index) { mutableStateOf(line.text) }
    val phone = LocalPhoneLook.current
    fun drop() { onChange(timeline.copy(captions = timeline.captions.filterIndexed { i, _ -> i != index })); onClose() }
    fun keep() { onChange(timeline.copy(captions = timeline.captions.mapIndexed { i, c -> if (i == index && text.isNotBlank()) c.copy(text = text.trim()) else c })); onClose() }
    Dialog(onDismissRequest = onClose) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(BACK).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { if (!phone) CloseCircle(onClose); Text(s.editCaption, color = Color.White, fontSize = 17.sp) }
            BasicTextField(text, { text = it }, Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(CELL).padding(12.dp),
                textStyle = TextStyle(color = Color.White, fontSize = 16.sp), cursorBrush = SolidColor(Color.White))
            if (phone) DialogButtons(s.delete to ::drop, s.cancel to onClose, s.done to ::keep)
            else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Round(s.delete, false, Modifier.weight(1f)) { drop() }
                Round(s.done, true, Modifier.weight(1f)) { keep() }
            }
        }
    }
}
