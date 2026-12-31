package org.droidhubworld.timeline.phone

import org.droidhubworld.timeline.debug.EditorLog
import org.droidhubworld.timeline.desk.*
import org.droidhubworld.timeline.model.*
import org.droidhubworld.timeline.ui.mobile.TestDesk
import kotlin.test.*

/** Maalik ke khate me REC: test ki suchi, bolta card, wahi dobara, nateeja aur log. */
internal class PhoneTestCardTest {
    private fun t(s: String) = Told("$s hi", s)
    private val list = listOf(EditorTest("tl-split", t("Timeline"), t("Split"), t("Clip → ✂"), listOf(t("Tap a **clip**."), t("Tap ✂.")), t("The clip splits.")), EditorTest("tl-speed", t("Timeline"), t("Speed"), t("Speed"), listOf(t("Tap Speed.")), t("It is faster."), "ok"),
        EditorTest("snd-music", t("Sound"), t("Add music"), t("Sound"), listOf(t("Tap Sound.")), t("It plays."), "bad"))
    private val film = Timeline(clips = listOf(Clip("a.mp4", duration = 3.0, motion = "none")))
    private val files = mutableListOf<String>()
    @BeforeTest fun on() { EditorLog.available = true; EditorLog.writer = { text, _ -> files += text; "/log.txt" }; TestDesk.pick(null); TestDesk.fresh.clear() }
    @AfterTest fun off() { EditorLog.available = false; EditorLog.writer = null; TestDesk.pick(null); TestDesk.open = false; TestDesk.fresh.clear() }

    @Test fun listSpeakRepeatResult() = desk(film, w = 390, h = 844) {
        host.trials = list; wait(300); tap("REC"); wait(400)
        assertFalse(EditorLog.recording); assertTrue(listOf("Which test?", "Split", "To do 1").all { it in names() } && "Add music" !in names(), names().toString())
        tap("All 3"); assertTrue("Add music" in names()); tap("To do 1"); assertFalse("Add music" in names())
        tap("Split", last = true); wait(600); assertTrue(EditorLog.recording); assertEquals(listOf("Split. Where it is: Clip, then split button. Step 1: Tap a clip."), host.spoken)
        assertTrue("Split · 1/3" in names() && "Tap a clip." in names(), names().toString())
        tap("Hear again"); wait(400); assertEquals(2, host.spoken.size); assertEquals(host.spoken[0], host.spoken[1])   // wahi baat dobara
        host.talkMs = 5000; press("Next step"); wait(300); assertEquals("Step 2: Tap split button.", host.spoken.last()); tap("Stop"); wait(300); assertEquals(1, host.hushed); assertTrue("Hear again" in names()); host.talkMs = 50
        press("Next step"); wait(300); assertEquals("You should see: The clip splits.", host.spoken.last()); press("Previous step"); wait(300); assertEquals("Step 2: Tap split button.", host.spoken.last())
        press("Make small"); wait(200); assertFalse("Hear again" in names()); val before = host.spoken.size; tap("Split · 2/3"); wait(300); assertTrue("Hear again" in names()); assertTrue(host.spoken.size <= before + 1)
        tap("✓  Works"); wait(500); assertEquals(listOf("tl-split ok"), host.marked); assertFalse(EditorLog.recording); assertEquals(1, files.size); assertTrue("tl-split: result ok" in files[0] && "step 2" in files[0])
        assertTrue("Which test?" in names()); tap("Cancel"); wait(200); assertFalse("Which test?" in names()); assertNull(TestDesk.now)
    }

    @Test fun brokenKeepsRecordingAndOffline() = desk(film, w = 390, h = 844) {
        host.trials = list; wait(300); tap("REC"); wait(400); tap("Split", last = true); wait(400)
        host.online = false; tap("✕  Broken"); wait(300); assertTrue(host.marked.isEmpty()); assertTrue(host.said.any { "not sent" in it }); assertTrue(EditorLog.recording)
        host.online = true; tap("✕  Broken"); wait(300); assertEquals(listOf("tl-split bad"), host.marked); assertTrue(EditorLog.recording)   // kya hua, bolne ka mauka
        host.voiceOk = false; press("Next step"); wait(400); assertTrue(host.said.any { "did not play" in it })
        EditorLog.stop(film); wait(200); TestDesk.pick(null)
        host.online = false; tap("REC"); wait(400); assertTrue("The tests did not open." in names(), names().toString() + EditorLog.recording); host.online = true; tap("Try again"); wait(400); assertTrue("No tests here." in names()); tap("All 3"); assertTrue("Split" in names())
        tap("Record without a test"); wait(300); assertTrue(EditorLog.recording); assertNull(TestDesk.now); EditorLog.stop(film)
    }

    @Test fun othersSeeNoList() = desk(film, w = 390, h = 844) { wait(300); tap("REC"); wait(300); assertTrue(EditorLog.recording); assertFalse("Which test?" in names()); EditorLog.stop(film) }

    /** Bolne wale shabd: koi nishaan na bache. */
    @Test fun spokenWords() {
        assertEquals("9 बाय 16 चुनें, फिर प्लस।", Spoken.plain("**9:16** चुनें, फिर **＋**।", true)); assertEquals("undo button redo button work; 50 percent or 100 percent", Spoken.plain("**↶ ↷** work; 50% / 100%", false))
    }
}
