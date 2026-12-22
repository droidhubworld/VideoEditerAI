package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PiecesTest {
    private val t = Timeline(clips = listOf(Clip("a.mp4", duration = 4.0), Clip("b.mp4", duration = 3.0)),
        overlays = listOf(Overlay("p.png", start = 1.0, duration = 3.0, locked = true)), voices = listOf(Voice("s.mp3", 2.0, 4.0, total = 6.0)))

    @Test fun clipGoesWhereAsked() {
        val r = Pieces.clip(t, 1).paste(t, 1, 0.0)
        assertEquals(listOf("a.mp4", "b.mp4", "b.mp4"), r.clips.map { it.source })
        assertEquals(1, r.overlays.size)
    }

    @Test fun overlayAtPlayheadIsFreeAndFits() {
        val r = Pieces.overlay(t, 0).paste(t, 0, 5.0)
        assertEquals(5.0, r.overlays[1].start)
        assertEquals(2.0, r.overlays[1].duration)   // video 7 s par khatam
        assertTrue(!r.overlays[1].locked)
        // usi jagah: doosri patti par, tala wali me nahi
        val same = Pieces.overlay(t, 0).paste(t, 0, 1.0)
        assertTrue(TimelineModel.overlayLanes(same.overlays).let { it[0] != it[1] })
    }

    @Test fun nothingFitsAtTheEnd() {
        assertEquals(t, Pieces.overlay(t, 0).paste(t, 0, 7.0))
        assertEquals(t, Pieces.voice(t, 0).paste(t, 0, 6.9))
    }

    @Test fun everythingKeepsItsShape() {
        val all = Pieces.all(t)
        val twice = all.paste(t, 2, 0.0)
        assertEquals(14.0, twice.totalSeconds)
        assertEquals(listOf(1.0, 8.0), twice.overlays.map { it.start })
        assertEquals(listOf(2.0, 9.0), twice.voices.map { it.start })
        val fresh = all.paste(Timeline(), 0, 0.0)
        assertEquals(t.clips, fresh.clips); assertEquals(1.0, fresh.overlays[0].start); assertEquals(2.0, fresh.voices[0].start)
    }
}
