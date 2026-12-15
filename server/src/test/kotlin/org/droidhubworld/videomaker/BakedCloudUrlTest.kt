package org.droidhubworld.videomaker

import kotlinx.serialization.json.*
import org.droidhubworld.videomaker.config.AppSettings
import kotlin.test.*

class BakedCloudUrlTest {
    @AfterTest fun reset() { AppSettings.bakedOverride = null }

    @Test fun bakedUrlWinsAndUserCannotChangeIt() {
        AppSettings.bakedOverride = "https://cloud.example.com/"
        assertTrue(AppSettings.cloudUrlFixed)
        assertEquals("https://cloud.example.com", AppSettings.cloudUrl)
        AppSettings.apply(buildJsonObject { put("cloudUrl", "https://evil.example") })   // chupchap nazarandaz
        assertEquals("https://cloud.example.com", AppSettings.cloudUrl)
        assertEquals(true, AppSettings.toJson()["cloudUrlFixed"]!!.jsonPrimitive.boolean)
    }

    @Test fun withoutBakedUrlUserSetsIt() {
        AppSettings.bakedOverride = ""
        assertFalse(AppSettings.cloudUrlFixed)
        AppSettings.apply(buildJsonObject { put("cloudUrl", "https://mine.example.com") })
        assertEquals("https://mine.example.com", AppSettings.cloudUrl)
        assertEquals(false, AppSettings.toJson()["cloudUrlFixed"]!!.jsonPrimitive.boolean)
    }
}
