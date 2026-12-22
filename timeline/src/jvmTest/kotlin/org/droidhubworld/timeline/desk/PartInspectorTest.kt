package org.droidhubworld.timeline.desk

import androidx.compose.ui.input.key.Key
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.desktop.*
import kotlin.test.Test

/** Phase 5: text, sticker, effect, transition aur preset ka apna Inspector. (1500 x 1000) */
class PartInspectorTest {
    private val base = Timeline(format = "16:9", clips = listOf(Clip(source = "a.mp4", duration = 6.0, motion = "none"), Clip(source = "b.mp4", duration = 4.0, motion = "none"), Clip(source = "c.mp4", duration = 4.0, motion = "none")))
    private fun open(t: Timeline = base, body: Desk.() -> Unit) = desk(t, w = 1500, h = 1000, body = body)
    private val Desk.part get() = DeskLayout.part

    @Test fun libraryOpensInspector() = open {
        open(Dock.TEXT, 0); click(190f, 242f); check("title", part == Picked(Part.TEXT, 0), part); save("p5-text")
        DeskLayout.textTab = 1; settle(); save("p5-style"); DeskLayout.textTab = 2; settle(); save("p5-anim")
        open(Dock.STICKERS, 0); click(320f, 240f); check("sticker", part == null && now.overlays.size == 1, part); save("p5-sticker")
        press(Key.Escape); open(Dock.EFFECTS, 0); click(320f, 225f); check("effect", part?.part == Part.EFFECT, part); save("p5-effect")
        open(Dock.TRANSITIONS, 0); click(320f, 225f); check("transition", part?.part == Part.TRANSITION, part); save("p5-transition")
        open(Dock.PRESETS, 1); click(190f, 245f); check("preset", part?.part == Part.PRESET, part); save("p5-preset")
        press(Key.Escape); check("Esc", part == null, part)
    }

    private val titled = base.copy(clips = base.clips.mapIndexed { i, c -> if (i == 0) c.copy(texts = listOf(TextItem("Namaste", size = 150), TextItem("Dilli", size = 80))) else c })
    private val Desk.texts get() = now.clips[0].texts
    private val Desk.steps get() = history.past.size

    @Test fun textBasic() = open(titled) {
        click(400f, 733f); check("timeline se chuna", part?.part == Part.TEXT && part?.line == 0, part)
        click(1280f, 200f); press(Key.MoveEnd); type(" ji"); check("likha", texts[0].text == "Namaste ji", texts[0].text); check("poora likhna ek undo", steps == 1, steps)
        click(1119f, 338f); check("bold hata", !texts[0].style.bold, texts[0].look)
        click(1310f, 375f); check("rang", texts[0].color == "#FF3B30", texts[0].color)
        val before = steps; drag(1310f, 302f, 1370f, 302f); check("naap", texts[0].size > 170 && steps == before + 1, texts[0].size)
        click(1467f, 457f); check("outline", texts[0].style.stroke != null, texts[0].look); save("p5-text-edit")
        press(Key.D, ctrl = true); check("nakal", texts.size == 3 && part?.line == 2, texts.size); save("p5-text-copy")
        press(Key.Delete); check("Delete = sirf text", texts.size == 2 && now.clips.size == 3 && part == null, texts.size)
        press(Key.Z, ctrl = true); check("undo", texts.size == 3, texts.size)
    }

    @Test fun textOnPreview() = open(titled) {
        click(775f, 310f); check("preview se chuna", part?.part == Part.TEXT && part?.line == 0, part)
        val y1 = TextRich.middles(texts, "16:9")[1]
        drag(775f, 310f, 700f, 230f, "p5-text-drag"); val l = texts[0].style
        check("khisko", l.x!! in .36..40.0 && l.x!! < .4 && l.y!! < .25, texts[0].look); check("doosra apni jagah", kotlin.math.abs(texts[1].style.y!! - y1) < 1e-3, texts[1].look); check("ek undo", steps == 1, steps)
        val cx = 470f + 610f * l.x!!.toFloat(); val cy = 157f + 343f * l.y!!.toFloat(); save("p5-text-moved")
        val h = 150 * 1.28f * 610 / 1920 / 2
        drag(cx, cy + h + 22, cx + h + 22, cy, "p5-text-turn"); check("ghumav", texts[0].style.turn in -91.0..-85.0, texts[0].look)
        twice(cx, cy); type("Hello"); check("do click = likho", texts[0].text == "Hello", texts[0].text)
        click(1000f, 480f); check("bahar click = chhodo", part == null, part)
    }

    @Test fun textTime() = open(titled) {
        click(400f, 733f); drag(196f, 733f, 336f, 733f); check("shuru", texts[0].style.from in 1.8..2.1, texts[0].look); check("doosra waisa hi", texts[1].look.isEmpty(), texts[1].look)
        drag(625f, 733f, 555f, 733f); check("ant", texts[0].style.till in 4.7..5.2, texts[0].look); save("p5-text-time")
        drag(450f, 733f, 380f, 733f); check("khisko", texts[0].style.from in .7..1.2 && texts[0].style.till in 3.7..4.2, texts[0].look)
    }

    @Test fun textAnimation() = open(titled) {
        click(400f, 733f); DeskLayout.textTab = 2; settle()
        click(1167f, 263f); check("fade", texts[0].anim == "fade", texts[0].anim)
        click(1150f, 177f); settle(); click(1294f, 263f); check("out fade", texts[0].style.out == "fade", texts[0].look); click(1190f, 177f); settle(); click(1294f, 263f); check("loop", texts[0].style.loop == "pulse", texts[0].look); save("p5-loop")
        DeskLayout.textTab = 1; settle(); click(1294f, 223f); check("neon", texts[0].style.glow != null && texts[0].color == "#35E6FF" && texts[0].style.loop == "pulse", texts[0].look); save("p5-neon")
    }

    @Test fun effect() = open(base.copy(clips = base.clips.map { it.copy(motion = "vhs") })) {
        click(400f, 676f); check("chuna", part == Picked(Part.EFFECT, 0), part)
        drag(1412f, 187f, 1316f, 187f); check("kitna", now.clips[0].strength in .4..0.6, now.clips[0].strength); save("p5-effect-half")
        click(1466f, 101f); check("OFF", now.clips[0].rest == "e" && now.shown().clips[0].motion == "none" && now.clips[0].motion == "vhs", now.clips[0].rest); click(1434f, 101f); check("ON", now.clips[0].rest.isEmpty(), now.clips[0].rest)
        press(Key.Delete); check("hataya", now.clips.map { it.motion } == listOf("none", "vhs", "vhs") && now.clips.size == 3, now.clips.map { it.motion })
    }

    @Test fun transition() = open {
        click(620f, 742f); check("khali jod", part == Picked(Part.TRANSITION, 1) && DeskLayout.dock == Dock.TRANSITIONS, part); save("p5-empty-cut")
        click(190f, 320f); check("usi jod par", now.clips[1].transition.isNotEmpty() && part?.clip == 1, now.clips.map { it.transition })
        drag(1248f, 187f, 1412f, 187f); check("3s tak", now.clips[1].transitionSeconds == 3.0, now.clips[1].transitionSeconds); check("doosra jod achhoota", now.clips[2].transition.isEmpty(), now.clips.map { it.transition })
        click(1360f, 272f); settle(); save("p5-ease"); click(1300f, 340f); check("ease", now.clips[1].ease.isNotEmpty(), now.clips[1].ease)
        click(1113f, 304f); if (now.clips[2].transition.isEmpty()) save("p5-all"); check("sab par", now.clips[2].transition == now.clips[1].transition && now.clips[2].ease == now.clips[1].ease, now.clips.map { it.transition })
        press(Key.Delete); check("hataya", now.clips[1].transition.isEmpty(), now.clips.map { it.transition })
    }

    @Test fun preset() = open {
        open(Dock.PRESETS, 1); click(190f, 245f); click(1310f, 219f); val b = now.clips[0].adjust["brightness"]; check("exposure", now.clips[0].preset == "preset:cinematic" && (b ?: 0.0) in -.1..0.1, now.clips[0].adjust)
        drag(1317f, 219f, 1360f, 219f); val own = now.clips[0].adjust["brightness"]!!
        drag(1412f, 187f, 1316f, 187f); val c = now.clips[0]
        check("aadha, apna sudhaar wahi", PresetMark.level(c.preset) in .4..0.6 && c.adjust["contrast"]!! in .1..0.15 && c.adjust["brightness"] == own, c.preset to c.adjust); save("p5-preset-half")
        click(1294f, 383f); check("pahiye", part == null && DeskLayout.inspect == Inspect.ADJUST && DeskLayout.color == 2, DeskLayout.inspect); save("p5-wheels")
        DeskLayout.color = 0; click(400f, 786f); settle(); press(Key.Escape)
    }

    /** Chhoti khidki: sab kuchh andar hi scroll hota hai, neeche ke button hamesha dikhte hain. */
    @Test fun smallWindow() = desk(titled, w = 1280, h = 720) {
        open(Dock.TEXT, 0); click(190f, 242f); check("naya text = Basic tab", part?.part == Part.TEXT && DeskLayout.textTab == 0, part); save("p5-small")
    }

    /** Transition kataav se pehle hi shuru: pehli clip ke aakhir me agli ubharti hai, baad me pehli hatti hai. */
    @Test fun acrossTheCut() = desk(Timeline(format = "16:9", clips = listOf(Clip("a.mp4", duration = 8.0, motion = "none"), Clip("b.mp4", duration = 6.0, motion = "none", transition = "wipe", transitionSeconds = 2.0))), w = 1500, h = 1000) {
        for ((k, x) in listOf(677f, 725f, 795f, 820f, 845f).withIndex()) { click(x, 645f); settle(20); save("p5-cut-$k") }
    }
}
