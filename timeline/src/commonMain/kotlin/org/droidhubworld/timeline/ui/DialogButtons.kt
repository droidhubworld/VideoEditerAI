package org.droidhubworld.timeline.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Phone ka editor (desktop nahi). */
internal val LocalPhoneLook = staticCompositionLocalOf { false }

/**
 * Pakka niyam (user, 28 disambar): phone par dialog me ✕ ka icon nahi; button neeche daayen, naam ke saath. Aakhri = mukhya (peela).
 * Desktop abhi pehle jaisa: wahan `CloseCircle` upar.
 */
@Composable
internal fun DialogButtons(vararg buttons: Pair<String, () -> Unit>, main: Boolean = true) =
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
        buttons.forEachIndexed { i, (name, run) ->
            val strong = main && i == buttons.lastIndex
            Text(name, Modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = run).padding(horizontal = 16.dp, vertical = 10.dp), color = if (strong) Color(0xFFFFD60A) else Color.White, fontSize = 15.sp, fontWeight = if (strong) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
        }
    }
