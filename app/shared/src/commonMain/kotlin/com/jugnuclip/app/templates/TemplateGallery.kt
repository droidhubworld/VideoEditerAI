package com.jugnuclip.app.templates

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jugnuclip.app.i18n.AppLang
import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.ui.components.*
import com.jugnuclip.app.ui.screens.BackPill
import org.droidhubworld.timeline.ui.TemplateArt

/** Sab templates: group ke chips, khoj aur card. Card dabao to `onPick`. */
@Composable
internal fun TemplateGallery(onBack: () -> Unit, onPick: (Template) -> Unit) {
    var group by remember { mutableStateOf<TemplateGroup?>(null) }
    var query by remember { mutableStateOf("") }
    val shown = remember(group, query) {
        val q = query.trim()
        TEMPLATES.filter { t ->
            (group == null || t.occasion.group == group) &&
                (q.isEmpty() || listOf(t.occasion.head, t.occasion.sub, t.occasion.group.title, t.layout.title, t.mood.title).any { it.has(q) })
        }
    }
    com.jugnuclip.app.SystemBackHandler(enabled = true, onBack = onBack)
    Column(Modifier.fillMaxSize().background(Brand.Back).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 16.dp).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BackPill(tr("Back", "वापस", "Wapas"), onBack)
            Text("${tr("Templates", "टेम्पलेट", "Templates")} (${shown.size})", color = Brand.Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, shape = FieldShape, colors = fieldColors(),
            placeholder = { Text(tr("Search: diwali, birthday, sale…", "खोजें: दीपावली, जन्मदिन, सेल…", "Khojein: diwali, birthday, sale…"), color = Brand.Muted) })
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton(tr("All", "सब", "Sab"), { group = null }, filled = group == null)
            TemplateGroup.entries.forEach { g -> PillButton(g.title.get(), { group = g }, filled = group == g) }
        }
        if (shown.isEmpty()) Text(tr("Nothing found", "कुछ नहीं मिला", "Kuchh nahi mila"), color = Brand.Muted)
        LazyVerticalGrid(GridCells.Adaptive(150.dp), Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
            items(shown, key = { it.id }) { TemplateCard(it) { onPick(it) } }
        }
    }
}

@Composable
private fun TemplateCard(t: Template, onClick: () -> Unit) {
    val texts = remember(t, AppLang.current) { t.opening() }
    Column(Modifier.clickable(onClick = onClick), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        val sticker = t.sticker
        TemplateArt(texts, t.mood.back.first, t.mood.back.second, sticker?.first?.source, STICKER_X, t.layout.stickerY, sticker?.second ?: 0.0,
            Modifier.fillMaxWidth().aspectRatio(9f / 16f).clip(FieldShape))
        Text("${t.occasion.icon} ${t.occasion.head.get()}", color = Brand.Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(t.name, color = Brand.Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
