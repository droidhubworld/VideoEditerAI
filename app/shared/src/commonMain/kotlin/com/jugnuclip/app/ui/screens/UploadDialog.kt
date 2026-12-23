package com.jugnuclip.app.ui.screens

import com.jugnuclip.app.ui.components.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.social.*
import kotlinx.coroutines.*

/** Bani video YouTube / Instagram / Facebook par. Ek hi dialog, phone aur desktop dono me. */
@Composable
internal fun UploadDialog(engine: Engine, file: String, name: String, seconds: Double?, tall: Boolean, onClose: () -> Unit) {
    val social = remember { SocialUpload(engine) }
    val scope = rememberCoroutineScope()
    val uri = LocalUriHandler.current
    var place by remember { mutableStateOf(Place.YOUTUBE) }
    var state by remember { mutableStateOf<Map<String, Pair<Boolean, Boolean>>?>(null) }
    var accounts by remember { mutableStateOf<List<SocialAccount>>(emptyList()) }
    var chosen by remember { mutableStateOf<SocialAccount?>(null) }
    var post by remember { mutableStateOf(Post(name, "")) }
    var kids by remember { mutableStateOf<Boolean?>(null) }
    var waiting by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }
    var progress by remember { mutableStateOf<Float?>(null) }
    var done by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val now = state?.get(place.provider)
    val sending = job?.isActive == true

    suspend fun look() { runCatching { social.state() }.onSuccess { state = it }.onFailure { if (state == null) state = emptyMap() } }
    LaunchedEffect(Unit) { look() }
    // browser me login chal raha hai: jab tak jud na jaye, dekhte raho
    LaunchedEffect(waiting, place) { var n = 0; while (waiting && n++ < 200) { delay(3000); look(); if (state?.get(place.provider)?.second == true) waiting = false } }
    LaunchedEffect(place, now?.second) {
        accounts = emptyList(); chosen = null
        if (now?.second == true) runCatching { social.accounts(place) }.onSuccess { accounts = it; chosen = it.firstOrNull() }.onFailure { error = it.message }
    }

    DarkWindow(tr("Upload video", "वीडियो अपलोड करें", "Video upload karein"), { if (!sending) onClose() }) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Place.entries.forEach { p -> Pick(p.label, place == p, Modifier.weight(1f)) { if (!sending) { place = p; error = null; done = null; waiting = false } } } }
        when {
            state == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
            done != null -> {
                Text(tr("Uploaded to ${place.label} ✓", "${place.label} पर अपलोड हो गया ✓", "${place.label} par upload ho gaya ✓"), color = Brand.Good, fontWeight = FontWeight.Bold)
                if (done!!.isNotEmpty()) Button({ uri.openUri(done!!) }) { Text(tr("Open", "खोलें", "Kholein")) }
            }
            now?.first != true -> Text(tr("Uploading to ${place.label} is not set up yet. Sign in to your account, or try again later.", "${place.label} पर अपलोड अभी तैयार नहीं है. अपने खाते में sign in करें, या बाद में देखें.", "${place.label} par upload abhi taiyar nahi hai. Apne khate me sign in karein, ya baad me dekhein."), color = DeskDim)
            !now.second -> {
                Text(if (place == Place.YOUTUBE) tr("Connect your YouTube channel once. Your browser will open.", "अपना YouTube channel एक बार जोड़ें. Browser खुलेगा.", "Apna YouTube channel ek baar jodein. Browser khulega.")
                    else tr("Connect your Facebook Page once. For Instagram you need a Professional account linked to that Page.", "अपना Facebook Page एक बार जोड़ें. Instagram के लिए उस Page से जुड़ा Professional account चाहिए.", "Apna Facebook Page ek baar jodein. Instagram ke liye us Page se juda Professional account chahiye."), color = DeskDim)
                Button({ error = null; scope.launch { runCatching { uri.openUri(social.connectUrl(place.provider)); waiting = true }.onFailure { error = it.message } } }) {
                    Text(if (waiting) tr("Waiting for the browser… open again", "Browser का इंतज़ार… फिर खोलें", "Browser ka intezaar… phir kholein") else tr("Connect ${place.label}", "${place.label} जोड़ें", "${place.label} jodein")) }
            }
            else -> {
                if (accounts.size > 1) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { accounts.forEach { a -> Pick(a.name, chosen === a, Modifier.fillMaxWidth()) { chosen = a } } }
                else accounts.firstOrNull()?.let { if (it.name != place.label) Text(it.name, fontWeight = FontWeight.Bold) }
                if (accounts.isEmpty() && error == null) Text(tr("No ${place.label} account found here.", "यहाँ कोई ${place.label} account नहीं मिला.", "Yahan koi ${place.label} account nahi mila."), color = DeskDim)
                if (place != Place.INSTAGRAM) OutlinedTextField(post.title, { post = post.copy(title = it.take(100)) }, Modifier.fillMaxWidth(), enabled = !sending, singleLine = true, label = { Text(tr("Title", "शीर्षक", "Title")) })
                OutlinedTextField(post.text, { post = post.copy(text = it) }, Modifier.fillMaxWidth(), enabled = !sending, minLines = 2, maxLines = 5, label = { Text(if (place == Place.INSTAGRAM) tr("Caption", "कैप्शन", "Caption") else tr("Description", "विवरण", "Description")) })
                if (place == Place.YOUTUBE) {
                    Text(tr("Who can watch", "कौन देख सकता है", "Kaun dekh sakta hai"), color = DeskDim, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("private" to tr("Only me", "सिर्फ़ मैं", "Sirf main"), "unlisted" to tr("With link", "Link वाले", "Link wale"), "public" to tr("Everyone", "सब", "Sab"))
                        .forEach { (id, label) -> Pick(label, post.privacy == id, Modifier.weight(1f)) { post = post.copy(privacy = id) } } }
                    Text(tr("Is it made for kids?", "क्या ये बच्चों के लिए बनी है?", "Kya ye bachchon ke liye bani hai?"), color = DeskDim, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Pick(tr("Yes", "हाँ", "Haan"), kids == true, Modifier.weight(1f)) { kids = true }; Pick(tr("No", "नहीं", "Nahi"), kids == false, Modifier.weight(1f)) { kids = false } }
                } else Text(tr("Everyone will be able to see it.", "ये सबको दिखेगी.", "Ye sabko dikhegi."), color = DeskDim, fontSize = 12.sp)
                if (sending) {
                    Text(progress?.let { "${(it * 100).toInt()}%" } ?: tr("${place.label} is getting the video ready…", "${place.label} वीडियो तैयार कर रहा है…", "${place.label} video taiyar kar raha hai…"), color = DeskAccent, fontWeight = FontWeight.Bold)
                    progress?.let { p -> LinearProgressIndicator({ p.coerceIn(0f, 1f) }, Modifier.fillMaxWidth()) } ?: LinearProgressIndicator(Modifier.fillMaxWidth())
                    OutlinedButton({ job?.cancel(); job = null }) { Text(tr("Stop", "रोकें", "Rokein"), color = Brand.Bad) }
                } else Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton({ scope.launch { runCatching { social.disconnect(place.provider) }; look() } }) { Text(tr("Disconnect", "हटाएँ", "Hatayein"), color = DeskDim) }
                    Spacer(Modifier.weight(1f))
                    Button({ val to = chosen ?: return@Button
                        error = null; progress = 0f
                        job = scope.launch {
                            try { done = social.send(file, to, post.copy(forKids = kids == true), seconds, tall) { progress = it } }
                            catch (e: CancellationException) { throw e } catch (e: Exception) { error = e.message ?: "network" } finally { job = null }
                        } }, enabled = chosen != null && (place != Place.YOUTUBE || kids != null && post.title.isNotBlank())) { Text(tr("Upload", "अपलोड करें", "Upload karein")) }
                }
            }
        }
        error?.let { Text(it, color = Brand.Bad, fontSize = 13.sp) }
    }
}

@Composable
private fun Pick(label: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) = Text(label,
    modifier.clip(RoundedCornerShape(10.dp)).background(if (on) DeskAccent else DeskField).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 11.dp),
    color = if (on) Brand.OnAccent else Brand.Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, textAlign = TextAlign.Center, maxLines = 1)
