package com.jugnuclip.app.ui.components

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Poore ऐप ka ek hi roop: gehra peeche, peela mukhya rang (editor jaisa). Kisi screen ka apna rang nahi. */
object Brand {
    val Back = Color(0xFF151618); val Card = Color(0xFF1E2023); val Field = Color(0xFF2A2D31); val Line = Color(0xFF3A3D42)
    val Accent = Color(0xFFFFD60A); val AccentDeep = Color(0xFFFFB300); val OnAccent = Color(0xFF17181A)
    val Ink = Color(0xFFECEDEE); val Muted = Color(0xFF9AA0A6)
    val Good = Color(0xFF7BD88F); val Bad = Color(0xFFFF7B72); val Off = Color(0xFF3A3D42)
    val Main = Brush.linearGradient(listOf(Accent, AccentDeep))
}
