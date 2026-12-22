package org.droidhubworld.timeline.desk

import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.desktop.*
import kotlin.test.Test

/** Phase 11: Pro tools ke panel. */
class ProDeskTest {
    private val base = Timeline(format = "16:9", captionStyle = "box", clips = listOf(Clip(source = "a.mp4", duration = 10.0, motion = "none")),
        captions = listOf(Caption(1.0, 2.0, "aaj hum sikhenge"), Caption(4.0, 5.0, "video editing")), markers = listOf(3.0, 6.0),
        voices = listOf(Voice("dhol.mp3", 0.0, 10.0)), shelf = mapOf("dhol.mp3" to "music"))

    private fun shot(tool: Int, name: String, body: Desk.() -> Unit = {}) = desk(base, w = 1500, h = 1000) {
        DeskLayout.pro = tool; settle(40); save("p11-$name"); body()
    }

    @Test fun list() = shot(0, "list")
    @Test fun markers() = shot(1, "markers")
    @Test fun ducking() = shot(2, "duck")
    @Test fun scenes() = shot(3, "scenes")
    @Test fun mixer() = shot(4, "mixer")
    @Test fun scopes() = shot(5, "scopes")
    @Test fun textEdit() = shot(6, "text")
    @Test fun reframe() = shot(7, "reframe")
}
