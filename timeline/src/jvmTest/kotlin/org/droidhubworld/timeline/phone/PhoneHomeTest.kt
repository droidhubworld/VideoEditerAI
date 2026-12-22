package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Phone M1: khali screen aur clips wali screen, phone ke naap par (tasveer build/shots/m1-*.png). */
class PhoneHomeTest {
    private val clips = Timeline(clips = listOf(Clip("a.mp4", duration = 4.0), Clip("b.mp4", duration = 5.0)))

    @Test fun empty() = desk(Timeline(), w = 390, h = 844) { save("m1-empty") }
    @Test fun small() = desk(Timeline(), w = 340, h = 700) { save("m1-small") }
    @Test fun filled() = desk(clips, w = 390, h = 844) { save("m1-clips") }
    @Test fun menu() = desk(clips, w = 390, h = 844) { click(360f, 30f); save("m1-menu") }
    @Test fun picked() = desk(clips, w = 340, h = 700) { click(220f, 595f); save("m1-picked") }
}
