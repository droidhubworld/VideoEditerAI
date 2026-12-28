package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.test.*

class TimelineModelTest {
    private fun sc(v: String, d: Double, start: Double = 0.0, speed: Double = 1.0) = Clip(v, start, speed, "in", d, listOf(TextItem(v)))
    private val timeline = Timeline(clips = listOf(sc("a", 3.0), sc("b", 4.0, start = 2.0, speed = 2.0), sc("c", 2.0)))
    private fun Timeline.names() = clips.map { it.source }

    @Test fun positions() {
        assertEquals(listOf(0.0, 3.0, 7.0), TimelineModel.starts(timeline))
        assertEquals(0, TimelineModel.sceneAt(timeline, 2.9)); assertEquals(1, TimelineModel.sceneAt(timeline, 3.0)); assertEquals(2, TimelineModel.sceneAt(timeline, 99.0))
    }

    @Test fun splitContinuesTheSameVideo() {
        val r = TimelineModel.split(timeline, 4.0)
        assertEquals(listOf("a", "b", "b", "c"), r.names())
        assertEquals(1.0, r.clips[1].duration); assertEquals(3.0, r.clips[2].duration); assertEquals(4.0, r.clips[2].start)
        assertTrue(r.clips[2].texts.isEmpty()); assertEquals(timeline.totalSeconds, r.totalSeconds)
        assertFalse(TimelineModel.canSplit(timeline, 3.2))
    }

    @Test fun trimAndResizeStayInRange() {
        val t = TimelineModel.trimStart(timeline, 1, 1.0)
        assertEquals(4.0, t.clips[1].start); assertEquals(3.0, t.clips[1].duration)
        assertEquals(5.0, TimelineModel.trimStart(timeline, 1, -9.0).clips[1].duration)   // video ke 0 se peeche nahi
        assertEquals(TimelineModel.MIN, TimelineModel.setDuration(timeline, 0, -5.0).clips[0].duration)
    }

    @Test fun dragReorders() {
        assertEquals(0, TimelineModel.dropIndex(timeline, 0, 0.5))
        assertEquals(2, TimelineModel.dropIndex(timeline, 0, 6.5))
        assertEquals(0, TimelineModel.dropIndex(timeline, 2, -7.0))
        assertEquals(listOf("b", "c", "a"), TimelineModel.move(timeline, 0, 2).names())
    }

    @Test fun clipCanBeHoursLong() {
        val long = TimelineModel.setDuration(timeline, 0, 7200.0)
        assertEquals(7200.0, long.clips[0].duration)
        val cut = TimelineModel.split(long, 3600.0)
        assertEquals(listOf(3600.0, 3600.0), cut.clips.take(2).map { it.duration })
        assertEquals(7190.0, TimelineModel.trimStart(long, 0, 10.0).clips[0].duration)
    }

    @Test fun undoRedo() {
        val h = History(timeline).push(TimelineModel.delete(timeline, 0))
        assertTrue(h.dirty); assertEquals(timeline, h.undo().present); assertFalse(h.undo().dirty); assertEquals(h.present, h.undo().redo().present)
    }

    /** Popup khula, badlav hua, autosave ne likh diya, phir ✕: file me radd kiya hua hai, isliye "badla hua" dikhna chahiye. */
    @Test fun cancelAfterAutosaveIsDirty() {
        val opened = History(Timeline(clips = listOf(Clip("a.mp4"))))
        val changed = opened.push(opened.present.copy(canvas = "#FFFFFF"))
        val onDisk = changed.copy(saved = changed.present)   // autosave
        assertFalse(onDisk.dirty)
        val cancelled = opened.after(onDisk)
        assertEquals(opened.present, cancelled.present); assertTrue(cancelled.dirty)
        assertFalse(changed.after(onDisk).dirty)             // wahi halat dobara: likhne ko kuchh nahi
    }
}
