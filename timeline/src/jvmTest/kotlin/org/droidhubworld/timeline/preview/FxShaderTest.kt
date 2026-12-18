package org.droidhubworld.timeline.preview

import org.droidhubworld.timeline.model.Effects
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class FxShaderTest {
    @Test fun spatialKindsAreOneToNineteenInOrder() {
        assertEquals((1..19).toList(), Effects.SPATIAL.map { Effects.kind(it) })
        assertEquals(0, Effects.kind("night"))
        assertEquals(emptyList(), Effects.PENDING)
    }

    /** Skia (SkSL) shader har kind ke liye compile ho; galat likhavat par fxEffect null deta. */
    @Test fun shaderCompilesOnSkia() {
        for (k in 1..19) assertNotNull(fxEffect(k, 0.4f, 540f, 960f), "kind $k")
    }
}
