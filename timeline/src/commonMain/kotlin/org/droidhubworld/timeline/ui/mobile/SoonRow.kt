package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels

/** "Jald aayega" batana (`TimelineEditor` deta hai). */
internal val LocalSoon = androidx.compose.runtime.compositionLocalOf { {} }

/** Design me hai par abhi bana nahi: dhundhle chips, dabane par "jald aayega". */
@Composable
internal fun SoonRow(names: List<String>, modifier: Modifier = Modifier) {
    val s = LocalEditorLabels.current
    val onSoon = LocalSoon.current
    Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        names.forEach { name ->
            Row(Modifier.clip(RoundedCornerShape(16.dp)).background(Mo.Surface).clickable(onClick = onSoon).padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(name, color = Mo.Dim, fontSize = 12.sp, maxLines = 1)
                Text(s.soonShort, color = Mo.Pick, fontSize = 9.sp, maxLines = 1)
            }
        }
    }
}
