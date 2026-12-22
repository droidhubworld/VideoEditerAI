package com.jugnuclip.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import kotlinx.coroutines.delay

/** Desktop par phone jaisa chhota sandesh: `showToast` likhta hai, window ka `DesktopToastHost` dikhata hai. */
object DesktopToast {
    internal class Note(val text: String, val long: Boolean)
    internal var now by mutableStateOf<Note?>(null)
    fun show(text: String, long: Boolean) { now = Note(text, long) }
}

@Composable
fun DesktopToastHost() {
    val note = DesktopToast.now ?: return
    LaunchedEffect(note) { delay(if (note.long) 4500 else 2500); if (DesktopToast.now === note) DesktopToast.now = null }
    // har naye sandesh par naya Popup: khule dialog ke upar aata hai
    key(note) {
        Popup(Alignment.BottomCenter, IntOffset(0, -70)) {
            val shape = RoundedCornerShape(10.dp)
            Text(note.text, Modifier.widthIn(max = 520.dp).background(Color(0xF22A2A34), shape).border(1.dp, Color(0xFF4A4A58), shape).padding(horizontal = 18.dp, vertical = 10.dp),
                color = Color.White, fontSize = 13.sp, textAlign = TextAlign.Center)
        }
    }
}
