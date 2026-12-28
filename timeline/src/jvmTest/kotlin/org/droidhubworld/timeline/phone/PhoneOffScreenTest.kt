package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.Desk
import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import kotlin.test.Test
import kotlin.test.assertTrue

/** V11 bindu 12: overlay charon taraf poora frame ke bahar ja sake (slide-in / slide-out), keyframe ke saath bhi. */
class PhoneOffScreenTest {
    // tasveer 320 x 180; 9:16 frame me chaudai .5 -> unchai .5 * (9/16) * (180/320)
    private val halfW = .25; private val halfH = .5 * 9 / 16 * 180 / 320 / 2
    private val t = Timeline(clips = listOf(Clip("a.mp4", duration = 5.0)), overlays = listOf(Overlay("/v/pic.jpg", start = 0.0, duration = 3.0)))
    private fun Desk.pick() { val at = place("pic")!!.center; click(at.x, at.y) }
    /** Frame 65..326 x 0..464. Do baar poori taakat se. */
    private fun Desk.push(dx: Float, dy: Float) = repeat(2) { drag(195f - dx * 60, 260f - dy * 100, 195f + dx * 120, 260f + dy * 190); settle(4) }
    private fun Desk.out(name: String, x: Double, y: Double, dx: Float, dy: Float, w: Double = halfW, h: Double = halfH) =
        check("$name poora bahar", if (dx > 0) x - w >= 1 else if (dx < 0) x + w <= 0 else if (dy > 0) y - h >= 1 else y + h <= 0, "$x $y")
    private val ways = listOf(Triple("daayan", 1f, 0f), Triple("baayan", -1f, 0f), Triple("neeche", 0f, 1f), Triple("upar", 0f, -1f))

    @Test fun plain() { for ((name, dx, dy) in ways) desk(t, w = 390, h = 844) {
        pick(); push(dx, dy); val o = now.overlays[0]; out(name, o.x, o.y, dx, dy)
        save("v11-12-$name")
        push(-dx, -dy); check("$name se wapas aata hai", now.overlays[0].let { if (dx != 0f) it.x != o.x else it.y != o.y })
    } }
    /** Poori chaudai ki overlay: pehle ±0.9 ki seema par ~10% dikhti rehti thi. */
    @Test fun keyed() { for ((name, dx, dy) in ways) desk(t.copy(overlays = t.overlays.map { it.copy(width = 1.0, keys = Keys.write(listOf(Key(0.0), Key(3.0)))) }), w = 390, h = 844) {
        pick(); push(dx, dy); val o = now.overlays[0]; val k = Keys.parse(o.keys)[0]; out("keyframe $name", o.x + k.x, o.y + k.y, dx, dy, .5, 2 * halfH)
    } }
    /** Mukhya clip bhi keyframe se poori bahar. */
    @Test fun keyedClip() { for ((name, dx, dy) in ways) desk(Timeline(clips = listOf(Clip("a.mp4", duration = 5.0, keys = Keys.write(listOf(Key(0.0), Key(5.0)))))), w = 390, h = 844) {
        click(230f, mainY); push(dx, dy); val k = Keys.parse(now.clips[0].keys)[0]
        check("clip $name", if (dx != 0f) k.x * dx >= 1 else k.y * dy >= 1, "${k.x} ${k.y}")
    } }
    @Test fun modelKeepsIt() {
        val out = TimelineModel.setOverlay(t, 0, t.overlays[0].copy(x = -.4, y = 1.3)).overlays[0]
        assertTrue(out.x == -.4 && out.y == 1.3, "$out")
    }
}
