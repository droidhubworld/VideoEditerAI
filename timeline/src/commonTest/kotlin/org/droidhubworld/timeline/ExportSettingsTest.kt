package org.droidhubworld.timeline

import org.droidhubworld.timeline.model.ExportSettings
import kotlin.test.Test
import kotlin.test.assertEquals

class ExportSettingsTest {
    @Test fun emptyMeansDefaults() = assertEquals(ExportSettings(), ExportSettings.parse(""))

    @Test fun roundTripKeepsRatioWithoutColonClash() {
        val s = ExportSettings(2160, 24, 35, "h265", "4:5", false)
        assertEquals("2160:24:35:h265:4_5:0", s.encode())
        assertEquals(s, ExportSettings.parse(s.encode()))
    }

    @Test fun sizeFollowsRatioAndShortSide() {
        assertEquals(1080 to 1920, ExportSettings(1080).size("9:16"))
        assertEquals(1920 to 1080, ExportSettings(1080).size("16:9"))
        assertEquals(1080 to 1080, ExportSettings(1080, ratio = "1:1").size("9:16"))
        assertEquals(1080 to 1350, ExportSettings(1080, ratio = "4:5").size("16:9"))
        assertEquals(2160 to 3840, ExportSettings(2160).size("9:16"))
        assertEquals(720 to 1280, ExportSettings(720).size("9:16"))
    }

    @Test fun badTextFallsBack() {
        val s = ExportSettings.parse("junk:::x:7")
        assertEquals(1080, s.height); assertEquals(30, s.fps); assertEquals("h264", s.codec)
    }

    @Test fun estimateIsBitrateTimesSeconds() {
        assertEquals(10.16, ExportSettings(bitrate = 8).megabytes(10.0), 0.1)   // 8 Mbps * 10 s ~ 10 MB + aawaz
    }

    @Test fun recommendedBitrateRisesWithResolution() {
        assertEquals(listOf(2, 5, 8, 35, 100), ExportSettings.HEIGHTS.map { ExportSettings.recommended(it) })
    }
}
