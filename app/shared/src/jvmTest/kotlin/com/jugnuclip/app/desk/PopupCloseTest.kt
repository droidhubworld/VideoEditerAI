@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
package com.jugnuclip.app.desk

import org.droidhubworld.timeline.testkit.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import com.jugnuclip.app.i18n.Lang
import com.jugnuclip.app.i18n.LocalStrings
import com.jugnuclip.app.i18n.stringsFor
import com.jugnuclip.app.ui.components.AppDialog
import com.jugnuclip.app.ui.screens.MissingMediaDialog
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.*

/** Har popup: baayen gol ✕ hi band karta hai. Tasveer: build/shots/popup-*.png */
class PopupCloseTest {
    private fun popup(name: String, x: Float, y: Float, body: @Composable (() -> Unit) -> Unit) =
        closes(name, 620, 420, x, y) { close -> CompositionLocalProvider(LocalStrings provides stringsFor(Lang.EN)) { MaterialTheme { body(close) } } }

    @Test fun save() = popup("save", 130f, 130f) { close ->
        AppDialog("Save changes?", "💾", "Save", onConfirm = {}, onDismiss = close, message = "This project has changes that are not saved yet.") {
            TextButton({}) { Text("Quit without saving") }
        }
    }

    @Test fun missing() = popup("missing", 85f, 126f) { close -> MissingMediaDialog(listOf("/v/gone.mp4"), {}, close) }
}
