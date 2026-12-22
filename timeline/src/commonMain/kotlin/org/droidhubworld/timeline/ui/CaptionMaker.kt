package org.droidhubworld.timeline.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.EditorLabels
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.host.TimelineHost
import org.droidhubworld.timeline.model.*

/** (code, naam); "Hindi and English" bhi Whisper me "hi" hi hai (dono mile hue samajh leta hai). */
internal val CAPTION_LANGUAGES = listOf(
    "zh" to "Chinese", "en" to "English", "fr" to "French", "de" to "German", "hi" to "Hindi", "hi" to "Hindi and English",
    "id" to "Indonesian", "ko" to "Korean", "pt" to "Portuguese", "es" to "Spanish",
)

private val PICTURES = setOf("jpg", "jpeg", "png", "webp", "heic", "heif", "bmp", "gif")

/** Aawaz sunkar captions banana (kaam chalu ho to `progress`). Phone ki sheet aur desktop ka panel dono isi se. */
internal class CaptionMaker(private val host: TimelineHost, private val scope: CoroutineScope) {
    var progress by mutableStateOf<Int?>(null)
        private set
    var seconds by mutableStateOf(0)
    private var expected = 60   // andaazan kitne second lagenge
    private var job: Job? = null
    val done get() = maxOf(progress ?: 0, minOf(95, seconds * 100 / expected))

    fun cancel() { job?.cancel(); progress = null }

    /** `language`: 0 = auto, warna CAPTION_LANGUAGES[i-1]. `spoken` = voiceover (nahi to video). `finish` bani lines par aakhri badlav. */
    fun start(timeline: () -> Timeline, language: Int, spoken: Boolean, english: Boolean, style: String, s: EditorLabels, finish: (List<Caption>) -> List<Caption> = { it }, onMade: (Timeline) -> Unit) {
        val source = timeline()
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
                val heard = host.transcribe(parts, if (language == 0) "auto" else CAPTION_LANGUAGES[language - 1].first, english) { progress = it }
                if (heard == null) host.message(s.comingSoon)
                else {
                    val latest = timeline()
                    val lines = finish(if (spoken) Captions.fromVoices(voices, heard) else Captions.fromClips(latest, video.indices.associate { video[it] to heard[it] }))
                    if (lines.isEmpty()) host.message(s.noSpeech)
                    else onMade(latest.copy(captions = lines, captionStyle = style))
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { host.message(s.captionsFailed + (e.message?.let { ": $it" } ?: "")) }
            finally { progress = null }
        }
    }
}

@Composable
internal fun rememberCaptionMaker(host: TimelineHost): CaptionMaker {
    val scope = rememberCoroutineScope()
    val maker = remember { CaptionMaker(host, scope) }
    LaunchedEffect(maker.progress != null) {
        maker.seconds = 0
        while (maker.progress != null) { delay(1000); maker.seconds++ }
    }
    return maker
}

/** Sunte waqt ka chhota dialog; band sirf "Cancel" se (galti se bahar chhune par nahi). */
@Composable
internal fun CaptionProgress(maker: CaptionMaker) {
    if (maker.progress == null) return
    val s = LocalEditorLabels.current
    val seconds = maker.seconds
    Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)) {
        Column(Modifier.widthIn(max = 340.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF212121)).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${s.listening} ${maker.done}%", color = Color.White, fontSize = 17.sp)
            // chhoti timeline par % der tak 0 rehta hai: beeta samay batata hai ki kaam chal raha hai
            Text("${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}", Modifier.padding(top = 6.dp), color = Color(0xFFBBBBBB), fontSize = 14.sp)
            Box(Modifier.padding(vertical = 16.dp).fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF383838))) {
                Box(Modifier.fillMaxWidth(maker.done / 100f).fillMaxHeight().background(Color.White))
            }
            Box(Modifier.width(160.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFF383838)).clickable(onClick = maker::cancel).padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
                Text(s.cancel, color = Color.White, fontSize = 14.sp, maxLines = 1)
            }
        }
    }
}
