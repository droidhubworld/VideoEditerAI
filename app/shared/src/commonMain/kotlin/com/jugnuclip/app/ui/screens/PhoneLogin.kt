package com.jugnuclip.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jugnuclip.app.i18n.*
import com.jugnuclip.app.ui.components.*

/** Kaun sa khana galat hai, aur kyon. */
internal data class LoginFault(val email: String? = null, val password: String? = null, val other: String? = null)
internal fun emailLooksRight(e: String) = Regex("""[^\s@]+@[^\s@]+\.[^\s@]{2,}""").matches(e)

/** Phone par login ki poori screen. Kaam (`submit`) `LoginScreen` ka; yahan sirf dikhna aur likhna. Poora parda, isliye button sabse neeche. */
@Composable
internal fun PhoneLogin(
    email: String, onEmail: (String) -> Unit, password: String, onPassword: (String) -> Unit, server: (@Composable () -> Unit)?, fault: LoginFault, busy: Boolean, canOpen: Boolean,
    onSubmit: () -> Unit, onForgot: () -> Unit, onSignup: () -> Unit, onClose: () -> Unit,
) {
    val s = LocalStrings.current; val language = LocalLanguage.current; val second = remember { FocusRequester() }; val first = remember { FocusRequester() }
    var seen by remember { mutableStateOf(false) }
    // galti jis khane me hai, ungli wahin
    LaunchedEffect(fault) { runCatching { if (fault.email != null) first.requestFocus() else if (fault.password != null) second.requestFocus() } }
    // keyboard khule to drishya chhota: dono khane aur button ek saath dikhein
    val typing = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0; val tall by androidx.compose.animation.core.animateDpAsState(if (typing) 108.dp else 232.dp)
    // khali jagah par dabav yahin ruke (neeche Settings khuli hai) aur keyboard band ho
    val keys = androidx.compose.ui.platform.LocalFocusManager.current
    Column(Modifier.fillMaxSize().background(Brand.Back).pointerInput(Unit) { detectTapGestures { keys.clearFocus() } }.imePadding()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().height(tall)) {
                Dusk(Modifier.fillMaxSize())
                Row(Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp).clip(RoundedCornerShape(99.dp)).background(Color(0x66120A2C)).padding(3.dp)) {
                    Lang.entries.forEach { l -> val on = language.lang == l
                        Text(l.label, Modifier.clip(RoundedCornerShape(99.dp)).background(if (on) Brand.Accent else Color.Transparent).clickable(role = Role.RadioButton) { language.lang = l }.padding(horizontal = 12.dp, vertical = 8.dp), color = if (on) Brand.OnAccent else Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                }
                if (!typing) Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 24.dp, vertical = 6.dp)) {
                    Text(s.appName, color = Brand.Accent, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(tr("Welcome back", "फिर से स्वागत है", "Phir se swagat hai"), color = Color.White, fontSize = 28.sp, lineHeight = 38.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = if (typing) 4.dp else 18.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (!typing) Text(tr("Log in to use voice, clip matching and cloud projects.", "आवाज़, clip मिलाना और cloud projects के लिए login करें।", "Aawaz, clip milana aur cloud projects ke liye login karein."), color = Brand.Muted, fontSize = 15.sp, lineHeight = 22.sp)
                server?.invoke()
                LoginField(tr("Email", "ईमेल", "Email"), email, onEmail, fault.email, first, ContentType.Username + ContentType.EmailAddress, hint = "name@gmail.com",
                    keys = KeyboardOptions(KeyboardCapitalization.None, autoCorrectEnabled = false, KeyboardType.Email, ImeAction.Next), act = KeyboardActions(onNext = { second.requestFocus() }))
                Column {
                    LoginField(tr("Password", "पासवर्ड", "Password"), password, onPassword, fault.password, second, ContentType.Password, secret = !seen,
                        keys = KeyboardOptions(KeyboardCapitalization.None, autoCorrectEnabled = false, KeyboardType.Password, ImeAction.Done), act = KeyboardActions(onDone = { onSubmit() })) { Eye(seen, if (seen) s.loginHide else s.loginShow) { seen = !seen } }
                    TextButton(onForgot, Modifier.align(Alignment.End), enabled = canOpen) { Text(s.loginForgotLink, color = Brand.Accent, fontSize = 14.sp) }
                }
                fault.other?.let { Text(it, Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF43211F)).padding(14.dp).semantics { liveRegion = LiveRegionMode.Polite }, color = Color(0xFFFFC2BC), fontSize = 14.sp, lineHeight = 20.sp) }
            }
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp).padding(top = 6.dp, bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Button3D(enabled = true, busy = busy, onClick = onSubmit) { Text(s.loginGet, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClose) { Text(tr("Not now", "अभी नहीं", "Abhi nahi"), color = Brand.Muted) }
                TextButton(onSignup, enabled = canOpen) { Text(s.loginNew + " ", color = Brand.Muted); Text(s.loginCreate, color = Brand.Accent, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

/** Naam hamesha upar, khana bada aur bhara hua, galti theek uske neeche. */
@Composable
private fun LoginField(
    label: String, value: String, onValue: (String) -> Unit, fault: String?, focus: FocusRequester, kind: ContentType, keys: KeyboardOptions, act: KeyboardActions, hint: String = "", secret: Boolean = false, end: (@Composable () -> Unit)? = null,
) {
    val touch = remember { MutableInteractionSource() }; val on by touch.collectIsFocusedAsState(); val shape = RoundedCornerShape(14.dp)
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(label, Modifier.pointerInput(Unit) { detectTapGestures { focus.requestFocus() } }, color = if (fault != null) Brand.Bad else Brand.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        BasicTextField(value, onValue, Modifier.fillMaxWidth().focusRequester(focus).semantics { contentType = kind; contentDescription = label; if (fault != null) error(fault) }, singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 17.sp), cursorBrush = SolidColor(Brand.Accent), keyboardOptions = keys, keyboardActions = act, interactionSource = touch,
            visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None) { inner ->
            Row(Modifier.fillMaxWidth().height(56.dp).clip(shape).background(Brand.Field).border(if (on || fault != null) 2.dp else 1.dp, if (fault != null) Brand.Bad else if (on) Brand.Accent else Brand.Line, shape).padding(start = 16.dp, end = if (end == null) 16.dp else 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { if (value.isEmpty() && hint.isNotEmpty()) Text(hint, color = Brand.Muted, fontSize = 17.sp, maxLines = 1); inner() }
                end?.invoke()
            }
        }
        if (fault != null) Text(fault, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = Brand.Bad, fontSize = 13.5.sp, lineHeight = 19.sp)
    }
}

/** Password dikhao / chhupao. */
@Composable
private fun Eye(open: Boolean, name: String, onClick: () -> Unit) = Box(Modifier.size(48.dp).clip(RoundedCornerShape(99.dp)).clickable(role = Role.Button, onClickLabel = name, onClick = onClick).semantics { contentDescription = name }, contentAlignment = Alignment.Center) {
    Canvas(Modifier.size(24.dp)) {
        val w = size.width; val line = Stroke(w * .085f, cap = StrokeCap.Round, join = StrokeJoin.Round); val c = if (open) Brand.Accent else Brand.Muted
        drawPath(Path().apply { moveTo(w * .06f, w * .5f); quadraticTo(w * .5f, w * -.02f, w * .94f, w * .5f); quadraticTo(w * .5f, w * 1.02f, w * .06f, w * .5f); close() }, c, style = line); drawCircle(c, w * .135f, style = line)
        if (!open) drawLine(c, Offset(w * .14f, w * .1f), Offset(w * .86f, w * .9f), w * .085f, StrokeCap.Round)
    }
}

/** Shaam ki pahaadiyan aur jugnu; neeche ki parat screen ke rang ki, isliye jod nahi dikhta. */
@Composable
private fun Dusk(modifier: Modifier) = Canvas(modifier.clip(androidx.compose.ui.graphics.RectangleShape)) {
    val w = size.width; val h = size.height
    drawRect(Brush.verticalGradient(0f to Color(0xFF0D1538), .38f to Color(0xFF35307A), .62f to Color(0xFF8A4590), .8f to Color(0xFFDB6470), 1f to Color(0xFFFFB05A)))
    drawCircle(Brush.radialGradient(listOf(Color(0x88FFD98A), Color.Transparent), Offset(w * .3f, h * .45f), h * .46f), h * .46f, Offset(w * .3f, h * .45f)); drawCircle(Color(0xFFFFE9A8), h * .15f, Offset(w * .3f, h * .45f))
    fun hill(c: Color, vararg y: Float) = drawPath(Path().apply { moveTo(0f, h * y[0]); for (k in 1 until y.size) { val x0 = w * (k - 1) / (y.size - 1); val x1 = w * k / (y.size - 1); val m = (x0 + x1) / 2; cubicTo(m, h * y[k - 1], m, h * y[k], x1, h * y[k]) }; lineTo(w, h); lineTo(0f, h); close() }, c)
    hill(Color(0xFF7A3F86), .6f, .5f, .62f, .47f, .56f); hill(Color(0xFF4A2B6E), .68f, .62f, .7f, .6f, .69f)
    for ((x, y, r) in listOf(Triple(.12f, .3f, 5f), Triple(.52f, .46f, 4f), Triple(.42f, .2f, 5f), Triple(.68f, .52f, 4f), Triple(.88f, .5f, 5f), Triple(.2f, .55f, 4f))) { val at = Offset(w * x, h * y); val g = r.dp.toPx(); drawCircle(Brush.radialGradient(listOf(Color(0xAAFFD60A), Color.Transparent), at, g * 2.6f), g * 2.6f, at); drawCircle(Color(0xFFFFF3A6), g * .5f, at) }
    drawRect(Brush.verticalGradient(.5f to Color.Transparent, .86f to Brand.Back.copy(alpha = .86f), 1f to Brand.Back))
}
