package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.desk.*
import org.droidhubworld.timeline.model.*
import kotlin.test.*

/** Poori screen ke preview me chalane ka button (user, 29 disambar). */
class PhoneFullTest {
    private val t = Timeline(clips = listOf(Clip("a.mp4", duration = 59.0, motion = "none")), overlays = listOf(Overlay("p.jpg", 0.0, 59.0, width = .5)))
    @Test fun playInFullScreen() = desk(t, w = 390, h = 844) {
        val icon = place("0:00 / 0:59")!!; click(icon.left - 24f, icon.center.y); wait(400); save("full-stopped")
        check("poori screen", !shows("Add audio")); check("samay", shows("0:00") && shows("0:59")); val y = place("0:59")!!.center.y
        val was = now; click(195f, 422f); wait(400); check("chhune se chhupi", !shows("0:59")); check("kuchh hila ya chuna nahi", now == was && !shows("Delete")); click(195f, 422f); wait(400); check("phir aayi", shows("0:59"))
        click(195f, y); wait(300); save("full-seek"); check("samay ki patti", !shows("0:00"), "")
        val start = place("0:59")!!; click(34f, start.center.y); wait(900); save("full-playing"); wait(3200); save("full-hidden"); check("chalte waqt khud chhupi", !shows("0:59"))
        click(195f, 422f); wait(300); click(34f, y); wait(400); check("ruka to dikhti rahe", shows("0:59")); wait(3000); check("ab bhi", shows("0:59"))
        click(300f, y); wait(200); click(326f, y); wait(200); click(34f, y); wait(4000); save("full-end")   // ant ke paas se: khatm hote hi button wapas
        if (!shows("0:59")) { click(195f, 422f); wait(300) }
        click(390f - 34f, y); wait(400); check("wapas editor", shows("Add audio"))
    }
}
