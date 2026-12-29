package com.jugnuclip.app

import com.jugnuclip.app.i18n.AppLang
import com.jugnuclip.app.i18n.Lang
import com.jugnuclip.app.i18n.stringsFor
import com.jugnuclip.app.timeline.editorLabels
import org.droidhubworld.timeline.host.EditorLabels
import org.droidhubworld.timeline.host.Prop
import org.droidhubworld.timeline.host.Shelf
import org.droidhubworld.timeline.host.Word
import org.droidhubworld.timeline.host.prop
import org.droidhubworld.timeline.host.shelf
import org.droidhubworld.timeline.host.word
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Comma / "|" wali soochiyan teeno bhasha me barabar lambi hon, warna galat naam dikhega. */
class EditorStringsTest {
    @Test fun listsHaveTheSameLengthInEveryLanguage() {
        val base = EditorLabels()
        try {
            for (lang in Lang.entries) {
                AppLang.current = lang
                val l = editorLabels(stringsFor(lang))
                assertEquals(Word.entries.size, l.deskMenu.split('|').size, "deskMenu $lang")
                assertTrue(Word.entries.all { l.word(it).isNotBlank() }, "khali shabd $lang")
                assertEquals(Shelf.entries.size, l.deskShelf.split('|').size, "deskShelf $lang")
                assertTrue(Shelf.entries.all { l.shelf(it).isNotBlank() }, "khali library shabd $lang")
                assertEquals(Prop.entries.size, l.deskProps.split('|').size, "deskProps $lang")
                assertTrue(Prop.entries.all { l.prop(it).isNotBlank() }, "khali inspector shabd $lang")
                assertEquals(org.droidhubworld.timeline.model.ClipAnim.run { IN_OUT.size + COMBO.size } + org.droidhubworld.timeline.model.Reveal.IDS.size + org.droidhubworld.timeline.model.ShaderAnim.NAMED.size + org.droidhubworld.timeline.model.Drawing.IDS.size, l.prop(Prop.ANIM_NAMES).split(',').size, "animation ke naam $lang")
                assertEquals(org.droidhubworld.timeline.model.Transitions.MORE.size, l.prop(Prop.JOIN_NAMES).split(',').size, "transition ke naam $lang")
                assertEquals(base.deskNotes.split('|').size, l.deskNotes.split('|').size, "deskNotes $lang")
                for ((name, a, b) in listOf(Triple("deskItems", base.deskItems, l.deskItems), Triple("deskTools", base.deskTools, l.deskTools), Triple("menuItems", base.menuItems, l.menuItems), Triple("menuTitles", base.menuTitles, l.menuTitles), Triple("soonPro", base.soonPro, l.soonPro)))
                    assertEquals(a.split(',').size, b.split(',').size, "$name $lang")
            }
        } finally { AppLang.current = Lang.EN }
    }
}
