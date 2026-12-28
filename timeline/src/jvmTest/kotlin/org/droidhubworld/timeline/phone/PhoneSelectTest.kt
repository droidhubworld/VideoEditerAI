@file:OptIn(androidx.compose.ui.InternalComposeUiApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
package org.droidhubworld.timeline.phone

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import org.droidhubworld.timeline.desk.Desk
import org.droidhubworld.timeline.desk.desk
import org.droidhubworld.timeline.model.*
import kotlin.math.abs
import kotlin.test.Test

/** V11 bindu 5: chunne se playhead na hile; trim handle thoda bahar se bhi pakde. 1 s = 70 px, playhead 195 par. */
class PhoneSelectTest {
    private val two = Timeline(clips = listOf(Clip("a.mp4", duration = 2.0), Clip("b.mp4", duration = 5.0)),
        overlays = listOf(Overlay("/v/pic.jpg", start = 2.0, duration = 2.0)))
    /** Player bar ki ghadi ("0:01 / 0:07"). */
    private fun Desk.at(second: Int) = shows("0:0$second / 0:07") || shows("00:0$second / 00:07")
    private fun Desk.half() = drag(300f, 560f, 265f, 560f)
    private fun Desk.near(name: String, value: Double, want: Double) = check(name, abs(value - want) < .11, "$value, chahiye $want")

    @Test fun clipKeepsPlayhead() = desk(two, w = 390, h = 844) {
        drag(300f, 560f, 209f, 560f); check("1.3 s par", at(1))
        click(320f, mainY)                         // doosri clip
        check("clip chuni", shows("Keyframe"))
        check("playhead wahin", at(1))
        save("v11-5-picked")
    }
    @Test fun overlayKeepsPlayhead() = desk(two, w = 390, h = 844) {
        drag(300f, 560f, 209f, 560f); val row = place("pic")!!
        click(row.center.x, row.center.y)
        check("overlay chuni", shows("Keyframe"))
        check("playhead wahin", at(1))
    }

    /** Handle dikhne me 18 dp; uske 10 dp bahar aur 10 dp andar se bhi khinche. Timeline 0.5 s aage (daayan kinara "Add" button se door): handle 300..318. */
    @Test fun widerHandle() {
        for ((name, x) in listOf("bahar se" to 328f, "andar se" to 291f, "handle se" to 309f)) desk(Timeline(clips = two.clips), w = 390, h = 844) {
            click(230f, mainY); half(); drag(x, mainY, x - 70f, mainY)
            near("daayan $name", now.clips[0].duration, 1.0)
        }
    }
    /** Tirchhi ungli: timeline ka khada scroll ise na chheene. */
    @Test fun slanted() = desk(two, w = 390, h = 844) {
        click(230f, mainY); half(); drag(309f, mainY, 239f, 690f)
        near("tirchha", now.clips[0].duration, 1.0)
    }
    @Test fun overlayHandle() = desk(two, w = 390, h = 844) {
        drag(300f, 560f, 209f, 560f); val row = place("pic")!!; click(row.center.x, row.center.y)
        val y = place("pic · 2.0s")!!.center.y    // patti 244..384: baayan handle 226..244
        drag(217f, y, 252f, y)
        near("baayan bahar se", now.overlays[0].start, 2.5)
    }
    /** Sirf chhuna: kuchh na badle, chunav rahe, rang badle. */
    @Test fun touchOnly() = desk(two, w = 390, h = 844) {
        val before = now
        click(230f, mainY); half(); move(309f, mainY)
        scene.sendPointerEvent(PointerEventType.Press, Offset(309f, mainY), timeMillis = ns / 1_000_000, type = PointerType.Mouse,
            buttons = androidx.compose.ui.input.pointer.PointerButtons(isPrimaryPressed = true), button = androidx.compose.ui.input.pointer.PointerButton.Primary)
        settle(4); save("v11-5-held")
        scene.sendPointerEvent(PointerEventType.Release, Offset(309f, mainY), timeMillis = ns / 1_000_000, type = PointerType.Mouse, button = androidx.compose.ui.input.pointer.PointerButton.Primary)
        settle()
        check("kuchh nahi badla", now == before); check("chunav bacha", shows("Keyframe"))
    }

    /** Doosri clip chuni, playhead pehli par: ✂ pehli ko na kaate. */
    @Test fun splitNeverCutsAnother() = desk(Timeline(clips = two.clips), w = 390, h = 844) {
        drag(300f, 560f, 230f, 560f); click(320f, mainY); check("chuni", shows("Keyframe"))
        click(124f, 498f); check("koi clip nahi kati", now.clips.size == 2, now.clips.map { it.duration })
        drag(300f, 560f, 160f, 560f)      // 3.0 s: ab chuni clip ke andar
        click(124f, 498f); check("chuni kati", now.clips.map { it.duration } == listOf(2.0, 1.0, 4.0), now.clips.map { it.duration })
    }
}
