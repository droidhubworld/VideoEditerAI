package org.droidhubworld.timeline.desk

import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.desktop.*
import kotlin.test.Test

/** Phase 7: Background. */
class BackgroundInspectorTest {
    private val base = Timeline(format = "16:9", clips = listOf(Clip(source = "a.mp4", duration = 8.0, motion = "none", zoom = 0.55)))

    @Test fun tabs() = desk(base, w = 1500, h = 1000) {
        DeskLayout.back = true; settle(); save("p7-blur")
        DeskLayout.backTab = 1; settle(); save("p7-color")
        DeskLayout.backTab = 2; settle(); click(1180f, 250f); save("p7-gradient")
        DeskLayout.backTab = 3; settle(); wait(300); save("p7-image")
    }

    @Test fun dropper() = desk(base, w = 1500, h = 1000) {
        DeskLayout.back = true; DeskLayout.backTab = 1; settle(); DeskLayout.dropping = true; wait(400)
        move(1020f, 330f); wait(100); save("p7-dropper")
        click(700f, 300f); check("click = rang, band", now.canvas.startsWith("#") && !DeskLayout.dropping, now.canvas)
    }
}
