package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.ClipAnim
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

class ClipAnimPoseTest {
    /** Beech me har In/Out harkat apni jagah par, aur scale kabhi aadhe se kam nahi (export ka canvas). */
    @Test fun settlesInTheMiddle() {
        for (id in ClipAnim.IN_OUT) {
            val p = ClipAnim.pose(id, id, 2.0, 4.0)
            assertTrue(abs(p.scale - 1f) < 1e-5 && p.dx == 0f && p.dy == 0f && p.turn == 0f && p.alpha == 1f, "$id $p")
            for (i in 0..40) assertTrue(ClipAnim.pose(id, "", i / 40.0, 4.0).scale >= .49f, id)
        }
    }
}
