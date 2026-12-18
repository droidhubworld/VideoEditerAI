package com.jugnuclip.app

import com.jugnuclip.app.tools.clip.ClipAssign
import com.jugnuclip.app.tools.clip.ClipTokenizer
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class ClipMatchTest {
    private val model by lazy { javaClass.getResourceAsStream("/clip-tokenizer.model")!!.readBytes() }

    /** python open_clip tokenizer (xlm-roberta-base-ViT-B-32) se nikale gaye asli ids. */
    private val expected = mapOf(
        "hello" to intArrayOf(0, 33600, 31, 2),
        "a green screen" to intArrayOf(0, 10, 50997, 49119, 2),
        "एक बच्चा खेल रहा है" to intArrayOf(0, 967, 76396, 12189, 7172, 460, 2),
        "Mountains at sunrise!" to intArrayOf(0, 71175, 7, 99, 4262, 58944, 38, 2),
        "  extra   spaces " to intArrayOf(0, 4173, 32628, 7, 2),
        "बारिश में नाचते बच्चे 😀" to intArrayOf(0, 139196, 421, 179867, 2617, 72436, 21119, 2),
        "वो 12 साल का लड़का" to intArrayOf(0, 15667, 427, 9512, 641, 79563, 656, 2),
        "café ﬁne ①" to intArrayOf(0, 26216, 5885, 106, 2),
    )

    @Test fun tokenizerGivesTheSameIdsAsPython() {
        val tok = ClipTokenizer(model)
        for ((text, ids) in expected) {
            val got = tok.encode(text)
            assertEquals(77, got.size)
            assertContentEquals(ids, got.copyOf(ids.size), "text: $text")
            assertEquals(true, got.drop(ids.size).all { it == ClipTokenizer.PAD }, "pad: $text")
        }
        assertNotNull(tok)
    }

    @Test fun eachCardGetsItsBestMomentAndNoMomentTwice() {
        // 2 cards, 3 pal: card0 -> pal1, card1 -> pal2
        val sim = arrayOf(doubleArrayOf(.10, .30, .20), doubleArrayOf(.10, .25, .28))
        val r = ClipAssign.assign(sim, doubleArrayOf(0.0, 0.0, 0.0), listOf("a", "b", "c"), doubleArrayOf(0.0, 1.0, 2.0), ensureAll = false)
        assertEquals("b", r[0]!!.video); assertEquals("c", r[1]!!.video)
    }

    @Test fun everyVideoAppearsOnceWhenThereAreEnoughCards() {
        // dono card "a" ko pasand, par video "b" bhi kam se kam ek baar aani chahiye
        val sim = arrayOf(doubleArrayOf(.30, .10), doubleArrayOf(.28, .12), doubleArrayOf(.26, .14))
        val r = ClipAssign.assign(sim, doubleArrayOf(0.0, 0.0), listOf("a", "b"), doubleArrayOf(0.0, 0.0)).filterNotNull()
        assertEquals(true, r.any { it.video == "b" })
    }
}
