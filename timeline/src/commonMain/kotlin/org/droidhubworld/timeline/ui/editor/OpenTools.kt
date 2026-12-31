package org.droidhubworld.timeline.ui.editor

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.droidhubworld.timeline.model.History

/**
 * Editor me abhi kya khula hai: har sheet ke saath khulte waqt ki halat (`History`), taaki poora badlav ek hi Undo ho aur ✕ sab wapas kare.
 * `…All` = "Apply to All". Ek class me isliye ki `EditorCore` chhota rahe (Android bade function ko tez code me nahi badalta).
 */
@Stable
internal class OpenTools {
    var dim by mutableStateOf<History?>(null)
    var dimAll by mutableStateOf(false)
    /** Filters / Presets / Adjust ek popup: pehli baar khulte waqt ki halat (tab badalne par bhi wahi, taaki sab ek Undo ho). */
    var look by mutableStateOf<History?>(null)
    var adjusting by mutableStateOf(false)   // yahi card Adjust ka bhi
    var loud by mutableStateOf<Triple<Int, Int, History>?>(null)
    var loudAll by mutableStateOf(false)
    /** Popup seedhe Fade par khule (Volume aur Fade ek hi popup hain). */
    var loudFade by mutableStateOf(false)
    var masking by mutableStateOf<Pair<Pair<Int, Int>, History>?>(null)
    var pace by mutableStateOf<Triple<Int, Int, History>?>(null)   // (0 = clip, 1 = video overlay), kaunsa
    var paceAll by mutableStateOf(false)
    /** Speed ka Curve khula: bada popup. */
    var paceBig by mutableStateOf(false)
    var sheetAll by mutableStateOf(false)
    var effectsAll by mutableStateOf(false)
    var wantEffects by mutableStateOf(-1)
    var anims by mutableStateOf<Pair<Int, History>?>(null)
    var animsAll by mutableStateOf(false)
    var turning by mutableStateOf<History?>(null)
    var spinAll by mutableStateOf(false)   // phone: Rotate / Flip sab par
    var cropping by mutableStateOf(false)   // yahi parda Crop ka bhi
    var cutting by mutableStateOf(0)   // Crop screen: 0 = band, 1 = clip, 2 = overlay
    var keying by mutableStateOf(0)   // Remove background screen: 0 = band, 1 = clip, 2 = overlay
    var exportOpen by mutableStateOf(false)
    var ratioOnly by mutableStateOf(false)   // main menu ka "Aspect ratio": sirf ratio chunna
    var fxSheet by mutableStateOf(0)   // Voice effects: 0 = band, 1 = clip, 2 = voiceover
    var lookAll by mutableStateOf(false)   // phone ki Filters / Transitions sheet ka "Apply to All"
    var stickers by mutableStateOf<Int?>(null)   // sticker sheet: -1 = naya, warna kis overlay ko badalna
    var swap by mutableStateOf<Int?>(null)
    /** Phone: Replace ka popup, (kaunsi clip, khulte waqt ki halat). */
    var swapping by mutableStateOf<Pair<Int, History>?>(null)
    var pick by mutableStateOf(false)
}
