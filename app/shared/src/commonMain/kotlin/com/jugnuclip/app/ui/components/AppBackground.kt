package com.jugnuclip.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Poore ऐप ka Material theme: gehra peeche, peela mukhya rang. */
@Composable
fun AppTheme(content: @Composable () -> Unit) = MaterialTheme(
    colorScheme = darkColorScheme(
        primary = Brand.Accent, onPrimary = Brand.OnAccent, primaryContainer = Brand.Field, onPrimaryContainer = Brand.Ink,
        secondary = Brand.Accent, onSecondary = Brand.OnAccent, secondaryContainer = Brand.Field, onSecondaryContainer = Brand.Accent, tertiary = Brand.AccentDeep,
        background = Brand.Back, onBackground = Brand.Ink, surface = Brand.Card, onSurface = Brand.Ink, surfaceVariant = Brand.Field, onSurfaceVariant = Brand.Muted,
        surfaceContainerLowest = Brand.Back, surfaceContainerLow = Brand.Card, surfaceContainer = Brand.Card, surfaceContainerHigh = Brand.Field, surfaceContainerHighest = Brand.Field,
        outline = Brand.Line, outlineVariant = Brand.Line, error = Brand.Bad,
    ),
    content = content,
)

/** Har screen ka peeche: sada gehra rang, uspar halki likhawat. */
@Composable
fun AppBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) =
    CompositionLocalProvider(LocalContentColor provides Brand.Ink) { Box(modifier.fillMaxSize().background(Brand.Back), content = content) }

/** Gehra card (patla kinara). Card, line aur list sab isi roop me. */
fun Modifier.card(radius: Int = 14) = RoundedCornerShape(radius.dp).let { clip(it).background(Brand.Card).border(1.dp, Brand.Line, it) }

/**
 * Ek kaam ka card: peele gole me nishaan (ya kadam ka number), naam, ek line, daayen teer.
 * Home, Smart tools, project ke kadam, Settings aur "+" popup sab yahi lete hain.
 */
@Composable
fun ActionCard(icon: String, title: String, hint: String, modifier: Modifier = Modifier, enabled: Boolean = true, tag: String? = null, strong: Boolean = false, onClick: () -> Unit) {
    val text = if (strong) Brand.OnAccent else Brand.Ink
    Row(modifier.alpha(if (enabled) 1f else 0.45f).card().then(if (strong) Modifier.background(Brand.Main) else Modifier).clickable(enabled = enabled, onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(44.dp).background(if (strong) Brand.OnAccent.copy(alpha = 0.12f) else Brand.Field, CircleShape), contentAlignment = Alignment.Center) { Text(icon, fontSize = 21.sp, color = if (strong) text else Brand.Accent, fontWeight = FontWeight.Bold) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            tag?.let { Text(it, color = if (strong) text else Brand.Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            Text(title, color = text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            if (hint.isNotBlank()) Text(hint, color = if (strong) text.copy(alpha = 0.8f) else Brand.Muted, fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        Text("›", color = if (strong) text else Brand.Muted, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}
