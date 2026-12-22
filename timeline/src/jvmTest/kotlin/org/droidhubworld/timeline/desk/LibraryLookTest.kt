package org.droidhubworld.timeline.desk

import androidx.compose.ui.input.key.Key
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.desktop.Dock
import kotlin.test.Test

/** Phase 3: har tab ki tasveer (p3-<tab><n>.png), design se milane ke liye. */
class LibraryLookTest {
    @Test fun look() = desk(REEL) {
        save("p3-media")
        for ((d, n) in listOf(Dock.AUDIO to 3, Dock.VOICE to 1, Dock.TEXT to 3, Dock.STICKERS to 3, Dock.EFFECTS to 3, Dock.TRANSITIONS to 2, Dock.PRESETS to 4)) for (t in 0 until n) { open(d, t); save("p3-${d.name.lowercase()}$t") }
    }

    /** Sabse chhoti window: kuch kate ya chhupe nahi. */
    @Test fun small() = desk(REEL, w = 900, h = 520) {
        for (d in Dock.entries) { open(d); save("p3-small-${d.name.lowercase()}") }
    }
}
