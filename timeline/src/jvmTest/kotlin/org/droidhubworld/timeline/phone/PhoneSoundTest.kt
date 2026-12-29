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
    private fun Desk.pick(name: String) { click(320f, mainY); tool(name) }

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
        pick("Volume"); save("m4-volume")
        ruler(40); tap("Fade In"); wait(100); ruler(20)
        check("tez aur fade", second.volume > 1.2 && second.fadeIn == 2.0 && now.clips[0] == two.clips[0], "${second.volume} ${second.fadeIn}")
        click(250f, near("Done")); check("sab par", now.clips[0].volume == second.volume, now.clips[0].volume)
        click(250f, near("Done")); check("sab par hataya", now.clips[0].volume == 1.0, now.clips[0].volume)
        tap("Mute"); check("chup", second.volume == 0.0, second.volume)
        tap("↺  Reset"); check("reset", now.clips == two.clips, second)
        tap("Volume", last = true); wait(100); ruler(40); click(340f, near("Done", -1f)); check("ek undo", steps == 1 && second.volume > 1.2, steps)
    }

    @Test fun cleanup() = desk(two, w = 390, h = 844) {
        host.makes = true
        pick("Audio cleanup"); wait(500); save("m4-cleanup")
        check("khulte hi saaf", second.effects == "clean" && second.original == "b.mp4", "${second.source} ${second.effects}")
        click(195f - 25 * 7, near("Strength", 48f)); check("ank turant nahi", second.effects == "clean", second.effects); wait(1400); check("taaqat badli", second.effects.startsWith("clean:"), second.effects)
        tap("Voice clarity"); wait(400); check("saaf boli", "enhance" in second.effects, second.effects)
        tap("Voice isolation"); wait(400); save("m4-isolate"); check("sirf bolne ki aawaz", "isolate" in second.effects && "enhance" in second.effects, second.effects); tap("Voice isolation"); wait(400); check("isolation hati", "isolate" !in second.effects, second.effects)
        click(306f, near("Compare", -1f)); check("asli sunaya", second.source == "b.mp4" && second.effects.isEmpty(), second.source)
        click(306f, near("Compare", -1f)); check("wapas saaf", "enhance" in second.effects, second.effects)
        tap("↺"); wait(400); check("reset = asli", second.source == "b.mp4" && second.effects.isEmpty(), second.effects)
        click(26f, near("Apply to all", -1f)); check("cross", now == two, second)
    }

    @Test fun voice() = desk(two, w = 390, h = 844) {
        host.makes = true
        pick("Voice effects"); save("m4-voice")
        tile("Deep"); wait(400); check("deep", second.effects == "deep", second.effects)
        tap("Pitch shift"); wait(200); ruler(5, one = true); wait(1400); check("sur", "pitch:" in second.effects && "deep" in second.effects, second.effects)
        click(340f, near("Done", -1f)); check("ek undo", steps == 1 && second.original == "b.mp4", steps)
    }

    @Test fun extract() = desk(two, w = 390, h = 844) {
        pick("Extract audio"); wait(500); save("m4-extract")
        check("alag hui", now.voices.size == 1 && second.volume == 0.0, now.voices)
        click(272f, near("Mute original", -1f)); check("video ki aawaz chaalu", second.volume == 1.0 && now.voices.size == 1, second.volume)
        click(338f, near("↺  Undo extract")); check("wapas", now == two, now)
    }

    /** Popup khula, aur timeline par clip ka daayan kinara kata: maan badalne par kinara wapas nahi aata. */
    @Test fun trimWhileOpen() {
        for (name in listOf("Volume", "Speed", "Opacity", "Adjust")) desk(two.copy(clips = listOf(two.clips[0], two.clips[1].copy(duration = 1.5))), w = 390, h = 844) {
            pick(name); wait(300)
            val short = now.clips[1].copy(duration = 1.0); history = history.push(now.copy(clips = listOf(now.clips[0], short))); wait(200)
            if (name == "Speed") { tap("2x", last = false); wait(200); check("2x aadhi lambai", second.speed == 2.0 && second.duration == .5, second); tap("1x", last = false); wait(200); check("1x par kati hui", second.duration == 1.0, second) }
            else { ruler(-20, one = name == "Opacity"); check("$name: kata hi raha", second.duration == 1.0 && second != short, second) }
            click(26f, near("Done")); wait(200); check("$name: ✕ se sab wapas", second.duration == 1.5, second)
        }
    }

    @Test fun speed() = desk(two, w = 390, h = 844) {
        pick("Speed"); save("m4-speed")
        tap("2x", last = true)   // naap par bhi yahi likha hai
        check("2x", second.speed == 2.0 && second.duration == 2.5, "${second.speed} ${second.duration}")
        tap("Better quality"); wait(300); check("tez me nahi banta", second.source == "b.mp4", second.source)
        tap("0.5x", last = true); check("dheemi", second.speed == .5 && second.duration == 10.0, second.duration)
        tap("Better quality"); wait(500); save("m4-smooth")
        check("naye frame", Remake.has(second.remade, Remake.SMOOTH) && second.source != "b.mp4", second)
        tap("Keep pitch"); check("pitch se smooth nahi hata", Remake.has(second.remade, Remake.SMOOTH) && SoundTune.parse(second.sound).tape, second)
        check("ek hi undo", steps == 1, steps)
        tap("Faster"); wait(500); check("Faster: asli se dobara", second.remade.lines().single().startsWith("smooth:60:fast|") && second.source != "b.mp4", second.remade)
        tap("Off"); wait(300); check("wapas asli", second.source == "b.mp4" && second.speed == .5, second)
        tap("Preset"); wait(200); save("m4-preset"); tap("Montage"); wait(300); check("montage", second.curve == "montage", second.curve)
        tap("Curve"); wait(200); save("m4-curve")
        tap("Done"); check("ek undo", steps == 1, steps)
    }

    @Test fun reverse() = desk(two, w = 390, h = 844) {
        pick("Reverse"); wait(500); save("m4-reverse")
        check("ulti file", second.source != "b.mp4", second.source)
        click(60f, near("Original order", -1f)); check("asli kram", second.source == "b.mp4", second.source)
        click(60f, near("Original order")); check("phir ulti", second.source != "b.mp4", second.source)
        click(287f, near("Mute audio", -1f)); check("chup", second.volume == 0.0, second.volume)
        click(26f, near("Apply to all", -1f)); check("cross", now == two, second)
    }

    @Test fun replace() = desk(two, w = 390, h = 844) {
        pick("Replace"); save("m4-replace")
        click(51f, near("Done", 115f)); save("m4-replaced")
        check("badli, purani aawaz rahi", second.source == "a.mp4" && second.volume == 0.0 && now.voices.singleOrNull()?.source == "b.mp4", "${second.source} ${now.voices}")
        click(50f, near("Keep audio", -1f)); check("aawaz nahi rakhni", now.voices.isEmpty() && second.volume == 1.0, now.voices)
        click(340f, near("Done", -1f)); check("ek undo", steps == 1 && second.source == "a.mp4", steps)
    }

    @Test fun rearrange() = desk(two, w = 390, h = 844) {
        pick("Rearrange"); save("m4-order")
        holdDrag(47f, near("#1 · 0:01", -30f), 80f); save("m4-order-moved")
        check("kram badla", now.clips.map { it.source } == listOf("b.mp4", "a.mp4"), now.clips.map { it.source })
        click(320f, near("↺  Reset order", -2f)); check("pehle wala", now.clips == two.clips, now.clips)
        click(65f, near("⇅  Sort by name", -2f)); check("naam se (pehle hi theek)", now.clips == two.clips, now.clips)
        holdDrag(47f, near("#1 · 0:01", -30f), 80f); click(340f, near("Done", -1f)); check("rakha", now.clips[0].source == "b.mp4" && steps == 1, steps)
    }
}
