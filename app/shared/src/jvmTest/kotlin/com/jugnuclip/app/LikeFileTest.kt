package com.jugnuclip.app

import com.jugnuclip.app.model.*
import com.jugnuclip.app.timeline.*
import org.droidhubworld.timeline.host.EditorLabels
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.mobile.sameOption
import java.io.File
import kotlin.test.*

/** `scripts/like_tutorial.sh` ka dimaag: LIKE_DIR ke har folder me tutorial ke frame (`ref.rgb`), shabd (`words.tsv`) aur user ki cheezein (`media.tsv`); nateeja `project/reel.json` aur `report.json`. Env na ho to kuchh nahi. */
class LikeFileTest {
    private fun frames(f: File, fps: Double): List<Blueprint.Frame> { val n = Blueprint.W * Blueprint.H * 3; val b = f.readBytes()
        return (0 until b.size / n).map { k -> Blueprint.Frame(k / fps, IntArray(Blueprint.W * Blueprint.H) { i -> val at = k * n + i * 3; ((b[at].toInt() and 255) shl 16) or ((b[at + 1].toInt() and 255) shl 8) or (b[at + 2].toInt() and 255) }) } }
    private fun q(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

    @Test fun make() { val all = File(System.getenv("LIKE_DIR") ?: return); val en = EditorLabels()
        for (dir in all.listFiles()!!.filter { File(it, "ref.rgb").isFile }.sorted()) {
            val f = frames(File(dir, "ref.rgb"), Blueprint.FPS.toDouble()); val lesson = Blueprint.lesson(f)
            val screens = File(dir, "words.tsv").readLines().filter { it.count { c -> c == '\t' } >= 2 }.map { it.split('\t', limit = 3) }.groupBy { it[0].substringBefore('.').toInt() - 1.0 }.map { (t, l) -> TutorialSteps.Screen(t, l.map { (_, b, x) -> val (a, c, w, h) = b.split(' ').map(String::toDouble); TutorialSteps.Line(x, a, c, w, h) }) }
            // poora tutorial app ki screen ho to shuru me player me chala hua hissa
            val box = TutorialSteps.stage(screens)?.let { Blueprint.player(f, it.start, it.endInclusive) }; val opening = if (lesson.yes && lesson.made == null && box != null) Blueprint.opening(f, box) else null
            val made = lesson.made?.let { f.subList(it.first, it.last + 1) } ?: opening?.map { Blueprint.inside(f[it], box!!) }
            val steps = TutorialSteps.read(screens) { en.sameOption(it) }; val kind = Recipes.of(steps); val words = System.getenv("LIKE_WORDS")?.takeIf { it.isNotBlank() } ?: TutorialSteps.typed(screens)
            val long = made?.let { it.last().t - it.first().t }?.let { if (opening != null) it.coerceIn(4.0, 8.0) else it } ?: 5.0
            // raasta, chaudai, unchai, lambai (0 = photo), kahan se (-1 = khud chuno), frame ki file
            val pieces = File(dir, "media.tsv").readLines().filter { it.isNotBlank() }.map { l -> val p = l.split('\t'); val shape = p[1].toFloat() / p[2].toFloat(); val total = p[3].toDouble(); val from = p[4].toDouble()
                if (total <= 0) Collage.Piece(Clip(p[0], duration = 5.0, motion = "none"), shape) else {
                    val start = if (from >= 0) from else Casting.choose(listOf(Casting.Need(Blueprint.Shot(0.0, minOf(long, total), false, Blueprint.Move.STILL, Blueprint.Join.CUT, 120.0, .3))), listOf(Casting.Media(p[0], total, frames(File(p[5]), 1 / Casting.STEP))))[0].from
                    Collage.Piece(Clip(p[0], start = start, duration = total - start, motion = "none"), shape) } }
            // jaana-pehchana roop na ho to: bane hue hisse ke kataav par
            val shots = Blueprint.read(made ?: f.takeIf { !lesson.yes } ?: emptyList(), .3)
            val t = if (kind != null) Recipes.build(kind, pieces, words, long) else if (shots.isEmpty()) null else { val needs = shots.map { Casting.Need(it) }; val media = pieces.map { p -> Casting.Media(p.clip.source, if (Cutout.isPhoto(p.clip.source)) 0.0 else p.clip.start + p.clip.duration, frames(File(dir, "media").resolve(File(p.clip.source).name + ".rgb"), 1 / Casting.STEP)) }
                Casting.build(needs, Casting.choose(needs, media), Casting.onBeats(needs.map { it.shot.seconds }, emptyList(), 0.0), "9:16") }
            if (t != null) File(dir, "project").also { it.mkdirs() }.resolve("reel.json").writeText(t.toReel().toJson())
            File(dir, "report.json").writeText("{\"tutorial\": ${lesson.yes}, \"made\": [${(lesson.made ?: opening)?.let { "${it.first / 12.0}, ${it.last / 12.0}" }.orEmpty()}], \"kind\": ${q(kind?.name.orEmpty())}, \"words\": ${q(words)}, \"seconds\": ${t?.totalSeconds ?: 0.0}, \"steps\": [" +
                steps.joinToString(", ") { "{\"at\": ${it.at}, \"theirs\": ${q(it.theirs)}, \"ours\": ${q(it.ours)}, \"have\": ${q(it.have.name)}}" } + "]}")
        } }
}
