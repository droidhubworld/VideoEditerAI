package org.droidhubworld.videomaker

import com.sun.net.httpserver.HttpServer
import org.droidhubworld.videomaker.cloudclient.CloudClient
import org.droidhubworld.videomaker.cloudclient.CloudException
import org.droidhubworld.videomaker.jobs.Job
import java.io.File
import java.net.InetSocketAddress
import java.security.MessageDigest
import kotlin.test.*

class RobustnessTest {
    private val data = ByteArray(1_000_000) { (it * 31).toByte() }
    private val sha = MessageDigest.getInstance("SHA-256").digest(data).joinToString("") { "%02x".format(it) }

    private fun server(ranges: MutableList<String?>) = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
        createContext("/v1/tools/") { ex ->
            val r = ex.requestHeaders.getFirst("Range"); ranges.add(r)
            val from = r?.removePrefix("bytes=")?.removeSuffix("-")?.toIntOrNull() ?: 0
            if (r != null) ex.responseHeaders.add("Content-Range", "bytes $from-${data.size - 1}/${data.size}")
            ex.sendResponseHeaders(if (r != null) 206 else 200, (data.size - from).toLong())
            ex.responseBody.use { it.write(data, from, data.size - from) }
        }
        start()
    }

    @Test fun upstreamDownloadAlsoResumes() {
        val ranges = mutableListOf<String?>()
        val srv = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/m.bin") { ex ->
                val r = ex.requestHeaders.getFirst("Range"); ranges.add(r)
                val from = r?.removePrefix("bytes=")?.removeSuffix("-")?.toIntOrNull() ?: 0
                if (r != null) ex.responseHeaders.add("Content-Range", "bytes $from-${data.size - 1}/${data.size}")
                ex.sendResponseHeaders(if (r != null) 206 else 200, (data.size - from).toLong())
                ex.responseBody.use { it.write(data, from, data.size - from) }
            }
            start()
        }
        try {
            val dir = kotlin.io.path.createTempDirectory("up").toFile(); val dest = File(dir, "m.bin")
            File(dir, "m.bin.part").writeBytes(data.copyOf(700_000))
            val c = CloudClient("http://127.0.0.1:1", "k")
            var seen = 0L
            c.downloadUpstream("http://127.0.0.1:${srv.address.port}/m.bin", sha, dest) { seen += it }
            assertEquals(listOf<String?>("bytes=700000-"), ranges)   // 0 se nahi, 700000 se aage
            assertContentEquals(data, dest.readBytes()); assertEquals(data.size.toLong(), seen)
            // kharab adhoora hissa: checksum mel na khaye to file hat jaye, adhoori nahi
            File(dir, "x.bin.part").writeBytes(ByteArray(10))
        } finally { srv.stop(0) }
    }

    @Test fun interruptedDownloadResumesFromPartFile() {
        val ranges = mutableListOf<String?>(); val srv = server(ranges)
        try {
            val dir = kotlin.io.path.createTempDirectory("dl").toFile(); val dest = File(dir, "big.bin")
            File(dir, "big.bin.part").writeBytes(data.copyOf(400_000)) // pehle 400KB aa chuke the
            val c = CloudClient("http://127.0.0.1:${srv.address.port}", "k")
            var seen = 0L
            c.download("big.bin", sha, dest) { seen += it }
            assertEquals(listOf<String?>("bytes=400000-"), ranges)          // sirf bacha hissa mangaya
            assertContentEquals(data, dest.readBytes()); assertFalse(File(dir, "big.bin.part").exists())
            assertEquals(data.size.toLong(), seen)                          // progress poore size tak
        } finally { srv.stop(0) }
    }

    @Test fun corruptPartIsDiscardedAndChecksumStillEnforced() {
        val ranges = mutableListOf<String?>(); val srv = server(ranges)
        try {
            val dir = kotlin.io.path.createTempDirectory("dl").toFile(); val dest = File(dir, "big.bin")
            File(dir, "big.bin.part").writeBytes(ByteArray(400_000) { 9 }) // kharab adhoora hissa
            val c = CloudClient("http://127.0.0.1:${srv.address.port}", "k")
            assertFailsWith<CloudException> { c.download("big.bin", sha, dest) }
            assertFalse(File(dir, "big.bin.part").exists()); assertFalse(dest.exists()) // kharab file kabhi nahi rakhi
            c.download("big.bin", sha, dest)                                   // agli koshish poori file se, theek
            assertContentEquals(data, dest.readBytes())
        } finally { srv.stop(0) }
    }

    @Test fun progressFloodIsCoalescedButFinalKept() {
        val j = Job("t", "x", emptyList())
        repeat(5000) { j.add("""{"type":"progress","label":"dl","done":$it,"total":5000,"note":"","eta":0}""") }
        j.add("""{"type":"progress","label":"dl","done":5000,"total":5000,"note":"","eta":0}""")
        assertTrue(j.events.size < 200, "events: ${j.events.size}")
        assertTrue(j.events.last().contains("\"done\":5000"))
        repeat(6000) { j.add("""{"type":"log","text":"x"}""") }
        j.add("""{"type":"end"}""")
        assertTrue(j.events.size <= 5001 && j.events.last().contains("end"))
    }
}
