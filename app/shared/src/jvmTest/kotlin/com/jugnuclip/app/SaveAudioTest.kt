package com.jugnuclip.app

import com.jugnuclip.app.ui.screens.soundEnds
import kotlin.test.*

/** Video se audio: khichte sire ek doosre ko paar na karein, file se bahar na jayein. */
class SaveAudioTest {
    @Test fun endsStayInside() {
        assertEquals(3.0 to 10.0, soundEnds(0.0, 10.0, 20.0, true, 3.0)); assertEquals(9.0 to 10.0, soundEnds(0.0, 10.0, 20.0, true, 15.0)); assertEquals(0.0 to 10.0, soundEnds(2.0, 10.0, 20.0, true, -4.0))
        assertEquals(2.0 to 20.0, soundEnds(2.0, 10.0, 20.0, false, 50.0)); assertEquals(2.0 to 3.0, soundEnds(2.0, 10.0, 20.0, false, 0.0)); assertEquals(0.0 to .5, soundEnds(0.0, .5, .5, false, .1), "ek second se chhoti file poori hi")
    }
}
