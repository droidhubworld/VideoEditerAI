package org.droidhubworld.videomaker

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.droidhubworld.videomaker.engine.Engine
import org.droidhubworld.videomaker.engine.HttpEngine
import org.droidhubworld.videomaker.i18n.*
import org.droidhubworld.videomaker.ui.components.*
import org.droidhubworld.videomaker.ui.screens.*
import org.droidhubworld.videomaker.ui.state.*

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
        FormMemory.map["app.lang"]?.let { language.lang = org.droidhubworld.videomaker.i18n.Lang.fromTag(it) }
        snapshotFlow { language.lang }.collect { if (FormMemory.map["app.lang"] != it.tag) { FormMemory.map["app.lang"] = it.tag; FormMemory.requestSave() } }
    }
    ProvideStrings(language) {
        MaterialTheme(colorScheme = lightColorScheme(primary = Brand.Violet, secondary = Brand.Magenta, tertiary = Brand.Orange, primaryContainer = androidx.compose.ui.graphics.Color(0xFFEFEAFF), onPrimaryContainer = Brand.Ink, surface = androidx.compose.ui.graphics.Color.White)) {
            Surface(Modifier.fillMaxSize()) { AppGate(engine, serverUrl) }
        }
    }
}

/** Pehle login: login nahi to poori screen ka LoginScreen, login ke baad asli ऐप. Logout par wapas yahin. */
@Composable
private fun AppGate(engine: Engine, serverUrl: String) {
    val session = remember(engine) { SessionState() }
    LaunchedEffect(engine) { session.loggedIn = runCatching { engine.settings().apiKeySet }.getOrDefault(false) }
    CompositionLocalProvider(LocalSession provides session) {
        when (session.loggedIn) {
            null -> Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) { CircularProgressIndicator() }
            false -> LoginScreen(engine) { session.loggedIn = true }
            true -> AppContent(engine, serverUrl)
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
    // Plan jaanch: free ho to vigyapan; login ke baad aur har 10 minute me dobara (kharidne par apne aap hat jayen)
    LaunchedEffect(engine, session.loggedIn) {
        if (session.loggedIn != true) { session.adsOn = false; return@LaunchedEffect }
        while (true) { val free = runCatching { engine.plan() }.getOrDefault("free") == "free"
            val ad = runCatching { engine.adConfig() }.getOrDefault(org.droidhubworld.videomaker.engine.AdConfig())
            session.adsOn = free && ad.enabled
            org.droidhubworld.videomaker.ui.components.ImportLoader.adsOn = session.adsOn
            org.droidhubworld.videomaker.ui.components.ImportLoader.waitSec = ad.waitSec
            kotlinx.coroutines.delay(600_000) }
    }
    LaunchedEffect(engine) { runCatching { FormMemory.attach(engine, formScope) }; formsReady = true }
    if (!formsReady) return
    var screen by remember { mutableStateOf(Screen.Check) }
    var project by remember { mutableStateOf<String?>(null) }
    var timelineFromEditor by remember { mutableStateOf(false) }
    var current by remember { mutableStateOf<org.droidhubworld.videomaker.engine.AppProject?>(null) }
    var firstCheck by remember { mutableStateOf(true) }
    // Setup (Tools download) khula hai aur Tools poore nahi: tab tak koi dusri screen nahi khul sakti
    var toolsReady by remember { mutableStateOf(true) }
    LaunchedEffect(screen) { if (screen == Screen.Setup) toolsReady = runCatching { engine.setupStatus().ready }.getOrDefault(false) }
    val locked = screen == Screen.Setup && !toolsReady
    // Tools abhi nahi lage (kisi naye Mac par) to seedha Setup
    LaunchedEffect(engine) {
        runCatching { engine.setupStatus() }.onSuccess { if (!it.ready && !it.ownTools) screen = Screen.Setup }
    }
    // Platform ke maalik ki notifications: har 5 second local server se poochho (wo cloud se live jura hai), ऐप ke andar dikhao aur sistem notification bhi bhejo.
    var notices by remember { mutableStateOf(listOf<org.droidhubworld.videomaker.model.Notice>()) }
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
            Row(Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(n.title, style = MaterialTheme.typography.titleSmall)
                    Text(n.body, style = MaterialTheme.typography.bodyMedium)
                }
                TextButton(onClick = { notices = notices.drop(1) }) { Text(s.noticeClose) }
            }
        }
    }
    val navItems = listOf(
        Triple(Screen.Home, "🏠", s.navHome), Triple(Screen.Text2Reel, "✍️", s.navText2Reel),
        Triple(Screen.BestClips, "⭐", s.navBestClips), Triple(Screen.Editor, "🎞", s.navEditor),
        Triple(Screen.MakeReel, "🎬", s.navRender),
        Triple(Screen.Autocut, "✂️", s.navAutocut), Triple(Screen.Keywords, "🔑", s.navKeywords), Triple(Screen.Check, "🩺", s.navCheck),
        Triple(Screen.Setup, "⬇️", s.navSetup), Triple(Screen.Settings, "⚙️", s.navSettings),
        // nayi screen sabse neeche (sirf desktop): purani screens aur unka kram waisa hi
        *(if (org.droidhubworld.videomaker.ui.components.isPhone) emptyArray() else arrayOf(Triple(Screen.Timeline, "🎚", s.tl.title))),
    )
    // Neeche ki patti me sirf Home; baaki sab "More" me (pehle project se alag wale औज़ार Autocut, Best Clips)
    val standaloneScreens = listOf(Screen.Autocut, Screen.BestClips)
    val bottomScreens = listOf(Screen.Home)
    val moreScreens = standaloneScreens + navItems.map { it.first }.filter { it !in bottomScreens && it !in standaloneScreens }
    var more by remember { mutableStateOf(false) }
    // System "Back": har screen ek kadam peeche (tool -> project -> home); home par pehli baar sandesh, 2 second me doosri baar ऐप band
    var exitHint by remember { mutableStateOf(false) }
    // Project me reel.json bani hai? (Text to Reel chalne ke baad hi Scene editor / Make Reel khulte hain)
    var reelReady by remember { mutableStateOf(false) }
    var needClips by remember { mutableStateOf(false) }   // reel.json hai par kisi scene me video nahi -> "Clips" kadam dikhao
    LaunchedEffect(current?.path, screen) {
        val p = current?.path.orEmpty()
        reelReady = p.isNotBlank() && runCatching { engine.allowFolder(p); engine.listFiles(p).items.any { it.name == "reel.json" } }.getOrDefault(false)
        needClips = reelReady && runCatching { org.droidhubworld.videomaker.model.Reel.parse(engine.readText("$p/reel.json")).scenes.all { sc -> sc.video.isBlank() } }.getOrDefault(false)
    }
    LaunchedEffect(exitHint) { if (exitHint) { kotlinx.coroutines.delay(2000); exitHint = false } }
    val atRoot = !more && (screen == Screen.Home || locked)
    org.droidhubworld.videomaker.ui.components.ImportLoaderHost()
    org.droidhubworld.videomaker.ui.components.StopConfirmDialogHost()
    SystemBackHandler(enabled = !(atRoot && exitHint)) {
        when {
            more -> more = false
            screen == Screen.Home || locked -> { exitHint = true; showToast(s.backAgain) }
            current != null && screen in setOf(Screen.Text2Reel, Screen.Editor, Screen.MakeReel, Screen.Clips, Screen.Timeline) -> org.droidhubworld.videomaker.ui.state.RunGuard.leave { screen = Screen.Project }
            else -> org.droidhubworld.videomaker.ui.state.RunGuard.leave { screen = Screen.Home }
        }
    }
    val body: @Composable () -> Unit = {
            when (screen) {
                Screen.Check -> CheckScreen(engine, autoContinue = firstCheck) { firstCheck = false; screen = Screen.Home }
                Screen.Setup -> SetupScreen(engine) { screen = Screen.Check }
                Screen.Keywords -> KeywordsScreen(engine)
                Screen.Home -> HomeScreen(engine, onSetup = { screen = Screen.Setup }) { current = it; screen = Screen.Project }
                Screen.Project -> current?.let { p -> ProjectScreen(p, reelReady, needClips, onBack = { screen = Screen.Home }, onOpen = { screen = it }) }
                Screen.Text2Reel -> Text2ReelScreen(engine, current, onBack = current?.let { { org.droidhubworld.videomaker.ui.state.RunGuard.leave { screen = Screen.Project } } }, onRawSaved = { r -> current = current?.copy(raw = r) })
                Screen.BestClips -> BestClipsScreen(engine, null, onBack = null)   // project se alag: apna alag kaam
                Screen.Editor -> SceneEditorScreen(engine, current?.path?.takeIf { it.isNotBlank() } ?: project, onBack = current?.let { { org.droidhubworld.videomaker.ui.state.RunGuard.leave { screen = Screen.Project } } }, onTimeline = if (org.droidhubworld.videomaker.ui.components.isPhone) null else { p -> project = p; timelineFromEditor = true; screen = Screen.Timeline })
                Screen.Timeline -> TimelineScreen(engine, current?.path?.takeIf { it.isNotBlank() } ?: project,
                    onBack = { org.droidhubworld.videomaker.ui.state.RunGuard.leave { screen = if (timelineFromEditor) Screen.Editor else if (current != null) Screen.Project else Screen.Home } })
                Screen.MakeReel -> MakeReelScreen(engine, current?.path?.takeIf { it.isNotBlank() } ?: project, onBack = current?.let { { org.droidhubworld.videomaker.ui.state.RunGuard.leave { screen = Screen.Project } } }) { project = it; screen = Screen.Editor }
                Screen.Clips -> current?.let { p -> ClipsScreen(engine, p, onBack = { org.droidhubworld.videomaker.ui.state.RunGuard.leave { screen = Screen.Project } }) { r -> current = current?.copy(raw = r); screen = Screen.Project } }
                Screen.Autocut -> AutocutScreen(engine, null, onBack = null)   // project se alag: apna alag kaam
                Screen.Settings -> SettingsScreen(engine, serverUrl)
            }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
        if (maxWidth < 600.dp) {
            // Phone: bagal ki patti aur upar ka toolbar/drawer abhi chhupe hain; sirf neeche ki patti
            run {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        if (more) MoreScreen(moreScreens.mapNotNull { m -> navItems.firstOrNull { it.first == m } }, standaloneScreens, s.moreStandalone, s.moreOthers, s.navMore, s.logoutBtn, onLogout = { formScope.launch { runCatching { engine.saveSettings(apiKey = "") }; session.loggedIn = false } }) { sc -> if (!locked || sc == Screen.Setup) { screen = sc; more = false } } else body()
                    }
                    // Vigyapan (banner) ki jagah: neeche ki patti ke theek upar, har screen par
                    AdSlot(AdSize.Banner, Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    // Neeche ki patti: 4 mukhya + "Aur" (baaki screen ki list)
                    NavigationBar {
                        navItems.filter { it.first in bottomScreens }.forEach { (sc, icon, label) ->
                            NavigationBarItem(selected = !more && screen == sc, onClick = { if (!locked || sc == Screen.Setup) org.droidhubworld.videomaker.ui.state.RunGuard.leave { screen = sc; more = false } }, enabled = !locked || sc == Screen.Setup, icon = { Text(icon) }, label = { Text(label, maxLines = 1) })
                        }
                        NavigationBarItem(selected = more || screen in moreScreens, onClick = { org.droidhubworld.videomaker.ui.state.RunGuard.leave { more = true } }, icon = { Text("⋯") }, label = { Text(s.navMore, maxLines = 1) })
                    }   // patti ne status bar ki jagah le li: neeche dobara nahi
                }
            }
        } else if (screen == Screen.Timeline) {
            body()   // editor ko poori khidki (bagal ki patti nahi); wapsi uske Back se
        } else {
            Row(Modifier.fillMaxSize()) {
                NavigationRail {
                    navItems.forEach { (sc, icon, label) ->
                        NavigationRailItem(selected = screen == sc, onClick = { org.droidhubworld.videomaker.ui.state.RunGuard.leave { timelineFromEditor = false; screen = sc } }, enabled = !locked || sc == Screen.Setup, icon = { Text(icon) }, label = { Text(label) })
                    }
                }
                Box(Modifier.weight(1f).fillMaxHeight()) { body() }
            }
        }
    }
    }
}

/** Phone ki "Aur" screen: neeche ki patti me na aane wali screens ki badi list. */
@Composable
private fun MoreScreen(items: List<Triple<Screen, String, String>>, standalone: List<Screen>, standaloneTitle: String, othersTitle: String, title: String, logoutLabel: String, onLogout: () -> Unit, onPick: (Screen) -> Unit) {
    FancyBackground {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.statusBars).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            items.forEachIndexed { i, (sc, icon, label) ->
            if (i == 0) Text(standaloneTitle, style = MaterialTheme.typography.labelLarge, color = androidx.compose.ui.graphics.Color(0xFF6B6490))
            if (i == standalone.size) Text(othersTitle, style = MaterialTheme.typography.labelLarge, color = androidx.compose.ui.graphics.Color(0xFF6B6490), modifier = Modifier.padding(top = 6.dp))
                Surface(onClick = { onPick(sc) }, shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp), color = androidx.compose.ui.graphics.Color.White, shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                    Text("$icon  $label", Modifier.padding(18.dp), style = MaterialTheme.typography.titleMedium)
                }
            }
            OutlinedButton(onClick = onLogout, Modifier.fillMaxWidth()) { Text("🚪  $logoutLabel") }
        }
    }
}
