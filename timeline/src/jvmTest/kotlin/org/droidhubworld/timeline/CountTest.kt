package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.mobile.*
import java.io.File
import kotlin.test.*

/** Kul ginti (`build/shots/ginti.txt`): effects, animations, transitions, filters, text. User ko yahi batate hain, doc me haath se mat likho. */
class CountTest {
    @Test fun ginti() {
        val sets = linkedMapOf(
            "effect purane" to (Effects.IDS - "none" - Effects.PENDING.toSet() + Effects.MORE).distinct(), "effect insaan" to Effects.BODY, "effect naye" to Pro.IDS,
            "animation clip" to (ClipAnim.IN_OUT + ClipAnim.COMBO + Reveal.IDS + ShaderAnim.IDS).filter { it.isNotEmpty() }.distinct(),
            "transition purane" to (Transitions.IDS + Transitions.MORE - ""), "transition naye" to JoinPro.IDS,
            "filter purane" to (Filters.IDS + Filters.MORE - ""), "filter naye" to FilterPro.IDS,
            "text aana" to TextRich.INS - "none", "text jaana" to TextRich.OUTS - "" - "none", "text loop" to TextRich.LOOPS - "", "text art" to TextArts.ALL.map { "a${it.id}" }, "text template" to TextTemplates.ALL.map { it.id },
            "caption aana" to CaptionAnim.IN, "caption jaana" to CaptionAnim.OUT, "caption loop" to CaptionAnim.LOOP)
        File("build/shots").mkdirs(); File("build/shots/ginti.txt").writeText(sets.entries.joinToString("\n") { (k, v) -> "$k|${v.toSet().size}|${v.joinToString(",")}" })
        sets.forEach { (k, v) -> println("GINTI $k ${v.toSet().size}"); assertEquals(v.size, v.toSet().size, k) }
        // popup me sach me milte hain
        assertTrue(Pro.IDS.all { id -> FX_TABS.any { id in it } }); assertTrue(Transitions.ALL.all { id -> JOIN_TABS.any { id in it } }); assertTrue(Filters.ALL.all { it in FILTER_TABS[1] })
    }
}
