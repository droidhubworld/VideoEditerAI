package com.jugnuclip.app

import com.jugnuclip.app.model.*
import com.jugnuclip.app.timeline.*
import org.droidhubworld.timeline.model.*
import kotlin.test.*

/** `Looks` ka namuna ek project me: `build/looks/all.json` (kataav wale) aur `people.json` (insaan wale). Phone aur desktop ka export isi se milate hain (`@0.jpg` ki jagah asli file; 1 chaudi hai). */
class LooksFileTest {
    private val shapes = mapOf("@0.jpg" to 720f / 1291, "@1.jpg" to 1280f / 712, "@3.jpg" to 720f / 1273, "@2.mp4" to 540f / 956)
    private fun piece(n: String) = Collage.Piece(Clip(n, duration = 5.0, motion = "none"), shapes.getValue(n))

    /** `t` ka `from`..`to` hissa (clip ke kataav par ya aakhir me) `all` ke ant me jodo. */
    private fun join(all: Timeline, t: Timeline, from: Double, to: Double): Timeline {
        val at = all.totalSeconds; val starts = TimelineModel.starts(t)
        val clips = t.clips.mapIndexedNotNull { i, c -> val a = maxOf(from, starts[i]); val b = minOf(to, starts[i] + c.duration)
            if (b - a < .05) null else if (a > starts[i]) c.copy(duration = b - a, transition = "") else c.copy(duration = b - a, transition = if (i == 0 || all.clips.isEmpty() && a == from) "" else c.transition) }
        return all.copy(clips = all.clips + clips,
            overlays = all.overlays + t.overlays.filter { it.start < to - .05 && it.start >= from - .01 }.map { it.copy(start = it.start - from + at, duration = minOf(it.duration, to - it.start), lane = it.lane) },
            fx = all.fx + t.fx.filter { it.start >= from - .01 && it.start < to - .02 }.map { it.copy(start = it.start - from + at, duration = minOf(it.duration, to - it.start)) },
            words = all.words + t.words.filter { it.start < to - .1 && it.start >= from - .01 || it.start <= from && it.end > from }.map { val a = maxOf(from, it.start); it.copy(start = a - from + at, duration = minOf(it.end, to) - a) })
    }

    @Test fun write() {
        val out = java.io.File("build/looks").also { it.mkdirs() }
        fun save(name: String, jobs: List<Triple<String, List<String>, ClosedFloatingPointRange<Double>?>>) {
            var all = Timeline(format = "9:16"); val marks = ArrayList<String>()
            for ((id, files, part) in jobs) {
                val t = Looks.build(id, files.map(::piece), when (id) { "bars" -> "CINEMATIC"; "hero", "behind", "lyrics", "wordbehind" -> "Love/Life/Smile"; else -> "" }); val cut = t.clips[0].duration
                val from = part?.start ?: (cut - 1.3); val to = minOf(t.totalSeconds, part?.endInclusive ?: (cut + .6)); marks += "$id ${all.totalSeconds} ${to - from}"
                all = join(all, t, from, to)
            }
            out.resolve("$name.json").writeText(all.toReel().toJson()); out.resolve("$name.txt").writeText(marks.joinToString("\n")); assertTrue(all.overlays.size > 5)
        }
        val pair = listOf("@0.jpg", "@1.jpg"); val three = listOf("@0.jpg", "@1.jpg", "@3.jpg")
        save("all", Looks.ALL.filter { (!it.person || it.id == "cutin") && it.id != "write" }.map { Triple(it.id, pair, if (it.id in setOf("double", "blackbars", "velocity")) 0.0..3.2 else null) } + Triple("shards", listOf("@0.jpg", "@2.mp4"), null))
        save("people", Looks.ALL.filter { it.person && it.id != "cutin" }.map { Triple(it.id, three, 0.0..3.2) } + Triple("wordbehind", listOf("@2.mp4"), 0.0..2.2))
    }
}
