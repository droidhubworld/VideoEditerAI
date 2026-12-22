@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.testkit.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.CaptionEdit
import org.droidhubworld.timeline.ui.mobile.BusyDialog
import kotlin.test.Test
import kotlin.test.assertEquals

/** Phone ke popup: baayen gol ✕ se band / kaam radd (tasveer build/shots/popup-*.png). */
class PhonePopupTest {
    @Test fun busy() = closes("busy", 390, 844, 55f, 56f) { BusyDialog("Removing background", "", 45, it) }

    @Test fun caption() = closes("caption", 390, 844, 32f, 360f) { close ->
        CaptionEdit(Timeline(clips = listOf(Clip("a.mp4", duration = 5.0)), captions = listOf(Caption(0.0, 2.0, "Hello friends"))), 0, {}, close)
    }
}
