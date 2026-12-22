package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.test.*

class CaptionLinesTest {
    private val lines = listOf(Caption(0.0, 2.0, "aaj hum sikhenge video"), Caption(2.5, 4.0, "Video editing"))

    @Test fun replaceCountsAndIgnoresCase() {
        val (next, count) = CaptionLines.replace(lines, "video", "film")
        assertEquals(2, count)
        assertEquals(listOf("aaj hum sikhenge film", "film editing"), next.map { it.text })
        assertEquals(1, CaptionLines.replace(lines, "video editing", "").first.size)
    }

    @Test fun splitAndJoin() {
        val two = CaptionLines.split(lines, 0)
        assertEquals(3, two.size)
        assertEquals(two[0].end, two[1].start)
        assertEquals("aaj hum", two[0].text)
        assertEquals(lines[0], CaptionLines.join(two, 0)[0])
    }

    @Test fun addOnlyInFreeRoom() {
        assertNull(CaptionLines.add(lines, 1.0, 10.0, "x"))
        assertEquals(2.5, CaptionLines.add(lines, 2.0, 10.0, "x")!![1].end)
        assertEquals(3, CaptionLines.add(lines, 8.0, 10.0, "x")!!.size)
    }

    @Test fun nudgeStaysBetweenNeighbours() {
        assertEquals(2.0, CaptionLines.nudge(lines, 1, true, -5.0, 10.0)[1].start)
        assertEquals(2.5, CaptionLines.nudge(lines, 0, false, 5.0, 10.0)[0].end)
    }

    @Test fun srtReadsBack() {
        assertEquals(lines, Subtitles.parse(CaptionLines.srt(lines)))
    }
}
