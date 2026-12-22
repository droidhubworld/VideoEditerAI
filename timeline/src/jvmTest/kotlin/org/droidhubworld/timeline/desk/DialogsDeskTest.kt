package org.droidhubworld.timeline.desk

import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Phase 9: export aur settings dialog. */
class DialogsDeskTest {
    private val base = Timeline(format = "16:9", clips = listOf(Clip(source = "a.mp4", duration = 8.0, motion = "none")))

    @Test fun export() = desk(base, w = 1500, h = 1000) { click(1438f, 53f); save("p9-export") }
    @Test fun settings() = desk(base, w = 1500, h = 1000) { click(1285f, 53f); save("p9-settings") }
}
