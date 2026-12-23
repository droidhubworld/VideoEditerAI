package org.droidhubworld.timeline.desk

import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.StartPanel
import org.droidhubworld.timeline.ui.desktop.*
import kotlin.test.Test
import kotlin.test.assertNull

/** Home ke template se khula project: editor khulte hi uska panel saamne (tasveer build/shots/tpl-*.png). */
class StartPanelTest {
    private val t = Timeline(format = "9:16", captionStyle = "yellow", clips = listOf(Clip("a.mp4", duration = 6.0, motion = "none")))

    @Test fun captionsOnDesktop() {
        StartPanel.ask(StartPanel.CAPTIONS)
        desk(t, w = 1400, h = 900) { check("captions panel", DeskLayout.dock == Dock.TEXT && DeskLayout.tab(Dock.TEXT) == 1, DeskLayout.dock); save("tpl-captions") }
        assertNull(StartPanel.take())   // ek hi baar kaam aata hai
    }

    @Test fun presetsOnDesktop() {
        StartPanel.ask(StartPanel.PRESETS)
        desk(t, w = 1400, h = 900) { check("presets panel", DeskLayout.dock == Dock.PRESETS && DeskLayout.tab(Dock.PRESETS) == 1, DeskLayout.dock); save("tpl-presets") }
    }

    @Test fun captionsOnPhone() {
        StartPanel.ask(StartPanel.CAPTIONS)
        desk(t, w = 390, h = 844) { save("tpl-captions-phone") }
        assertNull(StartPanel.take())
    }
}
