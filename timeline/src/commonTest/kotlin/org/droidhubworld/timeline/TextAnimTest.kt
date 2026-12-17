package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.TextAnim
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TextAnimTest {
    @Test fun lineComesInAndCardLeaves() {
        for (anim in listOf("zin", "zout", "fl", "fr")) {
            assertEquals(0f, TextAnim.entry(anim, 0f, .1f).alpha)
            assertEquals(1f, TextAnim.entry(anim, 2f, .1f).alpha)
        }
        assertTrue(TextAnim.entry("fl", .2f, .1f).dx < 0f)
        assertEquals(1f, TextAnim.exit(1f, 3f).alpha)
        assertEquals(0f, TextAnim.exit(3f, 3f).alpha, .01f)
        assertTrue(TextAnim.delay(1, 3, 4.0) > TextAnim.delay(0, 3, 4.0))
    }
}
