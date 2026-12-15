package org.droidhubworld.videomaker

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
    var screen by remember { mutableStateOf(Screen.Check) }
    var project by remember { mutableStateOf<String?>(null) }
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
            Row(Modifier.padding(12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(n.title, style = MaterialTheme.typography.titleSmall)
                    Text(n.body, style = MaterialTheme.typography.bodyMedium)
                }
                TextButton(onClick = { notices = notices.drop(1) }) { Text(s.noticeClose) }
            }
        }
    }
    Row(Modifier.fillMaxWidth().weight(1f)) {
        NavigationRail {
            listOf(
                Triple(Screen.Home, "🏠", s.navHome), Triple(Screen.Text2Reel, "✍️", s.navText2Reel),
                Triple(Screen.BestClips, "⭐", s.navBestClips), Triple(Screen.Editor, "🎞", s.navEditor), Triple(Screen.MakeReel, "🎬", s.navRender),
                Triple(Screen.Autocut, "✂️", s.navAutocut), Triple(Screen.Keywords, "🔑", s.navKeywords), Triple(Screen.Check, "🩺", s.navCheck),
                Triple(Screen.Setup, "⬇️", s.navSetup), Triple(Screen.Settings, "⚙️", s.navSettings),
            ).forEach { (sc, icon, label) ->
                NavigationRailItem(selected = screen == sc, onClick = { screen = sc }, enabled = !locked || sc == Screen.Setup, icon = { Text(icon) }, label = { Text(label) })
            }
        }
        Box(Modifier.weight(1f).fillMaxHeight()) {
            when (screen) {
                Screen.Check -> CheckScreen(engine, autoContinue = firstCheck) { firstCheck = false; screen = Screen.Home }
                Screen.Setup -> SetupScreen(engine) { screen = Screen.Check }
                Screen.Keywords -> KeywordsScreen(engine)
                Screen.Home -> HomeScreen(engine, onSetup = { screen = Screen.Setup }) { current = it; screen = Screen.Project }
                Screen.Project -> current?.let { p -> ProjectScreen(p, onBack = { screen = Screen.Home }, onOpen = { screen = it }) }
                Screen.Text2Reel -> Text2ReelScreen(engine, current, onBack = current?.let { { screen = Screen.Project } })
                Screen.BestClips -> BestClipsScreen(engine, onBack = current?.let { { screen = Screen.Project } })
                Screen.Editor -> SceneEditorScreen(engine, project, onBack = current?.let { { screen = Screen.Project } })
                Screen.MakeReel -> MakeReelScreen(engine, project, onBack = current?.let { { screen = Screen.Project } }) { project = it; screen = Screen.Editor }
                Screen.Autocut -> AutocutScreen(engine, onBack = current?.let { { screen = Screen.Project } })
                Screen.Settings -> SettingsScreen(engine, serverUrl)
            }
        }
    }
    }
}
