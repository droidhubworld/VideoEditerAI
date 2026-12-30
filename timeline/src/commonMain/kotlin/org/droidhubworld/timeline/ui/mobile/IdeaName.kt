package org.droidhubworld.timeline.ui.mobile

import org.droidhubworld.timeline.host.EditorLabels
import org.droidhubworld.timeline.host.Prop
import org.droidhubworld.timeline.host.prop
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.desktop.inspector.effectName

/** Sujhaav ka naam, theek wahi jo editor me likha hai: (kahan, naam). */
fun EditorLabels.ideaName(i: Ideas.Idea): Pair<String, String> = when (i.kind) {
    Ideas.Kind.JOIN -> transitions to joinName(this, i.id); Ideas.Kind.FILTER -> filterLabel to filterTitle(this, i.id); Ideas.Kind.MOTION, Ideas.Kind.EFFECT -> effects to effectName(i.id); Ideas.Kind.ANIM -> animation to animationName(this, i.id) }

private val every: List<Ideas.Idea> by lazy { (Effects.IDS.drop(1) + Effects.MORE + Pro.LIST.map { it.id }).distinct().map { Ideas.Idea(if (it in Effects.MOTION) Ideas.Kind.MOTION else Ideas.Kind.EFFECT, it) } + Transitions.ALL.drop(1).map { Ideas.Idea(Ideas.Kind.JOIN, it) } +
    ANIM_TABS.flatten().filter { it.isNotEmpty() }.distinct().map { Ideas.Idea(Ideas.Kind.ANIM, it) } + (Filters.IDS.drop(1) + FilterPro.LIST.map { it.id }).distinct().map { Ideas.Idea(Ideas.Kind.FILTER, it) } }
private val english by lazy { val en = EditorLabels(); every.associateWith { en.ideaName(it).second } }

/** Kahin dekha hua naam ("CapCut ka Player 3") -> hamare option. Doosra naam pata ho to wahi pehle. Bhaari: background thread par. */
fun EditorLabels.findIdeas(query: String, most: Int = 12): List<Ideas.Idea> {
    val q = query.trim().lowercase(); if (q.length < 2) return emptyList()
    val known = Ideas.SAME.filterKeys { it == q || it.length > 3 && it in q || q.length > 3 && it.startsWith(q) }.values
    val ids = every.indices.map { "$it" }; val found = Finder.match(q, ids) { listOf(ideaName(every[it.toInt()]).second.replace('\n', ' '), english.getValue(every[it.toInt()]).replace('\n', ' ')) }.map { every[it.toInt()] }
    return (known + found).distinct().take(most)
}
