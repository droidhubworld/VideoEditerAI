package com.jugnuclip.app.storage

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class StorageCleanerTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun removesOnlyUnusedGeneratedAndTemporaryFiles() {
        val home = tmp.newFolder("home"); val cache = tmp.newFolder("cache")
        val later = System.currentTimeMillis() + 2 * 24 * 60 * 60 * 1000L
        fun make(base: File, path: String, text: String = "abc") = File(base, path).apply { parentFile!!.mkdirs(); writeText(text) }
        val gone = listOf(
            make(home, "projects/a/v_rev_1700000000000.mp4"), make(home, "projects/a/v_clean_3.mp4"),
            make(home, "projects/a/.cutout8/old.mp4/00001.png"), make(home, "projects/a/x.mp4.part"), make(cache, "timeline-preview/p.mp4"),
        )
        val kept = listOf(
            make(home, "projects/a/v.mp4"), make(home, "projects/a/v_deep_3.mp4"), make(home, "projects/a/.cutout8/v.mp4/00001.png"),
            make(home, "projects/a/VID_20240101_123456.mp4"), make(home, "projects/a/trip_gif.mp4"), make(cache, "other/ads.bin"),
            make(home, "projects/a/reel.json", """{"video":"v.mp4","music":"v_deep_3.mp4"}"""),
        )
        val cleaner = StorageCleaner(home, cache, later)
        assertEquals(gone.map { it.path }.sorted(), (cleaner.temp() + cleaner.unused()).map { it.path }.sorted())
        cleaner.clean()
        assertEquals(emptyList<File>(), gone.filter { it.exists() })
        assertEquals(kept, kept.filter { it.exists() })
    }
}
