package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.Framing
import kotlin.test.Test
import kotlin.test.assertEquals

class FramingTest {
    @Test fun sameShapeMovesOnlyWhenZoomed() {
        assertEquals(0f to 0f, Framing.spare(90f, 160f, 90f, 160f, 0, 1f))
        assertEquals(90f to 160f, Framing.spare(90f, 160f, 90f, 160f, 0, 2f))
    }

    @Test fun wideVideoMovesSidewaysWithoutZoom() {
        val (w, h) = Framing.media(90f, 160f, 16f / 9f)
        val (x, y) = Framing.spare(90f, 160f, w, h, 0, 1f)
        assertEquals(160f * 16 / 9 - 90, x, .01f)
        assertEquals(0f, y)
    }
}
