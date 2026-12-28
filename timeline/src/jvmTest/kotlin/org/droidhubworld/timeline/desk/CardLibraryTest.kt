package org.droidhubworld.timeline.desk

import androidx.compose.ui.input.key.Key
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.desktop.Dock
import kotlin.test.Test

/** Phase 3: Text, Stickers, Effects, Transitions, Presets tab. */
class CardLibraryTest {
    @Test fun text() = desk(REEL) {
        open(Dock.TEXT, 0)
        click(190f, 242f); save("p3-text-added"); check("title on the clip", now.clips[0].texts.singleOrNull()?.let { it.text == "Bold Heading" && it.color == "gold" } == true, now.clips.map { it.texts })
        open(Dock.TEXT, 0); drag(190f, 385f, 700f, 640f, "p3-drag-title"); check("drag title on clip 2", now.clips[1].texts.isNotEmpty(), now.clips.map { it.texts.size })
        click(320f, 312f); check("neon", now.clips.any { c -> c.texts.any { it.style.glow != null } }, now.clips.map { it.texts })
        open(Dock.TEXT, 2); click(190f, 310f); check("subscribe template = sticker", now.overlays.singleOrNull()?.source?.contains("subscribe") == true, now.overlays)
        click(320f, 310f); check("three line template", now.clips.any { it.texts.size >= 3 }, now.clips.map { it.texts.map { t -> t.text } })
    }

    @Test fun cards() = desk(REEL) {
        open(Dock.STICKERS, 0)
        click(320f, 240f); check("sticker at playhead, picked", now.overlays.singleOrNull()?.source?.contains("like") == true, now.overlays); save("p3-sticker-added")
        press(Key.Escape); open(Dock.STICKERS, 0); drag(190f, 330f, 500f, 640f, "p3-drag-sticker"); check("sticker dropped at a time", now.overlays.size == 2 && now.overlays[1].start in 4.0..4.5, now.overlays.map { it.start })
        press(Key.Escape); open(Dock.EFFECTS, 0); move(320f, 225f); save("p3-effect-hover")
        click(320f, 225f); check("effect on the clip under the playhead", now.clips.map { it.motion } == listOf("in", "none", "none"), now.clips.map { it.motion })
        drag(320f, 425f, 700f, 640f, "p3-drag-effect"); check("effect dropped on clip 2", now.clips.map { it.motion } == listOf("in", "shake", "none"), now.clips.map { it.motion })
        press(Key.Z, ctrl = true); check("one undo", now.clips[1].motion == "none", now.clips[1].motion)
        open(Dock.EFFECTS, 1); click(190f, 240f); check("audio effects coming soon", host.said.lastOrNull() == "Coming soon", host.said)
        // effect lagte hi chal kar dikhata hai aur playhead asli ghadi se badhta hai: bojh me teesri clip tak pahunch jata tha
        press(Key.MoveHome); settle(4); open(Dock.TRANSITIONS, 0); click(320f, 225f); save("p3-transition-set"); check("nearest cut", now.clips.map { it.transition } == listOf("", "dissolve", ""), now.clips.map { it.transition })
        drag(190f, 292f, 840f, 640f, "p3-drag-transition"); check("dropped on cut 2", now.clips[2].transition == "fade", now.clips.map { it.transition })
        open(Dock.PRESETS, 2); click(320f, 245f); check("filter", now.clips[0].filter == "warm" || now.clips.any { it.filter == "warm" }, now.clips.map { it.filter })
        click(147f, 223f + 81); check("star is remembered", host.memory["presetStars"] == "filter:cool", host.memory); save("p3-preset-star")
        open(Dock.PRESETS, 1); click(190f, 245f); check("look applied", now.clips.any { it.adjust["vignette"] == .35 }, now.clips.map { it.adjust })
        open(Dock.PRESETS, 0); click(260f, 184f); save("p3-preset-name")
        type("Meri"); press(Key.Enter); save("p3-preset-saved"); check("preset saved in the app", host.memory["presets"].orEmpty().startsWith("Meri\t"), host.memory["presets"])
    }

    @Test fun locked() = desk(REEL.copy(videoLocked = true)) {
        open(Dock.EFFECTS, 0); click(320f, 225f); check("locked video keeps its look", now.clips.all { it.motion == "none" } && host.said.isNotEmpty(), host.said)
    }

    @Test fun empty() = desk(Timeline(format = "16:9")) {
        for ((d, t) in listOf(Dock.EFFECTS to 0, Dock.TRANSITIONS to 0, Dock.PRESETS to 1, Dock.TEXT to 0, Dock.STICKERS to 0)) { open(d, t); host.said.clear(); click(320f, if (d == Dock.EFFECTS || d == Dock.TRANSITIONS) 225f else 260f); check("empty project: $d says why", host.said.isNotEmpty() && now.clips.isEmpty(), host.said) }
        open(Dock.VOICE); click(260f, 184f); check("empty project: no recording", host.said.isNotEmpty(), host.said)
    }
}
