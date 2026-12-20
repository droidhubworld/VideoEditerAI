package com.jugnuclip.app.share

import com.jugnuclip.app.storage.AppPaths
import kotlinx.coroutines.runBlocking
import java.io.File
import kotlin.test.*

class ModelShareTest {
    private fun home() = kotlin.io.path.createTempDirectory("share").toFile()

    @Test fun modelsTravelBetweenTwoPhonesWithRightCodeOnly() { runBlocking {
        val a = AppPaths(home()); val b = AppPaths(home())
        File(a.models, "whisper").mkdirs()
        val bytes = ByteArray(700_000) { (it % 251).toByte() }
        File(a.models, "whisper/x.bin").writeBytes(bytes); File(a.models, "whisper/x.bin.ok").writeText("ok")
        File(a.models, "whisper/half.bin.part").writeBytes(ByteArray(10))          // adhuri: nahi jaati
        File(a.models, "clip").mkdirs(); File(a.models, "clip/no-marker.onnx").writeBytes(ByteArray(10)) // nishaan nahi: nahi jaati
        val files = shareableModels(a, hash = true)
        assertEquals(listOf("whisper/x.bin"), files.map { it.rel })
        val s = ShareServer(a, files, "123456").also { it.start() }
        try {
            val addr = "127.0.0.1:${s.port}"
            assertIs<ReceiveResult.Failed>(ShareClient(b).receive(addr, "000000") { _, _, _ -> })
            var last = 0L
            val ok = ShareClient(b).receive(addr, "123456") { d, _, _ -> last = d }
            assertIs<ReceiveResult.Done>(ok); assertEquals(bytes.size.toLong(), last)
            assertContentEquals(bytes, File(b.models, "whisper/x.bin").readBytes())
            assertTrue(File(b.models, "whisper/x.bin.ok").isFile)
            assertFalse(File(b.models, "clip/no-marker.onnx").exists())
        } finally { s.stop() }
    } }

    @Test fun badCodeFiveTimesLocksServer() { runBlocking {
        val a = AppPaths(home()); File(a.models, "w").mkdirs(); File(a.models, "w/x").writeBytes(ByteArray(5)); File(a.models, "w/x.ok").writeText("ok")
        val s = ShareServer(a, shareableModels(a, true), "111111").also { it.start() }
        try {
            repeat(5) { ShareClient(AppPaths(home())).receive("127.0.0.1:${s.port}", "999999") { _, _, _ -> } }
            assertIs<ReceiveResult.Failed>(ShareClient(AppPaths(home())).receive("127.0.0.1:${s.port}", "111111") { _, _, _ -> })
        } finally { s.stop() }
    } }
}
