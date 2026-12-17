package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.test.*

class LookTest {
    @Test fun untouchedClipNeedsNoColorWork() = assertNull(Filters.look(Clip()))

    @Test fun contrastKeepsMidGrey() {
        val m = Filters.look("", mapOf("contrast" to 1.0))!!
        assertEquals(.5f, (m[0] + m[1] + m[2]) * .5f + m[9], .001f)
    }

    @Test fun everyAdjustStaysInRange() {
        Adjust.IDS.filter { it !in Adjust.DETAIL }.forEach { assertNotNull(Filters.look("", mapOf(it to 1.0)), it) }
        assertNull(Filters.look("", mapOf("sharpen" to 1.0)))
        assertEquals(1f, Adjust.curve(1f, 1f, 1f))
        assertTrue(Adjust.curve(.2f, 0f, 1f) > .2f)
    }

    @Test fun animationStartsOutsideAndSettles() {
        assertEquals(0f, ClipAnim.pose("fade", "", 0.0, 3.0).alpha)
        assertEquals(AnimPose(), ClipAnim.pose("left", "fade", 1.5, 3.0))
        assertEquals(1f, ClipAnim.pose("", "right", 3.0, 3.0).dx)
    }
}
