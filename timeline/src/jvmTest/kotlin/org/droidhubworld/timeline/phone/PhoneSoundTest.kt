@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
package org.droidhubworld.timeline.phone

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import org.droidhubworld.timeline.desk.Desk
import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Phone M4: aawaz aur samay ki sheets, 390 x 844 (tasveer build/shots/m4-*.png). */
class PhoneSoundTest {
    private val two = Timeline(clips = listOf(Clip("a.mp4", duration = 1.0, motion = "none"), Clip("b.mp4", duration = 5.0, motion = "none")))

    /** Doosri clip chuno, samooh kholo, tool dabao. */
    private fun Desk.pick(group: String, name: String) { click(320f, 744f); tool(group, name) }

    private val Desk.second get() = now.clips[1]
    private val Desk.steps get() = history.past.size

    /** Dabakar rakho, phir `dx` khiskao (lambi dabaav wali khinchai). */
    private fun Desk.holdDrag(x: Float, y: Float, dx: Float) {
        fun send(type: PointerEventType, at: Float, down: Boolean) {
            scene.sendPointerEvent(type, position = Offset(at, y), timeMillis = ns / 1_000_000, type = PointerType.Touch)
            ns += 30_000_000L; settle(2)
        }
        send(PointerEventType.Press, x, true); wait(800)
        for (k in 1..10) send(PointerEventType.Move, x + dx * k / 10, true)
        send(PointerEventType.Release, x + dx, false); settle()
    }

    @Test fun volume() = desk(two, w = 390, h = 844) {
        pick("Sound", "Volume"); save("m4-volume")
        click(300f, 528f); click(170f, 607f)
        check("tez aur fade", second.volume > 1.2 && second.fadeIn > 1.0 && now.clips[0] == two.clips[0], "${second.volume} ${second.fadeIn}")
        click(250f, 452f); check("sab par", now.clips[0].volume == second.volume, now.clips[0].volume)
        click(250f, 452f); check("sab par hataya", now.clips[0].volume == 1.0, now.clips[0].volume)
        click(40f, 736f); check("chup", second.volume == 0.0, second.volume)
        click(338f, 736f); check("reset", now.clips == two.clips, second)
        click(300f, 528f); click(340f, 452f); check("ek undo", steps == 1 && second.volume > 1.2, steps)
    }

    @Test fun cleanup() = desk(two, w = 390, h = 844) {
        host.makes = true
        pick("Sound", "Audio cleanup"); wait(500); save("m4-cleanup")
        check("khulte hi saaf", second.effects == "clean" && second.original == "b.mp4", "${second.source} ${second.effects}")
        click(100f, 607f); wait(1400); check("taaqat badli", second.effects.startsWith("clean:"), second.effects)
        click(60f, 736f); wait(400); check("saaf boli", "enhance" in second.effects, second.effects)
        click(306f, 491f); check("asli sunaya", second.source == "b.mp4" && second.effects.isEmpty(), second.source)
        click(306f, 491f); check("wapas saaf", "enhance" in second.effects, second.effects)
        click(338f, 736f); wait(400); check("reset = asli", second.source == "b.mp4" && second.effects.isEmpty(), second.effects)
        click(26f, 436f); check("cross", now == two, second)
    }

    @Test fun voice() = desk(two, w = 390, h = 844) {
        host.makes = true
        pick("Sound", "Voice effects"); save("m4-voice")
        click(147f, 537f); wait(400); check("deep", second.effects == "deep", second.effects)
        click(300f, 807f); wait(1400); check("sur", "pitch:" in second.effects && "deep" in second.effects, second.effects)
        click(340f, 419f); check("ek undo", steps == 1 && second.original == "b.mp4", steps)
    }

    @Test fun extract() = desk(two, w = 390, h = 844) {
        pick("Sound", "Extract audio"); wait(500); save("m4-extract")
        check("alag hui", now.voices.size == 1 && second.volume == 0.0, now.voices)
        click(272f, 516f); check("video ki aawaz chaalu", second.volume == 1.0 && now.voices.size == 1, second.volume)
        click(318f, 713f); check("wapas", now == two, now)
    }

    @Test fun speed() = desk(two, w = 390, h = 844) {
        pick("Edit", "Speed"); save("m4-speed")
        tap("2x", last = true)   // naap par bhi yahi likha hai
        check("2x", second.speed == 2.0 && second.duration == 2.5, "${second.speed} ${second.duration}")
        tap("Smooth slow motion"); wait(300); check("tez me nahi banta", second.source == "b.mp4", second.source)
        tap("0.5x", last = true); check("dheemi", second.speed == .5 && second.duration == 10.0, second.duration)
        tap("Smooth slow motion"); wait(500); save("m4-smooth")
        check("naye frame", Remake.has(second.remade, Remake.SMOOTH) && second.source != "b.mp4", second)
        tap("Keep pitch"); check("pitch se smooth nahi hata", Remake.has(second.remade, Remake.SMOOTH) && SoundTune.parse(second.sound).tape, second)
        check("ek hi undo", steps == 1, steps)
        tap("Smooth slow motion"); wait(300); check("wapas asli", second.source == "b.mp4" && second.speed == .5, second)
        tap("Curve"); save("m4-curve")
        tap("Done"); check("ek undo", steps == 1, steps)
    }

    @Test fun reverse() = desk(two, w = 390, h = 844) {
        pick("Edit", "Reverse"); wait(500); save("m4-reverse")
        check("ulti file", second.source != "b.mp4", second.source)
        click(60f, 699f); check("asli kram", second.source == "b.mp4", second.source)
        click(60f, 699f); check("phir ulti", second.source != "b.mp4", second.source)
        click(287f, 645f); check("chup", second.volume == 0.0, second.volume)
        click(26f, 461f); check("cross", now == two, second)
    }

    @Test fun replace() = desk(two, w = 390, h = 844) {
        pick("Edit", "Replace"); save("m4-replace")
        click(51f, 624f); save("m4-replaced")
        check("badli, purani aawaz rahi", second.source == "a.mp4" && second.volume == 0.0 && now.voices.singleOrNull()?.source == "b.mp4", "${second.source} ${now.voices}")
        click(50f, 715f); check("aawaz nahi rakhni", now.voices.isEmpty() && second.volume == 1.0, now.voices)
        click(340f, 502f); check("ek undo", steps == 1 && second.source == "a.mp4", steps)
    }

    @Test fun rearrange() = desk(two, w = 390, h = 844) {
        pick("Edit", "Rearrange"); save("m4-order")
        holdDrag(47f, 660f, 80f); save("m4-order-moved")
        check("kram badla", now.clips.map { it.source } == listOf("b.mp4", "a.mp4"), now.clips.map { it.source })
        click(320f, 737f); check("pehle wala", now.clips == two.clips, now.clips)
        click(65f, 737f); check("naam se (pehle hi theek)", now.clips == two.clips, now.clips)
        holdDrag(47f, 660f, 80f); click(340f, 527f); check("rakha", now.clips[0].source == "b.mp4" && steps == 1, steps)
    }
}
