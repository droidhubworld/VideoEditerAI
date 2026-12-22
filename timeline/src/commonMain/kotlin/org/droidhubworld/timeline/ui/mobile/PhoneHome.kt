package org.droidhubworld.timeline.ui.mobile

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.ui.*

/*
 * Phone ki pehli screen ke tukde (design M7, M9): tairti goliyan, khali screen ka khana.
 */

/** Video ke upar tairti golii: aar-paar gehra, patla kinara. */
internal fun Modifier.glass(shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(18.dp)) =
    clip(shape).background(Mo.Glass).border(1.dp, Color.White.copy(alpha = 0.12f), shape)

/** Upar baayen ka naam. */
@Composable
internal fun BrandPill(modifier: Modifier) =
    Row(modifier.padding(12.dp).height(36.dp).glass().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        EdIcon(Icon.Scissors, 17.dp, Mo.Pick)
        Text("JugnuClip", color = Color.White, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)
    }

/** Jab project me kuchh nahi: toot-ti lakeer wala khana; dabane par gallery khulti hai. */
@Composable
internal fun EmptyCard(modifier: Modifier, onAdd: () -> Unit) {
    val s = LocalEditorLabels.current
    Column(modifier.fillMaxWidth(0.72f).widthIn(max = 280.dp).clip(RoundedCornerShape(16.dp)).background(Mo.Surface).clickable(onClick = onAdd)
        .drawBehind {
            val line = 1.5.dp.toPx()
            drawRoundRect(Mo.Dash, style = Stroke(line, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))), cornerRadius = CornerRadius(16.dp.toPx()))
        }.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        EdIcon(Icon.Scissors, 36.dp, Mo.Pick)
        Text(s.emptyHint, color = Color.White, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(s.prop(Prop.PHONE_EMPTY_SUB), color = Mo.Sub, fontSize = 12.sp, lineHeight = 16.sp, textAlign = TextAlign.Center)
    }
}

/** Tang pattiyon me phone ka bada akshar 1.15 se aage nahi, warna naam katte hain. */
@Composable
internal fun SmallText(content: @Composable () -> Unit) {
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density, minOf(d.fontScale, 1.15f)), content = content)
}
