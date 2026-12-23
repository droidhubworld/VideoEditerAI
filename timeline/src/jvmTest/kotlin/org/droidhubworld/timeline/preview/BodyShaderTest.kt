package org.droidhubworld.timeline.preview

import org.droidhubworld.timeline.model.Effects
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class BodyShaderTest {
    private val matte = alphaBitmap(8, 8, IntArray(64) { if (it % 8 in 2..5) 255 else 0 })

    @Test fun sixKindsInShelfOrder() = assertEquals((1..6).toList(), Effects.BODY.map(Effects::body))

    /** SkSL likhavat galat ho to bodyEffect null deta. */
    @Test fun shaderCompilesOnSkia() {
        for (k in 1..6) assertNotNull(bodyEffect(k, .4f, 540f, 960f, .7f, matte), "kind $k")
    }
}
