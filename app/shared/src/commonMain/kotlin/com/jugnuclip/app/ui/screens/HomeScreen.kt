package com.jugnuclip.app.ui.screens

import com.jugnuclip.app.ui.components.OutlinedTextField
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.jugnuclip.app.engine.AppProject
import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.engine.EngineException
import com.jugnuclip.app.model.Reel
import com.jugnuclip.app.timeline.toTimeline
import com.jugnuclip.app.timeline.toReel
import com.jugnuclip.app.i18n.LocalStrings
import com.jugnuclip.app.ui.components.AppDialog
import com.jugnuclip.app.ui.components.Brand
import com.jugnuclip.app.ui.components.PathField
import com.jugnuclip.app.ui.components.DialogTone
import com.jugnuclip.app.ui.components.FancyBackground

/** Ek baar ऐप khulne par chuna gaya; ऐप dobara khulne par naya (screens badalne par wahi rehta hai). */
private val launchPick = kotlin.random.Random.nextInt(0, 1_000_000)

private const val CARD_W = 210
private val CARD_H = if (com.jugnuclip.app.ui.components.isPhone) 180 else 250   // phone par kam unchai

/** Har project ke liye alag rang (naam/id se tay, hamesha wahi) aur alag sajaavat (gole, patti, bindi). */
private val Palettes = listOf(
    listOf(Color(0xFF6D3DF0), Color(0xFFD6409F)), listOf(Color(0xFF34C8F5), Color(0xFF6D3DF0)), listOf(Color(0xFFFFC83D), Color(0xFFFF6A3D)),
    listOf(Color(0xFF1FC8A4), Color(0xFF2F7BF0)), listOf(Color(0xFFFF5E8A), Color(0xFFFF9A3D)), listOf(Color(0xFF8E54E9), Color(0xFF4776E6)),
)
private val Emojis = listOf("🎬", "✨", "🌄", "🎞️", "🔥", "🌟", "🎵", "🏛️")

@Composable
fun HomeScreen(engine: Engine, onSetup: () -> Unit, onQuickEdit: (String) -> Unit = {}, onTool: (Screen) -> Unit = {}, newRequest: Int = 0, onOpenProject: (AppProject) -> Unit) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    var projects by remember { mutableStateOf<List<AppProject>?>(null) }
    var asking by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<AppProject?>(null) }
    var quickBusy by remember { mutableStateOf(false) }
    LaunchedEffect(newRequest) { if (newRequest > 0) asking = true }   // nav ke "+" popup se "Text to Reel"
    fun reload() { scope.launch { projects = runCatching { engine.myProjects() }.getOrDefault(emptyList()) } }
    var toolsMissing by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { reload(); toolsMissing = runCatching { engine.setupStatus().let { !it.ready && !it.ownTools } }.getOrDefault(false) }

    val phone = com.jugnuclip.app.ui.components.isPhone
    if (phone) FancyBackground {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("${s.homeHello} 👋", style = TextStyle(brush = Brand.Main, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold))
            if (toolsMissing) Surface(shape = RoundedCornerShape(18.dp), color = Color(0xFFFFF4DB), border = androidx.compose.foundation.BorderStroke(1.5.dp, Brand.Amber)) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("⚠️ " + s.homeSetupWarn, Modifier.weight(1f, fill = false), color = Brand.Ink, style = MaterialTheme.typography.bodyMedium)
                    com.jugnuclip.app.ui.components.Btn3D(s.homeSetupBtn, onSetup, tone = com.jugnuclip.app.ui.components.BtnTone.Accent, small = true)
                }
            }
            HeroCard(s.homeNew, s.homePunches[launchPick % s.homePunches.size]) { asking = true }
            Text(s.homeYour, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Brand.Ink)
            if (projects?.isEmpty() == true) Text(s.homeEmpty, color = Brand.Muted, style = MaterialTheme.typography.bodyMedium)
            else Slider3D(projects, onNew = null, onQuick = null, onOpen = onOpenProject, onDelete = { deleting = it })
            Text(s.tl.homeCreateWith, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Brand.Ink)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ToolTile("✍️", s.navText2Reel, listOf(Brand.Violet, Brand.Magenta), Modifier.weight(1f)) { asking = true }
                ToolTile("🎞", s.tl.homeQuick, listOf(Brand.Cyan, Brand.Violet), Modifier.weight(1f)) { if (!quickBusy) { quickBusy = true; scope.launch { quickEdit(engine, onQuickEdit); quickBusy = false; reload() } } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ToolTile("⭐", s.navBestClips, listOf(Brand.Orange, Brand.Magenta), Modifier.weight(1f)) { onTool(Screen.BestClips) }
                ToolTile("✂️", s.navAutocut, listOf(Brand.Amber, Brand.Orange), Modifier.weight(1f)) { onTool(Screen.Autocut) }
            }
            Spacer(Modifier.height(8.dp))
        }
    } else
    FancyBackground {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = if (com.jugnuclip.app.ui.components.isPhone) 16.dp else 28.dp, vertical = 28.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                "${s.homeHello} 👋", fontSize = 38.sp, fontWeight = FontWeight.ExtraBold,
                style = TextStyle(brush = Brand.Main, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold),
            )
            Text(s.homePunches[launchPick % s.homePunches.size], style = MaterialTheme.typography.titleMedium, color = Brand.Muted)
            if (toolsMissing) {
                Spacer(Modifier.height(10.dp))
                Surface(shape = RoundedCornerShape(18.dp), color = Color(0xFFFFF4DB), border = androidx.compose.foundation.BorderStroke(1.5.dp, Brand.Amber)) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("⚠️ " + s.homeSetupWarn, Modifier.weight(1f, fill = false), color = Brand.Ink, style = MaterialTheme.typography.bodyMedium)
                        com.jugnuclip.app.ui.components.Btn3D(s.homeSetupBtn, onSetup, tone = com.jugnuclip.app.ui.components.BtnTone.Accent, small = true)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(s.homeYour, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Brand.Ink)
            Slider3D(projects, onNew = { asking = true }, onQuick = null, onOpen = onOpenProject, onDelete = { deleting = it })
            if (projects?.isEmpty() == true) Text(s.homeEmpty, color = Brand.Muted, style = MaterialTheme.typography.bodyMedium)
        }
    }

    if (asking) NewProjectDialog(engine, onClose = { asking = false }, onCreated = { asking = false; reload(); onOpenProject(it) })
    deleting?.let { p ->
        var busy by remember { mutableStateOf(false) }
        var info by remember(p.id) { mutableStateOf<com.jugnuclip.app.engine.CleanupInfo?>(null) }
        var clean by remember(p.id) { mutableStateOf(true) }
        LaunchedEffect(p.id) { info = runCatching { engine.projectCleanup(p.id) }.getOrNull() }
        AppDialog(
            title = s.projDelTitle, icon = "🗑️", message = s.projDelText, confirmText = s.projDelete, cancelText = s.cancel, tone = DialogTone.Danger, busy = busy,
            onConfirm = { busy = true; scope.launch { runCatching { engine.deleteProject(p.id, clean && (info?.count ?: 0) > 0) }; deleting = null; reload() } },
            onDismiss = { deleting = null },
        ) {
            Text(p.name, fontWeight = FontWeight.Bold, color = Brand.Ink)
            info?.let { i ->
                if (i.count > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Switch(clean, { clean = it })
                        Text("${s.projCleanup}: ${i.count} (${mb(i.bytes)}) ${s.projCleanupWill}", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    }
                } else Text(s.projCleanupNone, style = MaterialTheme.typography.bodySmall, color = Brand.Muted)
                Text(if (i.keeps.isEmpty()) s.projKeepsNone else "${s.projKeeps}: " + i.keeps.joinToString(", "), style = MaterialTheme.typography.bodySmall, color = Brand.Muted)
            }
        }
    }
}

/** "Naya project" 3D card sabse pehle, phir purane projects; sab ek side-slide (aage/peeche tir ya mouse wheel/ungli se). */
@Composable
private fun Slider3D(projects: List<AppProject>?, onNew: (() -> Unit)?, onQuick: (() -> Unit)?, onOpen: (AppProject) -> Unit, onDelete: (AppProject) -> Unit) {
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val list = projects.orEmpty()
    Box(Modifier.fillMaxWidth().height((CARD_H + 40).dp)) {
        LazyRow(state = state, horizontalArrangement = Arrangement.spacedBy(22.dp), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 20.dp), modifier = Modifier.fillMaxSize()) {
            if (onNew != null) item(key = "new") { NewCard(onNew) }
            itemsIndexed(list, key = { _, p -> p.id }) { i, p -> ProjectCard(p, i, onOpen = { onOpen(p) }, onDelete = { onDelete(p) }) }
        }
        if (list.size >= 2) {
            ArrowButton("‹", Modifier.align(Alignment.CenterStart)) { scope.launch { state.animateScrollToItem((state.firstVisibleItemIndex - 1).coerceAtLeast(0)) } }
            ArrowButton("›", Modifier.align(Alignment.CenterEnd)) { scope.launch { state.animateScrollToItem(state.firstVisibleItemIndex + 1) } }
        }
    }
}

@Composable
private fun ArrowButton(label: String, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier.size(44.dp).shadow(8.dp, CircleShape), shape = CircleShape, color = Color.White) {
        Box(contentAlignment = Alignment.Center) { Text(label, fontSize = 26.sp, fontWeight = FontWeight.Black, color = Brand.Violet) }
    }
}

/** 3D jhukav: mouse upar aaye to seedha hokar ubharta hai, dabane par thoda chhota. */
@Composable
private fun tiltedCard(tilt: Float, src: MutableInteractionSource): Modifier {
    val hovered by src.collectIsHoveredAsState(); val pressed by src.collectIsPressedAsState()
    val ry by animateFloatAsState(if (hovered) 0f else tilt, spring(0.7f, Spring.StiffnessLow), label = "ry")
    val lift by animateFloatAsState(if (pressed) 0f else if (hovered) -10f else 0f, spring(0.7f, Spring.StiffnessMedium), label = "lift")
    val sc by animateFloatAsState(if (pressed) 0.97f else 1f, spring(0.6f, Spring.StiffnessMedium), label = "sc")
    return Modifier.graphicsLayer { rotationY = ry; rotationX = if (hovered) 0f else 4f; translationY = lift; scaleX = sc; scaleY = sc; cameraDistance = 16f * density }
}

/** Text-to-Reel ke bina: video chuno, project apne aap bane, seedha editor. Kuchh na chuna to project hata do. */
internal suspend fun quickEdit(engine: Engine, open: (String) -> Unit) {
    var project: AppProject? = null
    for (n in 1..99) {
        val r = runCatching { engine.createProject("Video $n", "Video $n") }
        if (r.isSuccess) { project = r.getOrNull(); break }
        if ((r.exceptionOrNull() as? EngineException)?.code != "nameTaken") return
    }
    val p = project ?: return
    val chosen = runCatching { com.jugnuclip.app.timeline.MultiPick.handler?.invoke(com.jugnuclip.app.timeline.mediaFolder(p.path), false) }.getOrNull().orEmpty()
    if (chosen.isEmpty()) { runCatching { engine.deleteProject(p.id, false) }; return }
    val reel = Reel().toTimeline().copy(clips = com.jugnuclip.app.timeline.importClips(engine, chosen)).toReel()
    engine.writeText("${p.path}/reel.json", reel.toJson())
    open(p.path)
}

/** Phone Home ka bada upari card: naya project (text se reel). */
@Composable
private fun HeroCard(title: String, hint: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Box(Modifier.fillMaxWidth().height(170.dp).shadow(14.dp, shape, ambientColor = Brand.Magenta, spotColor = Brand.Violet).clip3(shape)
        .background(Brush.linearGradient(listOf(Brand.Violet, Brand.Magenta, Brand.Orange))).clickable(onClick = onClick)) {
        Cardgloss(Brand.Cyan)
        Text("🎬", Modifier.align(Alignment.TopEnd).padding(18.dp), fontSize = 54.sp)
        Column(Modifier.align(Alignment.BottomStart).padding(20.dp).fillMaxWidth(0.72f)) {
            Text(title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            Text(hint, color = Color.White.copy(alpha = 0.88f), style = MaterialTheme.typography.bodyMedium, maxLines = 2)
        }
        Box(Modifier.align(Alignment.BottomEnd).padding(18.dp).size(52.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
            Text("→", fontSize = 26.sp, fontWeight = FontWeight.Black, color = Brand.Violet)
        }
    }
}

@Composable
private fun ToolTile(icon: String, label: String, colors: List<Color>, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(modifier.height(76.dp).shadow(6.dp, shape).clip3(shape).background(Brush.linearGradient(colors)).clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(icon, fontSize = 26.sp)
        Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 2)
    }
}

@Composable
private fun NewCard(onClick: () -> Unit) {
    val s = LocalStrings.current
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(28.dp)
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(1f, 1.07f, infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p")
    Box(
        Modifier.size(CARD_W.dp, CARD_H.dp).then(tiltedCard(10f, src)).shadow(20.dp, shape, ambientColor = Brand.Magenta, spotColor = Brand.Violet)
            .clip3(shape).background(Brush.linearGradient(listOf(Brand.Violet, Brand.Magenta, Brand.Orange)))
            .hoverable(src).clickable(interactionSource = src, indication = null, onClick = onClick),
    ) {
        Cardgloss(Brand.Cyan)
        Column(Modifier.fillMaxSize().padding(if (com.jugnuclip.app.ui.components.isPhone) 16.dp else 22.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Box(Modifier.graphicsLayer { scaleX = pulse; scaleY = pulse }.size(if (com.jugnuclip.app.ui.components.isPhone) 56.dp else 72.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                Text("+", fontSize = 44.sp, fontWeight = FontWeight.Black, color = Brand.Violet)
            }
            Column {
                Text(s.homeNew, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text(s.homeNewHint + " →", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun ProjectCard(p: AppProject, index: Int, onOpen: () -> Unit, onDelete: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val h = (p.id.hashCode() and 0x7fffffff)
    val pal = Palettes[h % Palettes.size]; val emoji = Emojis[(h / 7) % Emojis.size]; val style = (h / 13) % 3
    val shape = RoundedCornerShape(28.dp)
    val hovered by src.collectIsHoveredAsState()
    Box(
        Modifier.size(CARD_W.dp, CARD_H.dp).then(tiltedCard(if (index % 2 == 0) -9f else 9f, src)).shadow(18.dp, shape, ambientColor = pal[0], spotColor = pal[1])
            .clip3(shape).background(Brush.linearGradient(pal)).hoverable(src).clickable(interactionSource = src, indication = null, onClick = onOpen),
    ) {
        // sajaavat: har card ka apna style
        Canvas3(style, pal)
        Cardgloss(Color.White)
        Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Box(Modifier.size(64.dp).background(Color.White.copy(alpha = 0.25f), RoundedCornerShape(20.dp)), contentAlignment = Alignment.Center) { Text(emoji, fontSize = 32.sp) }
            Column {
                Text(p.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Text(dateText(p.updatedAt), color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
            }
        }
        // hatane ka chhota gola button (mouse upar aane par saaf dikhta hai)
        Surface(
            onClick = onDelete, modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).size(34.dp), shape = CircleShape, color = Color.White.copy(alpha = if (hovered) 0.95f else 0.4f),
        ) { Box(contentAlignment = Alignment.Center) { Text("✕", color = if (hovered) Color(0xFFE5384F) else Color.White, fontWeight = FontWeight.Black) } }
    }
}

private fun Modifier.clip3(shape: androidx.compose.ui.graphics.Shape) = this.then(Modifier.graphicsLayer { clip = true; this.shape = shape })

/** Upar-baayen ki chamak (kaanch jaisi). */
@Composable
private fun Cardgloss(tint: Color) {
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(0f to Color.White.copy(alpha = 0.30f), 0.45f to Color.Transparent, start = Offset.Zero, end = Offset(600f, 800f))))
    Box(Modifier.offset(110.dp, (-60).dp).size(180.dp).background(Brush.radialGradient(listOf(tint.copy(alpha = 0.35f), Color.Transparent)), CircleShape))
}

/** 3 tarah ki sajaavat: 0 = bade gole, 1 = tirchhi pattiyan, 2 = bindiyan. */
@Composable
private fun Canvas3(style: Int, pal: List<Color>) {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width; val h = size.height
        when (style) {
            0 -> { drawCircle(Color.White.copy(alpha = 0.14f), w * 0.55f, Offset(w * 0.95f, h * 0.18f)); drawCircle(Color.White.copy(alpha = 0.10f), w * 0.4f, Offset(w * 0.1f, h * 0.62f)) }
            1 -> for (i in 0..5) drawLine(Color.White.copy(alpha = 0.13f), Offset(-20f + i * w * 0.3f, h), Offset(w * 0.55f + i * w * 0.3f, 0f), strokeWidth = 18f)
            else -> for (r in 0..6) for (c in 0..5) drawCircle(Color.White.copy(alpha = 0.16f), 3.5f, Offset(w * 0.1f + c * w * 0.17f, h * 0.08f + r * h * 0.14f))
        }
    }
}

@Composable
private fun NewProjectDialog(engine: Engine, onClose: () -> Unit, onCreated: (AppProject) -> Unit) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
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
        title = s.projNameTitle, icon = "🎬", confirmText = s.projCreate, cancelText = s.cancel, confirmEnabled = name.isNotBlank() && (path.isNotBlank() || phone), busy = busy,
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
        err?.let { Text(it, color = Color(0xFFB3261E), style = MaterialTheme.typography.bodySmall) }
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

private fun mb(bytes: Long): String = if (bytes >= 1_000_000_000) "${(bytes / 100_000_000) / 10.0} GB" else "${bytes / 1_000_000} MB"
