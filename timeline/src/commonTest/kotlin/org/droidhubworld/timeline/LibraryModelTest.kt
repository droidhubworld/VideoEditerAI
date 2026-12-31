package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LibraryModelTest {
    @Test fun srt() {
        val made = Subtitles.parse("\uFEFF1\r\n00:00:01,000 --> 00:00:02,500\r\n<i>नमस्ते</i> दोस्तों!\r\nआज का vlog\r\n\r\n2\r\n01:00:04,120 --> 01:00:06,000\r\nHello\r\n")
        assertEquals(listOf(Caption(1.0, 2.5, "नमस्ते दोस्तों! आज का vlog"), Caption(3604.12, 3606.0, "Hello")), made)
    }

    @Test fun vtt() {
        val made = Subtitles.parse("WEBVTT\n\nNOTE kuchh bhi\n\nid-1\n00:01.200 --> 00:03.400 align:start\n<v Anand>Pehli line\n\n00:05.000 --> 00:05.000\nkhali samay\n\ngalat line\n")
        assertEquals(listOf(Caption(1.2, 3.4, "Pehli line")), made)
        assertTrue(Subtitles.parse("").isEmpty())
    }

    @Test fun tidyCaptions() {
        val lines = listOf(Caption(0.0, 1.0, "Namaste, doston!"), Caption(3.0, 4.0, "..."), Caption(5.0, 6.0, "Chalo."))
        assertEquals(lines, Captions.tidy(lines, gaps = true, punctuation = true))
        assertEquals(listOf(Caption(0.0, 3.0, "Namaste doston"), Caption(5.0, 6.0, "Chalo")), Captions.tidy(lines, gaps = false, punctuation = false))
    }

    @Test fun presetsKeepTheirLook() {
        val clip = Clip("a.mp4", filter = "warm", adjust = mapOf("contrast" to 0.2, "tint" to 0.0), motion = "vhs", animIn = "fade", volume = 0.4)
        val back = Presets.decode(Presets.encode(listOf(Presets.of("Meri\tvlog", clip)))).single()
        assertEquals("Meri vlog", back.name)
        assertEquals(clip.copy(adjust = mapOf("contrast" to 0.2), volume = 1.0), back.on(Clip("a.mp4")))
        assertEquals("", Presets.of("x", Clip("a.mp4", motion = "none")).on(Overlay("p.png", motion = "blur")).motion)
        // app ke apne rang effect ko nahi chhedte
        assertEquals("vhs", Presets.COLOR.first().on(clip).motion)
        assertTrue(Presets.decode("kharab\nline").isEmpty())
    }

    @Test fun shelvesKnowOnlyRealThings() {
        assertTrue(Shelves.EFFECTS.flatten().all { it in Effects.IDS && it != "none" })
        assertTrue(Shelves.STICKERS.flatten().all { id -> Stickers.all.any { it.id == id } })
        assertEquals(AudioFx.VOICES.toSet(), Shelves.VOICES.flatten().toSet())
        for (g in 0..3) assertTrue(Transitions.IDS.count { it.isNotEmpty() && Shelves.transition(it, g) } >= 4, "group $g")
        val alone = Transitions.IDS.filter { id -> id.isNotEmpty() && (0..3).none { Shelves.transition(id, it) } }
        assertTrue(alone.isEmpty(), "kisi tab me nahi: $alone")
        assertTrue(Presets.PHONE.all { p -> p.adjust.keys.all(Adjust::known) && FilterPro.of(p.filter) != null && p.key !in (Presets.COLOR + Presets.BUNDLES).map { it.key } })
        assertTrue((Presets.COLOR + Presets.BUNDLES).all { p -> p.adjust.keys.all { it in Adjust.IDS } && p.filter in Filters.IDS && (p.motion ?: "none") in Effects.IDS })
        assertTrue(TitleStyles.TEMPLATES.all { t -> TitleStyles.GROUPS.containsAll(t.groups) && (t.sticker.isEmpty() || Stickers.all.any { it.id == t.sticker }) })
    }
}
