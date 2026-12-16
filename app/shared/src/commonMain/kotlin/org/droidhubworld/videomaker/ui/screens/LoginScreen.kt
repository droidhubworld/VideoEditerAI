package org.droidhubworld.videomaker.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.droidhubworld.videomaker.engine.Engine
import org.droidhubworld.videomaker.i18n.Lang
import org.droidhubworld.videomaker.i18n.LocalLanguage
import org.droidhubworld.videomaker.i18n.LocalStrings

// Login ka apna rangeen "3D" roop: theme se alag, taaki har jagah (mobile/desktop) ek jaisa dikhe.
private val Indigo = Color(0xFF1B1464)
private val Violet = Color(0xFF5B2A9E)
private val Magenta = Color(0xFFD1307A)
private val Orange = Color(0xFFFF8A3D)
private val Amber = Color(0xFFFFC145)
private val Cyan = Color(0xFF29D3F0)
private val Pink = Color(0xFFFF5FA2)
private val Ink = Color(0xFF1E1B3A)
private val Mint = Color(0xFF2BD49A)

/**
 * Pehli baar (ya logout ke baad) poori screen ka login: rangeen gradient, tirchhe ghoomte 3D logo, tairte glossy tiles,
 * moti "ubhri hui" button. Mobile aur desktop dono par ek hi: chhoti screen par poori chaudai, badi par beech me card.
 * Password sirf cloud tak jaata hai; chaabi device me chhupi rehti hai.
 */
@Composable
fun LoginScreen(engine: Engine, onLoggedIn: () -> Unit) {
    val s = LocalStrings.current
    val language = LocalLanguage.current
    val scope = rememberCoroutineScope()
    val uri = LocalUriHandler.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPw by remember { mutableStateOf(false) }
    var url by remember { mutableStateOf("") }
    var fixed by remember { mutableStateOf(true) } // cloud ka pata ऐप me bandha ho to field dikhta hi nahi
    var msg by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { runCatching { engine.settings() }.onSuccess { url = it.cloudUrl; fixed = it.cloudUrlFixed } }

    val canSubmit = !busy && email.isNotBlank() && password.isNotEmpty()
    fun submit() {
        if (!canSubmit) return
        if (url.isBlank()) { msg = s.loginNeedServer; return }
        busy = true; msg = null
        scope.launch {
            if (!fixed) runCatching { engine.saveSettings(cloudUrl = url.trim()) }
            val r = runCatching { engine.loginForKey(email.trim(), password) }.getOrElse { it.message ?: s.errGeneric }
            busy = false
            when (r) {
                null -> { password = ""; onLoggedIn() }
                "badLogin" -> msg = s.loginBad
                "keyRevoked" -> msg = s.loginRevoked
                "tooMany" -> msg = s.loginTooMany
                else -> msg = r
            }
        }
    }
    fun open(path: String) { if (url.isNotBlank()) runCatching { uri.openUri(url.trim().trimEnd('/') + path) } }

    // Dheemi, hamesha chalti hilti-dulti gati (blobs, tiles, logo)
    val t = rememberInfiniteTransition(label = "login")
    val a by t.animateFloat(0f, 1f, infiniteRepeatable(tween(5200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "a")
    val b by t.animateFloat(0f, 1f, infiniteRepeatable(tween(6800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b")

    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Indigo, Violet, Magenta, Orange)))) {
        val wide = maxWidth >= 720.dp

        // Chamakdar gole dhabbe (peeche ki gehrai)
        Blob(Cyan, 360.dp, x = (-90).dp + 40.dp * a, y = (-70).dp + 30.dp * b, alignment = Alignment.TopStart)
        Blob(Pink, 420.dp, x = 70.dp - 50.dp * b, y = 60.dp - 30.dp * a, alignment = Alignment.BottomEnd)
        Blob(Amber, 260.dp, x = 40.dp * a, y = (-40).dp * b, alignment = Alignment.CenterEnd, alpha = 0.55f)

        // Tairte 3D tiles: sirf badi screen par
        if (wide) {
            FloatTile("🎬", Cyan, Violet, 78.dp, a, -14f, Modifier.align(Alignment.CenterStart).offset(x = 90.dp, y = (-120).dp + 26.dp * a))
            FloatTile("✂️", Pink, Magenta, 64.dp, b, 12f, Modifier.align(Alignment.CenterStart).offset(x = 210.dp, y = 150.dp - 22.dp * b))
            FloatTile("⭐", Amber, Orange, 72.dp, b, 10f, Modifier.align(Alignment.CenterEnd).offset(x = (-100).dp, y = (-130).dp + 24.dp * b))
            FloatTile("🎵", Mint, Cyan, 62.dp, a, -12f, Modifier.align(Alignment.CenterEnd).offset(x = (-230).dp, y = 160.dp - 24.dp * a))
        }

        // Bhasha badalne ke chhote goli goliyan (upar daayen)
        Row(Modifier.align(Alignment.TopEnd).windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Lang.entries.forEach { l ->
                val on = language.lang == l
                Surface(
                    onClick = { language.lang = l }, shape = CircleShape,
                    color = if (on) Color.White else Color.White.copy(alpha = 0.18f), contentColor = if (on) Violet else Color.White,
                    shadowElevation = if (on) 6.dp else 0.dp,
                ) { Text(l.label, Modifier.padding(horizontal = 14.dp, vertical = 7.dp), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold) }
            }
        }

        Column(
            Modifier.align(Alignment.Center).widthIn(max = 440.dp).fillMaxWidth().verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 24.dp, vertical = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Logo3D(a, b)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(s.appName, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
                Text(s.loginTagline, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f), textAlign = TextAlign.Center)
            }
            // Card: safed shishe jaisa, rangeen kinara aur gehri parchhai
            Surface(
                Modifier.fillMaxWidth().shadow(28.dp, RoundedCornerShape(28.dp), ambientColor = Indigo, spotColor = Indigo),
                shape = RoundedCornerShape(28.dp), color = Color.White.copy(alpha = 0.97f), contentColor = Ink,
                border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(Cyan, Pink, Amber))),
            ) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(s.loginHeadline, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text(s.loginSub, style = MaterialTheme.typography.bodyMedium, color = Ink.copy(alpha = 0.65f))
                    val fieldShape = RoundedCornerShape(14.dp)
                    val colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Violet, focusedLabelColor = Violet, cursorColor = Violet,
                        unfocusedBorderColor = Ink.copy(alpha = 0.25f), focusedTextColor = Ink, unfocusedTextColor = Ink,
                    )
                    if (!fixed) OutlinedTextField(url, { url = it }, Modifier.fillMaxWidth(), singleLine = true, shape = fieldShape, colors = colors,
                        label = { Text(s.loginServer) }, placeholder = { Text("https://…") })
                    OutlinedTextField(
                        email, { email = it; msg = null }, Modifier.fillMaxWidth(), singleLine = true, shape = fieldShape, colors = colors,
                        label = { Text(s.loginEmail) }, leadingIcon = { Text("✉️") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                    )
                    OutlinedTextField(
                        password, { password = it; msg = null }, Modifier.fillMaxWidth(), singleLine = true, shape = fieldShape, colors = colors,
                        label = { Text(s.loginPassword) }, leadingIcon = { Text("🔒") },
                        visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { submit() }),
                        trailingIcon = { TextButton(onClick = { showPw = !showPw }) { Text(if (showPw) s.loginHide else s.loginShow, color = Violet) } },
                    )
                    msg?.let {
                        Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFFFE3EA)) {
                            Text("⚠️  $it", Modifier.fillMaxWidth().padding(12.dp), color = Color(0xFF9B1C3F), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Button3D(enabled = canSubmit, busy = busy, onClick = ::submit) { Text(s.loginGet, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White) }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        TextButton(onClick = { open("/forgot") }, enabled = url.isNotBlank()) { Text(s.loginForgotLink, color = Violet) }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.loginNew, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f))
                TextButton(onClick = { open("/signup") }, enabled = url.isNotBlank()) {
                    Text(s.loginCreate, fontWeight = FontWeight.ExtraBold, color = Amber)
                }
            }
        }
    }
}

@Composable
private fun BoxScope.Blob(color: Color, size: Dp, x: Dp, y: Dp, alignment: Alignment, alpha: Float = 0.7f) {
    Box(
        Modifier.align(alignment).offset(x, y).size(size)
            .background(Brush.radialGradient(listOf(color.copy(alpha = alpha), Color.Transparent)), CircleShape),
    )
}

/** Tirchha ghoomta chamakdar 3D logo: gradient, upar ki chamak, neeche gehri parchhai. */
@Composable
private fun Logo3D(a: Float, b: Float) {
    val density = LocalDensity.current.density
    Box(
        Modifier.size(92.dp).graphicsLayer {
            rotationY = -16f + 32f * a; rotationX = 8f - 14f * b; cameraDistance = 14f * density
        }
            .shadow(24.dp, RoundedCornerShape(28.dp), ambientColor = Color.Black, spotColor = Color.Black)
            .background(Brush.linearGradient(listOf(Amber, Orange, Magenta, Violet)), RoundedCornerShape(28.dp)),
        contentAlignment = Alignment.Center,
    ) {
        // Chamak (glossy) upar-baayen
        Box(Modifier.matchParentSize().background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.55f), Color.Transparent), end = androidx.compose.ui.geometry.Offset(160f, 160f)), RoundedCornerShape(28.dp)))
        Text("▶", style = MaterialTheme.typography.displaySmall, color = Color.White, fontWeight = FontWeight.Black)
    }
}

/** Tairta hua chhota 3D tile (emoji ke saath): tirchha, chamak aur parchhai. */
@Composable
private fun FloatTile(emoji: String, c1: Color, c2: Color, size: Dp, phase: Float, tilt: Float, modifier: Modifier) {
    val density = LocalDensity.current.density
    Box(
        modifier.size(size).graphicsLayer {
            rotationZ = tilt + 6f * phase; rotationY = tilt * 1.2f - 10f * phase; rotationX = 6f * phase; cameraDistance = 12f * density
        }
            .shadow(18.dp, RoundedCornerShape(size / 3.2f), ambientColor = Color.Black, spotColor = Color.Black)
            .background(Brush.linearGradient(listOf(c1, c2)), RoundedCornerShape(size / 3.2f)),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.matchParentSize().background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.5f), Color.Transparent), end = androidx.compose.ui.geometry.Offset(120f, 120f)), RoundedCornerShape(size / 3.2f)))
        Text(emoji, style = MaterialTheme.typography.headlineMedium)
    }
}

/**
 * Goli (pill) "glow" button: rangeen gradient, apne rang ki roshni (glow), beech se guzarti chamak ki patti,
 * daayen kone me safed goli me teer. Mouse upar aane par glow badhti hai; dabane par halka chhota hokar glow simat jati hai.
 * Band (khali fields) ho to sleti-lavender, bina glow aur bina asar.
 */
@Composable
internal fun Button3D(enabled: Boolean, busy: Boolean, onClick: () -> Unit, compact: Boolean = false, content: @Composable () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val hovered by src.collectIsHoveredAsState()
    val active = enabled || busy
    val live = enabled && !busy
    val shape = CircleShape
    val scale by animateFloatAsState(if (live && pressed) 0.96f else if (live && hovered) 1.015f else 1f, spring(0.6f, Spring.StiffnessMedium), label = "scale")
    val glow by animateDpAsState(if (!active) 0.dp else if (live && pressed) 4.dp else if (live && hovered) 22.dp else 14.dp, tween(140), label = "glow")
    val sweep by rememberInfiniteTransition(label = "sweep").animateFloat(
        -0.4f, 1.4f, infiniteRepeatable(tween(2600, delayMillis = 900, easing = LinearEasing), RepeatMode.Restart), label = "sweep",
    )
    val face = if (active) Brush.horizontalGradient(listOf(Cyan, Violet, Magenta)) else Brush.horizontalGradient(listOf(Color(0xFFC9C4E6), Color(0xFFD9D4EE)))
    BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical = 6.dp).graphicsLayer { scaleX = scale; scaleY = scale }) {
        val w = maxWidth
        Box(
            Modifier.fillMaxWidth().height(if (compact) 44.dp else 56.dp)
                .shadow(glow, shape, ambientColor = Magenta, spotColor = Magenta)
                .clip(shape).background(face)
                .hoverable(src)
                .clickable(interactionSource = src, indication = null, enabled = live, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            // Upar ki narm chamak
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.30f), 0.55f to Color.Transparent)))
            // Guzarti chamak ki tirchhi patti (sirf chalu button par)
            if (live) Box(
                Modifier.align(Alignment.CenterStart).offset(x = w * sweep).width(60.dp).fillMaxHeight()
                    .graphicsLayer { rotationZ = 18f }
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.35f), Color.Transparent))),
            )
            if (busy) CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 3.dp, color = Color.White)
            else {
                CompositionLocalProvider(LocalContentColor provides Color.White) { content() }
                if (!compact) Surface(
                    Modifier.align(Alignment.CenterEnd).padding(end = 8.dp).size(40.dp), shape = CircleShape,
                    color = if (active) Color.White else Color.White.copy(alpha = 0.7f),
                ) { Box(contentAlignment = Alignment.Center) { Text("→", color = if (active) Violet else Color(0xFFA9A3CF), fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleLarge) } }
            }
        }
    }
}
