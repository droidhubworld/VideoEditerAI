package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.Desk
import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** V11 bindu 9: Split sirf player bar me (✂), aur jo chuna hai wahi kate. */
class PhoneSplitTest {
    private val t = Timeline(clips = listOf(Clip("a.mp4", duration = 6.0)),
        overlays = listOf(Overlay("/v/pic.jpg", start = 0.0, duration = 3.0)), voices = listOf(Voice("/v/voice-100.wav", 0.0, 4.0)))
    private fun Desk.cut() = click(124f, 498f)
    private fun Desk.toOne() = drag(300f, 560f, 230f, 560f)   // playhead 1.0 s par
    private fun Desk.counts() = Triple(now.clips.size, now.overlays.size, now.voices.size)
    private fun Desk.only(name: String, want: Triple<Int, Int, Int>) = check(name, counts() == want, counts())

    @Test fun nothingPicked() = desk(t, w = 390, h = 844) { toOne(); cut(); only("kuchh na chuna: main clip", Triple(2, 1, 1)) }
    @Test fun clip() = desk(t, w = 390, h = 844) {
        toOne(); click(280f, mainY); check("Split neeche nahi", shows("Delete") && !shows("Split")); save("v11-9-clip")
        cut(); only("main clip", Triple(2, 1, 1))
    }
    @Test fun overlay() = desk(t, w = 390, h = 844) {
        toOne(); val at = place("pic")!!.center; click(at.x + 60, at.y); check("Split neeche nahi", shows("Delete") && !shows("Split"))
        cut(); only("sirf overlay", Triple(1, 2, 1)); check("1 s par", now.overlays.map { it.duration }.sorted() == listOf(1.0, 2.0), now.overlays)
    }
    @Test fun sticker() = desk(t.copy(overlays = listOf(Overlay(Stickers.all.first().source, start = 0.0, duration = 3.0))), w = 390, h = 844) {
        toOne(); val at = place("Sticker")!!.center; check("patti par", at.y < 720, at)
        click(at.x, at.y); check("chuna", shows("Delete")); cut(); only("sirf sticker", Triple(1, 2, 1))
    }
    @Test fun voice() = desk(t, w = 390, h = 844) {
        toOne(); val at = place("Voiceover")!!.center; check("patti par", at.y < 720, at); click(at.x + 80, at.y); check("Split neeche nahi", shows("Delete") && !shows("Split")); save("v11-9-voice")
        cut(); only("sirf aawaz", Triple(1, 1, 2))
    }
    /** Chuni cheez playhead ke neeche na ho: kuchh na kate. */
    @Test fun elsewhere() = desk(t.copy(overlays = listOf(Overlay("/v/pic.jpg", start = 2.0, duration = 3.0))), w = 390, h = 844) {
        toOne(); val at = place("pic")!!.center; click(at.x, at.y); cut(); only("kuchh nahi kata", Triple(1, 1, 1))
    }
}
