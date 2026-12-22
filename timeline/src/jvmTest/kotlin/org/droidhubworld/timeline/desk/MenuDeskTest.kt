package org.droidhubworld.timeline.desk

import androidx.compose.ui.input.key.Key
import org.droidhubworld.timeline.host.*
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Phase 2: menu patti, shortcut (har system), right-click, dialog. */
class MenuDeskTest {
    private val base = Timeline(format = "16:9", clips = listOf(Clip(source = "a.mp4", duration = 4.0), Clip(source = "b.mp4", duration = 3.0)),
        overlays = listOf(Overlay("logo.png", start = 1.0, duration = 3.0)), voices = listOf(Voice("song.mp3", 0.0, 4.0, total = 6.0)))

    @Test fun menus() = desk(base, DeskOs.WINDOWS) {
        save("p2-0")
        val titles = listOf(24f, 72f, 121f, 174f, 238f, 298f)
        click(titles[0], 18f); move(70f, 104f); settle(); save("p2-recent"); click(240f, 104f); check("recent project opens", did == listOf("recent Holi"), did)
        titles.forEachIndexed { i, x -> click(x, 18f); save("p2-menu$i"); press(Key.Escape) }
        save("p2-closed")
        click(titles[0], 18f); move(titles[3], 18f); move(200f, 239f); settle(); save("p2-ratio"); press(Key.Escape)
        click(titles[1], 18f); click(titles[1], 18f); save("p2-toggle")
        click(titles[5], 18f); click(330f, 50f); save("p2-help"); press(Key.Escape)
    }

    @Test fun keysWindows() = desk(base, DeskOs.WINDOWS) {
        press(Key.A, ctrl = true); press(Key.D, ctrl = true); check("win: all + duplicate", now.clips.size == 4 && now.voices.size == 2 && now.overlays.size == 2, "${now.clips.size} ${now.voices} ${now.overlays}")
        press(Key.Z, meta = true); check("win: Windows key + Z nothing", now.clips.size == 4, now.clips.size)
        press(Key.Z, ctrl = true); check("win: ctrl Z", now.clips.size == 2, now.clips.size)
        press(Key.Z, ctrl = true, shift = true); check("win: ctrl shift Z", now.clips.size == 4, now.clips.size)
        press(Key.Z, ctrl = true); press(Key.Y, ctrl = true); check("win: ctrl Y still works", now.clips.size == 4, now.clips.size)
        press(Key.Z, ctrl = true)
        press(Key.S, ctrl = true); press(Key.S, ctrl = true, shift = true); press(Key.O, ctrl = true); press(Key.N, ctrl = true); press(Key.F4, alt = true)
        check("win: file keys", did == listOf("save", "saveAs", "open", "new", "quit"), did)
        press(Key.G, alt = true); check("win: soon message", host.said.lastOrNull() == "Coming soon", host.said)
        press(Key.L, ctrl = true); check("win: link", now.linked != base.linked, now.linked)
    }

    @Test fun keysMac() = desk(base, DeskOs.MAC) {
        press(Key.A, meta = true); press(Key.C, meta = true); press(Key.Escape); press(Key.MoveEnd)
        press(Key.V, meta = true); check("mac: copy all + paste at end", now.clips.size == 4 && now.overlays.size == 2 && now.overlays[1].start == 8.0, now.overlays.map { it.start })
        press(Key.Z, ctrl = true); check("mac: ctrl Z nothing", now.clips.size == 4, now.clips.size)
        press(Key.Z, meta = true); check("mac: cmd Z", now.clips.size == 2, now.clips.size)
        press(Key.A, meta = true); press(Key.X, meta = true); check("mac: cut all", now.clips.isEmpty() && now.overlays.isEmpty() && now.voices.isEmpty(), now.clips.size)
        save("p2-cutall")
        press(Key.V, meta = true); check("mac: paste into empty", now.clips.map { it.source } == listOf("a.mp4", "b.mp4") && now.voices.size == 1, now.clips.map { it.source })
        press(Key.Q, meta = true); check("mac: quit", did.last() == "quit", did)
    }

    @Test fun freeze() = desk(base, DeskOs.LINUX) {
        host.makes = true
        click(300f, 640f); press(Key.F, shift = true); wait(300)
        check("tasveer judi", now.clips.size == base.clips.size + 2 && now.clips.any { it.source == "/v/a_still_1.jpg" }, now.clips.map { it.source })
        press(Key.Z, ctrl = true); check("ek hi undo", now.clips == base.clips, now.clips.size)
        host.makes = false; press(Key.F, shift = true); wait(300); check("na bane to batao", "freeze" in host.said.last(), host.said)
    }

    @Test fun clipMenu() = desk(base, DeskOs.LINUX) {
        click(560f, 640f, right = true); save("p2-clip")
        press(Key.Escape); press(Key.Delete, shift = true); check("right click picks b, shift del", now.clips.map { it.source } == listOf("a.mp4"), now.clips.map { it.source })
        press(Key.Z, ctrl = true)
        press(Key.A, ctrl = true); save("p2-all"); press(Key.Escape)
        click(900f, 640f, right = true); save("p2-emptymenu"); press(Key.Escape)
        press(Key.F, ctrl = false); save("p2-full"); press(Key.F)
    }

    @Test fun macClick() = desk(base, DeskOs.MAC) { click(300f, 640f, ctrl = true); save("p2-macclip") }

    @Test fun mediaMenu() = desk(base, DeskOs.LINUX) {
        click(190f, 210f, right = true); save("p2-media")
        click(230f, 285f); save("p2-rename"); press(Key.Escape)
        click(190f, 210f, right = true); click(240f, 321f); check("show in folder", host.shown == listOf("a.mp4"), host.shown)
        click(190f, 210f, right = true); click(240f, 258f); check("as overlay", now.overlays.any { it.source == "a.mp4" }, now.overlays.map { it.source })
        press(Key.Z, ctrl = true)
        click(190f, 210f, right = true); click(230f, 357f); check("delete media", now.clips.map { it.source } == listOf("b.mp4") && host.said.any { "still on your computer" in it }, "${now.clips.map { it.source }} ${host.said} ${now.names}")
        save("p2-deleted")
        press(Key.Z, ctrl = true); check("undo brings it back", now.clips.size == 2 && now.names.isEmpty(), now.names)
    }

    @Test fun view() = desk(base, DeskOs.LINUX) {
        click(113f, 18f); click(150f, 167f); click(113f, 18f); click(150f, 257f); save("p2-safe")
        click(113f, 18f); click(150f, 167f); click(113f, 18f); click(150f, 257f)
        click(213f, 18f); click(260f, 50f); click(213f, 18f); click(260f, 104f); save("p2-panels")
        click(213f, 18f); click(260f, 77f); save("p2-only-timeline")
        click(213f, 18f); click(260f, 167f); save("p2-reset")
    }
}
