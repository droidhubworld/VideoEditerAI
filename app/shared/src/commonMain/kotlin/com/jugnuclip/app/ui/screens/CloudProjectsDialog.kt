package com.jugnuclip.app.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jugnuclip.app.cloud.CloudProject
import com.jugnuclip.app.cloud.CloudProjects
import com.jugnuclip.app.cloud.CloudSpace
import com.jugnuclip.app.engine.AppProject
import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.engine.EngineException
import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.showToast
import com.jugnuclip.app.ui.components.AppDialog
import com.jugnuclip.app.ui.components.Brand
import com.jugnuclip.app.ui.components.DialogTone
import com.jugnuclip.app.ui.components.sizeText
import com.jugnuclip.app.ui.state.FormMemory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Ye local project cloud par kaun sa hai aur aakhri baar kaun sa roop dekha tha. */
private object CloudSeen {
    fun get(p: AppProject) = FormMemory.map["cloud.${p.id}"]?.split(':')?.takeIf { it.size == 2 }?.let { (id, rev) -> rev.toLongOrNull()?.let { id to it } }
    fun put(p: AppProject, now: Pair<String, Long>) { FormMemory.map["cloud.${p.id}"] = "${now.first}:${now.second}"; FormMemory.requestSave() }
}

private fun why(e: Throwable): String = when ((e as? EngineException)?.code) {
    "login" -> tr("Log in again to use cloud projects", "क्लाउड प्रोजेक्ट के लिए फिर से लॉगिन करें", "Cloud projects ke liye phir se login karein")
    "cloudFull" -> tr("Your cloud space is full. Delete a cloud project and try again.", "क्लाउड में जगह भर गई है। कोई क्लाउड प्रोजेक्ट हटाकर फिर कोशिश करें।", "Cloud me jagah bhar gayi hai. Koi cloud project hata kar phir koshish karein.")
    "offline" -> tr("Could not reach the cloud. Check your internet and try again.", "क्लाउड से जुड़ नहीं पाए। इंटरनेट देखकर फिर कोशिश करें।", "Cloud se jud nahi paaye. Internet dekh kar phir koshish karein.")
    "notSetUp" -> tr("Cloud projects are not available yet", "क्लाउड प्रोजेक्ट अभी उपलब्ध नहीं हैं", "Cloud projects abhi uplabdh nahi hain")
    "empty" -> tr("This project has no video yet", "इस प्रोजेक्ट में अभी कोई वीडियो नहीं है", "Is project me abhi koi video nahi hai")
    "fileChanged" -> tr("A video changed while it was being sent. Try again.", "भेजते समय एक वीडियो बदल गया। फिर कोशिश करें।", "Bhejte samay ek video badal gaya. Phir koshish karein.")
    "tooMany" -> tr("Today’s download limit is reached. Try again tomorrow.", "आज की डाउनलोड सीमा पूरी हो गई। कल फिर कोशिश करें।", "Aaj ki download seema poori ho gayi. Kal phir koshish karein.")
    else -> tr("This did not work. Try again.", "यह नहीं हो पाया। फिर कोशिश करें।", "Ye nahi ho paya. Phir koshish karein.")
}

@Composable
private fun Progress(percent: Int) {
    LinearProgressIndicator({ percent / 100f }, Modifier.fillMaxWidth(), color = Brand.Accent)
    Text("$percent%", color = Brand.Muted, style = MaterialTheme.typography.bodySmall)
}

/** Project cloud par bhejo; ✕ se beech me ruk jata hai aur agli baar wahin se chalta hai. */
@Composable
internal fun CloudSaveDialog(engine: Engine, project: AppProject, onLogin: () -> Unit, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    val cloud = remember(engine) { CloudProjects(engine) }
    var percent by remember { mutableStateOf(-1) }
    var changed by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    fun send() {
        percent = 0; err = null
        scope.launch {
            try {
                CloudSeen.put(project, cloud.save(project.name, project.path, CloudSeen.get(project), changed) { percent = it })
                showToast(tr("Saved to the cloud", "क्लाउड पर सेव हो गया", "Cloud par save ho gaya")); onClose()
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                percent = -1
                when ((e as? EngineException)?.code) { "changed" -> changed = true; "login" -> onLogin(); else -> err = why(e) }
            }
        }
    }
    AppDialog(
        title = tr("Save to cloud", "क्लाउड पर सेव करें", "Cloud par save karein"), icon = "☁️", onConfirm = ::send, onDismiss = onClose, confirmEnabled = percent < 0, tone = if (changed) DialogTone.Danger else DialogTone.Primary,
        confirmText = if (percent >= 0) tr("Saving…", "सेव हो रहा है…", "Save ho raha hai…") else if (changed) tr("Replace", "बदल दें", "Badal dein") else tr("Save", "सेव करें", "Save karein"),
        message = if (changed) tr("This project was changed on another device. Replace the cloud copy with this one?", "यह प्रोजेक्ट किसी और डिवाइस पर बदला गया है। क्लाउड की कॉपी को इससे बदल दें?", "Ye project kisi aur device par badla gaya hai. Cloud ki copy ko isse badal dein?")
            else tr("The project and its videos go to your JugnuClip account. Only you can open them, on any device where you log in.", "प्रोजेक्ट और उसके वीडियो आपके JugnuClip खाते में जाते हैं। लॉगिन करके सिर्फ़ आप उन्हें किसी भी डिवाइस पर खोल सकते हैं।", "Project aur uske video aapke JugnuClip khate me jaate hain. Login karke sirf aap unhe kisi bhi device par khol sakte hain."),
    ) {
        Text(project.name, fontWeight = FontWeight.Bold, color = Brand.Ink)
        if (percent >= 0) Progress(percent)
        err?.let { Text(it, color = Brand.Bad, style = MaterialTheme.typography.bodySmall) }
    }
}

/** Cloud ke project ki soochi: kholo ya hatao. `onLogin` = purana login khatam, phir se poochho. */
@Composable
internal fun CloudListDialog(engine: Engine, onOpen: (CloudProject) -> Unit, onLogin: () -> Unit, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    val cloud = remember(engine) { CloudProjects(engine) }
    var space by remember { mutableStateOf<CloudSpace?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    var picked by remember { mutableStateOf<CloudProject?>(null) }
    var deleting by remember { mutableStateOf<CloudProject?>(null) }
    suspend fun load() { runCatching { cloud.space() }.onSuccess { space = it; err = null }.onFailure { if (it is CancellationException) throw it; if ((it as? EngineException)?.code == "login") onLogin() else err = why(it) } }
    LaunchedEffect(Unit) { load() }
    AppDialog(
        title = tr("Cloud projects", "क्लाउड प्रोजेक्ट", "Cloud projects"), icon = "☁️", confirmText = tr("Open", "खोलें", "Kholein"),
        confirmEnabled = picked != null, onConfirm = { picked?.let(onOpen) }, onDismiss = onClose,
    ) {
        val now = space
        when {
            err != null -> { Text(err!!, color = Brand.Bad, style = MaterialTheme.typography.bodyMedium); TextButton({ err = null; scope.launch { load() } }) { Text(tr("Try again", "फिर कोशिश करें", "Phir koshish karein")) } }
            now == null -> CircularProgressIndicator(color = Brand.Accent)
            else -> {
                if (now.items.isEmpty()) Text(tr("Nothing here yet. Open the ⋮ menu of a project and choose Save to cloud.", "यहाँ अभी कुछ नहीं है। किसी प्रोजेक्ट का ⋮ मेन्यू खोलकर “क्लाउड पर सेव करें” चुनें।", "Yahan abhi kuchh nahi hai. Kisi project ka ⋮ menu khol kar “Cloud par save karein” chunein."), color = Brand.Muted, style = MaterialTheme.typography.bodyMedium)
                Column(Modifier.fillMaxWidth().heightIn(max = 300.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    now.items.forEach { p ->
                        Row(Modifier.fillMaxWidth().border(1.dp, if (picked?.id == p.id) Brand.Accent else Brand.Line, MaterialTheme.shapes.medium).clickable { picked = p }.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                                Text(p.name, fontWeight = FontWeight.SemiBold, color = Brand.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${dateText(p.updatedAt)} · ${sizeText(p.size)}", color = Brand.Muted, style = MaterialTheme.typography.bodySmall)
                            }
                            TextButton({ deleting = p }) { Text(tr("Delete", "हटाएँ", "Hatayein"), color = Brand.Bad) }
                        }
                    }
                }
                if (now.quota > 0) {
                    LinearProgressIndicator({ (now.used.toFloat() / now.quota).coerceIn(0f, 1f) }, Modifier.fillMaxWidth(), color = Brand.Accent)
                    Text("${sizeText(now.used)} / ${sizeText(now.quota)}", color = Brand.Muted, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
    deleting?.let { p ->
        AppDialog(title = tr("Delete from the cloud?", "क्लाउड से हटाएँ?", "Cloud se hatayein?"), icon = "🗑️", confirmText = tr("Delete", "हटाएँ", "Hatayein"), tone = DialogTone.Danger, onDismiss = { deleting = null },
            message = tr("Only the cloud copy goes away. Projects on your devices stay.", "सिर्फ़ क्लाउड की कॉपी हटेगी। आपके डिवाइस के प्रोजेक्ट बने रहेंगे।", "Sirf cloud ki copy hategi. Aapke device ke project bane rahenge."),
            onConfirm = { deleting = null; if (picked?.id == p.id) picked = null; scope.launch { runCatching { cloud.delete(p.id) }.onFailure { showToast(why(it)) }; load() } }) { Text(p.name, fontWeight = FontWeight.Bold, color = Brand.Ink) }
    }
}

/** `project` (abhi bana, khali) me cloud wala utaro. ✕ ya galti par khali project bhi hat jata hai. */
@Composable
internal fun CloudOpenDialog(engine: Engine, from: CloudProject, project: AppProject, onClose: () -> Unit, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    var percent by remember { mutableStateOf(0) }
    var err by remember { mutableStateOf<String?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }
    fun start() {
        percent = 0; err = null
        job = scope.launch {
            try { CloudSeen.put(project, CloudProjects(engine).open(from.id, project.path) { percent = it }); onDone() }
            catch (e: CancellationException) { throw e } catch (e: Exception) { err = why(e) }
        }
    }
    LaunchedEffect(project.id) { start() }
    AppDialog(
        title = tr("Opening from the cloud", "क्लाउड से खुल रहा है", "Cloud se khul raha hai"), icon = "☁️", confirmText = tr("Try again", "फिर कोशिश करें", "Phir koshish karein"), confirmEnabled = err != null, onConfirm = ::start,
        onDismiss = { scope.launch { job?.cancel(); job?.join(); runCatching { engine.deleteProject(project.id, false) }; onClose() } },
    ) {
        Text(from.name, fontWeight = FontWeight.Bold, color = Brand.Ink)
        if (err == null) Progress(percent) else Text(err!!, color = Brand.Bad, style = MaterialTheme.typography.bodySmall)
    }
}
