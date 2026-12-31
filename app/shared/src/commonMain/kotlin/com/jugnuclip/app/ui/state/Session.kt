package com.jugnuclip.app.ui.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf

/** Login ki haalat poore ऐप me: null = abhi pata nahi (jaanch chal rahi), true = login hai, false = bina khate ke (editing tab bhi chalti hai). */
class SessionState {
    var loggedIn by mutableStateOf<Boolean?>(null)
    /** Vigyapan dikhane hain? Plan pata chalne tak band; sirf "free" plan par chalu. */
    var adsOn by mutableStateOf(false)
    /** "Make one like this" is khate ko dikhe? (`Engine.canLook`) */
    var canLook by mutableStateOf(false)
    /** Login screen khuli hai; login hote hi ye kaam chalega. */
    var asking by mutableStateOf<(() -> Unit)?>(null)

    /** Khata chahiye wala kaam: login ho to turant, warna pehle login poochho. */
    fun need(then: () -> Unit) { if (loggedIn == true) then() else asking = then }
}

val LocalSession = staticCompositionLocalOf { SessionState() }
