package org.droidhubworld.timeline.phone

import androidx.compose.ui.scene.ComposeScenePointer
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.geometry.Offset
import org.droidhubworld.timeline.desk.Desk
import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Phone M8–M10: Captions, Background, Ratio, Keyframe, Multi-track, Beats; 390 x 844 (tasveer build/shots/m8-*.png, m9-*, m10-*). */
class PhoneProTest {
    private val one = Timeline(clips = listOf(Clip("a.mp4", duration = 6.0, motion = "none")))
    private val lines = one.copy(captions = listOf(Caption(0.0, 2.0, "Hello friends"), Caption(2.0, 4.0, "Welcome to Mumbai"), Caption(4.0, 6.0, "Let us go")), captionStyle = "yellow")
    private val layered = one.copy(overlays = listOf(Overlay("b.mp4", 0.0, 4.0, width = 0.5, y = 0.3), Overlay("sticker:fire", 1.0, 3.0, width = 0.3)))

    /** Main menu ka i-wan tool (0 = Text). */
    /** Mukhya patti ka tool naam se: patti me naya jude to bhi sahi khule. */
    private fun Desk.tool(i: Int) { tool(mapOf(4 to "Captions", 6 to "BG", 7 to "Ratio")[i]!!); wait(200) }
    /** Sheet ke neeche ki patti: `of` me se i-wan. */
    private fun Desk.strip(i: Int, of: Int) { click(390f / of * (i + .5f), popupBottom()!! - 30f); wait(300) }

    @Test fun captionLook() = desk(one, w = 390, h = 844) {
        tool(4); save("m8-auto")
        strip(1, 6); save("m8-style")
        strip(2, 6); save("m8-animation")
        strip(3, 6); save("m8-edit-empty")
        strip(4, 6); save("m8-bilingual")
        strip(5, 6); save("m8-delete-empty")
    }

    @Test fun captionMoves() = desk(lines, w = 390, h = 844) {
        tool(4); strip(2, 6)
        click(56f, near("Pop in", -23f)); check("pop in", Captions.anim(now.captionStyle, Captions.IN) == "pop", now.captionStyle)
        click(134f, near("Loop", -1f)); wait(200); click(148f, near("Pulse", -23f)); save("m11-caption-loop")
        check("loop, aana wahi", Captions.anim(now.captionStyle, Captions.LOOP) == "pulse" && Captions.anim(now.captionStyle, Captions.IN) == "pop", now.captionStyle)
        click(29f, near("In", -1f)); wait(200); click(148f, near("Word by word", -23f))
        check("shabd-shabd: aane ki chaal hati, loop raha", Captions.mode(now.captionStyle) == "word" && Captions.anim(now.captionStyle, Captions.IN) == "" && "loop.pulse" in now.captionStyle, now.captionStyle)
    }

    @Test fun captionOwn() = desk(lines.copy(captionStyle = Captions.withOwn("yellow") { it.copy(size = 1.4, font = "serif", active = "#FF3B30", bg = "#111111", shadow = true) }), w = 390, h = 844) {
        tool(4); strip(1, 6); click(60f, near("Your own look", -1f)); wait(200); save("m12-caption-own")
    }

    /** Caption ke roop: preview aur Tools ke `rendercaptions.js` ko milane ke liye. */
    @Test fun captionShadow() = desk(lines.copy(captionStyle = Captions.withOwn("yellow") { it.copy(size = 1.4, font = "serif", color = "#FFD60A", outline = CaptionOwn.NONE, shadow = true) }), w = 500, h = 1000) { save("m12-caption-shadow") }

    @Test fun captionEdit() = desk(lines, w = 390, h = 844) {
        tool(4); strip(3, 6); save("m8-edit")
        strip(5, 6); save("m8-deleted")
        check("hat gaye", now.captions.isEmpty(), now.captions)
    }

    @Test fun backLook() = desk(one, w = 390, h = 844) {
        tool(6); save("m9-color")
        strip(1, 5); save("m9-blur")
        strip(2, 5); save("m9-pattern")
        strip(3, 5); save("m9-image")
        strip(4, 5); save("m9-reset")
    }

    @Test fun ratioLook() = desk(one, w = 390, h = 844) { tool(7); save("m9-ratio") }

    private fun Desk.done() = click(340f, 435f)

    @Test fun keyLook() = desk(one.copy(clips = listOf(one.clips[0].copy(keys = "0,-0.2,0.2,1,0,1,cubeinout;3,0.2,-0.2,1.2,0,1,"))), w = 390, h = 844) {
        click(232f, mainY); wait(400); save("m10-clip")
        tool("Keyframe"); save("m10-clip-end")
    }

    @Test fun trackLook() = desk(layered, w = 390, h = 844) {
        wheel(300f, 808f, 100f); save("m10-bar")
        click(244f, 808f); wait(400); save("m10-tracks")
    }

    @Test fun beatLook() = desk(layered.copy(markers = listOf(1.0, 2.5)), w = 390, h = 844) {
        wheel(300f, 808f, 100f); click(293f, 808f); wait(400); save("m10-beats")
    }

    private val keyed = one.copy(clips = listOf(one.clips[0].copy(keys = "0,-0.2,0.2,1,0,1,cubeinout;3,0.2,-0.2,1.2,0,1,")))
    private fun Desk.cross(y: Float) = click(26f, y)

    @Test fun captionMake() = desk(one, w = 390, h = 844) {
        tool(4)
        click(195f, near("✦  Generate captions")); wait(900); save("m8-made")
        check("ban gaye", now.captions.isNotEmpty() && now.captionStyle.startsWith("yellow"), now.captions)
        strip(1, 6); click(195f, near("Karaoke pill", -24f)); check("karaoke", now.captionStyle == "pill", now.captionStyle)
        strip(2, 6); click(155f, near("Word by word", -24f)); check("ek ek shabd", now.captionStyle == "pill+word", now.captionStyle)
        strip(1, 6); click(72f, near("Dark box", -24f)); check("chaal wahi rahi", now.captionStyle == "box+word", now.captionStyle)
        click(340f, near("Done", -1f)); wait(300)
        check("ek hi undo", history.past.size == 1, history.past.size)
        save("m8-after")
    }

    @Test fun captionFile() = desk(one, w = 390, h = 844) {
        host.picked = listOf("a.srt")
        tool(4); click(288f, near("Upload subtitles", 5f)); wait(300)
        check("file se", now.captions.isNotEmpty() && now.captions[0].start == 0.5, now.captions)
        cross(near("Done")); check("cross = kuch nahi", now == one && history.past.isEmpty(), now.captions)
    }

    @Test fun captionLines() = desk(lines, w = 390, h = 844) {
        tool(4); strip(3, 6)
        click(120f, near("Welcome to Mumbai", last = true)); wait(400); save("m8-edit-second")
        click(120f, near("Split", -34f)); type("!"); check("likha", now.captions[1].text.contains("!"), now.captions)
        click(48f, near("Split")); check("toda", now.captions.size == 4, now.captions)
        save("m8-edit-typed")
    }

    @Test fun backWorks() = desk(one, w = 390, h = 844) {
        tool(6); click(66f, near("Solid colors", 29f)); wait(300); save("m9-white")
        check("safed", now.canvas == "#FFFFFF", now.canvas)
        click(330f, near("Fit the video", -4f)); wait(500); save("m9-fit"); check("fit", now.clips[0].zoom < 1.0, now.clips[0].zoom)
        strip(1, 5); click(121f, near("Light", -30f)); check("dhundhla", now.canvas == "blur:25", now.canvas); save("m9-blur-on")
        strip(2, 5); click(143f, near("Street bokeh", -32f)); check("pattern", now.canvas == "tex:bokeh", now.canvas); save("m9-pattern-on")
        strip(4, 5); save("m9-reset-on"); check("hata", now.canvas.isEmpty(), now.canvas)
        click(195f, near("↺  Restore previous", 1f)); check("wapas", now.canvas == "tex:bokeh", now.canvas)
        strip(0, 5); click(29f, near("Solid colors", 29f)); wait(300); save("m9-picker")
        click(340f, near("Done", -1f)); check("ek hi undo", history.past.size == 1, history.past.size)
    }

    /** Preview se rang: beech ka rang turant, khinchne par badalta hai. */
    @Test fun dropper() = desk(one, w = 390, h = 844) {
        tool(6); click(29f, near("Solid colors", 29f)); wait(300); click(120f, near("Dropper", 4f)); wait(400)
        val first = now.canvas; check("beech ka rang", first.startsWith("#"), first)
        drag(195f, 200f, 280f, 250f, "m11-dropper"); check("sarakne par naya rang", now.canvas.startsWith("#") && now.canvas != first, now.canvas)
    }

    @Test fun ratioWorks() = desk(one, w = 390, h = 844) {
        tool(7); click(209f, near("Original", -44f)); save("m9-ratio-square")
        check("1:1", ExportSettings.parse(now.export).ratio == "1:1" && now.format == "9:16", now.export)
        click(100f, near("Fit (whole video)")); wait(500); check("fit", now.clips[0].zoom < 1.0, now.clips[0].zoom)
        click(289f, near("Original", -44f)); wait(300); save("m9-ratio-wide"); check("16:9", now.format == "16:9" && now.clips[0].zoom > .95, now.clips[0])
        cross(near("Done")); check("cross = kuch nahi", now == one && history.past.isEmpty(), now)
    }

    @Test fun keyWorks() = desk(keyed, w = 390, h = 844) {
        click(232f, mainY); wait(300); click(252f, 498f); wait(400); save("m10-keys")
        tap("Scale"); wait(200); save("m10-keys-scale")
        ruler(50); check("naap", Keys.parse(now.clips[0].keys)[0].scale in 1.2..1.8, now.clips[0].keys)
        fun ease() = Keys.parse(now.clips[0].keys)[0].ease
        tap("Graphs"); wait(300)
        for ((name, id) in listOf("Circular" to "circular", "Rebound in" to "reboundin", "Flow 1" to "flow1", "Flow 4" to "flow4")) { tap(name); wait(300); check(name, ease() == id, ease()) }
        save("v11-graphs-flow"); tap("Linear"); wait(300); save("v11-graphs"); check("ek jaisi chaal", ease() == "", now.clips[0].keys)
        tap("▶"); wait(200); tap("− ◆"); check("hata", Keys.parse(now.clips[0].keys).size == 1, now.clips[0].keys); save("m10-keys-one")
        cross(near("Done")); check("cross = kuch nahi", now == keyed && history.past.isEmpty(), now)
    }

    @Test fun trackWorks() = desk(layered, w = 390, h = 844) {
        wheel(300f, 808f, 100f); click(244f, 808f); wait(400)
        click(240f, near("Done", 129f)); wait(300); save("m10-tracks-main")
    }

    @Test fun beatWorks() {
        desk(one.copy(voices = listOf(Voice("dhol.mp3", 0.0, 6.0))), w = 390, h = 844) {
            host.found = List(12) { .25 + it * .5 }; org.droidhubworld.timeline.ui.BeatCache.forget("dhol.mp3")
            wheel(300f, 808f, 100f); click(293f, 808f); wait(500); save("m10-beats-song")
            click(80f, near("♪ Auto beat sync", -3f)); check("beat par nishaan", now.markers.size >= 11, now.markers); save("m10-beats-marked")
            click(340f, near("Done", -1f)); wait(400); save("m10-timeline-marks")
            check("ek hi undo", history.past.size == 1, history.past.size)
        }
    }

    /** Beat haath se jodna, hatana, apne aap wale band karna; sab gaane ke saath rehta hai. */
    @Test fun handBeats() = desk(one.copy(voices = listOf(Voice("dhol.mp3", 0.0, 6.0))), w = 390, h = 844) {
        host.found = List(12) { .25 + it * .5 }; org.droidhubworld.timeline.ui.BeatCache.forget("dhol.mp3")
        wheel(300f, 808f, 100f); click(293f, 808f); wait(500)
        tap("＋ Add beat"); check("juda", now.voices[0].beats in listOf("+0", "+0.0"), now.voices[0].beats); save("v11-beats-hand")
        tap("− Delete beat"); check("hata", now.voices[0].beats == "", now.voices[0].beats)
        tap("Auto-generate"); check("apne aap band", now.voices[0].beats == "off", now.voices[0].beats); save("v11-beats-off")
        tap("Auto-generate"); click(300f, near("Light → Intense")); wait(200); check("halke / sab", now.voices[0].beats.startsWith("s"), now.voices[0].beats); tap("↺"); check("sab wapas", now.voices[0].beats == "", now.voices[0].beats)
        tap("＋ Add beat"); tap("Done"); wait(300); check("ek undo", history.past.size == 1 && now.voices[0].beats in listOf("+0", "+0.0"), "${history.past.size} ${now.voices[0].beats}")
    }

    /** Keyframe sheet ka Volume tab. */
    @Test fun volumeKeys() = desk(keyed.copy(clips = listOf(keyed.clips[0].copy(sound = "v=0:1,2:0.3,4:1.5"))), w = 390, h = 844) {
        click(232f, mainY); wait(300); click(252f, 498f); wait(400); tap("Volume"); wait(300); save("m10-keys-volume"); val was = now.clips[0].sound; ruler(-20); check("volume badla", now.clips[0].sound != was && now.clips[0].keys == keyed.clips[0].keys, now.clips[0].sound)
    }

    /** Do ungli: `a`, `b` se `c`, `d` tak. */
    @OptIn(androidx.compose.ui.InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
    private fun Desk.two(a: Offset, b: Offset, c: Offset, d: Offset, shot: String = "") {
        fun send(kind: PointerEventType, p: Float, down: Boolean) {
            fun at(id: Long, u: Offset, v: Offset) = ComposeScenePointer(PointerId(id), u + (v - u) * p, down, PointerType.Touch)
            scene.sendPointerEvent(kind, listOf(at(1, a, c), at(2, b, d)), timeMillis = System.nanoTime() / 1_000_000)
            wait(20)
        }
        send(PointerEventType.Press, 0f, true); for (k in 1..12) send(PointerEventType.Move, k / 12f, true)
        if (shot.isNotEmpty()) save(shot)
        send(PointerEventType.Release, 1f, false); wait(100)
    }

    /** Ek ungli video ke patle dabbe se bahar bhi ho to zoom pehli baar me chale; ghumane par ghume. */
    @Test fun pinchClip() = desk(one, w = 390, h = 844) {
        click(232f, mainY); wait(300)
        two(Offset(150f, 250f), Offset(250f, 250f), Offset(20f, 250f), Offset(370f, 250f), "m2-pinch")
        check("zoom pehli baar me", now.clips[0].zoom > 2.0 && now.clips[0].rotate == 0, now.clips[0])
        two(Offset(100f, 250f), Offset(300f, 250f), Offset(120f, 190f), Offset(280f, 310f), "m2-turn")
        check("ghuma", now.clips[0].rotate in 20..50, now.clips[0].rotate)
    }

    @Test fun pinchKeyed() = desk(keyed, w = 390, h = 844) {
        click(232f, mainY); wait(300); save("m2-keyed")
        two(Offset(150f, 250f), Offset(250f, 250f), Offset(110f, 250f), Offset(290f, 250f), "m2-keyed-pinch")
        val k = Keys.parse(now.clips[0].keys)[0]
        check("keyframe ka naap", k.scale > 1.5 && now.clips[0].zoom == 1.0 && k.turn == 0.0, k)
        // baayen se beech ki taraf: beech ki rekha par chipke
        drag(150f, 250f, 213f, 200f, "m2-keyed-snap")
        check("beech par chipka", Keys.parse(now.clips[0].keys)[0].x == 0.0, now.clips[0].keys)
    }
}
