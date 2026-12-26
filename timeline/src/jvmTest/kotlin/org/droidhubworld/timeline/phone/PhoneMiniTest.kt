package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.Desk
import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import kotlin.math.abs
import kotlin.test.Test

/** V11 bindu 13 aur 14: har popup me chhoti timeline (playhead, ◆), aur ▶ sirf chuna hissa baar-baar. */
class PhoneMiniTest {
    private val two = Timeline(clips = listOf(Clip("a.mp4", duration = 1.0), Clip("b.mp4", duration = 5.0)))
    // chhota popup: chalane ki patti itni unchai par, ◆ uske beech me
    private val bar = 466f
    private fun Desk.half() = ruler(-50, one = true)
    private fun Desk.mark() = click(219f, bar)
    private fun Desk.alphas() = Keys.parse(now.clips[1].keys).map { Math.round(it.alpha * 10) / 10.0 }

    @Test fun keyframesInsideOpacity() = desk(two, w = 390, h = 844) {
        click(320f, 744f); tool("Opacity")
        mark(); check("pehla ◆", Keys.parse(now.clips[1].keys).size == 1, now.clips[1].keys)
        drag(300f, 600f, 200f, 600f); wait(300); mark(); check("doosra ◆ khulte popup me", Keys.parse(now.clips[1].keys).size == 2, now.clips[1].keys)
        half(); check("sirf doosra badla", alphas() == listOf(1.0, .5), now.clips[1].keys)
        save("v11-13-opacity")
        drag(200f, 600f, 300f, 600f); wait(300); half(); check("pichhle ◆ par, doosra waisa hi", alphas() == listOf(.5, .5), now.clips[1].keys)
        mark(); check("− ◆", Keys.parse(now.clips[1].keys).size == 1, now.clips[1].keys)
        click(26f, near("Apply to all", -1f)); check("✕ se sab wapas", now.clips == two.clips, now.clips[1])
    }

    /** Har popup ke upar asli timeline dikhe (kam se kam 90 dp), aur khinchne par playhead chale; popup khula rahe. */
    @Test fun timelineStaysOpen() {
        val full = two.copy(overlays = listOf(Overlay("b.mp4", 0.0, 4.0, width = 0.5, y = 0.3)), voices = listOf(Voice("/v/voice-100.wav", 0.0, 4.0)))
        for ((w, h) in listOf(390 to 844, 360 to 640)) for (n in listOf("Text", "Sound", "Overlay", "Sticker", "Captions", "Voiceover", "BG", "Ratio", "Beats", "More tools", "Effects")) desk(full, w = w, h = h) {
            tool(n); wait(300); val done = place("Done")
            check("$n $w: popup khula", done != null); save("v11-open-$w-$n")
            val track = place("0:00")!!.center.y; check("$n $w: timeline dikhti hai", done!!.top - track >= 90f, "${done.top} $track")
            val y = (track + done.top) / 2; drag(w * .8f, y, w * .8f - 100f, y); wait(200); check("$n $w: khisakti hai", !shows("0:00 / 0:06") && shows("Done"))
        }
    }

    /** Har popup me patti dikhe (tasveer build/shots/v11-13-*.png). */
    @Test fun everywhere() {
        val clip = listOf("Speed", "Filters", "Adjust", "Effects", "Transitions", "Mask", "Volume", "Animation")
        for ((w, h) in listOf(390 to 844, 360 to 640)) for (n in clip) desk(two, w = w, h = h) {
            click(w * .85f, h - 100f); tool(n); wait(300); save("v11-13-$w-$n")
        }
        val full = two.copy(overlays = listOf(Overlay("/v/pic.jpg", start = 1.0, duration = 3.0)), voices = listOf(Voice("/v/voice-100.wav", 0.0, 4.0)))
        desk(full, w = 390, h = 844) { val at = place("pic")!!.center; click(at.x, at.y); tool("Mask"); wait(300); save("v11-13-390-overlay") }
        desk(full, w = 390, h = 844) { val at = place("Voiceover")!!.center; click(at.x, at.y); tap("Volume"); wait(300); save("v11-13-390-voice") }
        desk(full, w = 390, h = 844) { tap("Captions"); wait(300); save("v11-13-390-project") }
    }

    private fun Desk.second() = (0..9).firstOrNull { shows("0:0$it / 0:06") || shows("00:0$it / 00:06") } ?: -1
    /** Pehli clip 1 s ki: 3 s chalne par bhi ghadi 0 par rahe aur chalti rahe. */
    @Test fun clipLoop() = desk(two, w = 390, h = 844) {
        click(230f, 744f); tool("Opacity"); check("nishaan chalne par hi", !shows("↻ Clip loop"))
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
        click(230f, 744f); tool("Opacity")
        for (k in 0..23) {
            click(25f, bar); wait(100); check("chala $k", shows("↻ Clip loop"))
            wait(600 + k * 25); click(25f, bar); wait(300); check("ruka $k", !shows("↻ Clip loop"))
        }
    }
    /** Dheema phone: frame der se aaye tab bhi loop ke ant par agli clip na jhaanke. */
    @Test fun slowFramesStayInside() = desk(two, w = 390, h = 844) {
        click(230f, 744f); tool("Opacity"); click(25f, bar); val seen = mutableListOf<Int>()
        repeat(60) { Thread.sleep(110); settle(1); seen += second() }
        check("loop chalta raha", shows("↻ Clip loop")); check("agli clip nahi", seen.all { it == 0 }, seen)
    }
    @Test fun transitionLoop() = desk(two.copy(clips = listOf(Clip("a.mp4", duration = 3.0), Clip("b.mp4", duration = 3.0, transition = "dissolve"))), w = 390, h = 844) {
        click(370f, 744f); drag(300f, 560f, 90f, 560f); wait(300); click(260f, 744f); if (!shows("Keyframe")) click(260f, 744f)
        tool("Transitions"); wait(300)
        val y = 442f; click(25f, y); val seen = mutableSetOf<Int>(); repeat(16) { wait(250); seen += second() }
        check("transition loop", shows("↻ Transition loop"), seen); check("2.2 s se 3.8 s ke beech", seen.isNotEmpty() && seen.all { it in 2..3 }, seen); save("v11-14-join")
    }
}
