package com.jugnuclip.app.templates

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jugnuclip.app.engine.AppProject
import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.engine.SavedTemplate
import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.model.Reel
import com.jugnuclip.app.timeline.*
import com.jugnuclip.app.ui.components.*
import com.jugnuclip.app.ui.screens.BackPill
import com.jugnuclip.app.ui.screens.freeName
import com.jugnuclip.app.showToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.droidhubworld.timeline.model.Clip
import org.droidhubworld.timeline.model.Cutout
import org.droidhubworld.timeline.model.Molds
import org.droidhubworld.timeline.ui.StartPanel
import org.jetbrains.compose.resources.decodeToImageBitmap

private fun seconds(v: Double) = (kotlin.math.round(v * 10) / 10).toString().removeSuffix(".0") + "s"

@Composable
private fun Shot(engine: Engine, path: String, modifier: Modifier, at: Double = 0.0) {
    val image by produceState<ImageBitmap?>(null, path) { value = runCatching { val bytes = engine.thumbnail(path, at); withContext(Dispatchers.Default) { bytes.decodeToImageBitmap() } }.getOrNull() }
    Box(modifier.background(Color.Black)) { image?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } }
}

/** `picked` me se `slots` bharo: kam hon to shuru se dohrao. */
internal fun <T> deal(count: Int, picked: List<T>): List<T> = if (picked.isEmpty()) emptyList() else List(count) { picked[it % picked.size] }

/** Bhara hua template `project` me likho; `chosen` = har slot ki cheez, usi kram me. */
internal suspend fun openTemplate(engine: Engine, t: SavedTemplate, project: AppProject, chosen: List<Clip>): Boolean {
    val reel = engine.useTemplate(t.id, project.path) ?: return false
    val pieces = t.slots.zip(chosen).associate { (slot, c) ->
        val photo = Cutout.isPhoto(c.source); val shape = runCatching { engine.thumbnail(c.source, 0.0).decodeToImageBitmap().let { it.width.toDouble() / it.height } }.getOrDefault(slot.shape)
        slot.source to Molds.Piece(c.source, if (photo) 0.0 else engine.mediaDuration(c.source) ?: c.duration, shape)
    }
    engine.writeText("${project.path}/reel.json", Molds.fill(Reel.parse(reel).toTimeline(), t.slots, pieces).toReel().toJson())
    return true
}

/** Home → My templates: apne banaye template; ek dabao to photo / video chunne ka parda. */
@Composable
internal fun MyTemplates(engine: Engine, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var list by remember { mutableStateOf<List<SavedTemplate>?>(null) }; var using by remember { mutableStateOf<SavedTemplate?>(null) }; var dropping by remember { mutableStateOf<SavedTemplate?>(null) }
    suspend fun load() { list = runCatching { engine.templates() }.getOrDefault(emptyList()) }
    LaunchedEffect(Unit) { load() }
    using?.let { t -> return FillTemplate(engine, t, { using = null }, onOpen) }
    com.jugnuclip.app.SystemBackHandler(enabled = true, onBack = onBack)
    Column(Modifier.fillMaxSize().background(Brand.Back).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 16.dp).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BackPill(tr("Back", "वापस", "Wapas"), onBack)
            Text("${tr("My templates", "मेरे टेम्पलेट", "Mere templates")} (${list.orEmpty().size})", color = Brand.Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        if (list?.isEmpty() == true) Text(tr("None yet. Open a project, then ⋮ → Make template.", "अभी कोई नहीं। कोई प्रोजेक्ट खोलें, फिर ⋮ → टेम्पलेट बनाएँ।", "Abhi koi nahi. Koi project kholein, phir ⋮ → Template banayein."), color = Brand.Muted)
        LazyVerticalGrid(GridCells.Adaptive(150.dp), Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
            items(list.orEmpty(), key = { it.id }) { t ->
                Column(Modifier.clickable { using = t }, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(Modifier.fillMaxWidth().aspectRatio(1f).clip(FieldShape), horizontalArrangement = Arrangement.spacedBy(2.dp)) { t.pictures.take(3).forEach { Shot(engine, it, Modifier.weight(1f).fillMaxHeight()) } }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(t.name, color = Brand.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${t.slots.size} ${tr("photos / videos", "फ़ोटो / वीडियो", "photo / video")} · ${seconds(t.seconds)}", color = Brand.Muted, fontSize = 11.sp, maxLines = 1)
                        }
                        Text("🗑", Modifier.clip(FieldShape).clickable { dropping = t }.padding(8.dp), fontSize = 15.sp)
                    }
                }
            }
        }
    }
    dropping?.let { t ->
        AppDialog(tr("Delete this template?", "यह टेम्पलेट हटाएँ?", "Ye template hatayein?"), "🗑️", tr("Delete", "हटाएँ", "Hatao"), onConfirm = { dropping = null; scope.launch { engine.deleteTemplate(t.id); load() } }, onDismiss = { dropping = null }, tone = DialogTone.Danger,
            message = "${t.name}. " + tr("Videos already made from it stay.", "इससे बने वीडियो रहेंगे।", "Isse bane video rahenge."))
    }
}

/** Har jagah ke liye user ki cheez: ek saath kai chuno (kram se bharti hain), ya kisi ek ko chhukar badlo. */
@Composable
private fun FillTemplate(engine: Engine, t: SavedTemplate, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var project by remember { mutableStateOf<AppProject?>(null) }; var chosen by remember { mutableStateOf<List<Clip?>>(List(t.slots.size) { null }) }; var busy by remember { mutableStateOf(false) }
    /** Chuni files isi naye project me aati hain; pehli baar chunte hi banta hai, wapas jane par hat jata hai. */
    suspend fun pick(): List<Clip> {
        val p = project ?: engine.createProject(freeName(t.name, engine.myProjects().map { it.name }), t.name).also { project = it }
        return importClips(engine, MultiPick.handler?.invoke(mediaFolder(p.path), false).orEmpty())
    }
    fun run(work: suspend () -> Unit) { if (busy) return; busy = true; scope.launch { try { work() } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { showToast(e.message.orEmpty()) } finally { busy = false } } }
    fun leave() = run { project?.let { engine.deleteProject(it.id, false) }; onBack() }
    com.jugnuclip.app.SystemBackHandler(enabled = true, onBack = ::leave)
    Column(Modifier.fillMaxSize().background(Brand.Back).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 16.dp).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BackPill(tr("Back", "वापस", "Wapas"), ::leave)
            Text(t.name, color = Brand.Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(tr("Pick ${t.slots.size} photos or videos. They fill in this order; tap one to change it.", "${t.slots.size} फ़ोटो या वीडियो चुनें। इसी क्रम में भरेंगी; किसी एक को छूकर बदलें।", "${t.slots.size} photo ya video chunein. Isi kram me bharengi; kisi ek ko chhukar badlein."), color = Brand.Muted, fontSize = 13.sp)
        LazyVerticalGrid(GridCells.Fixed(3), Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(t.slots.size) { i ->
                val mine = chosen[i]
                Box(Modifier.aspectRatio(.75f).clip(FieldShape).border(if (mine != null) 2.dp else 1.dp, if (mine != null) Brand.Accent else Brand.Line, FieldShape).clickable { run { pick().firstOrNull()?.let { c -> chosen = chosen.mapIndexed { k, x -> if (k == i) c else x } } } }) {
                    Shot(engine, mine?.source ?: t.pictures[i], Modifier.fillMaxSize())
                    if (mine == null) Box(Modifier.fillMaxSize().background(Color(0x99000000)), contentAlignment = Alignment.Center) { Text("＋", color = Color.White, fontSize = 26.sp) }
                    Text("${i + 1}", Modifier.align(Alignment.TopStart).padding(5.dp).clip(FieldShape).background(Color(0xCC000000)).padding(horizontal = 7.dp, vertical = 1.dp), color = Color.White, fontSize = 12.sp)
                    Text(seconds(t.slots[i].seconds), Modifier.align(Alignment.BottomEnd).padding(5.dp).clip(FieldShape).background(Color(0xCC000000)).padding(horizontal = 6.dp, vertical = 1.dp), color = Color.White, fontSize = 11.sp)
                }
            }
        }
        // poora parda: button neeche
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            PillButton(tr("Choose photos / videos", "फ़ोटो / वीडियो चुनें", "Photo / video chunein"), { run { pick().takeIf { it.isNotEmpty() }?.let { chosen = deal(t.slots.size, it) } } }, enabled = !busy, filled = chosen.any { it == null })
            if (chosen.none { it == null }) PillButton(tr("Open in editor", "एडिटर में खोलें", "Editor me kholein"), { run {
                val p = project ?: return@run
                if (openTemplate(engine, t, p, chosen.filterNotNull())) { StartPanel.ask(StartPanel.PEOPLE); onOpen(p.path) } else showToast(tr("The template could not be opened", "टेम्पलेट नहीं खुल पाया", "Template nahi khul paya"))
            } }, enabled = !busy, filled = true)
        }
    }
}
