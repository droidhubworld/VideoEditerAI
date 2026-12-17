package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.test.*

class TransitionsTest {
    private fun area(xy: FloatArray): Float {
        var sum = 0f
        for (i in xy.indices step 2) { val j = (i + 2) % xy.size; sum += xy[i] * xy[j + 1] - xy[j] * xy[i + 1] }
        return kotlin.math.abs(sum) / 2
    }

    @Test fun endsWithTheOldFrameGone() {
        Transitions.IDS.drop(1).forEach { id ->
            val pose = Transitions.pose(id, 1f)
            val region = Transitions.region(pose, 90f, 160f)
            val inFrame = region != null && when (pose.mask) {
                TransitionMask.CIRCLE -> false   // ghera frame se bada ho chuka
                else -> area(region) > 1f
            }
            assertTrue(pose.alpha == 0f || pose.shiftX == -1f || pose.shiftY == -1f || (pose.mask != TransitionMask.NONE && !inFrame), id)
            assertEquals(0f, pose.cover, id)
        }
    }

    @Test fun masksShrinkTheOldFrame() {
        assertEquals(7200f, area(Transitions.region(Transitions.pose("wipeup", .5f), 90f, 160f)!!), 1f)
        assertEquals(7200f, area(Transitions.region(Transitions.pose("diagonal", .5f), 90f, 160f)!!), 1f)
    }

    @Test fun lengthFollowsTheSliderButNeverHalfTheClip() {
        assertEquals(1.5, Transitions.seconds(Clip("a", duration = 4.0, transition = "circle", transitionSeconds = 1.5)))
        assertEquals(1.0, Transitions.seconds(Clip("a", duration = 2.0, transition = "circle", transitionSeconds = 2.0)))
        assertEquals(0.0, Transitions.seconds(Clip("a", duration = 4.0)))
    }

    @Test fun totalLengthDoesNotChangeAndSplitDoesNotRepeatIt() {
        val t = Timeline(clips = listOf(Clip("a", duration = 4.0), Clip("b", duration = 4.0, transition = "slide")))
        assertEquals(8.0, t.totalSeconds)
        assertEquals(0.5, Transitions.seconds(t.clips[1]))
        val split = TimelineModel.split(t, 6.0)
        assertEquals(listOf("", "slide", ""), split.clips.map { it.transition })
    }
}
