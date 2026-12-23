package com.jugnuclip.app

import com.jugnuclip.app.model.Reel
import com.jugnuclip.app.templates.*
import com.jugnuclip.app.timeline.toReel
import com.jugnuclip.app.timeline.toTimeline
import org.droidhubworld.timeline.model.*
import kotlin.test.*

class TemplateLibraryTest {
    private val base = Timeline(clips = listOf(Clip("/v/a.mp4", duration = 20.0), Clip("/v/b.jpg", duration = 3.0)))

    @Test fun manyAndEachDifferent() {
        assertTrue(TEMPLATES.size in 1000..2000, "${TEMPLATES.size}")
        assertEquals(TEMPLATES.size, TEMPLATES.map { it.id }.toSet().size)
        // pehle panne par hi alag alag mauke aur alag roop
        assertEquals(24, TEMPLATES.take(24).map { it.occasion.id }.toSet().size)
        assertTrue(TEMPLATES.take(24).map { it.layout.id to it.mood.id }.toSet().size > 12)
    }

    /** Har template sirf wahi naam le jo app (preview aur export) jaanta hai, aur teeno bhasha ka shabd ho. */
    @Test fun everyPartIsOneTheAppKnows() {
        for (m in MOODS) {
            assertContains(Transitions.IDS, m.transition); assertContains(Effects.IDS, m.motion); assertContains(ClipAnim.IN_OUT, m.animIn)
            assertContains(Filters.IDS, m.filter); assertTrue(m.adjust.keys.all { it in Adjust.IDS }, "${m.adjust.keys}")
        }
        for (o in OCCASIONS) {
            assertTrue(Stickers.all.any { it.id == o.sticker }, o.sticker)
            for (words in listOf(o.head, o.sub, o.end)) assertTrue(words.get().isNotBlank())
        }
        assertEquals(OCCASIONS.size, OCCASIONS.map { it.id }.toSet().size)
    }

    @Test fun applyingPutsWordsColoursAndStickerAndSurvivesTheFile() {
        for (t in TEMPLATES) {
            val made = t.apply(base)
            val (first, last) = made.clips
            assertEquals(2, first.texts.size, t.id); assertEquals(1, last.texts.size, t.id)
            assertEquals(t.mood.transition, last.transition); assertEquals("", first.transition)
            assertEquals(t.mood.adjust, first.adjust)
            // lambi video par likhawat 4 second baad hat jati hai, chhoti clip par poori
            assertEquals(4.0, first.texts[0].style.till, t.id); assertEquals(0.0, last.texts[0].style.till, t.id)
            assertEquals(1, made.overlays.size, t.id)
        }
        val made = TEMPLATES[0].apply(base)
        val back = Reel.parse(made.toReel().toJson()).toTimeline()
        assertEquals(made.clips.map { it.texts }, back.clips.map { it.texts.map { x -> x.copy(extra = null) } })
        assertEquals(made.overlays.map { it.source }, back.overlays.map { it.source })
        assertEquals(base.copy(clips = emptyList()), TEMPLATES[0].apply(base.copy(clips = emptyList())))
    }
}
