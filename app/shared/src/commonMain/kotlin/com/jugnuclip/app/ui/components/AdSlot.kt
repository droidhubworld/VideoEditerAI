package com.jugnuclip.app.ui.components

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

/** Vigyapan ki jagah ka naap (dp): yahi naap ad ko milta hai, isliye ad aane par layout nahi hilta. */
enum class AdSize(val height: Int) { Banner(50), Medium(250) }

/** Asli ad dikhane wala (Android: AdMob). `onDone` = ad load ho gaya ya nahi aa sakta; loader isi ka intezaar karta hai. */
interface AdProvider {
    @Composable fun Ad(size: AdSize, modifier: Modifier, onDone: () -> Unit)
    /** Kuch deshon me user ko ad-consent badalne ka button dena zaroori hai. */
    val privacyOptionsNeeded: Boolean
    fun showPrivacyOptions()
}

object Ads { var provider: AdProvider? = null }

/** Vigyapan ki jagah. Provider na ho (jaise Android ke bahar) to khali dabba. */
@Composable
fun AdSlot(size: AdSize, modifier: Modifier = Modifier, onLoaded: () -> Unit = {}) {
    if (!com.jugnuclip.app.ui.state.LocalSession.current.adsOn) return   // kharida hua plan: jagah bhi nahi chhodte
    Ads.provider?.let { it.Ad(size, modifier, onLoaded); return }
    androidx.compose.runtime.LaunchedEffect(Unit) { onLoaded() }
    Box(
        modifier.fillMaxWidth().height(size.height.dp)
            .background(Color.White.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .border(BorderStroke(1.dp, Color(0xFFD9D0F7)), RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) { Text("Ad", style = MaterialTheme.typography.labelMedium, color = Color(0xFF8A84A8)) }
}
