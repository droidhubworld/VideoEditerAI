package org.droidhubworld.timeline.desk

import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.desktop.*
import kotlin.test.Test

/** Phase 10: bada caption editor. */
class CaptionDeskTest {
    private val base = Timeline(format = "16:9", captionStyle = "box", clips = listOf(Clip(source = "a.mp4", duration = 10.0, motion = "none")),
        captions = listOf(Caption(0.0, 2.0, "aaj hum sikhenge video"), Caption(2.5, 4.0, "video editing")))

    @Test fun editor() = desk(base, w = 1500, h = 1000) {
        DeskLayout.captions = true; settle(); save("p10-lines")
        DeskLayout.captions = false; settle(); DeskLayout.captionTab = 1; DeskLayout.captions = true; settle(); save("p10-style")
        DeskLayout.captions = false; settle(); DeskLayout.captionTab = 2; DeskLayout.captions = true; settle(); save("p10-anim")
        check("kuchh nahi badla", now.captions == base.captions, now.captions)
    }

    @Test fun animations() = desk(base, w = 1500, h = 1700) {
        DeskLayout.captionTab = 2; DeskLayout.captions = true; settle(); save("p10-anim-moves")
        click(1420f, 599f); check("pop", now.captionStyle == "box+in.pop", now.captionStyle)
        click(1294f, 787f); check("pulse", now.captionStyle == "box+in.pop+loop.pulse", now.captionStyle)
        click(1294f, 214f); check("naya roop, animation wahi", now.captionStyle == "pill+in.pop+loop.pulse", now.captionStyle)
    }
}
