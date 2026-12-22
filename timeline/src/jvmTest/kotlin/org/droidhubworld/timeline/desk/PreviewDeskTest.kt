package org.droidhubworld.timeline.desk

import androidx.compose.ui.input.key.Key
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.desktop.*
import kotlin.test.Test

/** Phase 8: preview par kaam aur panel ka naap. */
class PreviewDeskTest {
    private val base = Timeline(format = "16:9", clips = listOf(Clip(source = "a.mp4", duration = 8.0, motion = "none"), Clip(source = "b.mp4", duration = 6.0, motion = "none")))
    private fun open(body: Desk.() -> Unit) = desk(base, w = 1500, h = 1000, body = body)

    @Test fun marksAndSeek() = open {
        click(775f, 548f); check("patti par click = beech", now.clips.size == 2)
        press(Key.I); check("I", DeskLayout.markIn != null, DeskLayout.markIn)
        click(925f, 548f); press(Key.O); check("O, I ke baad", DeskLayout.markOut!! > DeskLayout.markIn!!, DeskLayout.markIn to DeskLayout.markOut)
        move(700f, 548f); settle(10); save("p8-marks")
    }

    @Test fun rotate() = open {
        click(300f, 748f); drag(775f, 183f, 900f, 300f); check("ghuma", now.clips[0].rotate in 40..100, now.clips[0].rotate); save("p8-rotate")
        press(Key.Z, ctrl = true); check("ek Undo", now.clips[0].rotate == 0, now.clips[0].rotate)
    }

    @Test fun panels() = open {
        drag(459f, 300f, 399f, 300f); check("baayan panel chhota", DeskLayout.leftWidth in 340f..400f, DeskLayout.leftWidth)
        drag(750f, 595f, 750f, 535f); check("timeline oonchi", DeskLayout.belowHeight > 400f, DeskLayout.belowHeight)
        check("yaad", host.memory["desk.sizes"] == DeskLayout.sizes(), host.memory["desk.sizes"]); save("p8-panels")
    }

    @Test fun menus() = open {
        click(960f, 100f); save("p8-zoom")
        press(Key.Escape); DeskLayout.view = 2f; settle(); save("p8-zoomed"); DeskLayout.view = 1f; settle()
        click(775f, 330f, right = true); save("p8-right")
    }
}
