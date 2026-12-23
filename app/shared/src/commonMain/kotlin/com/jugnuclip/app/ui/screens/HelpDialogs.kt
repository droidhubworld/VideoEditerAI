package com.jugnuclip.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.showToast
import com.jugnuclip.app.social.SocialUpload
import com.jugnuclip.app.ui.components.LoginForKey
import kotlinx.coroutines.launch
import org.droidhubworld.timeline.host.AppHelp

/** Editor ke Help menu aur account button ke dialog. */
@Composable
internal fun HelpDialog(kind: AppHelp, engine: Engine, onClose: () -> Unit) = when (kind) {
    AppHelp.GUIDE -> GuideDialog(onClose)
    AppHelp.REPORT -> ReportDialog(engine, onClose)
    AppHelp.UPDATES -> UpdateDialog(engine, onClose)
    AppHelp.ACCOUNT, AppHelp.CLOUD -> AccountDialog(engine, onClose)
}

@Composable
private fun GuideDialog(onClose: () -> Unit) = DarkWindow(tr("User guide", "इस्तेमाल का तरीक़ा", "Istemaal ka tareeka"), onClose) {
    var open by remember { mutableStateOf(0) }
    guide().forEachIndexed { i, (title, steps) ->
        Column(Modifier.fillMaxWidth().clickable { open = if (open == i) -1 else i }.padding(vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text((if (open == i) "▾  " else "▸  ") + title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (open == i) DeskAccent else DeskText)
            if (open == i) steps.forEachIndexed { n, step -> Text("${n + 1}.  $step", Modifier.padding(start = 20.dp), color = DeskDim, fontSize = 13.sp, lineHeight = 19.sp) }
        }
    }
}

private fun guide() = listOf(
    tr("Start a video", "वीडियो शुरू करें", "Video shuru karein") to listOf(
        tr("Press + in Project media and choose videos or photos.", "Project media में + दबाएँ और वीडियो या फ़ोटो चुनें.", "Project media me + dabayein aur video ya photo chunein."),
        tr("Drag them to the timeline, or right-click and choose Add.", "उन्हें timeline पर खींचें, या right-click करके जोड़ें.", "Unhe timeline par kheenchein, ya right-click karke jodein."),
        tr("Press Space to play.", "चलाने के लिए Space दबाएँ.", "Chalane ke liye Space dabayein.")),
    tr("Cut and trim", "काटें और छोटा करें", "Kaatein aur chhota karein") to listOf(
        tr("Click a clip. Drag its yellow edges to make it shorter or longer.", "Clip पर click करें. पीले किनारे खींचकर छोटा या लंबा करें.", "Clip par click karein. Peele kinare kheenchkar chhota ya lamba karein."),
        tr("Put the playhead where you want the cut and press the scissors.", "Playhead को काटने की जगह रखें और कैंची दबाएँ.", "Playhead ko kaatne ki jagah rakhein aur kainchi dabayein."),
        tr("Delete removes the selected piece. Undo brings it back.", "Delete से चुना टुकड़ा हटता है. Undo से लौट आता है.", "Delete se chuna tukda hatta hai. Undo se laut aata hai.")),
    tr("Text and captions", "टेक्स्ट और कैप्शन", "Text aur caption") to listOf(
        tr("Open Text on the left and click a style.", "बाईं तरफ़ Text खोलें और एक style पर click करें.", "Baayin taraf Text kholein aur ek style par click karein."),
        tr("Type in the right panel. Drag the text on the picture to move it.", "दाईं तरफ़ लिखें. जगह बदलने के लिए तस्वीर पर text खींचें.", "Daayin taraf likhein. Jagah badalne ke liye tasveer par text kheenchein."),
        tr("Captions writes what is spoken for you.", "Captions बोली हुई बात अपने आप लिखता है.", "Captions boli hui baat apne aap likhta hai.")),
    tr("Music and voice", "संगीत और आवाज़", "Sangeet aur aawaz") to listOf(
        tr("Open Audio, choose a sound and drag it below the video.", "Audio खोलें, आवाज़ चुनें और वीडियो के नीचे खींचें.", "Audio kholein, aawaz chunein aur video ke neeche kheenchein."),
        tr("The microphone records your voice at the playhead.", "Microphone playhead पर आपकी आवाज़ record करता है.", "Microphone playhead par aapki aawaz record karta hai."),
        tr("Volume, noise cleanup and voice effects are in the right panel.", "Volume, शोर हटाना और voice effects दाईं तरफ़ हैं.", "Volume, shor hatana aur voice effects daayin taraf hain.")),
    tr("Make it look better", "अच्छा दिखाएँ", "Achchha dikhayein") to listOf(
        tr("Select a clip and open Adjust for light and color.", "Clip चुनें और रोशनी व रंग के लिए Adjust खोलें.", "Clip chunein aur roshni va rang ke liye Adjust kholein."),
        tr("Effects, Transitions and Presets are on the left. Drag them onto a clip.", "Effects, Transitions और Presets बाईं तरफ़ हैं. Clip पर खींचें.", "Effects, Transitions aur Presets baayin taraf hain. Clip par kheenchein."),
        tr("Speed, Mask and keyframes are tabs in the right panel.", "Speed, Mask और keyframes दाईं तरफ़ के tabs हैं.", "Speed, Mask aur keyframes daayin taraf ke tabs hain.")),
    tr("Export and upload", "Export और upload", "Export aur upload") to listOf(
        tr("Press Export, choose size and format, then Export now.", "Export दबाएँ, size और format चुनें, फिर Export now.", "Export dabayein, size aur format chunein, phir Export now."),
        tr("When it finishes, press Upload for YouTube, Instagram or Facebook.", "पूरा होने पर YouTube, Instagram या Facebook के लिए Upload दबाएँ.", "Poora hone par YouTube, Instagram ya Facebook ke liye Upload dabayein.")),
)

@Composable
private fun ReportDialog(engine: Engine, onClose: () -> Unit) = DarkWindow(tr("Report a problem", "दिक़्क़त बताएँ", "Dikkat batayein"), onClose) {
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    OutlinedTextField(text, { text = it.take(5000) }, Modifier.fillMaxWidth(), minLines = 5, maxLines = 10,
        label = { Text(tr("What happened? What did you press before it?", "क्या हुआ? उससे पहले क्या दबाया था?", "Kya hua? Usse pehle kya dabaya tha?")) })
    Text(tr("Sends only this text and your app version. No videos.", "सिर्फ़ ये text और app का version जाता है. कोई वीडियो नहीं.", "Sirf ye text aur app ka version jaata hai. Koi video nahi."), color = DeskDim, fontSize = 12.sp)
    if (failed) Text(tr("Could not send. Check that you are signed in and online.", "नहीं गया. देखें कि sign in है और internet चालू है.", "Nahi gaya. Dekhein ki sign in hai aur internet chalu hai."), color = Color(0xFFFF7B72), fontSize = 13.sp)
    Button({ busy = true; failed = false; scope.launch {
        if (engine.report(text.trim())) { showToast(tr("Sent. Thank you!", "भेज दिया. धन्यवाद!", "Bhej diya. Dhanyavaad!")); onClose() } else failed = true
        busy = false
    } }, Modifier.align(Alignment.End), enabled = !busy && text.isNotBlank()) { Text(tr("Send", "भेजें", "Bhejein")) }
}

@Composable
private fun UpdateDialog(engine: Engine, onClose: () -> Unit) = DarkWindow(tr("Check for updates", "Update देखें", "Update dekhein"), onClose) {
    val uri = LocalUriHandler.current
    var done by remember { mutableStateOf(false) }
    var found by remember { mutableStateOf<Pair<String, String>?>(null) }
    LaunchedEffect(Unit) { found = engine.latest(); done = true }
    val now = engine.appVersion
    if (!done) LinearProgressIndicator(Modifier.fillMaxWidth())
    else {
        val new = found?.first
        if (now.isNotEmpty()) Text(tr("Your version: ", "आपका version: ", "Aapka version: ") + now, color = DeskDim)
        Text(when {
            new == null -> tr("Could not check right now. Try again later.", "अभी पता नहीं चल पाया. बाद में देखें.", "Abhi pata nahi chal paya. Baad me dekhein.")
            newer(new, now) -> tr("Version $new is ready.", "Version $new तैयार है.", "Version $new taiyar hai.")
            else -> tr("You have the latest version.", "आपके पास सबसे नया version है.", "Aapke paas sabse naya version hai.")
        }, fontWeight = FontWeight.Bold)
        if (new != null && newer(new, now)) found?.second?.takeIf { it.isNotEmpty() }?.let { url -> Button({ uri.openUri(url) }) { Text(tr("Download", "Download करें", "Download karein")) } }
    }
}

/** "1.10.0" > "1.9": hissa-hissa ank. */
internal fun newer(a: String, b: String): Boolean {
    val x = a.split('.').map { it.toIntOrNull() ?: 0 }; val y = b.split('.').map { it.toIntOrNull() ?: 0 }
    for (i in 0 until maxOf(x.size, y.size)) { val d = x.getOrElse(i) { 0 } - y.getOrElse(i) { 0 }; if (d != 0) return d > 0 }
    return false
}

@Composable
private fun AccountDialog(engine: Engine, onClose: () -> Unit) = DarkWindow(tr("Account", "खाता", "Khata"), onClose) {
    val scope = rememberCoroutineScope()
    val social = remember { SocialUpload(engine) }
    val uri = LocalUriHandler.current
    val opener: (String) -> Unit = { uri.openUri(it) }
    var signed by remember { mutableStateOf<Boolean?>(null) }
    var url by remember { mutableStateOf("") }
    var plan by remember { mutableStateOf("") }
    var links by remember { mutableStateOf<Map<String, Pair<Boolean, Boolean>>>(emptyMap()) }
    var again by remember { mutableStateOf(0) }
    LaunchedEffect(again) {
        runCatching { engine.settings() }.onSuccess { url = it.cloudUrl; signed = it.apiKeySet }.onFailure { signed = false }
        if (signed == true) { plan = runCatching { engine.plan() }.getOrDefault(""); links = runCatching { social.state() }.getOrDefault(emptyMap()) }
    }
    signed?.let { on ->
        LoginForKey(engine, url, on) { again++ }
        if (on && plan.isNotEmpty()) Text(tr("Plan: ", "Plan: ", "Plan: ") + plan, color = DeskDim)
        if (on) for ((id, name) in listOf("youtube" to "YouTube", "meta" to "Instagram, Facebook")) links[id]?.takeIf { it.first }?.let { (_, joined) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, Modifier.weight(1f))
                if (joined) TextButton({ scope.launch { runCatching { social.disconnect(id) }; again++ } }) { Text(tr("Disconnect", "हटाएँ", "Hatayein")) }
                else TextButton({ scope.launch { runCatching { social.connectUrl(id) }.onSuccess { opener(it) } } }) { Text(tr("Connect", "जोड़ें", "Jodein")) }
            }
        }
    } ?: LinearProgressIndicator(Modifier.fillMaxWidth())
}
