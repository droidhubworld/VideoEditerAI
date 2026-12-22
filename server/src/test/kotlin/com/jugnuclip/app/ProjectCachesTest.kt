package com.jugnuclip.app

import com.jugnuclip.app.projects.AppProject
import com.jugnuclip.app.projects.ProjectCaches
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProjectCachesTest {
    private val root = Files.createTempDirectory("caches").toFile()
    private val home = File(root, "home").apply { mkdirs() }
    private fun file(path: String, text: String = "x") = File(root, path).apply { parentFile.mkdirs(); writeText(text) }
    private fun project(name: String) = AppProject(name, name, File(root, name).apply { mkdirs() }.path, "", 0, 0)
    private fun thumb(of: File) = file("home/thumbs/${ProjectCaches.thumbName(of, 1.0)}")

    @Test fun removesOnlyThatProjectsCache() {
        val a = project("a"); val b = project("b")
        val mine = file("a/one.mp4"); val outside = file("elsewhere/two.mp4"); val theirs = file("b/three.mp4")
        file("a/reel.json", """{"scenes":[{"video":"${outside.path}"}]}""")
        val mask = file("a/.cutout8/one.mp4/00000.png")
        val t1 = thumb(mine); val t2 = thumb(outside); val t3 = thumb(theirs); val old = file("home/thumbs/0123.jpg")
        ProjectCaches.forget(home, a, listOf(b))
        assertFalse(t1.exists()); assertFalse(t2.exists()); assertFalse(old.exists()); assertFalse(mask.exists())
        assertTrue(t3.exists(), "doosre project ka thumbnail")
        assertTrue(mine.exists() && outside.exists() && theirs.exists(), "user ki video kabhi nahi")
    }

    @Test fun lastProjectEmptiesThumbs() {
        val a = project("a")
        val t = thumb(file("gone.mp4"))
        ProjectCaches.forget(home, a, emptyList())
        assertFalse(t.exists())
    }

    @Test fun sharedFolderKeepsItsMasks() {
        val a = project("a")
        val mask = file("a/.cutout8/one.mp4/00000.png")
        ProjectCaches.forget(home, a, listOf(a.copy(id = "copy")))
        assertTrue(mask.exists())
    }
}
