package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Phone M2: paanch pattiyan, baayen ka khana, chuni clip (tasveer build/shots/m2-*.png). */
class PhoneTimelineTest {
    private val full = Timeline(
        clips = listOf(Clip("a.mp4", duration = 4.0, texts = listOf(TextItem("Title: Day Out"))), Clip("b.mp4", duration = 5.0, transition = "fade")),
        overlays = listOf(Overlay("/v/pic.jpg", start = 0.0, duration = 3.0), Overlay("/v/b.mp4", start = 3.2, duration = 4.0)),
        voices = listOf(Voice("/app/sounds/Acoustic_Beat.mp3", 0.0, 8.0), Voice("/v/voice-100.wav", 0.5, 6.0)),
    )

    @Test fun rows() = desk(full, w = 390, h = 844) {
        save("m2-rows")
        drag(300f, 640f, 190f, 640f); save("m2-scrolled")
        // video patti dabakar chuno
        click(250f, mainY); save("m2-picked")
    }
    @Test fun bare() = desk(Timeline(clips = listOf(Clip("a.mp4", duration = 4.0))), w = 340, h = 700) { save("m2-bare") }

    /** Patti badalne ka animation: clip chuno, chhodo, overlay chuno (yahan "LayoutNode not found" crash aaya tha). */
    @Test fun switching() {
        for ((w, h) in listOf(390 to 844, 340 to 700)) desk(full, w = w, h = h) {
            repeat(3) {
                click(w * .64f, h - 100f)   // video clip
                click(40f, h - 30f)         // patti band (⌄)
                click(w * .6f, h - 219f)    // overlay patti
                click(40f, h - 30f)
            }
            check("chal raha hai", true)
        }
    }
}
