package org.droidhubworld.videomaker

import org.droidhubworld.videomaker.projects.ProjectException
import org.droidhubworld.videomaker.projects.ProjectStore
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.*

class ProjectStoreTest {
    private fun tmp() = createTempDirectory("projects").toFile()

    @Test fun createListRenameDeleteAndPersist() {
        val dir = tmp(); var t = 1000L; val s = ProjectStore(dir) { t++ }
        val a = s.create("  Bihar   Story  "); val b = s.create("Mundeshwari")
        assertEquals("Bihar Story", a.name)                                  // faltu space saaf
        assertEquals(listOf("Mundeshwari", "Bihar Story"), s.list().map { it.name }) // naya pehle
        assertTrue(File(dir, "projects/${a.id}").isDirectory)
        assertEquals(listOf("Mundeshwari", "Bihar Story"), ProjectStore(dir).list().map { it.name }) // dobara khol kar bhi wahi
        assertEquals("Bihar 2", s.rename(a.id, "Bihar 2").name)
        assertEquals("Bihar 2", s.list().first().name)                       // rename se sabse upar
        assertTrue(s.delete(b.id)); assertFalse(File(dir, "projects/${b.id}").exists()); assertFalse(s.delete(b.id))
        assertEquals(1, s.list().size)
    }

    @Test fun badNamesRejected() {
        val s = ProjectStore(tmp()); s.create("Ek")
        fun code(n: String) = assertFailsWith<ProjectException> { s.create(n) }.code
        assertEquals("nameEmpty", code("   ")); assertEquals("nameLong", code("x".repeat(61)))
        assertEquals("nameBad", code("a\u0000b")); assertEquals("nameTaken", code("EK"))
        assertEquals("notFound", assertFailsWith<ProjectException> { s.rename("zzz", "Naya") }.code)
        assertEquals("हिंदी नाम", s.create("हिंदी नाम").name)
    }

    @Test fun brokenFileDoesNotCrash() {
        val dir = tmp(); File(dir, "projects.json").writeText("{ not json")
        val s = ProjectStore(dir); assertTrue(s.list().isEmpty())
        assertTrue(File(dir, "projects.json.broken").exists()); s.create("Naya"); assertEquals(1, s.list().size)
    }
}
