package org.droidhubworld.timeline.ui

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
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.*

private val BACK = Color(0xFF212121)
private val CELL = Color(0xFF383838)
private val DIM = Color(0xFFBBBBBB)

/** (code, naam); "Hindi and English" bhi Whisper me "hi" hi hai (dono mile hue samajh leta hai). */
private val LANGUAGES = listOf(
    "zh" to "Chinese", "en" to "English", "fr" to "French", "de" to "German", "hi" to "Hindi", "hi" to "Hindi and English",
    "id" to "Indonesian", "ko" to "Korean", "pt" to "Portuguese", "es" to "Spanish",
)

/**
 * Captions: aawaz ka source, boli ki bhasha, anuvaad, aur roop. "Generate" host se bol sunwata hai.
 * Captions pehle se hon to roop badalna turant lagta hai (dobara sunna nahi padta).
 */
@Composable
internal fun CaptionsSheet(host: TimelineHost, timeline: Timeline, onChange: (Timeline) -> Unit, onClose: () -> Unit, modifier: Modifier) {
    org.droidhubworld.timeline.ui.mobile.RegisterDismiss(onClose)
    val s = LocalEditorLabels.current
    val scope = rememberCoroutineScope()
    var language by remember { mutableStateOf(0) }   // 0 = auto, warna LANGUAGES[i-1]
    var spoken by remember { mutableStateOf(false) }   // aawaz: voiceover (nahi to video)
    var english by remember { mutableStateOf(false) }   // anuvaad
    var style by remember { mutableStateOf(timeline.captionStyle.ifEmpty { Captions.styles.first().id }) }
    var none by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf(0) }
    var chooser by remember { mutableStateOf<Int?>(null) }   // 0 source, 1 bhasha, 2 anuvaad
    var progress by remember { mutableStateOf<Int?>(null) }
    var expected by remember { mutableStateOf(60) }   // andaazan kitne second lagenge
    var job by remember { mutableStateOf<Job?>(null) }
    var clock by remember { mutableStateOf(0.0) }
    val latest by rememberUpdatedState(timeline)
    // namune dheere badalte hain (har frame par nahi); sunte waqt bilkul band, taaki phone ka poora zor Whisper ko mile
    LaunchedEffect(progress == null) {
        while (progress == null) { delay(150); clock += 0.15 }
    }
    var seconds by remember { mutableStateOf(0) }
    LaunchedEffect(progress != null) {
        seconds = 0
        while (progress != null) { delay(1000); seconds++ }
    }

    fun generate() {
        val source = latest
        val video = source.clips.indices.filter { source.clips[it].source.substringAfterLast('.').lowercase() !in PICTURES }
        val voices = source.voices
        // sirf wahi hissa sunna hai jo timeline par hai (poori video nahi)
        val parts = if (spoken) voices.mapNotNull { v -> host.resolve(source, v.source)?.let { SpeechPart(it, v.from, v.duration) } }
        else video.mapNotNull { i ->
            val c = source.clips[i]
            host.resolve(source, c.source)?.let { SpeechPart(it, c.start, c.duration * c.speed) }
        }
        if (parts.isEmpty() || parts.size != (if (spoken) voices.size else video.size)) { host.message(s.noSpeech); return }
        // Whisper 30s ke hisse me chalta hai aur % sirf hissa poora hone par badhta hai; beech ka andaaza samay se
        val windows = kotlin.math.ceil(parts.sumOf { it.length + Captions.GAP } / 30.0).toInt().coerceAtLeast(1)
        expected = windows * (if (language == 0) 90 else 55)
        job = scope.launch {
            progress = 0
            try {
                val heard = host.transcribe(parts, if (language == 0) "auto" else LANGUAGES[language - 1].first, english) { progress = it }
                if (heard == null) host.message(s.comingSoon)
                else {
                    val lines = if (spoken) Captions.fromVoices(voices, heard) else Captions.fromClips(latest, video.indices.associate { video[it] to heard[it] })
                    if (lines.isEmpty()) host.message(s.noSpeech)
                    else { onChange(latest.copy(captions = lines, captionStyle = style)); onClose() }
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { host.message(s.captionsFailed + (e.message?.let { ": $it" } ?: "")) }
            finally { progress = null }
        }
    }
    fun apply() {   // bani hui captions par naya roop / hatao
        onChange(if (none) latest.copy(captions = emptyList(), captionStyle = "") else latest.copy(captionStyle = style))
        onClose()
    }

    // sunte waqt sheet hat jati hai aur sirf chhota dialog rehta hai; band sirf "Cancel" se (galti se bahar chhune par nahi)
    progress?.let { real ->
        val done = maxOf(real, minOf(95, seconds * 100 / expected))
        Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
            Column(Modifier.widthIn(max = 340.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(BACK).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${s.listening} $done%", color = Color.White, fontSize = 17.sp)
                // chhoti timeline par % der tak 0 rehta hai: beeta samay batata hai ki kaam chal raha hai
                Text("${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}", Modifier.padding(top = 6.dp), color = DIM, fontSize = 14.sp)
                Box(Modifier.padding(vertical = 16.dp).fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(CELL)) {
                    Box(Modifier.fillMaxWidth(done / 100f).fillMaxHeight().background(Color.White))
                }
                Round(s.cancel, false, Modifier.width(160.dp)) { job?.cancel(); progress = null }
            }
        }
        return
    }

    Box(modifier.clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)).background(BACK).pointerInput(Unit) { detectTapGestures { } }) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Box(Modifier.align(Alignment.CenterHorizontally).clickable(onClick = onClose).padding(horizontal = 30.dp, vertical = 10.dp)) {
                Box(Modifier.width(44.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF777777)))
            }
            Text(s.captions, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Pick(s.audioSource, if (spoken) s.voiceover else s.videoSource) { chooser = 0 }
            Pick(s.spokenLanguage, if (language == 0) s.autoDetect else LANGUAGES[language - 1].second) { chooser = 1 }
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
                    Tile(!none && style == look.id, { style = look.id; none = false }) {
                        val sample = Caption(0.0, 1.8, "Use this style")
                        val px = with(LocalDensity.current) { 17.dp.toPx() }
                        CaptionLayer(Captions.frame(listOf(sample), look, clock % 2.0 * 0.9), look, Modifier.fillMaxSize(), size = px, center = 0.5f)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Round(s.cancel, false, Modifier.weight(1f), onClose)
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
                        LANGUAGES.mapIndexed { i, l -> Triple(l.second, language == i + 1, { language = i + 1 }) }
                    // Whisper anuvaad sirf English me karta hai; baaki baad me
                    else -> listOf(Triple(s.noTranslation, !english, { english = false }), Triple("English", english, { english = true })) +
                        LANGUAGES.filter { it.first != "en" }.map { l -> Triple(l.second, false, { host.message(s.comingSoon) }) }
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

private val PICTURES = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "bmp", "gif")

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
    Dialog(onDismissRequest = onClose) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(BACK).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(s.editCaption, color = Color.White, fontSize = 17.sp)
            BasicTextField(text, { text = it }, Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(CELL).padding(12.dp),
                textStyle = TextStyle(color = Color.White, fontSize = 16.sp), cursorBrush = SolidColor(Color.White))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Round(s.delete, false, Modifier.weight(1f)) { onChange(timeline.copy(captions = timeline.captions.filterIndexed { i, _ -> i != index })); onClose() }
                Round(s.done, true, Modifier.weight(1f)) {
                    onChange(timeline.copy(captions = timeline.captions.mapIndexed { i, c -> if (i == index && text.isNotBlank()) c.copy(text = text.trim()) else c })); onClose()
                }
            }
        }
    }
}
