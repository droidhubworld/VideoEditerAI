package org.droidhubworld.videomaker.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.videomaker.i18n.LocalStrings
import org.droidhubworld.videomaker.ui.components.Brand
import org.droidhubworld.videomaker.ui.components.FancyBackground

/** 3D screen ka sajaavat-data: ubhra icon, ek line ka vivaran, project ka naam (ho to) aur "wapas" ka kaam (ho to). */
class Look3D(val icon: String, val subtitle: String, val projectName: String?, val onBack: (() -> Unit)?)

/** Rangeen halka peeche, ooper "wapas" + 3D icon + gradient naam, phir andar ka content. Poori screen scroll hoti hai. */
@Composable
fun Screen3D(title: String, look: Look3D, content: @Composable ColumnScope.() -> Unit) {
    val s = LocalStrings.current
    FancyBackground {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = if (org.droidhubworld.videomaker.ui.components.isPhone) 12.dp else 28.dp, vertical = if (org.droidhubworld.videomaker.ui.components.isPhone) 16.dp else 28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(16.dp)) {   // Back hamesha upar: screen badalne par hilta nahi
                look.onBack?.let { BackPill(s.projBack, it) }
                // phone par upar ka bada icon nahi (jagah bachti hai)
                if (!org.droidhubworld.videomaker.ui.components.isPhone) Box(
                    Modifier.size(56.dp).shadow(14.dp, RoundedCornerShape(20.dp), ambientColor = Brand.Magenta, spotColor = Brand.Magenta)
                        .graphicsLayer { rotationX = 10f; rotationY = -12f; cameraDistance = 14f * density }.background(Brand.Main, RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center,
                ) { Text(look.icon, fontSize = 30.sp) }
                Column {
                    look.projectName?.let { Text("${s.projLabel}: $it", style = MaterialTheme.typography.labelLarge, color = Brand.Muted, maxLines = 1) }
                    Text(title, style = TextStyle(brush = Brand.Main, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold))
                    if (look.subtitle.isNotBlank()) Text(look.subtitle, style = MaterialTheme.typography.bodyMedium, color = Brand.Muted)
                }
            }
            content()
        }
    }
}

/** Safed card: gradient kinara aur gehri parchhai. Andar ke fields wahi purane. */
@Composable
fun Card3D(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        Modifier.widthIn(max = 760.dp).fillMaxWidth().shadow(20.dp, RoundedCornerShape(26.dp), ambientColor = Brand.Violet, spotColor = Brand.Violet),
        shape = RoundedCornerShape(26.dp), color = Color.White,
        border = BorderStroke(2.dp, Brush.linearGradient(listOf(Brand.Cyan, Brand.Magenta, Brand.Amber))),
    ) {
        Box {
            FancyBackground(Modifier.matchParentSize()) {}
            Column(Modifier.padding(if (org.droidhubworld.videomaker.ui.components.isPhone) 16.dp else 22.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
        }
    }
}
