package com.jugnuclip.app.engine

import java.io.File
import kotlin.test.*

/** Server ki asli suchi app padh le, aur har panne ki boli me koi nishaan na bache. */
class EditorTestsParseTest {
    @Test fun realList() {
        val f = generateSequence(File("").absoluteFile) { it.parentFile }.map { File(it, "cloud/src/main/resources/guide/tests.json") }.first { it.isFile }
        val l = EditorTests.parse(f.readText().trimEnd().removeSuffix("}") + ""","results":[{"id":"hsl","status":"bad"}]}""")
        assertTrue(l.size >= 146); assertEquals("bad", l.first { it.id == "hsl" }.status); assertEquals("", l.first { it.id == "tl-split" }.status)
        for (t in l) for (hi in listOf(true, false)) for (i in 0 until t.pages) { val s = t.spoken(i, hi, "Step", "Where", "See"); assertTrue(s.isNotBlank() && s.none { it in "→＋▶◀✕↶↷✂◆◇⋮⛶🗑🔖🔍↺⧓*%°=&/" }, s) }
    }
}
