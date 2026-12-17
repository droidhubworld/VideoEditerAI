package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.LocalEditorLabels
import org.droidhubworld.timeline.model.AudioFx

private const val COLUMNS = 4

/** Aawaz ka andaaz: tasveer wali grid; chunte hi lagta aur bajta hai. `picked` khali = asli. */
@Composable
internal fun VoiceFxSheet(picked: String, onPick: (String) -> Unit, onDone: () -> Unit) {
    val s = LocalEditorLabels.current
    SheetCard(s.voiceEffects.replace('\n', ' '), all = false, onAll = null, onDone = onDone) {
        Column(Modifier.fillMaxWidth().heightIn(max = 262.dp).verticalScroll(rememberScrollState()).padding(top = 12.dp, end = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            (listOf("") + AudioFx.VOICES).withIndex().chunked(COLUMNS).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { (i, id) ->
                        Column(Modifier.weight(1f).clickable(interactionSource = null, indication = null) { onPick(id) }, horizontalAlignment = Alignment.CenterHorizontally) {
                            val shape = RoundedCornerShape(16.dp)
                            val ring = if (picked == id) Modifier.border(2.dp, Color.White, shape).padding(4.dp) else Modifier
                            VoiceFxArt(id, Modifier.fillMaxWidth().aspectRatio(1f).then(ring).clip(RoundedCornerShape(13.dp)))
                            Text(s.voiceFxNames.getOrElse(i) { id }, Modifier.padding(top = 6.dp), color = Color.White, fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
