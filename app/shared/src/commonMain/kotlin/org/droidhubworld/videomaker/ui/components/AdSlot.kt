package org.droidhubworld.videomaker.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

/** Vigyapan ki jagah ka naap (dp). Asli ad SDK jodne par yahi naap ad ko dena hai, baaki design nahi badlega. */
enum class AdSize(val height: Int) { Banner(50), Medium(250) }

/**
 * Phone ke design me vigyapan ke liye pehle se chhodi gayi jagah. Abhi koi ad SDK nahi jura: sirf khali dabba (jagah ka naap) dikhta hai,
 * taaki layout ad aane par na hile. Ad SDK aane par is ke andar sirf ad ka view lagega.
 */
@Composable
fun AdSlot(size: AdSize, modifier: Modifier = Modifier, onLoaded: () -> Unit = {}) {
    if (!org.droidhubworld.videomaker.ui.state.LocalSession.current.adsOn) return   // kharida hua plan: jagah bhi nahi chhodte
    // Abhi asli ad nahi: khali jagah turant "load" ho jaati hai. Ad SDK ke load-callback se yahi bulana hai.
    androidx.compose.runtime.LaunchedEffect(Unit) { onLoaded() }
    Box(
        modifier.fillMaxWidth().height(size.height.dp)
            .background(Color.White.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .border(BorderStroke(1.dp, Color(0xFFD9D0F7)), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) { Text("Ad", style = MaterialTheme.typography.labelMedium, color = Color(0xFF8A84A8)) }
}
