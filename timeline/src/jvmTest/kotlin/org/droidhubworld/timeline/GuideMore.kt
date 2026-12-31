package org.droidhubworld.timeline

import androidx.compose.ui.geometry.Rect
import org.droidhubworld.timeline.desk.*
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Editor test ke wo options jo guide me nahi hain: `q-<naam>` screens. */
internal class GuideMore : GuideBase() {
    private fun one(id: String, body: () -> Unit) { val only = System.getenv("GUIDE_ONLY")?.ifEmpty { null }?.split(','); if (only == null || id in only) runCatching(body).onFailure { println("GALTI $id ${it.message}") } }
    private fun stage(t: Timeline, body: Desk.() -> Unit) = desk(t, w = 390, h = 844, big = 2f, photo = pic("temple.jpg"), setup = { photos["b.mp4"] = pic("visit.jpg", "friend.jpg"); photos["friend.jpg"] = pic("visit.jpg", "friend.jpg"); makes = true }) {
        wait(300); place("Pinch the timeline to zoom in and out")?.let { click(it.right + 12f, it.center.y) }; wait(300); body() }
    private fun Desk.say(n: String) { shot("q-$n"); println("NAAM $n: " + names().joinToString(" | ").takeLast(560)) }
    private val film = Timeline(clips = listOf(Clip("a.mp4", duration = 3.0, motion = "none"), Clip("b.mp4", duration = 3.0, motion = "none")))
    @Test fun more() {
        if (System.getenv("GUIDE") == null) return
        one("main") { for ((t, n) in listOf("Sticker" to "sticker", "Draw" to "draw", "Captions" to "captions", "Tracks" to "tracks", "More tools" to "more")) one("m$n") { stage(film) { tool(t); wait(900); say(n); if (n == "more") for (x in listOf("Curves", "Color wheels", "Markers", "Scene cuts", "Audio mixer", "Edit by text", "Compound clip", "Multi-cam")) runCatching { near(x); tap(x); wait(500); say("more-" + x.lowercase().replace(' ', '-')) } } } }
        one("menu") { stage(film) { click(359f, 30f); wait(700); say("menu") } }
        one("cover") { stage(film) { tap("Cover"); wait(900); say("cover") } }
        one("export") { stage(film) { tap("Export"); wait(900); say("export") } }
        one("add") { stage(film) { host.fromPhone = emptyList(); tap("Add", last = true); wait(700); say("add") } }
        one("clip") { for ((t, n) in listOf("Mask" to "clip-mask", "Opacity" to "clip-opacity", "Remove background" to "clip-cutout", "Titles" to "titles", "Motion blur" to "motionblur", "Stabilize" to "steady", "Reframe" to "reframe", "Video scopes" to "scopes")) one("c$n") { stage(film) { click(320f, mainY); wait(300); tool(t); wait(900); say(n) } } }
        one("sticker") { stage(film.copy(overlays = listOf(Overlay(Stickers.PREFIX + Stickers.all.first().id, 0.0, 3.0, x = .5, y = .4, width = .3)))) { click(195f, 170f); wait(500); say("sticker-tools") } }
        write("more")
    }
}
