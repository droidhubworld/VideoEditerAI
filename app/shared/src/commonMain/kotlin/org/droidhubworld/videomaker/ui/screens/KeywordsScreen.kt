package org.droidhubworld.videomaker.ui.screens

import org.droidhubworld.videomaker.ui.components.OutlinedTextField
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.droidhubworld.videomaker.engine.Engine
import org.droidhubworld.videomaker.i18n.LocalStrings
import org.droidhubworld.videomaker.model.KeywordRule
import org.droidhubworld.videomaker.ui.components.ScreenScaffold

@Composable
fun KeywordsScreen(engine: Engine) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    var rules by remember { mutableStateOf<List<KeywordRule>>(emptyList()) }
    var words by remember { mutableStateOf("") }
    var bg by remember { mutableStateOf("") }
    var en by remember { mutableStateOf("") }
    var note by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    suspend fun reload() { rules = runCatching { engine.keywords() }.getOrDefault(emptyList()) }
    LaunchedEffect(Unit) { reload() }

    ScreenScaffold(s.keywordsTitle, icon = "🔑") {
        Text(s.keywordsIntro, style = MaterialTheme.typography.bodyMedium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = {
                scope.launch {
                    error = null
                    runCatching { engine.syncKeywords() }.onSuccess { note = if (it) s.keywordsUpdated else s.keywordsUpToDate }
                        .onFailure { error = it.message }
                }
            }) { Text(s.keywordsSync) }
            note?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        Text(s.keywordsAddTitle, style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(words, { words = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(s.keywordsWords) })
        OutlinedTextField(bg, { bg = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(s.keywordsBg) })
        OutlinedTextField(en, { en = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(s.keywordsEn) })
        Button(enabled = words.isNotBlank(), onClick = {
            scope.launch {
                error = null
                val list = words.split(',', '،').map { it.trim() }.filter { it.isNotEmpty() }
                runCatching { engine.addKeyword(KeywordRule(list, bg.trim(), en.trim())) }
                    .onSuccess { shared -> note = if (shared) s.keywordsSharedYes else s.keywordsSharedNo; words = ""; bg = ""; en = ""; reload() }
                    .onFailure { error = it.message }
            }
        }) { Text(s.keywordsAdd) }

        Text(s.keywordsMine, style = MaterialTheme.typography.titleMedium)
        if (rules.isEmpty()) Text(s.keywordsNone)
        rules.forEachIndexed { i, r ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(r.words.joinToString(", "), style = MaterialTheme.typography.titleSmall)
                        if (r.bg.isNotBlank()) Text(r.bg, style = MaterialTheme.typography.bodySmall)
                        if (r.en.isNotBlank()) Text(r.en, style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { scope.launch { runCatching { engine.removeKeyword(i) }; reload() } }) { Text("🗑 ${s.remove}") }
                }
            }
        }
    }
}
