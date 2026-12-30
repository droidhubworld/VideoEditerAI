package com.jugnuclip.app.storage

import kotlinx.coroutines.runBlocking
import org.droidhubworld.timeline.model.Molds
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.*

class TemplateStoreTest {
    private val home = createTempDirectory("tpl").toFile(); private val paths = AppPaths(home); private val store = TemplateStore(paths)
    private fun File.put(name: String, text: String = name) = File(this, name).apply { parentFile.mkdirs(); writeText(text) }
    @AfterTest fun clean() { home.deleteRecursively() }

    @Test fun roundTrip() = runBlocking {
        val p = File(paths.projects, "old"); val logo = p.put("input/raw/logo.png"); p.put("input/raw/big.mp4"); val song = p.put("input/music/s.mp3"); p.put("input/raw/.cutout8/logo.png@c12345678/00000.png")
        val draw = p.put("input/draw/draw-1.png"); p.put("input/draw/draw-1.txt")
        val reel = """{"a":"slot:0.mp4","b":"${logo.path}","m":"${song.path}","d":"${draw.path}"}"""
        assertTrue(store.save(p, "Mera", reel, 6.0, listOf(Molds.Slot(File(p, "input/raw/big.mp4").path, 3.0, .56, true))) { "jpg".toByteArray() }); assertTrue(store.save(p, "mera", reel, 6.0, emptyList()) { ByteArray(0) })
        val list = store.list(); assertEquals(setOf("Mera", "mera (2)"), list.map { it.name }.toSet()); val t = list.first { it.name == "Mera" }
        assertEquals(listOf(Molds.Slot("slot:0.mp4", 3.0, .56, true)), t.slots); assertEquals("jpg", File(t.pictures[0]).readText())
        p.deleteRecursively()   // asli project hata diya
        val n = File(paths.projects, "new").apply { mkdirs() }; val out = store.use(t.id, n)!!
        assertFalse("/old/" in out); for (f in listOf("input/raw/logo.png", "input/music/s.mp3", "input/draw/draw-1.png", "input/draw/draw-1.txt", "input/raw/.cutout8/logo.png@c12345678/00000.png")) assertTrue(File(n, f).isFile, f)
        assertTrue(File(n, "input/raw/logo.png").path in out); assertFalse(File(n, "input/raw/big.mp4").exists(), "badalne wali badi file template me nahi")
        store.delete(t.id); assertEquals(1, store.list().size); assertNull(store.use(t.id, n)); assertNull(store.use("../projects", n))
    }
    @Test fun failedSaveLeavesNothing() = runBlocking { val p = File(paths.projects, "x").apply { mkdirs() }; assertFalse(store.save(p, "a", "{}", 1.0, listOf(Molds.Slot("z", 1.0, 1.0, false))) { error("nahi") }); assertTrue(store.list().isEmpty()); assertTrue(File(home, "templates").listFiles().orEmpty().isEmpty()) }
}
