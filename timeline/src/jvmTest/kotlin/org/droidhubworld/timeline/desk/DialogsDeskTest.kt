package org.droidhubworld.timeline.desk

import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.host.DesktopProject
import org.droidhubworld.timeline.testkit.TestScene
import org.droidhubworld.timeline.testkit.onUi
import org.droidhubworld.timeline.ui.desktop.DeskExport
import kotlin.test.Test
import kotlin.test.assertEquals

/** Phase 9: export aur settings dialog. */
class DialogsDeskTest {
    private val base = Timeline(format = "16:9", clips = listOf(Clip(source = "a.mp4", duration = 8.0, motion = "none")))

    @Test fun export() = desk(base, w = 1500, h = 1000) { click(1438f, 53f); save("p9-export") }
    @Test fun settings() = desk(base, w = 1500, h = 1000) { click(1285f, 53f); save("p9-settings") }

    /** Qataar ka button aane par bhi asli "Export" button dikhe aur dabe (ek baar wo bahar dhakel diya gaya tha). */
    @Test fun exportStaysNextToQueue() = onUi {
        var exported = 0; var queued = 0
        val project = DesktopProject("Diwali", {}, folder = "/tmp/diwali", onQueue = { queued++ })
        val scene = TestScene(1100, 780) { DeskExport(ExportSettings(), 26.0, 2160, "16:9", project, {}, {}, { exported++ }, FakeHost()) {} }
        try {
            scene.settle(25); scene.save("p9-export-queue")
            var y = 760f
            while (exported == 0 && y > 400f) { scene.click(860f, y); y -= 10f }
            assertEquals(1, exported, "Export button nahi mila"); assertEquals(0, queued)
            scene.click(690f, y + 10f); assertEquals(1, queued, "Queue button")
        } finally { scene.close() }
    }
}
