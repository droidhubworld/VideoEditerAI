package com.jugnuclip.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.i18n.Lang
import com.jugnuclip.app.i18n.LocalLanguage

/** Editor ke Settings dialog ka app wala hissa: bhasha aur jagah saaf karna. */
@Composable
internal fun DeskAppSettings(engine: Engine) {
    val s = com.jugnuclip.app.i18n.LocalStrings.current
    val language = LocalLanguage.current
    Text(s.settingsLanguage, style = MaterialTheme.typography.titleSmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Lang.entries.forEach { l -> FilterChip(selected = language.lang == l, onClick = { language.lang = l }, label = { Text(l.label) }) }
    }
    StorageSection(engine)
}
