package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.Desk
import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.model.Key
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals

/** V11 bindu 7: playhead aakhri keyframe par ho to sheet kholne par wahin rahe, aur badlav usi keyframe me ho. */
class PhoneKeyEndTest {
    private fun keys(end: Double) = Keys.write(listOf(Key(0.0), Key(end)))
    private fun Desk.half() = click(195f, near("Done", 101f))   // Opacity sheet ka beech
    private fun Desk.lastOnly(name: String, keys: String) {
        val k = Keys.parse(keys)
        check(name, k.size == 2 && k[0].alpha == 1.0 && abs(k[1].alpha - .5) < .02, keys)
    }

    @Test fun projectEnd() = desk(Timeline(clips = listOf(Clip("a.mp4", duration = 3.0, keys = keys(3.0)))), w = 390, h = 844) {
        click(230f, 744f); drag(300f, 640f, 40f, 640f); settle(40)
        tool("Opacity"); half(); save("v11-7-end")
        lastOnly("sirf aakhri keyframe", now.clips[0].keys)
    }

    /** Beech wali clip ka ant: usi pal agli clip shuru hoti hai. */
    @Test fun middleClip() = desk(Timeline(clips = listOf(Clip("a.mp4", duration = 1.0, keys = keys(1.0)), Clip("b.mp4", duration = 5.0))), w = 390, h = 844) {
        click(230f, 744f); drag(300f, 640f, 230f, 640f)
        tool("Opacity"); half()
        lastOnly("sirf aakhri keyframe", now.clips[0].keys)
    }

    @Test fun enter() {
        assertEquals(null, enter(2.0, 1.0, 3.0))          // andar: mat hilo
        assertEquals(null, enter(1.0, 1.0, 3.0))
        assertEquals(1.0, enter(0.5, 1.0, 3.0))           // bahar: shuru par
        assertEquals(1.0, enter(4.5, 1.0, 3.0))
        assertEquals(3.98, enter(4.0, 1.0, 3.0)!!, 1e-6)  // theek ant par: aakhri frame, shuru nahi
    }
}
