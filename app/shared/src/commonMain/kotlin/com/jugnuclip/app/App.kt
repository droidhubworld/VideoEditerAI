package com.jugnuclip.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.ui.unit.sp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.engine.HttpEngine
import com.jugnuclip.app.model.allRequiredOk
import com.jugnuclip.app.i18n.*
import com.jugnuclip.app.ui.components.*
import com.jugnuclip.app.ui.screens.*
import com.jugnuclip.app.ui.state.*

const val DEFAULT_SERVER = "http://localhost:8080"

@Composable
fun App(
    serverUrl: String = DEFAULT_SERVER,
    token: String? = null,
    engine: Engine = remember(serverUrl, token) { HttpEngine(serverUrl, token) },
    language: LanguageState = remember { LanguageState() },
) {
    // Chuni hui bhasha yaad rahe (ऐप dobara kholne par bhi); pehli baar English
    val langScope = rememberCoroutineScope()
    LaunchedEffect(engine) {
        FormMemory.attach(engine, langScope)
        FormMemory.map["app.lang"]?.let { language.lang = com.jugnuclip.app.i18n.Lang.fromTag(it) }
        snapshotFlow { language.lang }.collect { if (FormMemory.map["app.lang"] != it.tag) { FormMemory.map["app.lang"] = it.tag; FormMemory.requestSave() } }
    }
    ProvideStrings(language) {
        AppTheme {
            Surface(Modifier.fillMaxSize()) { AppGate(engine, serverUrl) }
        }
    }
}

/** Login ke bina bhi poora ऐप khulta hai (editing, project); login screen upar tabhi aati hai jab koi kaam khata maange (`SessionState.need`). */
@Composable
private fun AppGate(engine: Engine, serverUrl: String) {
    val session = remember(engine) { SessionState() }
    LaunchedEffect(engine) { session.loggedIn = runCatching { engine.settings().apiKeySet }.getOrDefault(false) }
    CompositionLocalProvider(LocalSession provides session) {
        if (session.loggedIn == null) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        else Box(Modifier.fillMaxSize()) {
            AppContent(engine, serverUrl)
            session.asking?.let { then -> LoginScreen(engine, onClose = { session.asking = null }) { session.loggedIn = true; session.asking = null; then() } }
        }
    }
}

@Composable
private fun AppContent(engine: Engine, serverUrl: String) {
    val s = LocalStrings.current
    // Form ki purani yaad (paste kiya text wagaira) pehle le aao, phir screens dikhao
    var formsReady by remember { mutableStateOf(false) }
    val formScope = rememberCoroutineScope()
    val session = LocalSession.current
    // Plan jaanch: free (ya bina khate ke) ho to vigyapan; login ke baad aur har 10 minute me dobara (kharidne par apne aap hat jayen)
    LaunchedEffect(engine, session.loggedIn) { session.canLook = engine.canLook
        while (true) { val free = runCatching { engine.plan() }.getOrDefault("free") == "free"; session.canLook = engine.canLook
            val ad = runCatching { engine.adConfig() }.getOrDefault(com.jugnuclip.app.engine.AdConfig())
            session.adsOn = free && ad.enabled
            com.jugnuclip.app.ui.components.ImportLoader.adsOn = session.adsOn
            com.jugnuclip.app.ui.components.ImportLoader.waitSec = ad.waitSec
            kotlinx.coroutines.delay(600_000) }
    }
    LaunchedEffect(engine) { runCatching { FormMemory.attach(engine, formScope) }; formsReady = true }
    if (!formsReady) return
    var screen by remember { mutableStateOf(Screen.Home) }
    var project by remember { mutableStateOf<String?>(null) }
    var timelineFromEditor by remember { mutableStateOf(false) }
    var current by remember { mutableStateOf<com.jugnuclip.app.engine.AppProject?>(null) }
    // Auzaar (ek baar ka download) tabhi maango jab koi kaam unhe maange; download ke baad wahi kaam aage badhta hai
    var toolsAsk by remember { mutableStateOf<(() -> Unit)?>(null) }
    var afterSetup by remember { mutableStateOf<(() -> Unit)?>(null) }
    suspend fun toolsReady() = runCatching { engine.setupStatus().let { it.ready || it.ownTools } }.getOrDefault(false)
    fun needTools(then: () -> Unit) { formScope.launch { if (toolsReady()) then() else toolsAsk = then } }
    toolsAsk?.let { then ->
        AppDialog(tr("One-time download", "एक बार का डाउनलोड", "Ek baar ka download"), "⬇️", tr("Continue", "आगे बढ़ें", "Aage badho"),
            onConfirm = { toolsAsk = null; session.need { afterSetup = then; screen = Screen.Setup } }, onDismiss = { toolsAsk = null },
            message = if (isPhone) tr("This needs the voice tools (about 190 MB). Everything else in the editor works without them.", "इसके लिए आवाज़ वाले औज़ार चाहिए (क़रीब 190 MB)। Editor का बाक़ी सब इनके बिना चलता है।", "Iske liye voice tools chahiye (kareeb 190 MB). Editor ka baaki sab inke bina chalta hai.")
            else tr("This needs the video tools on this computer. They are downloaded once.", "इसके लिए इस कंप्यूटर पर वीडियो वाले औज़ार चाहिए। वे एक ही बार डाउनलोड होते हैं।", "Iske liye is computer par video tools chahiye. Wo ek hi baar download hote hain."))
    }
    /** Screen kholo; khata ya auzaar maangne wali screen se pehle wahi poochho. */
    fun open(to: Screen) {
        val show = { screen = to }
        when (to) {
            Screen.Text2Reel, Screen.BestClips, Screen.Clips -> session.need { if (isPhone) show() else needTools(show) }
            Screen.Autocut -> session.need { needTools(show) }
            Screen.MakeReel -> if (isPhone) show() else needTools(show)
            else -> show()
        }
    }
    // Computer: auzaar lage hain par unme kuchh toota hai to seedha jaanch wali screen (jahan theek karne ka tareeka likha hai).
    // Phone / tablet par nahi: kam RAM theek nahi ho sakti aur editing phir bhi chalti hai (jaanch Settings me hai).
    LaunchedEffect(engine) {
        if (!isPhone && toolsReady() && runCatching { engine.doctor().allRequiredOk() }.getOrDefault(true).not() && screen == Screen.Home) screen = Screen.Check
    }
    // Platform ke maalik ki notifications: har 5 second local server se poochho (wo cloud se live jura hai), ऐप ke andar dikhao aur sistem notification bhi bhejo.
    var notices by remember { mutableStateOf(listOf<com.jugnuclip.app.model.Notice>()) }
    LaunchedEffect(engine) {
        while (true) {
            runCatching { engine.notices() }.onSuccess { fresh ->
                if (fresh.isNotEmpty()) { notices = notices + fresh; fresh.forEach { showSystemNotification(it.title, it.body) } }
            }
            kotlinx.coroutines.delay(5_000)
        }
    }
    Column(Modifier.fillMaxSize()) {
    notices.firstOrNull()?.let { n ->
        Surface(color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(n.title, style = MaterialTheme.typography.titleSmall)
                    Text(n.body, style = MaterialTheme.typography.bodyMedium)
                }
                TextButton(onClick = { notices = notices.drop(1) }) { Text(s.noticeClose) }
            }
        }
    }
    // Bas chaar cheezein (phone par bhi yahi, "Video editor" ki jagah beech ka "+")
    val toolScreens = setOf(Screen.Tools, Screen.Text2Reel, Screen.BestClips, Screen.Autocut, Screen.SaveAudio, Screen.Editor, Screen.MakeReel)
    val settingScreens = setOf(Screen.Settings, Screen.Setup, Screen.Check, Screen.Keywords)
    val tab = when { screen in settingScreens -> Screen.Settings; screen in toolScreens && current == null -> Screen.Tools; screen == Screen.Timeline && current == null -> Screen.Timeline; else -> Screen.Home }
    val navItems = listOf(Triple(Screen.Home, "🏠", s.navHome), Triple(Screen.Timeline, "🎞", s.tl.title), Triple(Screen.Tools, "✨", smartToolsName()), Triple(Screen.Settings, "⚙️", s.navSettings))
    fun toTab(to: Screen) = RunGuard.leave { timelineFromEditor = false; if (to != Screen.Timeline) { current = null }; screen = to }
    var plusAsk by remember { mutableStateOf(false) }
    var newRequest by remember { mutableStateOf(0) }
    // System "Back": har screen ek kadam peeche (tool -> project -> home); home par pehli baar sandesh, 2 second me doosri baar ऐप band
    var exitHint by remember { mutableStateOf(false) }
    // Project me reel.json bani hai? (Text to Reel chalne ke baad hi Scene editor / Make Reel khulte hain)
    var reelReady by remember { mutableStateOf(false) }
    var needClips by remember { mutableStateOf(false) }   // reel.json hai par kisi scene me video nahi -> "Clips" kadam dikhao
    LaunchedEffect(current?.path, screen) {
        val p = current?.path.orEmpty()
        // khali timeline (0 scene) abhi reel nahi: Scene editor / Make Reel band, par Video editor khula rehta hai
        val scenes = if (p.isBlank()) null else runCatching { engine.allowFolder(p); com.jugnuclip.app.model.Reel.parse(engine.readText("$p/reel.json")).scenes }.getOrNull()
        reelReady = !scenes.isNullOrEmpty()
        needClips = reelReady && scenes.orEmpty().all { it.video.isBlank() }
    }
    if (plusAsk) DarkWindow(s.homeNew, { plusAsk = false }) {
        if (com.jugnuclip.app.timeline.MultiPick.handler != null) ActionCard("🎞", s.tl.title, s.tl.homeQuickHint, Modifier.fillMaxWidth(), strong = true) {
            plusAsk = false
            RunGuard.leave { formScope.launch { quickEdit(engine) { p -> current = null; project = p; timelineFromEditor = false; screen = Screen.Timeline } } }
        }
        ActionCard("✍️", s.navText2Reel, s.tl.homePlusText, Modifier.fillMaxWidth()) { plusAsk = false; RunGuard.leave { screen = Screen.Home; newRequest++ } }
    }
    LaunchedEffect(exitHint) { if (exitHint) { kotlinx.coroutines.delay(2000); exitHint = false } }
    val atRoot = screen == Screen.Home
    com.jugnuclip.app.ui.components.ImportLoaderHost()
    com.jugnuclip.app.ui.components.StopConfirmDialogHost()
    SystemBackHandler(enabled = !(atRoot && exitHint)) {
        when {
            screen == Screen.Home -> { exitHint = true; showToast(s.backAgain) }
            current != null && screen in setOf(Screen.Text2Reel, Screen.Editor, Screen.MakeReel, Screen.Clips, Screen.Timeline) -> RunGuard.leave { screen = Screen.Project }
            screen in settingScreens && screen != Screen.Settings -> RunGuard.leave { screen = Screen.Settings }
            screen in toolScreens && screen != Screen.Tools -> RunGuard.leave { screen = Screen.Tools }
            else -> RunGuard.leave { screen = Screen.Home }
        }
    }
    val body: @Composable () -> Unit = {
            when (screen) {
                Screen.Check -> CheckScreen(engine) { screen = Screen.Home }
                Screen.Setup -> SetupScreen(engine) { afterSetup.let { afterSetup = null; if (it != null) it() else screen = Screen.Check } }
                Screen.Keywords -> KeywordsScreen(engine)
                Screen.Home -> HomeScreen(engine, onSetup = { screen = Screen.Setup }, onQuickEdit = { p -> current = null; project = p; timelineFromEditor = false; screen = Screen.Timeline }, newRequest = newRequest) { current = it; screen = Screen.Project }
                Screen.Tools -> SmartToolsScreen { to -> open(to) }
                Screen.Project -> current?.let { p -> ProjectScreen(p, reelReady, needClips, onBack = { screen = Screen.Home }, onOpen = { to ->
                    // naya project: script ke bina bhi seedhe video editor, khali timeline ke saath
                    if (to == Screen.Timeline && !reelReady) formScope.launch { runCatching { com.jugnuclip.app.timeline.startBlank(engine, p.path) }.onSuccess { screen = to }.onFailure { showToast(it.message.orEmpty()) } }
                    else open(to)
                }) }
                Screen.Text2Reel -> Text2ReelScreen(engine, current, onBack = current?.let { { RunGuard.leave { screen = Screen.Project } } }, onRawSaved = { r -> current = current?.copy(raw = r) })
                Screen.BestClips -> BestClipsScreen(engine, null, onBack = null, onEdit = { p -> current = null; project = p; timelineFromEditor = false; screen = Screen.Timeline })   // project se alag: apna alag kaam
                Screen.Editor -> SceneEditorScreen(engine, current?.path?.takeIf { it.isNotBlank() } ?: project, onBack = current?.let { { RunGuard.leave { screen = Screen.Project } } }, onTimeline = { p -> project = p; timelineFromEditor = true; screen = Screen.Timeline })
                Screen.Timeline -> TimelineScreen(engine, current?.path?.takeIf { it.isNotBlank() } ?: project,
                    onBack = { RunGuard.leave { screen = if (timelineFromEditor) Screen.Editor else if (current != null) Screen.Project else Screen.Home } },
                    onOpenProject = if (!com.jugnuclip.app.ui.components.deskUi) null else ({ p -> RunGuard.leave { formScope.launch {
                        val known = runCatching { engine.myProjects() }.getOrDefault(emptyList()).firstOrNull { it.path.trimEnd('/') == p.trimEnd('/') }
                        current = known; project = p; timelineFromEditor = false; screen = Screen.Timeline
                    } } }),
                    onAutocut = { RunGuard.leave { open(Screen.Autocut) } }, onBestClips = { RunGuard.leave { open(Screen.BestClips) } },
                    toolsGate = { toolsReady().also { ok -> if (!ok) toolsAsk = { screen = Screen.Timeline } } })
                Screen.MakeReel -> MakeReelScreen(engine, current?.path?.takeIf { it.isNotBlank() } ?: project, onBack = current?.let { { RunGuard.leave { screen = Screen.Project } } }) { project = it; screen = Screen.Editor }
                Screen.Clips -> current?.let { p -> ClipsScreen(engine, p, onBack = { RunGuard.leave { screen = Screen.Project } }) { r -> current = current?.copy(raw = r); screen = Screen.Project } }
                Screen.Autocut -> AutocutScreen(engine, null, onBack = null)   // project se alag: apna alag kaam
                Screen.SaveAudio -> com.jugnuclip.app.ui.screens.SaveAudioScreen(engine) { screen = Screen.Tools }
                Screen.Settings -> SettingsScreen(engine, serverUrl) { screen = it }
            }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
        if (screen == Screen.Timeline) {
            body()   // editor ko poori screen (na patti, na vigyapan); wapsi uske Back se
        } else if (maxWidth < 600.dp) {
            Column(Modifier.fillMaxSize().background(Brand.Back)) {
                Box(Modifier.weight(1f).fillMaxWidth()) { body() }
                // Vigyapan (banner) ki jagah: neeche ki patti ke theek upar, har screen par
                AdSlot(AdSize.Banner, Modifier.padding(top = 4.dp, bottom = 10.dp))
                NavigationBar(containerColor = Brand.Card) {
                    navItems.forEach { (sc, icon, label) ->
                        // "Video editor" ki jagah bada "+": video chuno, seedha editor
                        if (sc == Screen.Timeline) NavigationBarItem(selected = false, onClick = { plusAsk = true }, label = { Text(s.tl.title, maxLines = 1) },
                            icon = { Box(Modifier.size(40.dp).background(Brand.Main, CircleShape), contentAlignment = Alignment.Center) { Text("+", color = Brand.OnAccent, fontSize = 26.sp, fontWeight = FontWeight.Bold) } })
                        else NavigationBarItem(selected = tab == sc, onClick = { toTab(sc) }, icon = { Text(icon) }, label = { Text(label, maxLines = 1) }, colors = NavigationBarItemDefaults.colors(selectedTextColor = Brand.Accent))
                    }
                }   // patti ne system ki patti ki jagah le li: neeche dobara nahi
            }
        } else {
            Row(Modifier.fillMaxSize()) {
                NavigationRail(containerColor = Brand.Card) {
                    Spacer(Modifier.height(8.dp))
                    navItems.forEach { (sc, icon, label) ->
                        NavigationRailItem(selected = tab == sc, onClick = { toTab(sc) }, icon = { Text(icon) }, label = { Text(label) }, colors = NavigationRailItemDefaults.colors(selectedTextColor = Brand.Accent))
                    }
                }
                Box(Modifier.weight(1f).fillMaxHeight()) { body() }
            }
        }
    }
    }
}
