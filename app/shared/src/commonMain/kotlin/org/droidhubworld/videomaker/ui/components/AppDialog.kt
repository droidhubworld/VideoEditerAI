package org.droidhubworld.videomaker.ui.components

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
import androidx.compose.ui.graphics.Brush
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
    title: String, icon: String, confirmText: String, cancelText: String,
    onConfirm: () -> Unit, onDismiss: () -> Unit,
    tone: DialogTone = DialogTone.Primary, message: String? = null, confirmEnabled: Boolean = true, busy: Boolean = false,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val iconBrush = if (tone == DialogTone.Danger) Brush.linearGradient(listOf(Color(0xFFE5384F), Brand.Orange)) else Brand.Main
    // pop animation
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val pop by animateFloatAsState(if (shown) 1f else 0.88f, spring(0.55f, Spring.StiffnessMedium), label = "pop")
    // Phone: dialog screen ki 95% chaudai le (platform ki chhoti default chaudai band)
    Dialog(onDismissRequest = { if (!busy) onDismiss() }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = !isPhone)) {
        Box(Modifier.then(if (isPhone) Modifier.fillMaxWidth() else Modifier).graphicsLayer { scaleX = pop; scaleY = pop; alpha = if (shown) 1f else 0f }.padding(top = 34.dp), contentAlignment = Alignment.TopCenter) {
            Surface(
                (if (isPhone) Modifier.fillMaxWidth(0.95f) else Modifier.widthIn(max = 420.dp).fillMaxWidth()), shape = RoundedCornerShape(26.dp), color = Color.White,
                border = BorderStroke(2.dp, Brush.linearGradient(listOf(Brand.Cyan, Brand.Magenta, Brand.Amber))), shadowElevation = 24.dp,
            ) {
                Column(Modifier.padding(24.dp).padding(top = 28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Brand.Ink, textAlign = TextAlign.Center)
                    if (message != null) Text(message, style = MaterialTheme.typography.bodyMedium, color = Brand.Muted, textAlign = TextAlign.Center)
                    content()
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onDismiss, Modifier.weight(1f).height(48.dp), enabled = !busy, shape = RoundedCornerShape(99.dp)) { Text(cancelText, color = Brand.Ink, fontWeight = FontWeight.SemiBold) }
                        Button(
                            onConfirm, Modifier.weight(1f).height(48.dp), enabled = confirmEnabled && !busy, shape = RoundedCornerShape(99.dp),
                            contentPadding = PaddingValues(0.dp), colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, disabledContainerColor = Color.Transparent),
                        ) {
                            Box(
                                Modifier.fillMaxSize().background(if (confirmEnabled && !busy) iconBrush else Brush.horizontalGradient(listOf(Color(0xFFC9C4E6), Color(0xFFD9D4EE))), RoundedCornerShape(99.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 3.dp, color = Color.White)
                                else Text(confirmText, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            Box(
                Modifier.align(Alignment.TopCenter).offset(y = (-34).dp).size(68.dp).shadow(14.dp, RoundedCornerShape(20.dp), ambientColor = Brand.Magenta, spotColor = Brand.Magenta)
                    .graphicsLayer { rotationX = 10f; rotationY = -12f; cameraDistance = 14f * density }
                    .background(iconBrush, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center,
            ) { Text(icon, style = MaterialTheme.typography.headlineMedium) }
        }
    }
}
