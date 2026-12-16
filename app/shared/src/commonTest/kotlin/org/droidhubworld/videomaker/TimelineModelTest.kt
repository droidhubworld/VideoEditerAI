package org.droidhubworld.videomaker

import org.droidhubworld.videomaker.model.Line
import org.droidhubworld.videomaker.model.Reel
import org.droidhubworld.videomaker.model.Scene
import org.droidhubworld.videomaker.ui.editor.History
import org.droidhubworld.videomaker.ui.editor.TimelineModel
import kotlin.test.*

class TimelineModelTest {
    private fun sc(v: String, d: Double, start: Double = 0.0, speed: Double = 1.0) = Scene(v, start, speed, "in", d, listOf(Line(v)))
    private val reel = Reel(scenes = listOf(sc("a", 3.0), sc("b", 4.0, start = 2.0, speed = 2.0), sc("c", 2.0)))
    private fun Reel.names() = scenes.map { it.video }

    @Test fun positions() {
        assertEquals(listOf(0.0, 3.0, 7.0), TimelineModel.starts(reel))
        assertEquals(0, TimelineModel.sceneAt(reel, 2.9)); assertEquals(1, TimelineModel.sceneAt(reel, 3.0)); assertEquals(2, TimelineModel.sceneAt(reel, 99.0))
    }

    @Test fun splitContinuesTheSameVideo() {
        val r = TimelineModel.split(reel, 4.0)
        assertEquals(listOf("a", "b", "b", "c"), r.names())
        assertEquals(1.0, r.scenes[1].duration); assertEquals(3.0, r.scenes[2].duration); assertEquals(4.0, r.scenes[2].start)
        assertTrue(r.scenes[2].lines.isEmpty()); assertEquals(reel.totalSeconds, r.totalSeconds)
        assertFalse(TimelineModel.canSplit(reel, 3.2))
    }

    @Test fun trimAndResizeStayInRange() {
        val t = TimelineModel.trimStart(reel, 1, 1.0)
        assertEquals(4.0, t.scenes[1].start); assertEquals(3.0, t.scenes[1].duration)
        assertEquals(5.0, TimelineModel.trimStart(reel, 1, -9.0).scenes[1].duration)   // video ke 0 se peeche nahi
        assertEquals(TimelineModel.MIN, TimelineModel.setDuration(reel, 0, -5.0).scenes[0].duration)
    }

    @Test fun dragReorders() {
        assertEquals(0, TimelineModel.dropIndex(reel, 0, 0.5))
        assertEquals(2, TimelineModel.dropIndex(reel, 0, 6.5))
        assertEquals(0, TimelineModel.dropIndex(reel, 2, -7.0))
        assertEquals(listOf("b", "c", "a"), TimelineModel.move(reel, 0, 2).names())
    }

    @Test fun undoRedo() {
        val h = History(reel).push(TimelineModel.delete(reel, 0))
        assertTrue(h.dirty); assertEquals(reel, h.undo().present); assertFalse(h.undo().dirty); assertEquals(h.present, h.undo().redo().present)
    }
}
