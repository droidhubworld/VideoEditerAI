package com.jugnuclip.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jugnuclip.app.engine.AppProject
import com.jugnuclip.app.i18n.LocalStrings
import com.jugnuclip.app.i18n.tr
import com.jugnuclip.app.ui.components.ActionCard
import com.jugnuclip.app.ui.components.AppBackground
import com.jugnuclip.app.ui.components.PillButton

/** Project ke andar: video banane ke saare kadam, har ek ek card. */
@Composable
fun ProjectScreen(project: AppProject, reelReady: Boolean, needClips: Boolean, onBack: () -> Unit, onOpen: (Screen) -> Unit) {
    val s = LocalStrings.current
    val steps = listOf(
        Step("✍️", s.navText2Reel, s.descText2Reel, Screen.Text2Reel),
        // Naya kadam: sirf jab reel.json bani ho par kisi scene me video na ho
        *(if (needClips) arrayOf(Step("🎯", s.clipsTitle, s.clipsDesc, Screen.Clips)) else emptyArray<Step>()),
        Step("🎞", s.navEditor, if (reelReady) s.descEditor else s.needReelFirst, Screen.Editor, reelReady),
        // hamesha khula: script ke bina bhi yahin se edit shuru hota hai (naya project khali timeline se)
        Step("🎚", s.tl.title, if (needClips) s.clipsFirst else tr("Timeline, text, music, effects and export", "Timeline, text, संगीत, effects और export", "Timeline, text, music, effects aur export"), Screen.Timeline, !needClips),
        Step("🎬", s.navRender, if (!reelReady) s.needReelFirst else if (needClips) s.clipsFirst else s.descMakeReel, Screen.MakeReel, reelReady && !needClips),
    )
    AppBackground {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val cols = if (maxWidth >= 900.dp) 2 else 1
            val side = if (com.jugnuclip.app.ui.components.isPhone) 16.dp else 28.dp
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.safeDrawing).padding(side), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BackPill(s.projBack, onBack)   // hamesha upar: screen badalne par hilta nahi
                ScreenTitle(project.name)
                steps.chunked(cols).forEachIndexed { r, row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEachIndexed { c, st -> ActionCard(st.emoji, st.title, st.desc, Modifier.weight(1f), st.enabled, "${s.projStepWord} ${r * cols + c + 1}") { onOpen(st.screen) } }
                        if (row.size < cols) Spacer(Modifier.weight((cols - row.size).toFloat()))
                    }
                }
            }
        }
    }
}

private class Step(val emoji: String, val title: String, val desc: String, val screen: Screen, val enabled: Boolean = true)

@Composable
internal fun BackPill(label: String, onClick: () -> Unit) = PillButton("‹  $label", onClick)
