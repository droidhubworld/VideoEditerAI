package org.droidhubworld.videomaker

import org.droidhubworld.videomaker.projects.ProjectException
import org.droidhubworld.videomaker.projects.ProjectStore
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.*

class ProjectStoreTest {
    private fun tmp() = createTempDirectory("projects").toFile()

    @Test fun createListRenameDeleteAndPersist() {
        val dir = tmp(); var t = 1000L; val s = ProjectStore(dir, null) { t++ }
        val pa = tmp().path; val pb = tmp().path
        val a = s.create("  Bihar   Story  ", pa); val b = s.create("Mundeshwari", pb)
        assertEquals(pa, a.path)
        assertEquals("Bihar Story", a.name)                                  // faltu space saaf
        assertEquals(listOf("Mundeshwari", "Bihar Story"), s.list().map { it.name }) // naya pehle
        assertEquals(listOf("Mundeshwari", "Bihar Story"), ProjectStore(dir).list().map { it.name }) // dobara khol kar bhi wahi
        assertEquals("Bihar 2", s.rename(a.id, "Bihar 2").name)
        assertEquals("Bihar 2", s.list().first().name)                       // rename se sabse upar
        assertTrue(s.delete(b.id)); assertTrue(File(pb).isDirectory); assertFalse(s.delete(b.id)) // user ka folder bacha rehta hai
        assertEquals(1, s.list().size)
    }

    @Test fun badNamesRejected() {
        val s = ProjectStore(tmp()); s.create("Ek", tmp().path)
        fun code(n: String) = assertFailsWith<ProjectException> { s.create(n, tmp().path) }.code
        assertEquals("nameEmpty", code("   ")); assertEquals("nameLong", code("x".repeat(61)))
        assertEquals("nameBad", code("a\u0000b")); assertEquals("nameTaken", code("EK"))
        assertEquals("notFound", assertFailsWith<ProjectException> { s.rename("zzz", "Naya") }.code)
        assertEquals("हिंदी नाम", s.create("हिंदी नाम", tmp().path).name)
    }

    @Test fun brokenFileDoesNotCrash() {
        val dir = tmp(); File(dir, "projects.json").writeText("{ not json")
        val s = ProjectStore(dir); assertTrue(s.list().isEmpty())
        assertTrue(File(dir, "projects.json.broken").exists()); s.create("Naya", tmp().path); assertEquals(1, s.list().size)
    }

    @Test fun oneFolderOneProjectAndRawAndLegacyPath() {
        val dir = tmp(); val f = tmp(); val s = ProjectStore(dir)
        val p = s.create("A", f.path)
        assertEquals("pathTaken", assertFailsWith<ProjectException> { s.create("B", f.path) }.code)
        assertEquals("pathEmpty", assertFailsWith<ProjectException> { s.create("B", " ") }.code)
        assertEquals("/raw/x", s.setRaw(p.id, "/raw/x").raw); assertEquals("/raw/x", ProjectStore(dir).list().single().raw)
        File(dir, "projects.json").writeText("""[{"id":"o1","name":"Purana","createdAt":1,"updatedAt":2}]""")
        assertEquals(File(f, "Purana").path, ProjectStore(dir, f).list().single().path) // path na ho to default
    }

    @Test fun cleanupRemovesOnlyKnownTempAndKeepsFinalsAndRaw() {
        val p = tmp()
        File(p, "work/bg").mkdirs(); File(p, "work/bg/a.mp4").writeText("x")
        File(p, "final.mp4").writeText("F"); File(p, "reel.json").writeText("{}"); File(p, "plan.html").writeText("h")
        File(p, "bestclips/clips").mkdirs(); File(p, "bestclips/highlight.mp4").writeText("H"); File(p, "bestclips/clips/01.mp4").writeText("c")
        File(p, "autocut").mkdirs(); File(p, "autocut/talk_cut.mp4").writeText("A"); File(p, "autocut/cuts.txt").writeText("t")
        File(p, "raw").mkdirs(); File(p, "raw/clip.mp4").writeText("R"); File(p, "raw/work").mkdirs()
        File(p, "meri_notes.txt").writeText("mine"); File(p, "extra").mkdirs(); File(p, "extra/x.txt").writeText("x")
        val raw = File(p, "raw")
        val plan = org.droidhubworld.videomaker.projects.ProjectCleanup.plan(p, raw)
        assertTrue(plan.keeps.containsAll(listOf("final.mp4", "bestclips/highlight.mp4", "autocut/talk_cut.mp4")))
        assertTrue(plan.bytes > 0)
        org.droidhubworld.videomaker.projects.ProjectCleanup.run(p, raw)
        assertFalse(File(p, "work").exists()); assertFalse(File(p, "reel.json").exists()); assertFalse(File(p, "plan.html").exists())
        assertFalse(File(p, "bestclips/clips").exists()); assertFalse(File(p, "autocut/cuts.txt").exists())
        assertTrue(File(p, "final.mp4").exists() && File(p, "bestclips/highlight.mp4").exists() && File(p, "autocut/talk_cut.mp4").exists())
        assertTrue(File(p, "raw/clip.mp4").exists() && File(p, "raw/work").exists())   // raw ke andar "work" bhi nahi chhua
        assertTrue(File(p, "meri_notes.txt").exists() && File(p, "extra/x.txt").exists()) // anjaani cheezein surakshit
    }
}
