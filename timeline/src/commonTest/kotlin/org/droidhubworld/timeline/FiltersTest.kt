package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.Filters
import kotlin.math.abs
import kotlin.test.*

class FiltersTest {
    @Test fun everyIdButNoneHasAMatrix() {
        assertNull(Filters.matrix(""))
        Filters.IDS.drop(1).forEach { assertEquals(9, assertNotNull(Filters.matrix(it), it).size) }
    }

    @Test fun blackAndWhiteGivesEqualChannels() {
        val m = Filters.matrix("bw")!!
        for (c in 0..2) { assertTrue(abs(m[c] - m[3 + c]) < 1e-6); assertTrue(abs(m[c] - m[6 + c]) < 1e-6) }
    }
}
