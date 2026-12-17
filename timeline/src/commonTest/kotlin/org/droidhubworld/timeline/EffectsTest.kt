package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.Effects
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EffectsTest {
    @Test fun cameraStaysInsidePicture() {
        for (id in Effects.IDS + "") for (i in 0..60) {
            val (z, x, y) = Effects.camera(id, i / 60.0, i / 30.0)
            assertTrue(z >= 1.0 && x in 0.0..1.0 && y in 0.0..1.0, "$id $i")
        }
    }

    @Test fun colorStacksOnFilter() {
        assertNull(Effects.color(null, "in", 0.0))
        assertNull(Effects.color(null, "flash", 0.5))
        val identity = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f)
        for (id in Effects.COLOR) Effects.color(identity, id, 0.0)!!.zip(Effects.color(null, id, 0.0)!!).forEach { (a, b) -> assertEquals(b, a, 1e-5f) }
    }
}
