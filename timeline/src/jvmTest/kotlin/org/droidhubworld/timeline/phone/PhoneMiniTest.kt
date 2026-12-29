package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.Desk
import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import kotlin.math.abs
import kotlin.test.Test

/** V11 bindu 13 aur 14: har popup me chhoti timeline (playhead, ◆), aur ▶ sirf chuna hissa baar-baar. */
class PhoneMiniTest {
    private val two = Timeline(clips = listOf(Clip("a.mp4", duration = 1.0), Clip("b.mp4", duration = 5.0)))
    // popup khule ya band: chalane ki patti isi unchai par, ◆ uske beech me
    private val bar = 498f
    private fun Desk.half() = ruler(-50, one = true)
    private fun Desk.mark() = click(219f, bar)
    private fun Desk.alphas() = Keys.parse(now.clips[1].keys).map { Math.round(it.alpha * 10) / 10.0 }

    @Test fun keyframesInsideOpacity() = desk(two, w = 390, h = 844) {
        click(320f, mainY); tool("Opacity")
        mark(); check("pehla ◆", Keys.parse(now.clips[1].keys).size == 1, now.clips[1].keys)
        drag(300f, 600f, 200f, 600f); wait(300); mark(); check("doosra ◆ khulte popup me", Keys.parse(now.clips[1].keys).size == 2, now.clips[1].keys)
        half(); check("sirf doosra badla", alphas() == listOf(1.0, .5), now.clips[1].keys)
        save("v11-13-opacity")
        drag(200f, 600f, 300f, 600f); wait(300); half(); check("pichhle ◆ par, doosra waisa hi", alphas() == listOf(.5, .5), now.clips[1].keys)
        mark(); check("− ◆", Keys.parse(now.clips[1].keys).size == 1, now.clips[1].keys)
        click(26f, near("Done")); check("✕ se sab wapas", now.clips == two.clips, now.clips[1])
    }

    /** Chunne / jodne wale popup poori timeline ke upar (chalane ki patti ke neeche se); chalane ki patti nahi hilti. */
    @Test fun choosersCoverTheTimeline() {
        val full = two.copy(overlays = listOf(Overlay("b.mp4", 0.0, 4.0, width = 0.5, y = 0.3)), voices = listOf(Voice("/v/voice-100.wav", 0.0, 4.0)))
        for ((w, h) in listOf(390 to 844, 360 to 640)) for (n in listOf("Overlay", "Captions", "Voiceover", "BG", "Ratio", "Beats", "More tools", "Effects")) desk(full, w = w, h = h) {
            val before = place("0:00 / 0:06")!!.center; tool(n); if (n == "Effects") { wait(300); tool("Add") }; wait(400); save("v11-open-$w-$n")
            check("$n $w: popup khula", shows("Done")); check("$n $w: samay ki patti bhi dhaki", popupTop()!! - before.y in 15f..32f, "${popupTop()} $before")
            if (h > 800) check("$n: chalane ki patti nahi hili", place("0:00 / 0:06")?.center == before, "${place("0:00 / 0:06")?.center} $before")
        }
    }

    /** Preview ki lakeer upar khinch kar jagah bana lo to popup khulne par timeline bilkul na hile; jagah kam ho to sirf chuni patti utni hi uthe jitni zaroori. */
    @Test fun popupLeavesTheTimelineAlone() {
        val full = two.copy(overlays = listOf(Overlay("/v/pic.jpg", start = 1.0, duration = 3.0)), voices = listOf(Voice("/v/voice-100.wav", 0.0, 4.0)))
        desk(full, w = 390, h = 844) {
            drag(195f, 472f, 195f, 300f); wait(300); save("v11-up-1")
            val at = mainY; val row = place("pic")!!.center; click(row.x, row.y); wait(200); tool("Animation"); wait(400); check("overlay chuna: timeline wahin", mainY == at, "$mainY $at"); save("v11-up-3"); tap("Done"); wait(300)
            val was = mainY; click(320f, mainY); wait(200)
            for (n in listOf("Speed", "Filters", "Adjust")) { tool(n); wait(400); check("$n: main video wahin", mainY == was, "$mainY $was"); if (n == "Speed") save("v11-up-2"); tap("Done"); wait(300) }
        }
        desk(full, w = 390, h = 844) {
            save("v11-down-1"); val was = mainY; click(320f, mainY); wait(200); tool("Speed"); wait(400); save("v11-down-2")
            check("main video popup ke upar", mainY + 25f <= popupTop()!! && mainY < was, "$mainY ${popupTop()}"); tap("Done"); wait(400); check("wapas apni jagah", mainY == was, "$mainY $was")
        }
    }

    /** Har popup me patti dikhe (tasveer build/shots/v11-13-*.png). */
    @Test fun everywhere() {
        val clip = listOf("Speed", "Filters", "Adjust", "Effects", "Transitions", "Mask", "Volume", "Animation")
        for ((w, h) in listOf(390 to 844, 360 to 640)) for (n in clip) desk(two, w = w, h = h) {
            click(w * .85f, mainY); tool(n); wait(300); save("v11-13-$w-$n")
        }
        val full = two.copy(overlays = listOf(Overlay("/v/pic.jpg", start = 1.0, duration = 3.0)), voices = listOf(Voice("/v/voice-100.wav", 0.0, 4.0)))
        desk(full, w = 390, h = 844) { val at = place("pic")!!.center; click(at.x, at.y); tool("Mask"); wait(300); save("v11-13-390-overlay") }
        desk(full, w = 390, h = 844) { val at = place("Voiceover")!!.center; click(at.x, at.y); tap("Volume"); wait(300); save("v11-13-390-voice") }
        desk(full, w = 390, h = 844) { tap("Captions"); wait(300); save("v11-13-390-project") }
    }

    private fun Desk.second() = (0..9).firstOrNull { shows("0:0$it / 0:06") || shows("00:0$it / 00:06") } ?: -1
    /** Pehli clip 1 s ki: 3 s chalne par bhi ghadi 0 par rahe aur chalti rahe. */
    @Test fun clipLoop() = desk(two, w = 390, h = 844) {
        click(230f, mainY); tool("Opacity"); check("nishaan chalne par hi", !shows("↻ Clip loop"))
        click(25f, bar); val seen = mutableSetOf<Int>(); repeat(12) { wait(250); seen += second() }
        check("loop chal raha hai", shows("↻ Clip loop")); save("v11-14-loop")
        check("agli clip tak nahi gaya", seen.all { it == 0 }, seen)
        click(25f, bar); wait(400); check("rokne par ruka", !shows("↻ Clip loop"))
        click(340f, near("Done", -1f)); wait(300)   // ✓
        click(25f, 498f); seen.clear(); repeat(10) { wait(250); seen += second() }
        check("band karne par poora project", seen.any { it >= 1 }, seen)
    }
    /** Loop jis pal shuru par lautta hai usi pal ▶ dabao: tab bhi ruke. */
    @Test fun clipLoopStopsAtTheSeam() = desk(two.copy(clips = listOf(Clip("a.mp4", duration = 1.0), Clip("b.mp4", duration = 3.0))), w = 390, h = 844) {
        click(230f, mainY); tool("Opacity")
        for (k in 0..23) {
            click(25f, bar); wait(100); check("chala $k", shows("↻ Clip loop"))
            wait(600 + k * 25); click(25f, bar); wait(300); check("ruka $k", !shows("↻ Clip loop"))
        }
    }
    /** Dheema phone: frame der se aaye tab bhi loop ke ant par agli clip na jhaanke. */
    @Test fun slowFramesStayInside() = desk(two, w = 390, h = 844) {
        click(230f, mainY); tool("Opacity"); click(25f, bar); val seen = mutableListOf<Int>()
        repeat(60) { Thread.sleep(110); settle(1); seen += second() }
        check("loop chalta raha", shows("↻ Clip loop")); check("agli clip nahi", seen.all { it == 0 }, seen)
    }
    @Test fun transitionLoop() = desk(two.copy(clips = listOf(Clip("a.mp4", duration = 3.0), Clip("b.mp4", duration = 3.0, transition = "dissolve"))), w = 390, h = 844) {
        drag(300f, 560f, 90f, 560f); wait(300); click(260f, mainY); if (!shows("Keyframe")) click(260f, mainY)
        tool("Transitions"); wait(300)
        click(25f, bar); val seen = mutableSetOf<Int>(); repeat(16) { wait(250); seen += second() }
        check("transition loop", shows("↻ Transition loop"), seen); check("2.2 s se 3.8 s ke beech", seen.isNotEmpty() && seen.all { it in 2..3 }, seen); save("v11-14-join")
    }

    /** Koi bhi popup khule to JugnuClip, Export, ⋮ sarak kar chhipen; band hote hi wapas. */
    @Test fun topBarHides() = desk(two, w = 390, h = 844) {
        check("pehle dikhe", place("Export") != null)
        for (n in listOf("Effects", "Ratio", "Sticker")) { tool(n); if (n == "Effects") { wait(300); check("mode me popup nahi: dikhe", place("Export") != null); tool("Add") }; wait(60); save("v12-top-$n-mid"); wait(500); save("v12-top-$n"); check("$n: chhipa", place("Export") == null, place("Export")); tap("Done"); wait(600); check("$n: wapas", place("Export") != null); if (n == "Effects") { click(25f, 808f); wait(300) } }
        click(320f, mainY); tool("Crop"); wait(600); check("Crop: chhipa", place("Export") == null); tap("Done"); wait(600); check("Crop: wapas", place("Export") != null)
    }

    /** Pakka niyam (user, 28 disambar): timeline par khule HAR popup me ✕ upar baayen aur Done upar daayen; Crop, Rotate, Remove background ke chhote popup me bhi upar (29 disambar); sirf poore parde ki soochi (Sound, Sticker) me neeche. Naya popup bane to yahan jodo. */
    @Test fun closeAndDoneStayPut() {
        val full = two.copy(overlays = listOf(Overlay("b.mp4", 0.0, 4.0, width = 0.5, y = 0.3)), voices = listOf(Voice("/v/voice-100.wav", 0.0, 4.0)))
        fun Desk.rule(name: String, top: Boolean) {
            val done = place("Done", last = true) ?: return check("$name khula", false); val from = popupTop() ?: 0f
            check("$name: Done ${if (top) "upar" else "neeche"} daayen", done.center.x > 300f && if (top) done.center.y - from in 10f..50f else done.center.y > 780f, "$done $from")
            val x = 26f; click(x, done.center.y); wait(500); check("$name: ✕ usi qataar me baayen", !shows("Done"), name)
        }
        for (n in listOf("Overlay", "Captions", "Voiceover", "BG", "Ratio", "Beats", "More tools", "Effects", "Draw")) desk(full, w = 390, h = 844) { tool(n); if (n == "Effects") { wait(300); tool("Add") }; wait(500); rule(n, true) }
        for (n in listOf("Speed", "Filters", "Adjust", "Effects", "Transitions", "Mask", "Volume", "Animation", "Opacity")) desk(two, w = 390, h = 844) { click(320f, mainY); tool(n); wait(500); rule("clip $n", true) }
        for (n in listOf("Sound", "Sticker")) desk(full, w = 390, h = 844) { tool(n); wait(600); save("v11-bar-$n"); rule(n, false) }
        for (n in listOf("Crop", "Rotate", "Remove background")) desk(two, w = 390, h = 844) { click(320f, mainY); tool(n); wait(700); save("v11-bar-${n.take(4)}"); rule(n, true) }
    }
}
