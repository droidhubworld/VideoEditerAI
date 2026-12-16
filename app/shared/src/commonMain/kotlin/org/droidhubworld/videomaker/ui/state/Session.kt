package org.droidhubworld.videomaker.ui.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/** Login ki haalat poore ऐप me: null = abhi pata nahi (jaanch chal rahi), true = login hai, false = login screen dikhao. */
class SessionState {
    var loggedIn by mutableStateOf<Boolean?>(null)
    /** Vigyapan dikhane hain? Plan pata chalne tak band; sirf "free" plan par chalu. */
    var adsOn by mutableStateOf(false)
}

val LocalSession = staticCompositionLocalOf { SessionState() }
