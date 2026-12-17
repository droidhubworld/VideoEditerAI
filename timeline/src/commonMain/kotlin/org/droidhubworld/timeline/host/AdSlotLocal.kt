package org.droidhubworld.timeline.host

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/** Lambe kaam ke parde par vigyapan ki jagah; app deta hai, library ko ad SDK ka pata nahi. Default: kuch nahi. */
val LocalAdSlot = staticCompositionLocalOf<@Composable () -> Unit> { {} }
