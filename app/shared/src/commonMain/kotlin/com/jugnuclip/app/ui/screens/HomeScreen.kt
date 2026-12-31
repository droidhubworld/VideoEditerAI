package com.jugnuclip.app.ui.screens

import com.jugnuclip.app.ui.components.deskUi
import com.jugnuclip.app.ui.components.sizeText
import com.jugnuclip.app.ui.components.OutlinedTextField
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.jugnuclip.app.engine.AppProject
import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.engine.EngineException
import com.jugnuclip.app.model.Reel
import com.jugnuclip.app.timeline.startBlank
import com.jugnuclip.app.timeline.toTimeline
import com.jugnuclip.app.timeline.toReel
import com.jugnuclip.app.i18n.LocalStrings
import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.ui.components.AppDialog
import com.jugnuclip.app.ui.components.Brand
import com.jugnuclip.app.ui.components.PathField
import com.jugnuclip.app.ui.components.DialogTone
import com.jugnuclip.app.ui.components.ActionCard
import com.jugnuclip.app.ui.components.AppBackground

/** Ek baar ऐप khulne par chuna gaya; ऐप dobara khulne par naya (screens badalne par wahi rehta hai). */
private val launchPick = kotlin.random.Random.nextInt(0, 1_000_000)

@Composable
fun HomeScreen(engine: Engine, onSetup: () -> Unit, onQuickEdit: (String) -> Unit = {}, newRequest: Int = 0, onOpenProject: (AppProject) -> Unit) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    var projects by remember { mutableStateOf<List<AppProject>?>(null) }
    var asking by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<AppProject?>(null) }
    var quickBusy by remember { mutableStateOf(false) }
    val session = com.jugnuclip.app.ui.state.LocalSession.current
    var clouds by remember { mutableStateOf(false) }   // cloud ki soochi khuli
    var saving by remember { mutableStateOf<AppProject?>(null) }
    var fromCloud by remember { mutableStateOf<com.jugnuclip.app.cloud.CloudProject?>(null) }
    var landing by remember { mutableStateOf<AppProject?>(null) }   // cloud wala isme utar raha hai
    fun openClouds() = session.need { clouds = true }
    var preset by remember { mutableStateOf<HubPreset?>(null) }   // desktop: naap chun kar naya project
    LaunchedEffect(newRequest) { if (newRequest > 0) asking = true }   // nav ke "+" popup se "Text to Reel"
    fun reload() { scope.launch { projects = runCatching { engine.myProjects() }.getOrDefault(emptyList()) } }
    var gallery by remember { mutableStateOf(false) }   // sabhi templates ki soochi khuli
    var trending by remember { mutableStateOf(false) }   // demo video wale roop
    var own by remember { mutableStateOf(false) }; var ownCount by remember { mutableStateOf(0) }   // apne template
    var like by remember { mutableStateOf(false) }   // reference video dekhkar banana
    LaunchedEffect(own) { ownCount = if (engine.canTemplate) runCatching { engine.templates().size }.getOrDefault(0) else 0 }
    fun startFrom(template: HomeTemplate) {
        if (template.panel == GALLERY) { gallery = true; return }
        if (template.panel == TRENDING) { trending = true; return }
        if (template.panel == MINE) { own = true; return }
        if (template.panel == LIKE) { like = true; return }
        if (quickBusy) return
        quickBusy = true
        scope.launch {
            quickEdit(engine, template.shape) { path -> org.droidhubworld.timeline.ui.StartPanel.ask(template.panel); onQuickEdit(path) }
            quickBusy = false
        }
    }
    var toolsMissing by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { reload(); toolsMissing = runCatching { engine.setupStatus().let { !it.ready && !it.ownTools } }.getOrDefault(false) }

    if (trending) return com.jugnuclip.app.templates.LookGallery({ trending = false }) { look ->
        trending = false
        startFrom(HomeTemplate("", "", "", org.droidhubworld.timeline.ui.StartPanel.LOOK + look.id + "|" + com.jugnuclip.app.templates.lookName(look.id).title) { it })
    }
    if (own) return com.jugnuclip.app.templates.MyTemplates(engine, { own = false; reload() }) { path -> own = false; onQuickEdit(path) }
    if (like) return com.jugnuclip.app.templates.LikeThis(engine, { like = false; reload() }) { path -> like = false; onQuickEdit(path) }
    if (gallery) return com.jugnuclip.app.templates.TemplateGallery({ gallery = false }) { picked ->
        gallery = false
        startFrom(HomeTemplate("", "", "", "", shape = picked::apply))
    }

    if (!deskUi) AppBackground {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ScreenTitle("${s.homeHello} 👋")
            Text(s.homePunches[launchPick % s.homePunches.size], color = Brand.Muted, style = MaterialTheme.typography.bodyMedium)
            ActionCard("🎞", s.tl.title, s.tl.homeQuickHint, Modifier.fillMaxWidth(), strong = true) { if (!quickBusy) { quickBusy = true; scope.launch { quickEdit(engine, open = onQuickEdit); quickBusy = false; reload() } } }
            ActionCard("✍️", s.navText2Reel, s.tl.homePlusText, Modifier.fillMaxWidth()) { asking = true }
            ActionCard("☁️", tr("Cloud projects", "क्लाउड प्रोजेक्ट", "Cloud projects"), tr("Open your work on any device", "अपना काम किसी भी डिवाइस पर खोलें", "Apna kaam kisi bhi device par kholein"), Modifier.fillMaxWidth()) { openClouds() }
            (if (com.jugnuclip.app.ui.state.LocalSession.current.canLook) listOf(likeCard()) else emptyList()).plus(if (ownCount > 0) listOf(myTemplatesCard(ownCount)) else emptyList()).plus(homeTemplates().sortedByDescending { it.panel == TRENDING }).forEach { t -> ActionCard(t.icon, t.title, t.hint, Modifier.fillMaxWidth()) { startFrom(t) } }
            Text(s.homeYour, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (projects?.isEmpty() == true) Text(s.homeEmpty, color = Brand.Muted, style = MaterialTheme.typography.bodyMedium)
            projects.orEmpty().forEach { p -> ProjectTile(p, Modifier.fillMaxWidth(), { onOpenProject(p) }, { onQuickEdit(p.path) }, { session.need { saving = p } }, { deleting = p }) }
        }
    } else DesktopHub(projects, s.homePunches[launchPick % s.homePunches.size], toolsMissing, onSetup, onNew = { preset = it; asking = true },
        onOpen = onOpenProject, onEdit = { onQuickEdit(it.path) }, onCloud = ::openClouds, onSave = { session.need { saving = it } }, onDelete = { deleting = it },
        onTemplate = ::startFrom)

    if (asking) NewProjectDialog(engine, onClose = { asking = false; preset = null }, onCreated = { made ->
        asking = false; reload()
        val chosen = preset
        preset = null
        // preset wala project seedha editor me, chune hue naap ke saath
        if (chosen == null || made.path.isBlank()) onOpenProject(made) else scope.launch {
            runCatching { startBlank(engine, made.path, chosen.ratio) }
                .onSuccess { onQuickEdit(made.path) }.onFailure { onOpenProject(made) }
        }
    })
    if (clouds) CloudListDialog(engine, onOpen = { fromCloud = it; clouds = false }, onLogin = { clouds = false; session.asking = { clouds = true } }) { clouds = false }
    saving?.let { CloudSaveDialog(engine, it, onLogin = { saving = null; session.asking = { saving = it } }) { saving = null } }
    fromCloud?.let { c ->
        val into = landing
        if (into == null) NewProjectDialog(engine, onClose = { fromCloud = null }, onCreated = { landing = it }, start = freeName(c.name, projects.orEmpty().map { it.name }))
        else CloudOpenDialog(engine, c, into, onClose = { landing = null; fromCloud = null; reload() }) { landing = null; fromCloud = null; reload(); onQuickEdit(into.path) }
    }
    deleting?.let { p ->
        var busy by remember { mutableStateOf(false) }
        var info by remember(p.id) { mutableStateOf<com.jugnuclip.app.engine.CleanupInfo?>(null) }
        var clean by remember(p.id) { mutableStateOf(true) }
        LaunchedEffect(p.id) { info = runCatching { engine.projectCleanup(p.id) }.getOrNull() }
        AppDialog(
            title = s.projDelTitle, icon = "🗑️", message = s.projDelText, confirmText = s.projDelete, tone = DialogTone.Danger, busy = busy,
            onConfirm = { busy = true; scope.launch { runCatching { engine.deleteProject(p.id, clean && (info?.count ?: 0) > 0) }; deleting = null; reload() } },
            onDismiss = { deleting = null },
        ) {
            Text(p.name, fontWeight = FontWeight.Bold, color = Brand.Ink)
            info?.let { i ->
                if (i.count > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Switch(clean, { clean = it })
                        Text("${s.projCleanup}: ${i.count} (${sizeText(i.bytes)}) ${s.projCleanupWill}", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    }
                } else Text(s.projCleanupNone, style = MaterialTheme.typography.bodySmall, color = Brand.Muted)
                Text(if (i.keeps.isEmpty()) s.projKeepsNone else "${s.projKeeps}: " + i.keeps.joinToString(", "), style = MaterialTheme.typography.bodySmall, color = Brand.Muted)
            }
        }
    }
}

/** Text-to-Reel ke bina: video chuno, project apne aap bane, seedha editor. Kuchh na chuna to project hata do. */
internal suspend fun quickEdit(engine: Engine, shape: (org.droidhubworld.timeline.model.Timeline) -> org.droidhubworld.timeline.model.Timeline = { it }, open: (String) -> Unit) {
    var project: AppProject? = null
    for (n in 1..99) {
        val r = runCatching { engine.createProject("Video $n", "Video $n") }
        if (r.isSuccess) { project = r.getOrNull(); break }
        if ((r.exceptionOrNull() as? EngineException)?.code != "nameTaken") return
    }
    val p = project ?: return
    val chosen = runCatching { com.jugnuclip.app.timeline.MultiPick.handler?.invoke(com.jugnuclip.app.timeline.mediaFolder(p.path), false) }.getOrNull().orEmpty()
    if (chosen.isEmpty()) { runCatching { engine.deleteProject(p.id, false) }; return }
    val reel = shape(Reel().toTimeline().copy(clips = com.jugnuclip.app.timeline.importClips(engine, chosen))).toReel()
    engine.writeText("${p.path}/reel.json", reel.toJson())
    open(p.path)
}

/** `name` is device par ho to "name (2)" ... */
internal fun freeName(name: String, taken: List<String>): String =
    (sequenceOf(name) + generateSequence(2) { it + 1 }.map { "$name ($it)" }).first { n -> taken.none { it.equals(n, true) } }

@Composable
private fun NewProjectDialog(engine: Engine, onClose: () -> Unit, onCreated: (AppProject) -> Unit, start: String = "") {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(start) }
    var path by remember { mutableStateOf("") }
    val phone = com.jugnuclip.app.ui.components.isPhone   // phone: folder ऐप ke private filesDir me apne aap banta hai, user ko path nahi chuna
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    fun submit() {
        if (name.isBlank() || (path.isBlank() && !phone) || busy) return
        busy = true; err = null
        scope.launch {
            runCatching { engine.createProject(name, if (phone) name else path) }
                .onSuccess { onCreated(it) }
                .onFailure { e ->
                    busy = false
                    err = when ((e as? EngineException)?.code) { "nameTaken" -> s.projNameTaken; "nameEmpty" -> s.projNameEmpty; "nameLong" -> s.projNameLong; "pathTaken" -> s.projPathTaken; "pathEmpty" -> s.projPathEmpty; "pathBad" -> e.message.orEmpty(); else -> s.projFail + ": " + (e.message ?: "") }
                }
        }
    }
    AppDialog(
        title = s.projNameTitle, icon = "🎬", confirmText = s.projCreate, confirmEnabled = name.isNotBlank() && (path.isNotBlank() || phone), busy = busy,
        onConfirm = ::submit, onDismiss = onClose,
    ) {
        val focus = remember { androidx.compose.ui.focus.FocusRequester() }
        LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
        OutlinedTextField(
            name, { if (it.length <= 60) name = it; err = null }, Modifier.fillMaxWidth().focusRequester(focus),
            label = { Text(s.projNameLabel) }, singleLine = true, isError = err != null, shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { submit() }),
        )
        if (!phone) PathField(engine, s.projPathLabel, path, { path = it; err = null }, folder = true)
        if (!phone) Text(s.projPathHint, style = MaterialTheme.typography.bodySmall, color = Brand.Muted)
        err?.let { Text(it, color = Brand.Bad, style = MaterialTheme.typography.bodySmall) }
    }
}

/** yyyy-MM-dd (bina kisi nayi library ke): din ginti se. */
internal fun dateText(ms: Long): String {
    var z = ms / 86_400_000L + 719_468; val era = (if (z >= 0) z else z - 146_096) / 146_097
    val doe = z - era * 146_097; val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
    val doy = doe - (365 * yoe + yoe / 4 - yoe / 100); val mp = (5 * doy + 2) / 153
    val d = doy - (153 * mp + 2) / 5 + 1; val m = if (mp < 10) mp + 3 else mp - 9; val y = yoe + era * 400 + (if (m <= 2) 1 else 0)
    return "${y.toString().padStart(4, '0')}-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
}

