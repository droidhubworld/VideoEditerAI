package com.jugnuclip.app.cloud

import com.jugnuclip.app.engine.Engine
import com.jugnuclip.app.engine.EngineException
import com.jugnuclip.app.engine.HttpEngine
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import org.droidhubworld.timeline.model.Follow
import org.droidhubworld.timeline.model.Clip
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import kotlin.test.*

/** Project cloud par jaakar doosre folder me poora wapas aata hai. */
class CloudProjectsTest {
    private val root = Files.createTempDirectory("cloudp").toFile()
    @AfterTest fun saaf() { root.deleteRecursively() }
    private fun file(path: String, size: Int, seed: Int) = File(root, path).apply { parentFile.mkdirs(); writeBytes(ByteArray(size) { (it * 31 + seed).toByte() }) }

    /** Cloud ki nakal: tukde aur project yaad me. */
    private inner class Fake : Engine by HttpEngine("http://127.0.0.1:1", null) {
        val parts = mutableMapOf<String, ByteArray>(); val docs = mutableMapOf<String, JsonObject>(); var sent = 0; var failAfter = Int.MAX_VALUE
        override suspend fun writeText(path: String, content: String) { File(path).writeText(content) }
        override suspend fun cloudProjects(method: String, path: String, body: ByteArray?): ByteArray {
            fun doc() = Json.parseToJsonElement(body!!.decodeToString()).jsonObject
            return when {
                path == "/missing" -> buildJsonObject { putJsonArray("missing") { doc()["parts"]!!.jsonObject.keys.filter { it !in parts }.forEach { add(it) } } }.toString().toByteArray()
                method == "PUT" && path.startsWith("/parts/") -> { if (sent >= failAfter) throw EngineException("offline", "offline"); sent++
                    val sha = path.removePrefix("/parts/"); assertEquals(sha, MessageDigest.getInstance("SHA-256").digest(body!!).joinToString("") { "%02x".format(it) }); parts[sha] = body; ByteArray(0) }
                path.startsWith("/parts/") -> parts[path.removePrefix("/parts/")]!!
                method == "GET" -> docs[path.drop(1)]!!.toString().toByteArray()
                else -> { val id = if (method == "POST") "p${docs.size + 1}" else path.drop(1)
                    val old = docs[id]?.get("rev")?.jsonPrimitive?.long ?: 0L; val base = doc()["base"]?.jsonPrimitive?.longOrNull
                    if (base != null && base != old) throw EngineException("changed", "changed")
                    docs[id] = JsonObject(doc() + ("rev" to JsonPrimitive(old + 1))); """{"id":"$id","rev":${old + 1}}""".toByteArray() }
            }
        }
    }

    private fun project(): File {
        val a = file("bahar/raam.mp4", 9_000_000, 1); val b = file("dusra/raam.mp4", 3000, 2); val music = file("gaane/dhol.mp3", 5000, 3); val back = file("bahar/peechha.jpg", 700, 4); file("p/input/raw/andar.mp4", 1000, 5)
        val inner = file("p/compound/k1/final.mp4", 2000, 6); File(inner.parentFile, "reel.json").writeText("""{"raw":"","scenes":[{"video":"${b.path}"}]}""")
        File(root, "p/reel.json").writeText(buildJsonObject {
            put("format", "9:16"); put("raw", File(root, "p/input/raw").path); put("music", music.path); put("canvas", "img:${back.path}|1,20,100"); put("topic", "@project/ dekho")
            putJsonObject("names") { put(a.path, "Puja") }
            putJsonArray("scenes") {
                addJsonObject { put("video", a.path); put("follow", "raam.mp4|0.0,0.5,0.4"); put("remade", "steady|0.0|0.0|${b.path}||\nreverse|1.0|0.0|${a.path}||"); putJsonArray("lines") { addJsonObject { put("text", "a.mp4") } } }
                addJsonObject { put("video", "andar.mp4") }
                addJsonObject { put("video", inner.path) }
                addJsonObject { put("video", "/nahi/hai.mp4") }
            }
        }.toString())
        return File(root, "p")
    }
    private fun same(a: File, path: String) = assertContentEquals(a.readBytes(), File(path).readBytes(), path)
    private fun JsonElement.at(vararg k: Any): JsonElement = k.fold(this) { e, x -> if (x is Int) e.jsonArray[x] else e.jsonObject[x as String]!! }
    private val JsonElement.s get() = jsonPrimitive.content

    @Test fun roundTrip() = runBlocking {
        val p = project(); val e = Fake(); val cloud = CloudProjects(e); val seen = mutableListOf<Int>()
        val saved = cloud.save("Diwali", p.path, null) { seen += it }
        assertEquals("p1" to 1L, saved); assertTrue(seen.zipWithNext().all { (x, y) -> x <= y } && seen.last() >= 95, "$seen")
        assertFalse(root.path in e.docs["p1"].toString().replace("/nahi/hai.mp4", ""), "is computer ka pata cloud par nahi jata")
        val to = File(root, "naya").apply { mkdirs() }
        assertEquals(saved, cloud.open("p1", to.path) {})
        val r = Json.parseToJsonElement(File(to, "reel.json").readText())
        val video = r.at("scenes", 0, "video").s
        assertTrue(video.startsWith(to.path)); same(File(root, "bahar/raam.mp4"), video); same(File(root, "gaane/dhol.mp3"), r.at("music").s); same(File(p, "input/raw/andar.mp4"), r.at("scenes", 1, "video").s)
        val old = r.at("scenes", 0, "remade").s.lines(); same(File(root, "dusra/raam.mp4"), old[0].split('|')[3]); assertEquals(video, old[1].split('|')[3])
        same(File(root, "bahar/peechha.jpg"), r.at("canvas").s.removePrefix("img:").substringBefore('|')); assertTrue(r.at("canvas").s.endsWith("|1,20,100"))
        assertEquals("Puja", r.at("names").jsonObject[video]!!.s)
        assertEquals("a.mp4", r.at("scenes", 0, "lines", 0, "text").s); assertEquals("/nahi/hai.mp4", r.at("scenes", 3, "video").s)
        assertEquals(1, Follow.of(Clip(source = video, follow = r.at("scenes", 0, "follow").s)).size, "chehre ka raasta bhi chalta hai")
        val inner = File(r.at("scenes", 2, "video").s); same(File(p, "compound/k1/final.mp4"), inner.path)
        same(File(root, "dusra/raam.mp4"), Json.parseToJsonElement(File(inner.parentFile, "reel.json").readText()).at("scenes", 0, "video").s)
    }

    @Test fun onlyNewPartsGoAndBrokenUploadContinues() = runBlocking {
        val p = project(); val e = Fake(); val cloud = CloudProjects(e)
        e.failAfter = 2; assertEquals("offline", assertFailsWith<EngineException> { cloud.save("D", p.path, null) {} }.code)
        e.failAfter = Int.MAX_VALUE; val seen = cloud.save("D", p.path, null) {}; val first = e.sent
        assertEquals(e.parts.size, first, "koi tukda do baar nahi gaya")
        val again = cloud.save("D", p.path, seen) {}; assertEquals(first, e.sent); assertEquals(2, again.second)
        assertEquals("changed", assertFailsWith<EngineException> { cloud.save("D", p.path, seen) {} }.code)
        assertEquals(3, cloud.save("D", p.path, seen, force = true) {}.second)
    }

    @Test fun nameThatIsTaken() {
        assertEquals("Diwali", com.jugnuclip.app.ui.screens.freeName("Diwali", listOf("Holi")))
        assertEquals("Diwali (3)", com.jugnuclip.app.ui.screens.freeName("Diwali", listOf("diwali", "Diwali (2)")))
    }

    @Test fun badNamesStayInside() {
        for (bad in listOf("../x", "input/raw/../../x", "/etc/passwd", "input/raw", "reel.json", "input/raw/a:b", "compound/../x")) assertFailsWith<EngineException>(bad) { CloudPack.safe(bad) }
        assertEquals("input/raw/2/a.mp4", CloudPack.safe("input/raw/2/a.mp4"))
    }

    @Test fun brokenDownloadLeavesNothing() = runBlocking {
        val e = Fake(); val cloud = CloudProjects(e); cloud.save("D", project().path, null) {}
        e.parts.keys.toList().last().let { e.parts[it] = ByteArray(3) }
        val to = File(root, "naya").apply { mkdirs() }
        assertFailsWith<EngineException> { cloud.open("p1", to.path) {} }
        assertEquals(emptyList(), to.walk().filter { it.isFile }.toList())
    }
}
