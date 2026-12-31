package org.droidhubworld.timeline

import androidx.compose.ui.geometry.Rect
import org.droidhubworld.timeline.desk.*
import org.droidhubworld.timeline.model.*
import kotlin.test.Test

/** Guide ka "Sound" hissa: `s-<naam>-before`, `s-<naam>` aur beech ki screens. */
internal class GuideSound : GuideBase() {
    private fun one(id: String, body: () -> Unit) { val only = System.getenv("GUIDE_ONLY")?.ifEmpty { null }?.split(','); if (only == null || id in only) runCatching(body).onFailure { println("GALTI $id ${it.message}") } }
    private fun stage(t: Timeline, scene: String = "temple", body: Desk.() -> Unit) = desk(t.copy(clips = t.clips.map { if (it.source == "temple.jpg") it.copy(source = "$scene.jpg") else it }), w = 390, h = 844, big = 2f, photo = pic("$scene.jpg")) {
        wait(300); place("Pinch the timeline to zoom in and out")?.let { click(it.right + 12f, it.center.y) }; wait(300); body() }
    private val film = Timeline(clips = listOf(Clip("a.mp4", duration = 6.0, motion = "none"), Clip("b.mp4", duration = 4.0, motion = "none")))
    private val song = film.copy(voices = listOf(Voice("bhajan.mp3", 0.0, 8.0, total = 60.0)), shelf = mapOf("bhajan.mp3" to "music"))
    private fun Desk.show(name: String): Rect { fun at(): Rect { return place(name, last = true) ?: place(name.replace(' ', '\n'), last = true)!! }; repeat(6) { val a = at(); if (a.center.x !in 60f..340f) wheel(200f, a.center.y, (a.center.x - 220f) / 10f) }; wait(300); return at().icon() }
    private fun Desk.pill(t: String, last: Boolean = true) = place(t, last)!!.grow(9f)
    private fun Desk.ruler(name: String) = place(name)!!.center.y.let { Rect(8f, it + 20f, 384f, it + 72f) }
    private fun Desk.slide(name: String, by: Float) { val y = place(name)!!.center.y + 56f; drag(195f, y, 195f - by, y); wait(500) }
    private fun Desk.pickSong() { place("bhajan", last = true)!!.center.let { click(it.x, it.y) }; wait(400) }
    private fun Desk.pickClip() { click(320f, mainY); wait(300) }
    private fun Desk.row(t: String) = place(t, last = true)!!.let { Rect(8f, it.top - 12f, 384f, it.bottom + 20f) }
    @Test fun sound() {
        if (System.getenv("GUIDE") == null) return
        one("music") { stage(film) { host.songs = listOf(org.droidhubworld.timeline.host.PhoneSong("1", "Om Jai Jagdish.mp3", 214.0), org.droidhubworld.timeline.host.PhoneSong("2", "Holi Dhun.mp3", 187.0), org.droidhubworld.timeline.host.PhoneSong("3", "Travel Beat.mp3", 96.0))
            shot("s-music-before", "tool" to show("Sound")); tool("Sound"); wait(900); shot("s-music", "tabs" to Rect(8f, place("Your music")!!.top - 8f, 384f, place("Your music")!!.bottom + 10f), "find" to row("Search"), "add" to word("Add  ＋", true)!!.grow(9f), "done" to done())
            tap("Sound effects"); wait(600); shot("s-sfx", "tabs" to pill("Sound effects"), "add" to word("Add  ＋", true)!!.grow(9f), "done" to done()); tap("From video"); wait(500); shot("s-from", "tabs" to pill("From video"), "pick" to names().first { "Choose a video" in it || "＋" in it && "Add" !in it }.let { word(it, true)!!.grow(12f) }) } }
        one("record") { stage(film) { shot("s-record-before", "tool" to show("Voiceover")); tool("Voiceover"); wait(800); shot("s-record", "start" to Rect(150f, place("Record")!!.top - 74f, 240f, place("Record")!!.top + 4f), "count" to pill("Countdown: 3s"), "script" to row("Script reader"), "mute" to row("Mute video while recording"), "done" to done()) } }
        one("volume") { stage(song) { pickSong(); shot("s-song", "tool" to show("Volume")); tool("Volume"); wait(700); shot("s-volume-before", "ruler" to ruler("Fade In")); val y = near("Fade In") + 56f; drag(195f, y, 330f, y); wait(500); shot("s-volume", "ruler" to Rect(8f, y - 36f, 384f, y + 16f), "mute" to row("Mute").let { Rect(8f, it.top, 110f, it.bottom - 6f) }, "done" to done())
            tap("Fade Out"); wait(400); shot("s-fade-before", "names" to place("Fade In")!!.let { Rect(it.left - 12f, it.top - 9f, it.right + 88f, it.bottom + 9f) }); drag(195f, y, 90f, y); wait(500); shot("s-fade", "names" to place("Fade In")!!.let { Rect(it.left - 12f, it.top - 9f, it.right + 88f, it.bottom + 9f) }, "ruler" to Rect(8f, y - 36f, 384f, y + 16f), "done" to done()) } }
        one("clean") { stage(film) { host.makes = true; pickClip(); shot("s-clean-before", "tool" to show("Audio cleanup")); tool("Audio cleanup"); wait(900); shot("s-clean", "amount" to place("Strength")!!.center.y.let { Rect(8f, it - 14f, 384f, it + 66f) }, "clarity" to pill("Voice clarity"), "isolate" to pill("Voice isolation"), "compare" to pill("Compare"), "done" to done()) } }
        one("voice") { stage(film) { host.makes = true; pickClip(); shot("s-voice-before", "tool" to show("Voice effects")); tool("Voice effects"); wait(700); click(place("Deep")!!.center.x, near("Deep") - 30f); wait(700); shot("s-voice", "one" to place("Deep")!!.let { Rect(it.center.x - 38f, it.top - 62f, it.center.x + 38f, it.bottom + 6f) }, "pitch" to pill("Pitch shift"), "done" to done()) } }
        one("extract") { stage(film) { host.keepsSound = true; pickClip(); shot("s-extract-before", "tool" to show("Extract audio")); tool("Extract audio"); wait(800); shot("s-extract", "mute" to row("Mute original").let { Rect(200f, it.top, it.right, it.bottom - 6f) }, "format" to place("Format")!!.let { Rect(8f, it.top - 12f, 300f, it.bottom + 12f) }, "save" to names().first { "Save to phone" in it }.let { word(it)!!.grow(10f) }, "done" to done()) } }
        one("beats") { stage(song) { shot("s-beats-before", "tool" to show("Beats")); tool("Beats"); wait(1200); shot("s-beats", "add" to pill("＋ Add beat"), "auto" to row("Auto-generate").let { Rect(it.center.x - 80f, it.top, it.center.x + 90f, it.bottom - 8f) }, "amount" to row("Light → Intense"), "sync" to pill("♪ Auto beat sync"), "done" to done()) } }
        one("duck") { stage(song.copy(voices = song.voices + Voice("voice-1.wav", 1.0, 3.0, total = 3.0))) { pickSong(); val n = names().last { "duck" in it.lowercase() }; shot("s-duck-before", "tool" to show(n)); tool(n); wait(800); shot("s-duck", "level" to Rect(8f, place("30%")!!.top - 12f, 384f, place("30%")!!.bottom + 12f), "apply" to row("Apply").let { Rect(8f, it.top, 384f, it.bottom - 6f) }, "done" to done()) } }
        one("speak") { stage(Timeline(clips = film.clips, words = listOf(TextBlock(TextItem("Jai Mata Di", "#FFFFFF", "none", 135, look = TextLook(x = .5, y = .3).write()), 0.0, 4.0)))) { host.talkers = listOf(org.droidhubworld.timeline.host.Speaker("hi-1", "hi"), org.droidhubworld.timeline.host.Speaker("hi-2", "hi"), org.droidhubworld.timeline.host.Speaker("en-1", "en"))
            place("Jai Mata Di", last = true)!!.center.let { click(it.x, it.y) }; wait(500); shot("s-speak-before", "tool" to show("Text to audio")); tool("Text to audio"); wait(900); val v = names().first { it.endsWith(" 1") }; shot("s-speak", "voices" to Rect(8f, place(v)!!.top - 12f, 384f, place(v)!!.bottom + 12f), "ruler" to ruler(v), "listen" to pill("▶  Listen"), "done" to done()) } }
        write("sound")
    }
}
