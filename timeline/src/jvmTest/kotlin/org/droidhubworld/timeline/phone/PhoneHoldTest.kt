@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
package org.droidhubworld.timeline.phone

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.*
import org.droidhubworld.timeline.desk.Desk
import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import kotlin.math.abs
import kotlin.test.Test

/** V11 bindu 10: patti dabakar khiskao; pehle se chuni ho ya na ho, dono me ek jaisa. 1 s = 70 px. */
class PhoneHoldTest {
    private val t = Timeline(clips = listOf(Clip("a.mp4", duration = 2.0), Clip("b.mp4", duration = 2.0), Clip("c.mp4", duration = 6.0)),
        overlays = listOf(Overlay("/v/pic.jpg", start = 0.5, duration = 1.5)), voices = listOf(Voice("/v/voice-100.wav", 0.5, 1.5)))

    private fun Desk.send(type: PointerEventType, x: Float, y: Float, down: Boolean) {
        scene.sendPointerEvent(type, Offset(x, y), timeMillis = ns / 1_000_000, type = PointerType.Touch, buttons = PointerButtons(isPrimaryPressed = down), button = if (type == PointerEventType.Move) null else PointerButton.Primary)
        settle(1)
    }
    /** Dabao, `rest` ms ruko (ungli thodi kaanpti hai), phir khincho. */
    private fun Desk.hold(x: Float, y: Float, by: Float, rest: Int = 700, tremble: Float = 0f, shot: String? = null) {
        send(PointerEventType.Press, x, y, true)
        if (tremble > 0) { wait(100); send(PointerEventType.Move, x + tremble, y, true) }
        if (rest > 0) wait(rest)
        if (shot != null) save(shot)
        for (k in 1..10) send(PointerEventType.Move, x + tremble + (by - tremble) * k / 10, y, true)
        send(PointerEventType.Release, x + by, y, false); settle()
    }
    private fun Desk.near(name: String, got: Double, want: Double) = check(name, abs(got - want) < .16, "$got, chahiye $want")

    private fun overlay(picked: Boolean, tremble: Float = 0f) = desk(t, w = 390, h = 844) {
        val at = place("pic")!!.center
        if (picked) click(at.x, at.y)
        hold(at.x, at.y, 70f, tremble = tremble, shot = "v11-10-overlay-$picked"); near("overlay chuni=$picked", now.overlays[0].start, 1.5)
    }
    @Test fun overlayFresh() = overlay(false)
    @Test fun overlayPicked() = overlay(true)
    @Test fun overlayPickedTrembling() = overlay(true, tremble = 6f)
    @Test fun overlayFreshTrembling() = overlay(false, tremble = 6f)
    private fun voice(picked: Boolean) = desk(t, w = 390, h = 844) {
        val at = place("Voiceover")!!.center
        if (picked) click(at.x, at.y)
        hold(at.x, at.y, 70f, shot = "v11-10-voice-$picked"); near("aawaz chuni=$picked", now.voices[0].start, 1.5)
    }
    @Test fun voiceFresh() = voice(false)
    @Test fun voicePicked() = voice(true)
    private fun clip(picked: Boolean) = desk(t, w = 390, h = 844) {
        if (picked) click(265f, mainY)
        hold(265f, mainY, 64f, shot = "v11-10-clip-$picked")
        check("clip chuni=$picked", now.clips.map { it.source } == listOf("b.mp4", "a.mp4", "c.mp4"), now.clips.map { it.source })
    }
    @Test fun clipFresh() = clip(false)
    @Test fun clipPicked() = clip(true)
    /** Bina ruke khincha: chuni ho ya na ho, timeline sarke; patti na hile. */
    private fun swipe(picked: Boolean) = desk(t, w = 390, h = 844) {
        val at = place("pic")!!.center
        if (picked) click(at.x, at.y)
        hold(at.x, at.y, -70f, rest = 0); near("bina ruke chuni=$picked", now.overlays[0].start, .5)
        check("timeline sarki chuni=$picked", shows("0:01 / 0:10") || shows("0:00 / 0:10"), "")
    }
    @Test fun swipeFresh() = swipe(false)
    @Test fun swipePicked() = swipe(true)
}
