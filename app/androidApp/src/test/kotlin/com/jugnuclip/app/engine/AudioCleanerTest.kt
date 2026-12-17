package com.jugnuclip.app.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AudioCleanerTest {
    @Test fun sameSourceReusesTheCleanedFile() = runBlocking {
        val dir = Files.createTempDirectory("clean").toFile()
        val source = File(dir, "in.mp4").apply { writeText("video") }
        val out = AudioCleaner.target(source, dir, "clean")
        assertEquals(out, AudioCleaner.target(source, dir, "clean"))
        out.writeText("cleaned")
        // ffmpeg hai hi nahi: chalane ki koshish hoti to fail hota
        assertTrue(AudioCleaner.run(File(dir, "no-ffmpeg"), source, "clean", 1.0, out) {})
        assertEquals("cleaned", out.readText())
        dir.deleteRecursively(); Unit
    }

    /** Cancel par ffmpeg ruk jaye aur adhoori file na bache. ffmpeg ki jagah ek shell script jo ruki rehti hai. */
    @Test fun cancelStopsFfmpegAndRemovesPartialFile() = runBlocking {
        val dir = Files.createTempDirectory("clean").toFile()
        val pid = File(dir, "pid")
        val ffmpeg = File(dir, "ffmpeg").apply {
            // aakhri argument = output (.part)
            writeText("#!/bin/sh\nfor last; do :; done\necho $$ > '${pid.path}'\necho partial > \"\$last\"\nexec sleep 30\n")
            setExecutable(true)
        }
        val out = File(dir, "out.mp4")
        val job = launch(Dispatchers.IO) { AudioCleaner.run(ffmpeg, File(dir, "in.mp4"), "clean", 10.0, out) {} }
        val part = File(out.path + ".part")
        var waited = 0
        while (!part.exists() && waited < 100) { delay(50); waited++ }
        assertTrue(part.exists())

        job.cancelAndJoin()

        val process = ProcessHandle.of(pid.readText().trim().toLong())
        repeat(40) { if (process.isPresent && process.get().isAlive) delay(50) }
        assertFalse(process.isPresent && process.get().isAlive)
        assertEquals(false, part.exists())
        assertFalse(out.exists())
        dir.deleteRecursively(); Unit
    }
}
