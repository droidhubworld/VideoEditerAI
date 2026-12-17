package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MotionMaskTest {
    @Test fun keyframesMoveBetweenTwoPoints() {
        var keys = Keys.toggle("", 1.0)
        keys = Keys.set(keys, 3.0) { it.copy(x = 0.4, scale = 2.0) }
        val middle = Keys.pose("", "", keys, 2.0, 5.0)
        assertTrue(abs(middle.dx - 0.2f) < 0.001f && abs(middle.scale - 1.5f) < 0.001f)
        assertEquals(0, Keys.between(keys, 2.0))
        assertEquals(-1, Keys.between(keys, 3.5))
        assertTrue(Keys.pose("", "", Keys.ease(keys, 0, "quadin"), 2.0, 5.0).dx < 0.11f)
        assertEquals("", Keys.toggle(Keys.toggle("", 1.0), 1.0))
    }

    @Test fun splitAndSpeedKeepKeyframes() {
        val keys = Keys.set(Keys.set("", 0.0) { it }, 4.0) { it.copy(x = 0.8) }
        val t = TimelineModel.split(Timeline(clips = listOf(Clip("a.mp4", duration = 4.0, keys = keys))), 1.0)
        assertTrue(abs(Keys.value(Keys.parse(t.clips[0].keys), 1.0).x - 0.2) < 0.001)
        assertTrue(abs(Keys.value(Keys.parse(t.clips[1].keys), 0.0).x - 0.2) < 0.001)
        val fast = TimelineModel.withSpeed(Clip("a.mp4", duration = 4.0, keys = keys), 2.0)
        assertEquals(2.0, Keys.parse(fast.keys).last().t)
    }

    @Test fun everyEaseStartsAtZeroAndEndsAtOne() {
        for (id in Ease.IDS) assertTrue(abs(Ease.at(id, 0.0)) < 0.01 && abs(Ease.at(id, 1.0) - 1) < 0.01, id)
    }

    @Test fun everyMaskShowsItsOwnPartAndReverses() {
        for (id in Mask.SHAPES) {
            val m = Mask.start(id)
            assertEquals(m, Mask.parse(m.write()), id)
            val a = m.alphas(40, 40); val b = m.copy(reverse = true).alphas(40, 40)
            assertTrue(a.any { it == 255 } && a.any { it == 0 }, id)
            assertTrue(a.indices.all { abs(a[it] + b[it] - 255) <= 1 }, id)
        }
        val line = Mask.start("line").alphas(20, 20)
        assertTrue(line[5 * 20 + 10] == 255 && line[15 * 20 + 10] == 0)
    }
}
