package com.jugnuclip.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

enum class DialogTone { Primary, Danger }

/**
 * ऐप ka ek hi dialog (naam poochna, "pakka hata do?" waghera). Ooper ubhra 3D icon, gradient kinara, nichche Cancel/OK.
 * `content` me koi bhi field rakh sakte ho (jaise naam ka TextField). `confirmEnabled` false ho to OK band.
 */
@Composable
fun AppDialog(
    title: String, icon: String, confirmText: String,
    onConfirm: () -> Unit, onDismiss: () -> Unit,
    tone: DialogTone = DialogTone.Primary, message: String? = null, confirmEnabled: Boolean = true, busy: Boolean = false,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val iconBrush = if (tone == DialogTone.Danger) SolidColor(Brand.Bad) else Brand.Main
    // pop animation
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val pop by animateFloatAsState(if (shown) 1f else 0.88f, spring(0.55f, Spring.StiffnessMedium), label = "pop")
    val narrow = isPhone && !deskUi   // tablet par desktop jaisa 420 dp ka dialog
    // Phone: dialog screen ki 95% chaudai le (platform ki chhoti default chaudai band)
    Dialog(onDismissRequest = { if (!busy) onDismiss() }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = !narrow)) {
        Box(Modifier.then(if (narrow) Modifier.fillMaxWidth() else Modifier).graphicsLayer { scaleX = pop; scaleY = pop; alpha = if (shown) 1f else 0f }.padding(top = 34.dp), contentAlignment = Alignment.TopCenter) {
            Surface(
                (if (narrow) Modifier.fillMaxWidth(0.95f) else Modifier.widthIn(max = 420.dp).fillMaxWidth()), shape = RoundedCornerShape(26.dp), color = Brand.Card, contentColor = Brand.Ink,
                border = BorderStroke(1.dp, Brand.Line), shadowElevation = 24.dp,
            ) {
                Column(Modifier.padding(24.dp).padding(top = 28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Brand.Ink, textAlign = TextAlign.Center)
                    if (message != null) Text(message, style = MaterialTheme.typography.bodyMedium, color = Brand.Muted, textAlign = TextAlign.Center)
                    content()
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                        DialogCancel(onDismiss, enabled = !busy)
                        Button(
                            onConfirm, (if (isPhone) Modifier.widthIn(min = 120.dp).width(IntrinsicSize.Max) else Modifier.weight(1f)).height(48.dp), enabled = confirmEnabled && !busy, shape = RoundedCornerShape(99.dp),
                            contentPadding = PaddingValues(0.dp), colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, disabledContainerColor = Color.Transparent),
                        ) {
                            Box(
                                Modifier.fillMaxSize().background(if (confirmEnabled && !busy) iconBrush else SolidColor(Brand.Off), RoundedCornerShape(99.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 3.dp, color = Brand.OnAccent)
                                else Text(confirmText, Modifier.padding(horizontal = 18.dp), maxLines = 1, color = if (confirmEnabled) Brand.OnAccent else Brand.Muted, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            DialogX({ if (!busy) onDismiss() }, Modifier.align(Alignment.TopStart).padding(14.dp), enabled = !busy)
            Box(
                Modifier.align(Alignment.TopCenter).offset(y = (-34).dp).size(68.dp).background(iconBrush, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center,
            ) { Text(icon, style = MaterialTheme.typography.headlineMedium) }
        }
    }
}
