package com.jugnuclip.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jugnuclip.app.i18n.LocalStrings
import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.ui.components.ActionCard
import com.jugnuclip.app.ui.components.AppBackground

/** Apne aap kaam karne wale auzaar ek jagah (pehle ye sab bagal ki patti me alag-alag the). */
@Composable
fun SmartToolsScreen(onOpen: (Screen) -> Unit) {
    val s = LocalStrings.current
    AppBackground {
        Column(Modifier.widthIn(max = 760.dp).fillMaxSize().verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.safeDrawing).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ScreenTitle(smartToolsName())
            ActionCard("✍️", s.navText2Reel, s.descText2Reel, Modifier.fillMaxWidth()) { onOpen(Screen.Text2Reel) }
            ActionCard("⭐", s.navBestClips, tr("Finds the best moments in long videos", "लंबे वीडियो में से सबसे अच्छे पल ढूँढता है", "Lambe video me se sabse acche pal dhoondhta hai"), Modifier.fillMaxWidth()) { onOpen(Screen.BestClips) }
            ActionCard("✂️", s.navAutocut, tr("Removes silent parts from a recording", "रिकॉर्डिंग से चुप्पी वाले हिस्से हटाता है", "Recording se chuppi wale hisse hatata hai"), Modifier.fillMaxWidth()) { onOpen(Screen.Autocut) }
            if (com.jugnuclip.app.ui.components.isPhone) ActionCard("🎵", saveAudioName(), tr("Pick a video and keep only its sound: MP3, AAC or WAV", "Video चुनें और सिर्फ़ उसकी आवाज़ रखें: MP3, AAC या WAV", "Video chunein aur sirf uski aawaz rakhein: MP3, AAC ya WAV"), Modifier.fillMaxWidth()) { onOpen(Screen.SaveAudio) }
            Text(tr("After Text to Reel", "टेक्स्ट से रील के बाद", "Text to Reel ke baad"), Modifier.padding(top = 10.dp), fontSize = 15.sp, fontWeight = FontWeight.Bold)
            ActionCard("🎞", s.navEditor, s.descEditor, Modifier.fillMaxWidth()) { onOpen(Screen.Editor) }
            ActionCard("🎬", s.navRender, s.descMakeReel, Modifier.fillMaxWidth()) { onOpen(Screen.MakeReel) }
        }
    }
}

internal fun smartToolsName() = tr("Smart tools", "स्मार्ट टूल", "Smart tools")

/** Bina form wali screens ka bada naam. */
@Composable
internal fun ScreenTitle(text: String) = Text(text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
