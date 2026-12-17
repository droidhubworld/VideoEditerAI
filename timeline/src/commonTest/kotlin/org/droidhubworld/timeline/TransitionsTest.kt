package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.test.*

class TransitionsTest {
    @Test fun endsWithTheOldFrameGone() {
        Transitions.IDS.drop(1).forEach { id ->
            val p = Transitions.pose(id, 1f)
            assertTrue(p.alpha == 0f || p.visible == 0f || p.shiftX == -1f, id)
            assertEquals(0f, p.black, id)
        }
    }

    @Test fun totalLengthDoesNotChangeAndSplitDoesNotRepeatIt() {
        val t = Timeline(clips = listOf(Clip("a", duration = 4.0), Clip("b", duration = 4.0, transition = "slide")))
        assertEquals(8.0, t.totalSeconds)
        assertEquals(0.5, Transitions.seconds(t.clips[1]))
        val split = TimelineModel.split(t, 6.0)
        assertEquals(listOf("", "slide", ""), split.clips.map { it.transition })
    }
}
