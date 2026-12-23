package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.desk.FakeHost
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.testkit.*
import org.droidhubworld.timeline.ui.TimelineEditor
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.test.Test
import kotlin.test.assertEquals

/** Phone M1: khali screen aur clips wali screen, phone ke naap par (tasveer build/shots/m1-*.png). */
class PhoneHomeTest {
    private val clips = Timeline(clips = listOf(Clip("a.mp4", duration = 4.0), Clip("b.mp4", duration = 5.0)))

    @Test fun empty() = desk(Timeline(), w = 390, h = 844) { save("m1-empty") }
    @Test fun small() = desk(Timeline(), w = 340, h = 700) { save("m1-small") }
    @Test fun filled() = desk(clips, w = 390, h = 844) { save("m1-clips") }
    @Test fun menu() = desk(clips, w = 390, h = 844) { click(360f, 30f); save("m1-menu") }
    @Test fun picked() = desk(clips, w = 340, h = 700) { click(220f, 595f); save("m1-picked") }

    /** Clip chuni ho tab bhi upar ka Export dabe (preview ki ungli wali parat ek baar uske upar aa gayi thi). */
    @Test fun exportWhilePicked() = onUi {
        var h by mutableStateOf(History(clips)); var exported = 0
        val scene = TestScene(390, 844) { TimelineEditor(h, { h = it }, FakeHost(), { exported++ }) }
        try {
            scene.settle(30); scene.click(220f, 738f); scene.settle(10); scene.save("m1-export-picked")
            scene.click(285f, 30f); scene.settle(20); scene.save("m1-export-open")
            var y = 830f
            while (exported == 0 && y > 700f) { scene.click(195f, y); y -= 10f }
            assertEquals(1, exported, "clip chuni hone par Export nahi khula")
        } finally { scene.close() }
    }
}
