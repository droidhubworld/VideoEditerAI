package org.droidhubworld.timeline.desk

import androidx.compose.ui.input.key.Key
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.desktop.*
import kotlin.math.abs
import kotlin.test.Test

/** Insaan ka mask maangne wale kaam (body effect, chehre ke saath frame) aur filler shabd: desktop ke panel. */
class PersonDeskTest {
    private val wide = Timeline(format = "9:16", captionStyle = "box", clips = listOf(Clip(source = "a.mp4", duration = 6.0, motion = "none"), Clip(source = "b.mp4", duration = 3.0, motion = "none")),
        captions = listOf(Caption(1.0, 3.0, "aaj umm chalenge"), Caption(4.0, 5.0, "hmm theek hai")))

    @Test fun bodyEffect() = desk(wide, w = 1500, h = 1000) {
        host.person = true
        open(Dock.EFFECTS, 2); save("p12-body-cards")
        tap("Body Outline Glow"); wait(500); save("p12-body-glow")
        check("body effect laga", now.clips.map { it.motion } == listOf("b_glow", "none"), now.clips.map { it.motion })
        check("mask poori clip ka", host.cuts == listOf("a.mp4 0.0 6.0"), host.cuts)
        tap("Neon Trail"); wait(500); save("p12-body-trail")
        press(Key.Z, ctrl = true); check("ek undo", now.clips[0].motion == "b_glow", now.clips[0].motion)
    }

    @Test fun bodyFailsAndWaits() = desk(wide, w = 1500, h = 1000) {
        host.person = false; open(Dock.EFFECTS, 2); tap("AI Clone"); wait(400)
        check("nahi bana to clip waisi hi", now == wide && host.said.isNotEmpty(), host.said)
        host.person = null; host.said.clear(); tap("AI Clone"); wait(400)
        check("export me banega", now.clips[0].motion == "b_clone" && host.said.isNotEmpty(), host.said)
    }

    @Test fun followFace() = desk(wide, w = 1500, h = 1000) {
        host.person = true; DeskLayout.pro = 7; settle(40)
        tap("Follow the face"); wait(1500); repeat(16) { if (now.clips[0].follow.isEmpty()) wait(500) }   // bojh me khoj der se poori hoti hai
        save("p12-follow")
        val c = now.clips[0]; val path = Follow.of(c)
        check("raasta mila", path.size >= 2 && abs(path.last().x - 300.0 / 320) < .2 && path.first().x < .35, c.follow)
        check("doosri clip waisi hi", now.clips[1].follow.isEmpty())
        tap("Follow the face"); wait(300); check("dobara = band", now.clips[0].follow.isEmpty(), now.clips[0].follow)
    }

    @Test fun followNeedsRoom() = desk(wide.copy(clips = listOf(wide.clips[0].copy(rotate = 90))), w = 1500, h = 1000) {
        host.person = true; DeskLayout.pro = 7; settle(40); tap("Follow the face"); wait(400)
        check("ghoomi clip: wajah batao", now.clips[0].follow.isEmpty() && host.said.isNotEmpty(), host.said)
    }

    @Test fun lightCopies() = desk(wide, w = 1500, h = 1000) {
        DeskLayout.pro = 9; settle(40); check("bina kahe kuchh nahi", host.light.isEmpty(), host.light)
        tap("Smooth playback copies"); wait(2500); save("p12-copies")
        check("har video ek baar", host.light == listOf("a.mp4", "b.mp4") && host.memory["lightCopies"] == "1", host.light)
        tap("Smooth playback copies"); wait(300); check("band = jagah wapas", host.light.last() == "drop" && host.memory["lightCopies"] == "", host.light)
    }

    @Test fun fillers() = desk(wide, w = 1500, h = 1000) {
        DeskLayout.pro = 6; settle(40); save("p12-fillers")
        tap("Remove filler words (2)"); wait(800); save("p12-fillers-done")
        check("dono kate", now.captions.map { it.text } == listOf("aaj chalenge", "theek hai") && now.totalSeconds < wide.totalSeconds - .3, now.captions)
        press(Key.Z, ctrl = true); check("ek undo", now == wide)
    }
}
