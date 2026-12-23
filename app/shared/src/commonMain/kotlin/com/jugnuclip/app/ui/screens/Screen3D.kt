package com.jugnuclip.app.ui.screens

import com.jugnuclip.app.ui.components.*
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
import com.jugnuclip.app.i18n.LocalStrings
import com.jugnuclip.app.ui.components.Brand
import com.jugnuclip.app.ui.components.AppBackground

/** 3D screen ka sajaavat-data: ubhra icon, ek line ka vivaran, project ka naam (ho to) aur "wapas" ka kaam (ho to). */
class Look3D(val icon: String, val subtitle: String, val projectName: String?, val onBack: (() -> Unit)?)

/** Gehra peeche, ooper "wapas" + icon + naam, phir andar ka content. Poori screen scroll hoti hai. */
@Composable
fun Screen3D(title: String, look: Look3D, content: @Composable ColumnScope.() -> Unit) {
    val s = LocalStrings.current
    AppBackground {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = if (com.jugnuclip.app.ui.components.isPhone) 12.dp else 28.dp, vertical = if (com.jugnuclip.app.ui.components.isPhone) 16.dp else 28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(16.dp)) {   // Back hamesha upar: screen badalne par hilta nahi
                look.onBack?.let { BackPill(s.projBack, it) }
                // phone par upar ka bada icon nahi (jagah bachti hai)
                if (!com.jugnuclip.app.ui.components.isPhone) Box(Modifier.size(52.dp).background(Brand.Field, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { Text(look.icon, fontSize = 26.sp) }
                Column {
                    look.projectName?.let { Text("${s.projLabel}: $it", style = MaterialTheme.typography.labelLarge, color = Brand.Muted, maxLines = 1) }
                    Text(title, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    if (look.subtitle.isNotBlank()) Text(look.subtitle, style = MaterialTheme.typography.bodyMedium, color = Brand.Muted)
                }
            }
            content()
        }
    }
}

/** Form ka gehra card: patla kinara, andar ke fields wahi. */
@Composable
fun Card3D(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.widthIn(max = 760.dp).fillMaxWidth().card(16).padding(if (com.jugnuclip.app.ui.components.isPhone) 16.dp else 22.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
