package org.droidhubworld.videomaker.ui.components

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Poore ऐप ka rangeen (login jaisa) palette; theme se alag, taaki 3D cards/buttons har jagah ek jaise dikhen. */
object Brand {
    val Indigo = Color(0xFF3A1FA8); val Violet = Color(0xFF6D3DF0); val Magenta = Color(0xFFD6409F)
    val Orange = Color(0xFFFF8A3D); val Cyan = Color(0xFF34C8F5); val Amber = Color(0xFFFFC83D)
    val Ink = Color(0xFF1B1535); val Muted = Color(0xFF625B80); val Bg = Color(0xFFF7F5FF)
    val Main = Brush.linearGradient(listOf(Violet, Magenta, Orange))
}
