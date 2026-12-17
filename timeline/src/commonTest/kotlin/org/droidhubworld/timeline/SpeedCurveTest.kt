package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import kotlin.math.abs
import kotlin.test.*

class SpeedCurveTest {
    private val t = Timeline(clips = listOf(Clip("a.mp4", start = 2.0, duration = 10.0)))
    private fun near(a: Double, b: Double, by: Double = 0.01) = assertTrue(abs(a - b) <= by, "$a != $b")

    @Test fun curveKeepsTheSameVideo() {
        for (id in SpeedCurve.PRESETS.keys) {
            val c = TimelineModel.withCurve(t.clips[0], id)
            near(c.duration * c.speed, 10.0)
            near(TimelineModel.sourceTime(c, 0.0), 2.0)
            near(TimelineModel.sourceTime(c, c.duration), 12.0)
            near(SpeedCurve.source(id, SpeedCurve.time(id, 0.37)), 0.37, 1e-9)
        }
    }

    @Test fun addedPointsAreUsed() {
        val c = SpeedCurve.custom(listOf(SpeedCurve.Point(0.0, 1.0), SpeedCurve.Point(0.2, 4.0), SpeedCurve.Point(1.0, 1.0)))
        near(SpeedCurve.at(c, 0.2), 4.0); near(SpeedCurve.at(c, 1.0), 1.0)
        assertEquals(3, SpeedCurve.points(c).size); assertEquals(5, SpeedCurve.points("hero").size)
    }

    @Test fun normalSpeedChangesLengthAndRemovesCurve() {
        val c = TimelineModel.withSpeed(TimelineModel.withCurve(t.clips[0], "hero"), 2.0)
        assertEquals("", c.curve); near(c.duration, 5.0)
        near(TimelineModel.withCurve(c, "").duration, 10.0)
    }

    @Test fun splitContinuesWhereItStopped() {
        val c = TimelineModel.withCurve(t.clips[0], "montage")
        val two = TimelineModel.split(t.copy(clips = listOf(c)), c.duration / 2).clips
        near(TimelineModel.sourceTime(two[0], two[0].duration), two[1].start, 0.1)
        near(two[1].start + two[1].duration * two[1].speed, 12.0, 0.1)
        near(two[0].duration + two[1].duration, c.duration, 0.3)
    }
}

class OverlaySpeedCurveTest {
    @Test fun overlayKeepsTheSameVideoAndSplits() {
        val o = TimelineModel.withCurve(Overlay("v.mp4", start = 1.0, duration = 6.0, from = 2.0, total = 20.0), "bullet")
        assertTrue(abs(o.sourceAt(o.start + o.duration) - 8.0) < 0.01)
        val two = TimelineModel.splitOverlay(Timeline(clips = listOf(Clip(duration = 30.0)), overlays = listOf(o)), 0, 1.0 + o.duration / 2).overlays
        assertTrue(abs(two[0].sourceAt(two[0].start + two[0].duration) - two[1].from) < 0.05)
        assertTrue(abs(two[1].from + two[1].duration * two[1].speed - 8.0) < 0.05)
    }
}
