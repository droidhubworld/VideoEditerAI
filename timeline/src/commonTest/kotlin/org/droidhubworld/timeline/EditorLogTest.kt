package org.droidhubworld.timeline

import org.droidhubworld.timeline.debug.EditorLog
import org.droidhubworld.timeline.model.*
import kotlin.test.*

class EditorLogTest {
    private fun base() = Timeline(clips = listOf(Clip(source = "/x/a.mp4", duration = 4.0), Clip(source = "/x/b.mp4", duration = 3.0)))

    @Test fun recordsBeforeAndDuring() {
        var saved = ""
        EditorLog.available = true; EditorLog.writer = { t, _ -> saved = t; "mem" }
        val h0 = History(base())
        EditorLog.tap("Split", "split", h0.present)            // REC se pehle ki ghatna
        EditorLog.start(h0.present)
        EditorLog.tap("Split", "split", h0.present)
        val split = TimelineModel.split(h0.present, 2.0)
        EditorLog.change(h0, h0.push(split), 2.0, 0)
        // galat badlav: speed 9 aur duration 0.1
        val bad = split.copy(clips = split.clips.mapIndexed { i, c -> if (i == 1) c.copy(speed = 9.0, duration = 0.1) else c })
        val h1 = h0.push(split)
        EditorLog.change(h1, h1.push(bad), 2.5, 1)
        // Delete dabaya par kuchh nahi badla
        EditorLog.tap("Delete", "delete", bad)
        EditorLog.stop(bad)
        EditorLog.available = false

        assertTrue("BEFORE REC" in saved && "TIMELINE WHEN REC WAS PRESSED" in saved && "SUMMARY" in saved)
        assertTrue("TAP" in saved.substringAfter("1. BEFORE REC").substringBefore("2. TIMELINE"), "pehle wali ghatna dikhni chahiye")
        assertTrue("clip[1] ADDED" in saved && "clip[0]: duration 4.0 → 2.0" in saved, saved)
        assertTrue("speed 1.0 → 9.0" in saved && "duration" in saved, saved)
        assertTrue("outside 0.3" in saved && "outside 0.5" in saved, saved)
        println(saved)
    }

    @Test fun expectationCatchesWrongSplit() {
        var saved = ""
        EditorLog.available = true; EditorLog.writer = { t, _ -> saved = t; "mem" }
        val h0 = History(base())
        EditorLog.start(h0.present)
        EditorLog.tap("Split", "split", h0.present)
        EditorLog.change(h0, h0.push(h0.present.copy(clips = h0.present.clips + Clip(source = "c.mp4"))), 1.0, 0)  // 2 -> 3 clips par lambai badli
        EditorLog.stop(h0.present)
        EditorLog.available = false
        assertTrue("EXPECTED after Split" in saved, saved)
    }
}
