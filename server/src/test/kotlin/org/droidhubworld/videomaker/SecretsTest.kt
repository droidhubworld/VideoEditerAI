package org.droidhubworld.videomaker

import org.droidhubworld.videomaker.config.*
import java.io.File
import kotlin.test.*

class SecretsTest {
    @Test fun fileStoreKeepsSecretPrivate() {
        val f = File.createTempFile("sec", ".txt"); val s = FileSecrets(f)
        s.set("apiKey", "vm_abc-123"); assertEquals("vm_abc-123", s.get("apiKey"))
        assertEquals("rw-------", java.nio.file.attribute.PosixFilePermissions.toString(java.nio.file.Files.getPosixFilePermissions(f.toPath())))
        s.set("apiKey", null); assertNull(s.get("apiKey"))
    }

    @Test fun apiKeyLivesOutsideConfigJson() {
        AppSettings.apply(kotlinx.serialization.json.Json.parseToJsonElement("""{"apiKey":"vm_secret_value"}""") as kotlinx.serialization.json.JsonObject)
        assertEquals("vm_secret_value", AppSettings.apiKey)
        assertFalse(File(Config.appHome, "config.json").readText().contains("vm_secret_value"))
        AppSettings.apply(kotlinx.serialization.json.Json.parseToJsonElement("""{"apiKey":""}""") as kotlinx.serialization.json.JsonObject)
    }

    @Test fun legacyKeyInConfigIsMovedOut() {
        File(Config.appHome, "config.json").also { it.parentFile.mkdirs() }.writeText("""{"apiKey":"vm_old_plain"}""")
        assertEquals("vm_old_plain", AppSettings.apiKey)                       // padhte hi Keychain/store me chali gayi
        assertFalse(File(Config.appHome, "config.json").readText().contains("vm_old_plain"))
        AppSettings.apply(kotlinx.serialization.json.Json.parseToJsonElement("""{"apiKey":""}""") as kotlinx.serialization.json.JsonObject)
    }

    /** Asli macOS Keychain par: TEST_KEYCHAIN=1 ho tabhi (alag naam "VideoMaker-test" se, baad me hata diya jata hai). */
    @Test fun realMacKeychainRoundTrip() {
        org.junit.Assume.assumeTrue(System.getenv("TEST_KEYCHAIN") == "1")
        val k = MacKeychain("VideoMaker-test")
        k.set("probe", "vm_probe_123"); assertEquals("vm_probe_123", k.get("probe"))
        assertFailsWith<IllegalArgumentException> { k.set("probe", "bad\"; rm -rf /") }   // injection roka
        k.set("probe", null); assertNull(k.get("probe"))
    }
}
