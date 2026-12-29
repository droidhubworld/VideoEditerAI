@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
package org.droidhubworld.timeline.phone

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.use
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.TextCard
import kotlin.test.Test

/** Har template poora aaya hua, frame par (tasveer build/shots/tpl-*.png): aankh se dekhne ke liye. */
class TemplateSheetTest {
    @Test fun sheets() {
        TextTemplates.ALL.chunked(40).forEachIndexed { n, some ->
            ImageComposeScene(1600, 1500) { Column(Modifier.background(Color(0xFF39424E))) { some.chunked(8).forEach { row -> Row { row.forEach { t ->
                Box(Modifier.size(198.dp, 298.dp).padding(1.dp).background(Color(0xFF55606E))) { TextCard(t.items("9:16"), "9:16", 6.0, 60.0, true, Modifier.requiredSize(198.dp, 352.dp)); Text(t.id, color = Color.Yellow, fontSize = 9.sp) } } } } } }.use { scene ->
                repeat(3) { scene.render(it * 16_000_000L) }
                java.io.File("build/shots").mkdirs(); java.io.File("build/shots/tpl-$n.png").writeBytes(scene.render(64_000_000L).encodeToData()!!.bytes)
            }
        }
    }
}
