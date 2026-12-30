package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.mobile.MediaAsk
import kotlin.test.*

/** Project media: ek saath kai jodo, timeline par lagaye bina rahe; har picker aur Replace me wahi mile. */
class PhoneMediaTest {
    private val one = Timeline(clips = listOf(Clip("a.mp4", duration = 6.0, motion = "none")))
    private val seven = (1..7).map { Clip("m$it.jpg", duration = 3.0, motion = "none") }
    private fun Desk.media() { val e = place("Export")!!; click(e.right + 34f, e.center.y); wait(400); tap("Project media"); wait(500) }
    private fun Desk.kept() = MediaAsk.shelved(now)

    @Test fun keepSeven() = desk(one, w = 390, h = 844) {
        host.fromPhone = seven; media(); save("media-empty"); tap("＋  Add photos and videos"); wait(500); save("media-seven"); check("saaton rakhi", kept() == seven.map { it.source }, kept()); check("timeline wahi", now.clips == one.clips); check("undo nahi bana", history.past.isEmpty())
        click(29f, 129f); wait(300); check("ek hati", kept().size == 6, kept()); tap("Done"); wait(300); check("band", !shows("Add photos and videos"))
        // kuchh badla, phir undo: media wahin
        click(320f, mainY); wait(300); tool("Duplicate"); wait(300); check("badlav ke baad", kept().size == 6 && now.clips.size == 2, now.clips.size); val bar = place("0:00 / 0:12")!!.center.y; click(58f, bar); wait(300); check("undo hua", now.clips.size == 1, now.clips.size); check("undo ke baad bhi", kept().size == 6, kept())
        media(); click(65f, place("▶")!!.center.y); wait(200); save("media-pick"); tap("Add to timeline"); wait(700); check("timeline par gayi", now.clips.size == 2, now.clips.map { it.source })
    }
    @Test fun replaceUsesIt() = desk(one.copy(shelf = mapOf("m1.jpg" to "media", "m2.jpg" to "media", "gaana.mp3" to "music")), w = 390, h = 844) {
        host.makes = true; click(320f, mainY); wait(300); tool("Replace"); wait(600); save("media-replace"); tap("Browse gallery"); wait(500); save("media-replace-pick"); check("picker me project ki media", shows("Used in this project")); check("aawaz ka nishaan bacha", now.shelf["gaana.mp3"] == "music")
        host.fromPhone = seven.take(3); tap("＋  From phone"); wait(500); check("kai laye to chunne do", shows("Used in this project")); save("media-replace-more"); check("rakh li", kept().take(3) == listOf("m3.jpg", "m1.jpg", "m2.jpg") || kept().containsAll(listOf("m1.jpg", "m2.jpg", "m3.jpg")), kept())
    }
}
