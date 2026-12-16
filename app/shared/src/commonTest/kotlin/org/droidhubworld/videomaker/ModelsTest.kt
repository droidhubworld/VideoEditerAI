package org.droidhubworld.videomaker

import org.droidhubworld.videomaker.i18n.*
import org.droidhubworld.videomaker.model.*
import kotlin.test.*

class ModelsTest {
    @Test fun parsesEvents() {
        assertEquals(EngineEvent.Step(2, 5, "x"), EngineEvent.parse("""{"type":"step","step":2,"of":5,"text":"x"}"""))
        val p = EngineEvent.parse("""{"type":"progress","label":"scenes","done":8,"total":16,"note":"","eta":41}""") as EngineEvent.Progress
        assertEquals(0.5f, p.fraction); assertEquals(41, p.etaSeconds)
        assertEquals(EngineEvent.End, EngineEvent.parse("""{"type":"end"}"""))
        assertEquals(EngineEvent.Log("raw line"), EngineEvent.parse("raw line"))
        assertNull(EngineEvent.parse("  "))
    }

    @Test fun parsesDoctor() {
        val l = CheckResult.parseList("""[{"group":"Video","name":"ffmpeg","ok":false,"detail":"","fix":"brew install ffmpeg","need":"zaroori"},
            {"group":"Models","name":"CLIP","ok":false,"detail":"","fix":"","need":"optional"}]""")
        assertEquals(2, l.size); assertFalse(l.allRequiredOk())
        assertTrue(l.drop(1).allRequiredOk())
    }

    @Test fun reelRoundTripKeepsUnknownFieldsAndHindi() {
        val src = """{"topic":"मंदिर","format":"16:9","raw":"","music":null,"scenes":[{"video":"a.mp4","start":1,"speed":0.6,"motion":"in","duration":4,"search":"खोज","bg_hint":"h","lines":[{"text":"माँ मुंडेश्वरी","size":150,"color":"gold","anim":"zin","rule":true}]}]}"""
        val r = Reel.parse(src)
        assertEquals("16:9", r.format); assertNull(r.raw); assertEquals(4.0, r.totalSeconds)
        val back = Reel.parse(r.toJson())
        assertEquals(r, back)
        assertTrue(r.toJson().contains("मंदिर")); assertTrue(r.toJson().contains("bg_hint")); assertTrue(r.toJson().contains("rule"))
        assertEquals("माँ मुंडेश्वरी", back.scenes[0].lines[0].text)
    }

    @Test fun englishHasNoHindiText() {
        val hindi = Regex("[\u0900-\u097F]")
        listOf(StringsEn.job.toString(), StringsEn.ac.toString()).forEach { assertEquals(null, hindi.find(it)?.value, it) }
        assertEquals("▶ Resume", StringsEn.job.resume); assertEquals("▶ फिर चलाओ", StringsHi.job.resume)
    }

    @Test fun bothLanguages() {
        assertEquals("होम", stringsFor(Lang.HI).navHome); assertEquals("Home", stringsFor(Lang.EN).navHome)
        assertEquals("Start करो", stringsFor(Lang.HINGLISH).start); assertEquals(Lang.HINGLISH, Lang.fromTag("hinglish"))
        assertEquals("चरण 2 / 5", StringsHi.stepOf(2, 5)); assertEquals("Step 2 of 5", StringsEn.stepOf(2, 5))
        assertEquals(Lang.EN, Lang.fromTag("en-IN")); assertEquals(Lang.HI, Lang.fromTag("hi_IN")); assertEquals(Lang.EN, Lang.fromTag(null))
    }
}
