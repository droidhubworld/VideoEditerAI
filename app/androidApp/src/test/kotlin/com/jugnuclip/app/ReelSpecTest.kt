package com.jugnuclip.app

import com.jugnuclip.app.tools.makereel.ReelSpec
import org.droidhubworld.timeline.model.Ending
import kotlin.test.*

class ReelSpecTest {
    /** Overlay video se aage jaye to ant me 0.2 second ki khali clip judti hai: export use 0.5 kar deta tha aur video lambi ban jati thi. */
    @Test fun shortEndingKeepsItsLength() {
        val spec = ReelSpec.parse("""{"format":"9:16","scenes":[{"video":"a.jpg","duration":3.0},{"video":"/p/input/draw/${Ending.FILE}","duration":0.2}]}""")
        assertEquals(listOf(3.0, .2), spec.scenes.map { it.duration })
    }
}
