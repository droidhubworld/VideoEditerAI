package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.CropRect
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CropDragTest {
    // khadi video par 1:1, daayen kinare se sata dabba
    private val box = CropRect(0.5, 0.3, 0.5, 0.28125)
    private val lock = 0.5 / 0.28125   // 1:1, fraction me

    @Test fun cornerGrowsPastTheEdge() {
        val grown = box.drag(1, 1, 0.3, 0.0, lock, slide = true)
        assertEquals(0.8, grown.w, 1e-9)
        assertTrue(grown.x + grown.w <= 1.0 + 1e-9, "$grown")
        assertEquals(0.5, box.drag(1, 1, 0.3, 0.0, lock).w, 1e-9, "desktop pehle jaisa")
    }

    @Test fun cornerFollowsUpDownToo() {
        assertTrue(box.drag(1, 1, 0.0, 0.1, lock, slide = true).w > box.w)
    }
}
