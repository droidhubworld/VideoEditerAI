@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
package com.jugnuclip.app.desk

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jugnuclip.app.i18n.*
import com.jugnuclip.app.templates.*
import com.jugnuclip.app.ui.components.AppTheme
import com.jugnuclip.app.ui.components.Brand
import com.jugnuclip.app.timeline.toReel
import java.io.File
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.testkit.*
import org.droidhubworld.timeline.ui.TemplateArt
import kotlin.test.*

/** Template gallery aur sabhi 40 dhaanche x mizaaj, sabse lambe shabdon ke saath (tasveer build/shots/tpl-*.png). */
class TemplateGalleryTest {
    private fun shot(name: String, lang: Lang, w: Int, h: Int, act: (TestScene) -> Unit = {}, content: @androidx.compose.runtime.Composable () -> Unit) = onUi {
        val before = AppLang.current
        AppLang.current = lang
        try {
            val scene = TestScene(w, h) { ProvideStrings(LanguageState().apply { this.lang = lang }) { AppTheme { content() } } }
            repeat(5) { scene.settle(); Thread.sleep(200) }
            act(scene); scene.save(name)
            scene.close()
        } finally { AppLang.current = before }
    }

    @Test fun gallery() {
        var picked: Template? = null
        shot("tpl-gallery", Lang.HI, 1200, 860) { TemplateGallery({}) { picked = it } }
        shot("tpl-gallery-phone", Lang.EN, 390, 844, { it.click(95f, 400f) }) { TemplateGallery({}) { picked = it } }
        assertNotNull(picked)
    }

    /** Har dhaanche ki ek clip wali reel (`build/shots/tpl-reel.json`): export ki asli jaanch `Tools/makereel.py` se. SAMPLE = video ka path. */
    @Test fun sampleReel() {
        val before = AppLang.current
        AppLang.current = Lang.HI
        try {
            val clips = mutableListOf<Clip>(); val overlays = mutableListOf<Overlay>()
            var at = 0.0
            LAYOUTS.forEachIndexed { i, layout ->
                val made = Template(OCCASIONS[i * 5], layout, MOODS[i % MOODS.size]).apply(Timeline(clips = listOf(Clip("SAMPLE", duration = 2.0))))
                clips += made.clips[0].copy(transition = if (i > 0) MOODS[i % MOODS.size].transition else "")
                overlays += made.overlays.map { it.copy(start = at) }
                at += 2.0
            }
            File("build/shots").mkdirs()
            File("build/shots/tpl-reel.json").writeText(Timeline(clips = clips, overlays = overlays).toReel().toJson())
        } finally { AppLang.current = before }
    }

    @Test fun everyDesign() {
        for (lang in listOf(Lang.EN, Lang.HI)) {
            shot("tpl-designs-${lang.name.lowercase()}", lang, 1200, 1400) {
                val longest = OCCASIONS.maxBy { it.head.get().length }
                Column(Modifier.fillMaxSize().background(Brand.Back).padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MOODS.forEach { mood ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            LAYOUTS.forEach { layout ->
                                val t = Template(longest, layout, mood)
                                TemplateArt(t.opening(), mood.back.first, mood.back.second, t.sticker?.first?.source, STICKER_X, layout.stickerY, t.sticker?.second ?: 0.0,
                                    Modifier.width(142.dp).aspectRatio(9f / 16f))
                            }
                        }
                    }
                }
            }
        }
    }
}
